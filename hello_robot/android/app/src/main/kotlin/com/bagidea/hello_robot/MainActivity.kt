package com.bagidea.hello_robot

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodChannel
import java.util.Timer
import java.util.TimerTask

import com.padbot.sdk.main.PadBotSDK
import com.padbot.sdk.robot.base.OnRobotListener
import com.padbot.sdk.speech.base.OnSpeechEventListener
import com.padbot.sdk.speech.model.SynthesizerContent
import com.padbot.sdk.speech.model.OnSpeechToTextEvent
import com.padbot.sdk.speech.model.OnTextToSpeechEvent
import com.padbot.sdk.guide.base.OnRobotGuideEventListener
import com.padbot.sdk.guide.model.GuidePathVo
import com.padbot.sdk.grpc.common.RPCCommonIntent
import com.padbot.sdk.grpc.common.RPCCommonIntentReply
import com.padbot.sdk.extension.ExtensionStreamObserver

import cn.inbot.basiclib.event.ReceiveBatteryInfoEvent
import cn.inbot.basiclib.event.ReceiveSerialNumberEvent
import cn.inbot.basiclib.event.ReceiveTouchHeadEvent
import cn.inbot.basiclib.event.ReceiveTouchBodyEvent
import cn.inbot.basiclib.event.ReceiveMotionFinishEvent

/**
 * Flutter <-> PadBot unified SDK (com.padbot.sdk:common) bridge.
 *
 * The new SDK talks to the robot's on-device extension over gRPC and delivers
 * results through listener callbacks (no manual EventBus registration needed).
 */
class MainActivity : FlutterActivity() {

    private val CONTROL_CHANNEL = "robot/control"
    private val EVENT_CHANNEL = "robot/events"

    private var eventSink: EventChannel.EventSink? = null
    private val main = Handler(Looper.getMainLooper())

    private var connected = false
    private var inited = false
    private var driveTimer: Timer? = null
    private var probeTimer: Timer? = null

    private val sdk get() = PadBotSDK
    private val control get() = sdk.robotControlManager
    private val queryMgr get() = sdk.robotQueryManager
    private val speech get() = sdk.speechManager
    private val guide get() = sdk.robotGuideManager
    private val nav get() = sdk.navigationManager
    private val cfg get() = sdk.robotConfigManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installListeners()
        ensureStorageThenInit()
        // Probe the robot until it answers, so we know when it is online.
        probeTimer = Timer()
        probeTimer!!.schedule(object : TimerTask() {
            override fun run() {
                if (connected) { cancel(); return }
                safe { sdk.init(application) } // (re)attempt init until the robot answers
                safe { queryMgr.queryBattery() }
                safe { queryMgr.querySerialNumber() }
            }
        }, 1500, 3000)
    }

    override fun onResume() {
        super.onResume()
        if (!inited) initSdk() // retry every foreground until the SDK is up
    }

    private fun hasAllFilesAccess(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

    /**
     * The SDK reads /storage/emulated/0/robot/config which needs All-files access.
     * We ask for it when missing, but ALWAYS attempt init anyway: after a reboot
     * isExternalStorageManager() can report false even when the appop is granted,
     * and the SDK can still read via the media FUSE layer.
     */
    private fun ensureStorageThenInit() {
        if (!hasAllFilesAccess()) {
            try {
                startActivity(Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")))
            } catch (_: Throwable) {
                try { startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) } catch (_: Throwable) {}
            }
        }
        initSdk()
    }

    private fun initSdk() {
        if (inited) return
        try { sdk.init(application); inited = true }
        catch (t: Throwable) { android.util.Log.e("RobotBridge", "init failed", t) }
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CONTROL_CHANNEL)
            .setMethodCallHandler { call, result -> handleCommand(call.method, call.arguments, result) }
        EventChannel(flutterEngine.dartExecutor.binaryMessenger, EVENT_CHANNEL)
            .setStreamHandler(object : EventChannel.StreamHandler {
                override fun onListen(args: Any?, sink: EventChannel.EventSink?) {
                    eventSink = sink
                    emit(mapOf("type" to "connection", "connected" to connected))
                }
                override fun onCancel(args: Any?) { eventSink = null }
            })
    }

    // ------------------------------------------------------- command dispatch
    private fun handleCommand(method: String, args: Any?, result: MethodChannel.Result) {
        @Suppress("UNCHECKED_CAST")
        val a = (args as? Map<String, Any?>) ?: emptyMap()
        fun d(k: String, def: Double) = (a[k] as? Number)?.toDouble() ?: def
        fun s(k: String, def: String) = (a[k] as? String) ?: def
        fun b(k: String, def: Boolean) = (a[k] as? Boolean) ?: def

        safe {
            when (method) {
                "isConnected" -> { result.success(connected); return@safe }

                // Locomotion. move(speed>=0, distance signed); rotate(vel>=0, angle signed).
                "drive" -> startDrive(d("linear", 0.0), d("angular", 0.0))
                "stopDrive", "stop" -> stopDrive()
                "moveDistance" -> control.move(Math.abs(d("speed", 0.3)), d("distance", 0.5))
                "rotate" -> control.rotate(Math.abs(d("speed", 0.6)), Math.toRadians(d("angle", 90.0)))

                // Speech
                "speak" -> speech.synthesizer(SynthesizerContent(s("text", "สวัสดีครับ")))
                "stopSpeak" -> speech.stopSynthesizer()
                "listen" -> speech.startRecognize()
                "stopListen" -> speech.stopRecognize()

                // Guide (walk a saved tour path / go to places)
                "fetchPlaces" -> guide.fetchGuidePathList()
                "goPlace" -> guide.startGuide(s("id", ""))
                "stopGuide" -> guide.stopGuide()

                // Navigation
                "charge" -> nav.startAutoCharge()

                // Config
                "avoidance" -> cfg.configureAvoidanceEnable(b("on", true))
                "wheelLock" -> cfg.configureWheelLockEnable(0, b("lock", true))
                "autoCharge" -> cfg.configureAutoChargingWhenLowPowerEnable(b("on", true))

                // Fun
                "dance" -> dance()

                // Raw host intent — for experimenting with commands the SDK
                // doesn't expose a typed method for (e.g. LED lights).
                "raw" -> sendRaw(s("intent", ""), s("detail", "{}"))

                // Queries
                "queryBattery" -> queryMgr.queryBattery()

                else -> { result.notImplemented(); return@safe }
            }
            result.success(true)
        }
    }

    /** Send an arbitrary intent to the robot head unit and report the reply code. */
    private fun sendRaw(intent: String, detail: String) {
        if (intent.isEmpty()) return
        val msg = RPCCommonIntent.newBuilder().setIntent(intent).setDetail(detail).build()
        sdk.extensionManager.dispatchIntent(msg,
            object : ExtensionStreamObserver.RPCResponseCallback<RPCCommonIntentReply> {
                override fun onNext(t: RPCCommonIntentReply) {}
                override fun onSuccess(t: RPCCommonIntentReply) {
                    emit(mapOf("type" to "rawReply", "intent" to intent,
                        "code" to (runCatching { t.messageCode }.getOrNull() ?: "")))
                }
                override fun onFail(e: Throwable?) {
                    emit(mapOf("type" to "rawReply", "intent" to intent, "code" to "FAIL"))
                }
                override fun onCompleted() {}
            })
    }

    // --------------------------------------------------------- continuous drive
    private fun startDrive(linear: Double, angular: Double) {
        stopDrive()
        driveTimer = Timer()
        driveTimer!!.schedule(object : TimerTask() {
            override fun run() {
                safe {
                    if (angular != 0.0) {
                        // Direction comes from the ANGLE sign; velocity stays positive.
                        val dir = if (angular < 0) -1.0 else 1.0
                        control.rotate(0.8, dir * 0.6) // ~34° step each tick
                    } else {
                        // Direction comes from the DISTANCE sign; speed stays positive.
                        val dir = if (linear < 0) -1.0 else 1.0
                        control.move(0.35, dir * 0.4) // 0.4 m step each tick
                    }
                }
            }
        }, 0, 700)
    }

    private fun stopDrive() {
        driveTimer?.cancel(); driveTimer = null
        safe { control.stop() }
    }

    private fun step(delay: Long, block: () -> Unit) = main.postDelayed({ safe(block) }, delay)

    private fun dance() {
        // vel/speed positive; direction via the signed angle/distance.
        safe { speech.synthesizer(SynthesizerContent("มาเต้นกันครับ!")) }
        step(0) { control.rotate(0.9, Math.toRadians(120.0)) }    // spin left
        step(1400) { control.rotate(0.9, Math.toRadians(-240.0)) } // spin right
        step(3200) { control.move(0.25, 0.3) }                     // forward
        step(4200) { control.move(0.25, -0.3) }                    // back
        step(5200) { control.rotate(1.0, Math.toRadians(360.0)) }  // full spin
    }

    // ------------------------------------------------------------- listeners
    private fun installListeners() {
        safe {
            sdk.addRobotEventListener(object : OnRobotListener() {
                override fun onBatteryStatus(e: ReceiveBatteryInfoEvent) {
                    markConnected()
                    emit(mapOf("type" to "battery", "percent" to e.percentage,
                        "status" to (runCatching { e.status?.name }.getOrNull() ?: "")))
                }
                override fun onSerialNumber(e: ReceiveSerialNumberEvent) {
                    markConnected()
                    emit(mapOf("type" to "serial", "serial" to (e.serialNumber ?: ""),
                        "model" to (runCatching { e.model?.name }.getOrNull() ?: "")))
                }
                override fun onTouchHead(e: ReceiveTouchHeadEvent) {
                    emit(mapOf("type" to "touchHead"))
                }
                override fun onTouchBody(e: ReceiveTouchBodyEvent) {
                    emit(mapOf("type" to "touchBody"))
                }
                override fun onMotionFinish(e: ReceiveMotionFinishEvent) {
                    emit(mapOf("type" to "motionFinish"))
                }
            })
        }
        safe {
            sdk.addSpeechEventListener(object : OnSpeechEventListener {
                override fun onSpeechToText(e: OnSpeechToTextEvent) {
                    markConnected()
                    emit(mapOf("type" to "heard", "text" to (e.content ?: "")))
                }
                override fun onTextToSpeech(e: OnTextToSpeechEvent) {
                    emit(mapOf("type" to "spoke",
                        "status" to (runCatching { e.status?.name }.getOrNull() ?: "")))
                }
            })
        }
        safe {
            sdk.addRobotGuideEventListener(object : OnRobotGuideEventListener() {
                override fun onGuidePathList(id: String, offset: Int, guidePathList: List<GuidePathVo>, total: Int) {
                    markConnected()
                    val paths = guidePathList.map {
                        mapOf(
                            "id" to (it.id ?: ""),
                            "name" to (it.pathName ?: "เส้นทาง"),
                            "points" to (it.pointList?.mapNotNull { p -> p.name } ?: emptyList<String>())
                        )
                    }
                    emit(mapOf("type" to "places", "list" to paths))
                }
                override fun onGuideStart(id: String) { emit(mapOf("type" to "guideStart", "id" to id)) }
                override fun onGuideEnd(id: String) { emit(mapOf("type" to "guideEnd", "id" to id)) }
                override fun onGuideStateUpdate(id: String, state: Int) {
                    emit(mapOf("type" to "guideState", "id" to id, "state" to state))
                }
            })
        }
    }

    private fun markConnected() {
        if (!connected) {
            connected = true
            emit(mapOf("type" to "connection", "connected" to true))
        }
    }

    // ---------------------------------------------------------------- helpers
    private fun emit(data: Map<String, Any?>) { main.post { eventSink?.success(data) } }

    private inline fun safe(block: () -> Unit) {
        try { block() } catch (t: Throwable) { android.util.Log.e("RobotBridge", "cmd failed", t) }
    }

    override fun onDestroy() {
        stopDrive()
        probeTimer?.cancel()
        super.onDestroy()
    }
}

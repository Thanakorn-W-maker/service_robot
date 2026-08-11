package com.bagidea.hello_robot

import android.content.Context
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
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.Timer
import java.util.TimerTask
import java.util.concurrent.Callable
import java.util.concurrent.Executors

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

    /** Last time we heard anything from the robot host. */
    @Volatile private var lastEventAt = 0L

    /** No host events for this long while "connected" → assume the robot rebooted. */
    private val STALE_MS = 12_000L

    /** Robot gRPC extension service port (fixed by the SDK). */
    private val RPC_PORT = 50001
    @Volatile private var scanning = false
    private var lastRobotIp: String? = null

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
        lastRobotIp = prefs().getString("last_robot_ip", null)
        ensureStorageThenInit()
        // Connection watchdog — runs for the app's whole life:
        //  * while offline: keep re-initing the SDK, run the direct-connect scan
        //    (for the wired eth0 link mDNS can't reach), and probe until it answers
        //  * while online: poll battery as a heartbeat; if the robot goes silent
        //    (e.g. it rebooted), drop to offline and start reconnecting again.
        probeTimer = Timer()
        probeTimer!!.schedule(object : TimerTask() {
            override fun run() {
                if (!connected) {
                    safe { sdk.init(application) } // (re)attempt init until the robot answers
                    directConnect()               // wired fallback: connect straight to :50001
                    safe { queryMgr.queryBattery() }
                    safe { queryMgr.querySerialNumber() }
                    return
                }
                safe { queryMgr.queryBattery() } // heartbeat; reply refreshes lastEventAt
                if (System.currentTimeMillis() - lastEventAt > STALE_MS) {
                    android.util.Log.w("RobotBridge", "robot went silent — reconnecting")
                    connected = false
                    inited = false // force a fresh SDK init cycle
                    emit(mapOf("type" to "connection", "connected" to false))
                    safe { sdk.init(application) }
                }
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

    // ------------------------------------------------ direct (wired) connect
    // The SDK finds the robot via mDNS, but Android only multicasts over the
    // WiFi interface. When the robot head is reachable only over the wired eth0
    // link (the usual case on this chassis), discovery never sees it. We instead
    // scan the local subnets for its gRPC extension service (port 50001) and
    // connect straight to it via the SDK's connectStub(ip, port), which is what
    // discovery ultimately calls anyway. This also survives robot reboots and
    // IP changes, since every offline cycle re-scans.
    private fun prefs() = getSharedPreferences("robot", Context.MODE_PRIVATE)

    private fun directConnect() {
        if (connected || scanning) return
        scanning = true
        Thread {
            try {
                val (wired, other) = candidateHosts()
                // Prefer the wired link (the robot's dedicated eth0 net). Only fall
                // back to WiFi hosts if nothing on the wired side answers — this
                // avoids latching onto unrelated LAN devices that also open :50001.
                var targets = openHosts(wired, RPC_PORT, 200)
                if (targets.isEmpty()) targets = openHosts(other, RPC_PORT, 200)
                // Try the last robot we reached first, if it's still around.
                lastRobotIp?.let { last ->
                    if (targets.contains(last)) targets = listOf(last) + targets.filter { it != last }
                }
                for (ip in targets) {
                    if (connected) break
                    connectStub(ip) // ONE attempt — repeated calls reset the handshake
                    // Wait undisturbed for the gRPC stream to come up. A battery
                    // query succeeds only once the stub connects, which then pushes
                    // an event → markConnected(). Don't re-issue connectStub here.
                    for (i in 0 until 16) { // ~12s
                        if (connected) break
                        if (i >= 3) safe { queryMgr.queryBattery() }
                        Thread.sleep(750)
                    }
                }
            } catch (t: Throwable) {
                android.util.Log.e("RobotBridge", "direct scan failed", t)
            } finally {
                scanning = false
            }
        }.start()
    }

    /** Call the SDK's internal direct-connect (not on the public interface). */
    private fun connectStub(ip: String) {
        safe {
            val em = sdk.extensionManager
            em.javaClass
                .getMethod("connectStub", String::class.java, Int::class.javaPrimitiveType)
                .invoke(em, ip, RPC_PORT)
            lastRobotIp = ip
            prefs().edit().putString("last_robot_ip", ip).apply()
            android.util.Log.i("RobotBridge", "connectStub($ip:$RPC_PORT)")
        }
    }

    private fun probe(ip: String, port: Int, timeoutMs: Int): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(ip, port), timeoutMs); true }
    } catch (_: Throwable) { false }

    /** Probe all hosts in parallel; return the reachable ones, priority order kept. */
    private fun openHosts(hosts: List<String>, port: Int, timeoutMs: Int): List<String> {
        if (hosts.isEmpty()) return emptyList()
        val pool = Executors.newFixedThreadPool(48)
        try {
            val futures = hosts.map { ip ->
                pool.submit(Callable { if (probe(ip, port, timeoutMs)) ip else null })
            }
            return futures.mapNotNull { runCatching { it.get() }.getOrNull() }
        } finally {
            pool.shutdownNow()
        }
    }

    // Local IPv4 /24 hosts, split into (wired eth/usb, everything else).
    private fun candidateHosts(): Pair<List<String>, List<String>> {
        val wired = ArrayList<String>()
        val other = ArrayList<String>()
        try {
            for (nif in NetworkInterface.getNetworkInterfaces()) {
                if (!nif.isUp || nif.isLoopback) continue
                for (ia in nif.interfaceAddresses) {
                    val host = ia.address?.hostAddress ?: continue
                    if (host.contains(':')) continue // IPv4 only
                    val parts = host.split('.')
                    if (parts.size != 4) continue
                    val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
                    val self = parts[3].toIntOrNull()
                    val bucket = if (nif.name.startsWith("eth") || nif.name.startsWith("usb")) wired else other
                    for (h in 1..254) if (h != self) bucket.add("$prefix.$h")
                }
            }
        } catch (_: Throwable) {}
        return wired to other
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
                    markConnected()
                    emit(mapOf("type" to "touchHead"))
                }
                override fun onTouchBody(e: ReceiveTouchBodyEvent) {
                    markConnected()
                    emit(mapOf("type" to "touchBody"))
                }
                override fun onMotionFinish(e: ReceiveMotionFinishEvent) {
                    markConnected()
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
        lastEventAt = System.currentTimeMillis()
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

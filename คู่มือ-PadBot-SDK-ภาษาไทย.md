# คู่มือ PadBot Robot SDK (ฉบับภาษาไทย อ่านง่าย)

> สรุปจากการศึกษา SDK จริงที่ `/Users/todd/dev_projects/Robot/sdk`
> โดยอ่านทั้งคู่มือ PDF, โค้ด demo, และแกะ API จริงจากไฟล์ `.jar` ด้วย `javap`
> ผู้ผลิต: Guangzhou Inbot Intelligent Technology (แบรนด์ **PadBot**) — คู่มือหลักเวอร์ชัน 2.0 (อัปเดต 4 มิ.ย. 2025)

---

## 1. ภาพรวม — SDK นี้คืออะไร

PadBot SDK คือชุดเครื่องมือสำหรับเขียนแอป Android เพื่อ **สั่งงานและรับข้อมูลจากหุ่นยนต์บริการ (service robot)** ของ PadBot

สถาปัตยกรรมสำคัญที่ต้องเข้าใจก่อน:
- หุ่นยนต์แบ่งเป็น 2 ส่วน: **Head Unit (สมองกลหลักที่คุมมอเตอร์/เซนเซอร์)** กับ **Chest Screen (จอแท็บเล็ตหน้าอกที่รันแอปของเรา)**
- แอปที่เราเขียน (รวมถึงแอป Flutter) จะรันบน **จอหน้าอก** แล้วคุยกับ head unit **ผ่าน Wi-Fi วงเดียวกัน (same LAN)**
- ดังนั้น: **เครื่องกับหุ่นยนต์ต้องอยู่เน็ตวงเดียวกันเสมอ** ไม่งั้น SDK จะเชื่อมต่อไม่ได้

> 💡 เครื่องที่คุณต่อสายอยู่ตอนนี้ (rk3576, Android 14) น่าจะเป็น **จอหน้าอก** นี่แหละ — เราจึงพัฒนาแอปลงเครื่องนี้ได้ตรงๆ

ใน `sdk/` มี **4 ส่วน**:

| ส่วน | ไฟล์/โฟลเดอร์ | ภาษา | หน้าที่ |
|---|---|---|---|
| **คู่มือรวม (ใหม่)** | `PadBot Robot SDK Integration Guide 2.0.pdf` | Kotlin | API รวมสมัยใหม่ `PadBotSDK` (เสียง + ใบหน้า + ควบคุมหุ่น) ดึงผ่าน Maven |
| **RobotBasicSDK 3.3.0** | `RobotBasicSDK-3.3.0/` | Java (.jar) | ควบคุมร่างกายหุ่นยนต์: ล้อ/หัว/แขน/ลิฟต์/ตู้ + อ่านเซนเซอร์/แบต |
| **NavigationSDK 3.3.3** | `PadBotNavigationSDK-3.3.3/` | Java (.jar) | นำทาง: แผนที่, ไปยังจุดหมาย, ลาดตระเวน, กลับแท่นชาร์จ |
| **SpeechSDK 1.0.2** | `RobotSpeechSDK-1.0.2/` | Java (.jar) | เสียง: พูด (TTS), ฟัง (ASR), คำปลุก (wake word), สนทนา AI (NLU) |

---

## 2. เราทำอะไรกับหุ่นยนต์ได้บ้าง (สรุปภาพรวมก่อน)

รวมความสามารถทั้งหมดจากทุก SDK:

### 🦿 การเคลื่อนไหวร่างกาย (RobotBasicSDK)
- **เดินหน้า/ถอยหลัง/หมุน** กำหนดความเร็วหรือระยะทาง/องศาได้แม่นยำ
- **ขยับหัว** ขึ้น/ลง/ซ้าย/ขวา หมุนตามองศา
- **ขยับแขนซ้าย-ขวา** ยกขึ้น/ลง ตั้งองศา
- **ยก/ลดเสาลิฟต์ (ปรับความสูงตัว)**
- **เปิด/ปิดตู้เก็บของ, หยิบของ, เปิดประตูช่อง**
- **ไฟ LED** (ไฟหายใจ, ไฟกระพริบ, ตั้งสี RGB)
- **ล็อก/ปลดล็อกล้อ, รีบูต, ทำความสะอาด**

### 🔋 อ่านสถานะและเซนเซอร์ (RobotBasicSDK)
- แบตเตอรี่ (%, แรงดัน, กระแส, อุณหภูมิ, สถานะชาร์จ)
- เซนเซอร์วัดระยะรอบตัว (กันชน/กันตก)
- **สภาพอากาศจิ๋ว**: PM2.5, CO, CO₂, ฟอร์มาลดีไฮด์, อุณหภูมิ, ความชื้น, แสง, เสียง
- อุณหภูมิร่างกาย (วัดไข้), มุมข้อต่อ, ระยะทางสะสม, เลขซีเรียล/รุ่น
- **สัญญาณสัมผัส**: มีคนแตะหัว หรือแตะตัวหุ่น

### 🗺️ นำทางอัตโนมัติ (NavigationSDK)
- **สร้าง/บันทึก/สลับ/ลบแผนที่** ในอาคาร (SLAM)
- **สั่งไปยังจุดที่ตั้งชื่อไว้** เช่น "ครัว", "โต๊ะ 5" (แบบหลบสิ่งกีดขวางอัตโนมัติ)
- **โหมดลาดตระเวน (patrol/cruise)** วนไปตามจุดหลายๆ จุดซ้ำ
- **กลับไปชาร์จเองอัตโนมัติ** เมื่อแบตต่ำ
- รองรับ **หลายชั้น + ลิฟต์ + ประตูอัตโนมัติ**
- รับตำแหน่งปัจจุบัน (x, y, องศา) แบบเรียลไทม์

### 🗣️ เสียงและ AI สนทนา (SpeechSDK)
- **พูด (TTS)** — ตั้งเสียงพากย์, ความเร็ว, ระดับเสียง; **รองรับภาษาไทย** (มีค่าคงที่ `SYNTHESIS_LANGUAGE_TH`)
- **ฟังและถอดเสียงเป็นข้อความ (ASR)** — จีน/อังกฤษ
- **คำปลุก (wake word)** เช่น "เสี่ยวโอว" เพื่อเริ่มฟัง
- **สนทนา AI (NLU)** — ส่งข้อความไปเซิร์ฟเวอร์แล้วได้คำตอบ พร้อมข้อมูลรวย (รูป, วิดีโอ, อารมณ์, สีหน้า)

### 😀 จดจำใบหน้า (คู่มือรวม Kotlin)
- ดึงประวัติการจำใบหน้า, รายชื่อใบหน้าที่ลงทะเบียน, กลุ่มใบหน้า
- รับ event เมื่อ **ตรวจพบใบหน้า** (ชื่อคน, กลุ่ม, รูปภาพ) — จำได้หลายหน้าพร้อมกัน

---

## 3. รายละเอียดแต่ละ SDK (สำหรับตอนลงมือเขียนจริง)

### 3.1 RobotBasicSDK 3.3.0 — ควบคุมร่างกาย

**คลาสหลัก (จุดเริ่มต้น):** `cn.inbot.basiclib.RobotBasicClient`

**ตัวจัดการงาน (ทุกตัวเป็น singleton เรียกด้วย `.getInstance()`):**

| Manager | หน้าที่ | เมธอดตัวอย่าง |
|---|---|---|
| `RobotControlManager` | สั่งการเคลื่อนไหว | `move()`, `moveSpecifiedDistance()`, `controlHeadUp()`, `controlLeftArm()`, `controlLift()`, `openCabinet()` |
| `RobotQueryManager` | ขอข้อมูล (async) | `queryBattery()`, `queryRanging()`, `querySerialNumber()`, `queryJointAngle()` |
| `RobotConfigManager` | ตั้งค่า | `configureAvoidanceEnable()`, `configureAutoChargingWhenLowPowerEnable()` |
| `RobotInfo` | อ่านข้อมูลรุ่น/แบตแบบ sync | `getModel()`, `getBatteryPercentage()`, `getSerialNumber()` |

**เมธอดเคลื่อนที่ที่ใช้บ่อย:**
```java
// เดินหน้าต่อเนื่อง: ความเร็วเชิงเส้น (mm/s), ความเร็วหมุน (deg/s)
RobotControlManager.getInstance().move(300, 0);

// เดินเป็นระยะที่กำหนด: 1000 mm ที่ความเร็ว 300 mm/s
RobotControlManager.getInstance().moveSpecifiedDistance(1000, 300);

// หมุนตามองศา: 90 องศา ที่ 30 deg/s
RobotControlManager.getInstance().moveSpecifiedAngle(90, 30f);
```

> ⚠️ **หน่วยจริง:** ความเร็ว = มิลลิเมตร/วินาที (mm/s), ระยะ = มิลลิเมตร (mm), มุม = องศา (degrees)
> (หมายเหตุ: คู่มือรวม Kotlin ใช้หน่วย m/s และ radian ต่างจากตัว Java ตรงนี้ — ต้องดูให้ตรงว่าใช้ SDK ตัวไหน)

> ⚠️ **Heartbeat:** ถ้าสั่งเดินต่อเนื่องด้วย `move()` ต้องส่งซ้ำทุกๆ ~1 วินาที ไม่งั้นหุ่นจะหยุดเองใน 3 วินาที (safety) — ใช้ `Timer`/`Handler` วนส่ง

**การรับข้อมูล = ใช้ EventBus** (ไม่ใช่ return ค่าตรงๆ):
```java
EventBusUtils.register(this);   // ตอน onCreate

@Subscribe(threadMode = ThreadMode.MAIN)
public void onEvent(ReceiveBatteryInfoEvent e) {
    int percent = e.getPercentage();   // 0-100
}

@Subscribe(threadMode = ThreadMode.MAIN)
public void onEvent(ReceiveTouchHeadEvent e) { /* มีคนแตะหัว! */ }
```

**Event ที่น่าสนใจ:** `ReceiveBatteryInfoEvent`, `ReceiveRangingDataEvent` (กันชน), `ReceiveMicroclimateDataEvent` (คุณภาพอากาศ), `ReceiveTouchHeadEvent` / `ReceiveTouchBodyEvent` (สัมผัส), `ReceiveMotionFinishEvent` (เคลื่อนที่เสร็จ), `ReceiveBodyTemperatureEvent` (วัดไข้)

---

### 3.2 NavigationSDK 3.3.3 — นำทาง

**คลาสหลัก:** `cn.inbot.navigationlib.PadBotNavigationClient`

**ลำดับการเริ่มใช้:**
```java
// 1. เชื่อมต่อ
PadBotNavigationClient.getInstance().connect(getApplicationContext());

// 2. รอ event เชื่อมต่อสำเร็จ แล้วค่อย init
@Subscribe(threadMode = ThreadMode.MAIN)
public void onEvent(OnNavigationClientConnectedEvent e) {
    PadBotNavigationClient.getInstance().initNavigation();
}

// 3. init เสร็จ → เริ่มนำทางได้
@Subscribe(threadMode = ThreadMode.MAIN)
public void onEvent(OnNavigationInitedEvent e) {
    if (e.isSuccess()) { /* พร้อมนำทาง */ }
}
```

**เมธอดหลักตามความสามารถ:**

| ทำอะไร | เมธอด |
|---|---|
| ดูแผนที่ปัจจุบัน/รายการแผนที่ | `getMapInfo()`, `getMapList()`, `switchMap(mapId)` |
| **ไปยังจุดหมาย (ตาม ID)** | `startNavigateByPointId(pointId)` |
| ไปยังพิกัด | `startNavigate(x, y, angle)` |
| หยุด/พัก/ไปต่อ | `stop()`, `pauseNavigateOrAutoCharge()`, `resumeNavigateOrAutoCharge()` |
| **ลาดตระเวนวนจุด** | `startCruise(pathId, points, count)`, `pauseCruise()`, `resumeCruise()` |
| **กลับไปชาร์จ** | `startAutoCharge()` หรือ `startAutoCharge(chargePointId)` |
| ระบุตำแหน่งใหม่ | `autoRelocate()`, `fixedRelocate(x, y, angle)` |
| ตั้งความเร็วนำทาง | `setNavigationSpeed(speed)` |

**Event สำคัญ:**
- `OnNavigateInfoChangedEvent` → เช็ก `getNavigateStatus()`: `NAVIGATING` / `FINISHED` (ถึงแล้ว) / `FAILED`
- `OnReceiveRobotPositionEvent` → ตำแหน่งปัจจุบัน `getX()`, `getY()`, `getAngle()`
- `OnRobotBlockedEvent` → เจอสิ่งกีดขวางจนไปต่อไม่ได้
- `OnCruiseInfoChangedEvent` → สถานะลาดตระเวน

> ⚠️ **ต้องมีแผนที่ก่อน:** ก่อนสั่งนำทาง หุ่นต้องมีแผนที่โหลดไว้แล้ว (`getFirmwareMap()` ต้องไม่เป็น null) และจุดหมายต้องถูกสร้าง/ตั้งชื่อไว้ในแผนที่ก่อน
> ⚠️ ใช้ **point ID** ในการสั่งนำทาง ไม่ใช่ชื่อ (ชื่อไว้โชว์ UI เท่านั้น)

---

### 3.3 SpeechSDK 1.0.2 — เสียงและสนทนา

**เริ่มที่ Application (ต้อง init ครั้งเดียวตอนแอปเปิด):**
```java
// ใน Application.onCreate()
PadBotSpeechService.initSpeechSDK(context, appId, appSecret, listener);
```
> ต้องมี `appId` + `appSecret` และตั้งคลาส Application ใน AndroidManifest (`android:name`)

**4 ตัวจัดการ (แต่ละตัวรับ listener):**

| ตัวจัดการ | หน้าที่ | เมธอดหลัก |
|---|---|---|
| `PadBotSpeechSynthesizer` | **พูด (TTS)** | `synthesizeText(text)`, `synthesizeText(text, language)`, `stopSynthesize()`, `pauseSpeaking()` |
| `PadBotSpeechRecognizer` | **ฟัง (ASR)** | `startRecognize()`, `stopRecognize()` |
| `PadBotSpeechWakeuper` | **คำปลุก** | `startListening()`, `stopListening()` |
| `PadbotSpeechUnderstander` | **สนทนา AI (NLU)** | `requestUnderstanderServer(text, params)` |

**ตัวอย่างให้หุ่นพูด (รองรับไทย):**
```java
PadBotSpeechSynthesizer tts = PadBotSpeechSynthesizer.getSynthesizer(listener);
Map<String,String> p = new HashMap<>();
p.put(PadBotSpeechConstant.VOICE_NAME, PadBotSpeechConstant.VOICE_NAME_NANNAN);
p.put(PadBotSpeechConstant.SPEECH_SPEED, "60");
p.put(PadBotSpeechConstant.SPEECH_VOLUME, "60");
tts.setSynthesizeParams(p);
tts.synthesizeText("สวัสดีครับ ยินดีต้อนรับ", PadBotSpeechConstant.SYNTHESIS_LANGUAGE_TH);
```

**วงจรสนทนาต่อเนื่อง (พูด → ฟัง → เข้าใจ → ตอบ):**
1. ผู้ใช้พูด → `onResult(text)` (จาก recognizer)
2. ส่งเข้า NLU → `requestUnderstanderServer(text, null)`
3. ได้คำตอบ → `onUnderstanderResult(json)` → แกะข้อความด้วย Gson
4. ให้หุ่นพูดคำตอบ → `synthesizeText(answer)`
5. พูดจบ → `onSynthesizeCompleted()` → เริ่มฟังใหม่

**Listener หลัก:** `IPadBotRecognizerListener` (onResult/onError/onVolumeChanged), `IPadBotSynthesizerListener` (onSynthesizeBegin/Completed), `IPadbotUnderstanderListener` (onUnderstanderResult)

> ⚠️ **รหัส error ที่ต้องรู้:** `-300` = ไม่มีสิทธิ์ (RECORD_AUDIO), `-400` = อ่านซีเรียลไม่ได้, `-500` = **เครื่องไม่ใช่ PadBot** — SpeechSDK ตัวนี้ผูกกับฮาร์ดแวร์ PadBot รุ่น R610/R320 เท่านั้น ต้องทดสอบบนเครื่องจริงว่าใช้ได้ไหม

---

### 3.4 คู่มือรวม (Kotlin `PadBotSDK`) — API สมัยใหม่ + จดจำใบหน้า

คู่มือ PDF หลักอธิบาย API รวมแบบ Kotlin ที่ดึงผ่าน Maven (`com.padbot.sdk:common`):
```gradle
// settings/project repositories
maven { allowInsecureProtocol = true; url 'http://repository.padbot.com/repository/padbot-snapshots/' }
// module build.gradle
implementation 'com.padbot.sdk:common:0.1.3-SNAPSHOT'
```

รวม 3 โมดูลในตัวเดียว:
- **Voice:** `PadBotSDK.synthesizer(SynthesizerContent)`, `startRecognize()` / `stopRecognize()`, listener `OnSpeechEventListener`
- **Face:** `fetchFaceRecognizeRecord()`, `fetchFaceRegistered()`, `fetchFaceGroup()`, listener `OnFaceEventListener.onFaceDetected(faceList)` → คืน ชื่อ/กลุ่ม/รูป Base64
- **Robot Control:** `move(speed, distance)`, `rotate(angularVel, angle)` **(หน่วย m/s + radian)**, `query*()` หลายตัว, `configureAvoidanceEnable()`, listener หลาย event (แบต, สัมผัสหัว/ตัว, ล้อ, มุมข้อต่อ)

> 📌 **มี 2 แนวทางที่ทำงานทับซ้อนกัน:** ตัว **JAR รุ่นเก่า (Basic/Nav/Speech)** กับ **Kotlin รุ่นรวมใหม่** — แนะนำเลือกใช้แนวทางเดียวให้ชัด ตอนเริ่มควรลองบนเครื่องจริงว่าตัวไหน connect ได้ แล้วยึดตัวนั้น

---

## 4. วิธีเอามาใช้กับโปรเจกต์ (สำคัญ! เราใช้ Flutter)

**ปัญหา:** SDK ทั้งหมดเป็น **Android native (Java/Kotlin)** แต่แอปเราเป็น **Flutter (Dart)** — Dart เรียก `.jar` ตรงๆ ไม่ได้

**ทางออก: ทำ "สะพาน" ด้วย Platform Channel (MethodChannel / EventChannel)**

```
┌─────────────┐   MethodChannel   ┌──────────────────┐   SDK    ┌──────────┐
│  Flutter UI │ ────สั่งงาน────▶ │ โค้ด Kotlin/Java  │ ──────▶ │ หุ่นยนต์ │
│   (Dart)    │ ◀───event/ผล──── │ (เรียก PadBot SDK)│ ◀────── │ Head Unit│
└─────────────┘   EventChannel    └──────────────────┘  EventBus└──────────┘
```

**ขั้นตอนที่จะทำ (ในโปรเจกต์ `hello_robot`):**
1. วางไฟล์ `.jar` ทั้ง 3 ไว้ที่ `android/app/libs/`
2. แก้ `android/app/build.gradle`: เพิ่ม `implementation files('libs/...jar')` + EventBus + Gson
3. เขียนคลาส Kotlin (เช่น `RobotBridge.kt`) ที่:
   - เปิด `MethodChannel` รับคำสั่งจาก Flutter (เช่น `move`, `speak`, `navigateTo`)
   - เรียก SDK ให้ทำงาน
   - เปิด `EventChannel` ส่ง event กลับ (แบต, สัมผัส, ถึงจุดหมาย) ให้ Flutter
4. ฝั่ง Dart เรียกผ่าน `MethodChannel('robot')` — เช่น ปุ่มบนแอป "Hello Robot" กดแล้วหุ่นพูด/ขยับจริง

> ผมทำสะพานนี้ให้ได้เลยถ้าคุณต้องการ — เริ่มจากท่าง่ายๆ เช่น **"กดปุ่มบนแอป → หุ่นพูดภาษาไทย + โบกแขน"**

---

## 5. ไอเดียสิ่งที่เราสร้างต่อได้ (Use cases)

| ระดับ | ไอเดีย | ใช้ SDK |
|---|---|---|
| ง่าย | แตะหุ่นในแอป → หุ่นจริงพูดทักทาย + ไฟ LED + โบกแขน | Speech + Basic |
| ง่าย | แสดงแบต/อุณหภูมิ/คุณภาพอากาศ บนหน้าจอสวยๆ (แบบแอป Hello Robot) | Basic (query + event) |
| กลาง | ปุ่ม "พาไปครัว" บนแอป → หุ่นนำทางไปเอง | Navigation |
| กลาง | โหมดต้อนรับ: จำหน้าคนที่เดินเข้ามา → ทักด้วยชื่อ | Face + Speech |
| กลาง | ผู้ช่วยพูดคุย: ปลุกด้วยคำ → ฟัง → ตอบด้วย AI | Speech (wake+ASR+NLU+TTS) |
| สูง | หุ่นลาดตระเวนสำรวจอากาศทุกจุด + รายงานเข้าแอป | Navigation + Basic |
| สูง | เรียกหุ่นมาหา → ส่งของในตู้ → กลับไปชาร์จเอง | Navigation + Basic (ตู้) |

---

## 6. ข้อควรระวังรวม (อ่านก่อนเริ่มจะประหยัดเวลามาก)

1. **เน็ตวงเดียวกัน** — เครื่อง (จอหน้าอก) กับ head unit ต้องอยู่ Wi-Fi/LAN เดียวกัน
2. **ต้องรอ "connected" ก่อนสั่งงาน** — ทุก SDK ต้องรอ event เชื่อมต่อสำเร็จก่อน เรียกก่อนหน้านั้นจะเงียบ/ล้มเหลว
3. **ทุกอย่างเป็น async ผ่าน EventBus** — คำสั่ง `query*` ไม่คืนค่าตรงๆ ต้องรอรับใน `@Subscribe`
4. **อย่าลืม unregister** EventBus ตอน `onDestroy` กัน memory leak
5. **Dependency บังคับ:** EventBus `3.3.1` + Gson `2.9.0` (Basic/Nav ใช้แน่นอน)
6. **สเปกโปรเจกต์:** minSdk 26, JDK 11, compileSdk 35 (สอดคล้องกับที่เราติดตั้ง JDK 17 + SDK 36 — ใช้ได้)
7. **Heartbeat** สำหรับเดินต่อเนื่อง (Basic) ต้องส่งซ้ำทุก ~1 วิ
8. **หน่วยไม่ตรงกัน** ระหว่าง JAR (mm, องศา) กับ Kotlin รวม (m, radian) — ระวังสับสน
9. **SpeechSDK ผูกฮาร์ดแวร์** — ถ้าไม่ใช่ PadBot จริงจะได้ error `-500` ต้องทดสอบบนเครื่อง
10. **ต้องมีแผนที่ก่อนนำทาง** (Navigation)
11. **สิทธิ์ (permissions)** — SDK บางส่วนต้องขอ `RECORD_AUDIO` (เสียง) และเข้าถึง storage แบบ dynamic ตอน runtime

---

## 7. สรุปสั้นสุด

> PadBot SDK ให้เรา **สั่งหุ่นเคลื่อนไหว (Basic), พาไปไหนมาไหนเอง (Navigation), และพูดคุยโต้ตอบ+จำหน้า (Speech/Face)** ทั้งหมดเป็น Android native ที่คุยกับ head unit ผ่าน Wi-Fi และรับข้อมูลกลับแบบ event
>
> เนื่องจากเราใช้ **Flutter** ก้าวถัดไปคือทำ **สะพาน Platform Channel** เพื่อให้แอปสวยๆ ของเราสั่งงานหุ่นจริงได้ เริ่มจากลูกเล่นง่ายๆ อย่าง "กดแล้วหุ่นพูด + ขยับ" แล้วค่อยต่อยอดไปนำทาง/สนทนา AI

**ก้าวถัดไปที่ผมแนะนำ:** ให้ผมทดลอง connect SDK บนเครื่องจริง (เช็กว่าเป็น PadBot ไหม, เห็น head unit ไหม) แล้วทำสะพาน Flutter↔Robot ตัวแรก — บอกได้เลยครับว่าจะเริ่มลูกเล่นไหนก่อน 🤖

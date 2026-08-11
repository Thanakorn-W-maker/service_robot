import 'dart:convert';
import 'dart:math' as math;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'ai_chat.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setPreferredOrientations(const [
    DeviceOrientation.landscapeLeft,
    DeviceOrientation.landscapeRight,
  ]);
  SystemChrome.setEnabledSystemUIMode(SystemUiMode.immersiveSticky);
  runApp(const RobotCommanderApp());
}

const _cyan = Color(0xFF66E0FF);
const _violet = Color(0xFFB388FF);
const _pink = Color(0xFFFF80D5);
const _green = Color(0xFF7CFFB2);
const _amber = Color(0xFFFFD166);
const _ink = Color(0xFF0A0E22);

class RobotCommanderApp extends StatelessWidget {
  const RobotCommanderApp({super.key});
  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Robot Commander',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(brightness: Brightness.dark, useMaterial3: true),
      home: const Console(),
    );
  }
}

/// Bridge to the native PadBot unified SDK.
class RobotBridge {
  static const _control = MethodChannel('robot/control');
  static const _events = EventChannel('robot/events');

  static Stream<Map<String, dynamic>> events() =>
      _events.receiveBroadcastStream().map((e) => Map<String, dynamic>.from(e as Map));

  static Future<void> send(String method, [Map<String, dynamic>? args]) async {
    try {
      await _control.invokeMethod(method, args);
    } catch (_) {/* offline — ignore */}
  }
}

class Console extends StatefulWidget {
  const Console({super.key});
  @override
  State<Console> createState() => _ConsoleState();
}

class _ConsoleState extends State<Console> with TickerProviderStateMixin {
  late final AnimationController _ambient;
  late final AnimationController _blink;
  late final AnimationController _bounce;

  final List<_Star> _stars = [];
  final List<_Particle> _particles = [];
  final math.Random _rng = math.Random(7);

  bool _connected = false;
  int? _battery;
  String _model = '';
  String _serial = '';
  bool _happy = false;
  String _bubble = 'พร้อมรับคำสั่ง';

  final List<Map<String, dynamic>> _places = [];
  final TextEditingController _speakCtrl = TextEditingController();
  bool _avoid = true;
  bool _wheelLock = false;

  // --- AI live chat ---
  bool _chatMode = false;
  final OpenAIService _ai = OpenAIService();
  final List<ChatMessage> _chat = [];
  final TextEditingController _chatCtrl = TextEditingController();
  final ScrollController _chatScroll = ScrollController();
  bool _aiBusy = false;
  bool _listenForChat = false;
  bool _live = false; // hands-free continuous voice conversation
  String _liveState = ''; // 'listening' | 'thinking' | 'speaking'

  static const _systemPrompt =
      'คุณคือ "น้องหุ่น" หุ่นยนต์ผู้ช่วยที่เป็นมิตรและร่าเริง คำตอบของคุณจะถูกอ่านออกเสียงผ่านลำโพงของหุ่นยนต์ '
      'ดังนั้นให้ตอบสั้น กระชับ เป็นธรรมชาติ เป็นภาษาไทย (เว้นแต่ผู้ใช้ถามเป็นภาษาอื่น) '
      'หลีกเลี่ยงการใช้สัญลักษณ์ ตาราง หรือ markdown เพราะจะออกเสียงไม่ได้';

  static const List<String> _phrases = [
    'สวัสดีครับ ยินดีต้อนรับ',
    'ผมชื่อหุ่นยนต์ ผู้ช่วยของคุณ',
    'เชิญทางนี้ครับ ตามผมมาได้เลย',
    'ขอบคุณมากครับ แล้วพบกันใหม่',
  ];

  @override
  void initState() {
    super.initState();
    _ambient = AnimationController(vsync: this, duration: const Duration(seconds: 12))..repeat();
    _blink = AnimationController(vsync: this, duration: const Duration(milliseconds: 2600))..repeat();
    _bounce = AnimationController(vsync: this, duration: const Duration(milliseconds: 620));
    for (int i = 0; i < 70; i++) {
      _stars.add(_Star(
        pos: Offset(_rng.nextDouble(), _rng.nextDouble()),
        radius: _rng.nextDouble() * 1.6 + 0.4,
        twinkle: _rng.nextDouble() * math.pi * 2,
        speed: _rng.nextDouble() * 0.6 + 0.4,
      ));
    }
    RobotBridge.events().listen(_onRobotEvent);
    RobotBridge.send('queryBattery');
    _ai.load().then((_) { if (mounted) setState(() {}); });
  }

  @override
  void dispose() {
    _ambient.dispose();
    _blink.dispose();
    _bounce.dispose();
    _speakCtrl.dispose();
    _chatCtrl.dispose();
    _chatScroll.dispose();
    super.dispose();
  }

  void _onRobotEvent(Map<String, dynamic> e) {
    switch (e['type']) {
      case 'connection':
        setState(() {
          _connected = e['connected'] == true;
          _bubble = _connected ? 'เชื่อมต่อหุ่นยนต์แล้ว!' : 'กำลังค้นหาหุ่นยนต์…';
        });
        break;
      case 'battery':
        setState(() => _battery = (e['percent'] as num?)?.toInt());
        break;
      case 'serial':
        setState(() {
          _serial = (e['serial'] ?? '').toString();
          _model = (e['model'] ?? '').toString();
        });
        break;
      case 'touchHead':
        _react('มีคนแตะหัวเบาๆ 🥰');
        break;
      case 'touchBody':
        _react('จั๊กจี้จัง! 😆');
        break;
      case 'heard':
        final txt = (e['text'] ?? '').toString();
        if (_listenForChat) {
          _listenForChat = false;
          if (txt.trim().isEmpty) {
            if (_live) _liveListen(); // heard nothing → keep listening
          } else {
            _sendChat(txt);
          }
        } else if (txt.isNotEmpty) {
          _react('ได้ยินว่า: “$txt”');
        }
        break;
      case 'spoke':
        final status = (e['status'] ?? '').toString();
        if ((status == 'FINISH' || status == 'ERROR') && _live && _liveState == 'speaking') {
          _liveListen(); // finished speaking → listen for the next turn
        }
        break;
      case 'places':
        setState(() {
          _places
            ..clear()
            ..addAll(List<Map<String, dynamic>>.from(
                (e['list'] as List).map((x) => Map<String, dynamic>.from(x as Map))));
          _bubble = _places.isEmpty ? 'ยังไม่มีสถานที่บันทึกไว้' : 'พบ ${_places.length} เส้นทาง';
        });
        break;
      case 'guideStart':
        _react('ออกเดินทางแล้ว! 🚶');
        break;
      case 'guideEnd':
        _react('ถึงที่หมายแล้ว 🎉');
        break;
      case 'rawReply':
        final code = (e['code'] ?? '').toString();
        final ok = code == '10000';
        _react(ok ? 'หุ่นรับคำสั่ง ✓ (code $code)' : 'หุ่นไม่รู้จักคำสั่งนี้ (code $code)');
        break;
    }
  }

  void _react(String msg) {
    setState(() {
      _happy = true;
      _bubble = msg;
    });
    _burst();
    _bounce.forward(from: 0);
    Future.delayed(const Duration(milliseconds: 1500), () {
      if (mounted) setState(() => _happy = false);
    });
  }

  void _burst() {
    for (int i = 0; i < 22; i++) {
      final ang = _rng.nextDouble() * math.pi * 2;
      final sp = _rng.nextDouble() * 3.0 + 1.2;
      _particles.add(_Particle(
        pos: const Offset(0, 0),
        vel: Offset(math.cos(ang), math.sin(ang)) * sp,
        life: 1,
        hue: _rng.nextDouble(),
        size: _rng.nextDouble() * 5 + 3,
      ));
    }
  }

  void _cmd(String method, [Map<String, dynamic>? args, String? say]) {
    RobotBridge.send(method, args);
    _react(say ?? 'รับทราบ!');
  }

  void _speak(String text) {
    if (text.trim().isEmpty) return;
    RobotBridge.send('speak', {'text': text});
    _react('พูดว่า: “$text”');
  }

  // The chest screen faces OUT the front of the robot, so the operator stands
  // facing the robot and sees mirrored directions. Left/right stays mirrored,
  // but up/down maps straight through (verified on the real robot).
  void _drive(double linear, double angular) =>
      RobotBridge.send('drive', {'linear': linear, 'angular': -angular});

  void _move(double distance, double speed, String say) =>
      _cmd('moveDistance', {'distance': -distance, 'speed': speed}, say);

  void _turn(double angleDeg, double speed, String say) =>
      _cmd('rotate', {'angle': -angleDeg, 'speed': speed}, say);

  // The robot rejects the raw 'host.dance' intent, so use the SDK-driven
  // choreography implemented natively in MainActivity (spin + step + music talk).
  void _dance() {
    RobotBridge.send('dance');
    _react('เต้นเลยจ้า! 💃🎵');
  }

  // Experimental: LED isn't a typed SDK method, so we send a raw host intent
  // and report whether the robot accepts it.
  void _light(int r, int g, int b, String name) {
    final detail = jsonEncode({
      'type': 'breath', 'r': r, 'g': g, 'b': b,
      'brightness': 100, 'freq': 2, 'duration': 4000,
    });
    RobotBridge.send('raw', {'intent': 'host.light', 'detail': detail});
    _react('ลองสั่งไฟ$name…');
  }

  void _advance() {
    for (final p in _particles) {
      p.pos += p.vel;
      p.vel = Offset(p.vel.dx * 0.96, p.vel.dy * 0.96 + 0.16);
      p.life -= 0.02;
    }
    _particles.removeWhere((p) => p.life <= 0);
  }

  double _blinkAmount() {
    final v = _blink.value;
    if (v > 0.92) return math.sin(((v - 0.92) / 0.08) * math.pi);
    return 0;
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF05060F),
      body: SafeArea(
        child: Row(
          children: [
            Expanded(flex: 5, child: _mascotPanel()),
            Expanded(flex: 7, child: _rightPanel()),
          ],
        ),
      ),
    );
  }

  // ---------------------------------------------------------------- Mascot
  Widget _mascotPanel() {
    return AnimatedBuilder(
      animation: Listenable.merge([_ambient, _blink, _bounce]),
      builder: (context, _) {
        _advance();
        return Stack(
          fit: StackFit.expand,
          children: [
            CustomPaint(
              painter: _ScenePainter(
                t: _ambient.value,
                blink: _blinkAmount(),
                bounce: _bounce.value,
                happy: _happy,
                stars: _stars,
                particles: _particles,
              ),
            ),
            Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _statusBar(),
                  const Spacer(),
                  Center(child: _SpeechBubble(text: _bubble, pulse: _bounce.value)),
                  const SizedBox(height: 18),
                ],
              ),
            ),
          ],
        );
      },
    );
  }

  Widget _statusBar() {
    return Wrap(
      spacing: 10,
      runSpacing: 8,
      crossAxisAlignment: WrapCrossAlignment.center,
      children: [
        _pill(_connected ? Icons.link : Icons.link_off, _connected ? 'ออนไลน์' : 'ออฟไลน์',
            _connected ? _green : _amber),
        if (_battery != null)
          _pill(Icons.battery_charging_full, '$_battery%', _battery! > 20 ? _cyan : _pink),
        if (_model.isNotEmpty) _pill(Icons.smart_toy, _model, _violet),
        if (_serial.isNotEmpty) _pill(Icons.tag, _serial, Colors.white70),
      ],
    );
  }

  Widget _pill(IconData ic, String txt, Color c) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
      decoration: BoxDecoration(
        color: c.withValues(alpha: 0.14),
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: c.withValues(alpha: 0.55)),
      ),
      child: Row(mainAxisSize: MainAxisSize.min, children: [
        Icon(ic, size: 16, color: c),
        const SizedBox(width: 6),
        Text(txt, style: TextStyle(color: c, fontWeight: FontWeight.w700, fontSize: 13)),
      ]),
    );
  }

  // --------------------------------------------------------------- Right panel
  Widget _rightPanel() {
    return Container(
      decoration: const BoxDecoration(
        color: Color(0xFF0B0F1E),
        border: Border(left: BorderSide(color: Color(0xFF26304F))),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          _rightHeader(),
          Expanded(child: _chatMode ? _chatView() : _controlList()),
        ],
      ),
    );
  }

  Widget _rightHeader() {
    return Container(
      padding: const EdgeInsets.fromLTRB(22, 16, 22, 12),
      decoration: const BoxDecoration(
        border: Border(bottom: BorderSide(color: Color(0xFF1E2743))),
      ),
      child: Row(children: [
        const Text('ROBOT COMMANDER',
            style: TextStyle(fontSize: 20, fontWeight: FontWeight.w900, letterSpacing: 2, color: Colors.white)),
        const SizedBox(width: 8),
        const Text('🤖', style: TextStyle(fontSize: 18)),
        const Spacer(),
        _tab('🎮 ควบคุม', !_chatMode, () => setState(() => _chatMode = false)),
        const SizedBox(width: 8),
        _tab('💬 แชท AI', _chatMode, () => setState(() => _chatMode = true)),
      ]),
    );
  }

  Widget _tab(String label, bool active, VoidCallback onTap) {
    return _Tappable(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 9),
        decoration: BoxDecoration(
          gradient: active ? const LinearGradient(colors: [_cyan, _violet]) : null,
          color: active ? null : Colors.white.withValues(alpha: 0.05),
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: active ? Colors.transparent : Colors.white24),
        ),
        child: Text(label,
            style: TextStyle(
                color: active ? _ink : Colors.white70,
                fontWeight: FontWeight.w800,
                fontSize: 13)),
      ),
    );
  }

  Widget _controlList() {
    return ListView(
      padding: const EdgeInsets.fromLTRB(22, 18, 22, 30),
      children: [
          _section('การขับเคลื่อน', _cyan),
          _drivePad(),
          const SizedBox(height: 22),

          _section('ให้หุ่นพูด (ภาษาไทย)', _pink),
          _speakRow(),
          const SizedBox(height: 10),
          _wrap(_phrases
              .map((p) => _mini(p, Icons.volume_up, () => _speak(p)))
              .toList()),
          const SizedBox(height: 22),

          _section('ไปที่ต่างๆ (นำเที่ยว)', _violet),
          _placesRow(),
          const SizedBox(height: 22),

          _section('คำสั่งเคลื่อนที่', _cyan),
          _wrap([
            _mini('เดินหน้า 0.5ม.', Icons.arrow_upward, () => _move(0.5, 0.3, 'ไปข้างหน้า!')),
            _mini('ถอยหลัง 0.5ม.', Icons.arrow_downward, () => _move(-0.5, 0.3, 'ถอยหลัง~')),
            _mini('เดินหน้า 1ม.', Icons.straighten, () => _move(1.0, 0.4, 'ลุยยาว!')),
            _mini('หมุนซ้าย 90°', Icons.rotate_left, () => _turn(90, 0.8, 'เลี้ยวซ้าย')),
            _mini('หมุนขวา 90°', Icons.rotate_right, () => _turn(-90, 0.8, 'เลี้ยวขวา')),
            _mini('หมุนกลับหลัง', Icons.u_turn_left, () => _turn(180, 0.8, 'กลับหลังหัน')),
          ]),
          const SizedBox(height: 22),

          _section('ลูกเล่น', _green),
          _wrap([
            _action('เต้น', Icons.music_note, _pink, _dance),
            _action('หมุน 360°', Icons.refresh, _cyan, () => _turn(360, 1.0, 'จี๋ๆ~')),
            _action('ส่ายตัว', Icons.vibration, _violet, _wiggle),
            _action('ฟังเสียง', Icons.mic, _amber, () => _cmd('listen', null, 'กำลังฟัง… พูดได้เลย')),
          ]),
          const SizedBox(height: 22),

          _section('ไฟ LED (ทดลอง)', _pink),
          Text('SDK ไม่มี API ไฟตรงๆ — ปุ่มนี้ยิงคำสั่งดิบไปหุ่น ดูว่ารับไหม',
              style: TextStyle(color: Colors.white.withValues(alpha: 0.45), fontSize: 12)),
          const SizedBox(height: 10),
          _wrap([
            _swatch(_cyan, () => _light(0, 224, 255, 'ฟ้า')),
            _swatch(_pink, () => _light(255, 128, 213, 'ชมพู')),
            _swatch(_green, () => _light(124, 255, 178, 'เขียว')),
            _swatch(_violet, () => _light(179, 136, 255, 'ม่วง')),
            _swatch(Colors.white, () => _light(255, 255, 255, 'ขาว')),
          ]),
          const SizedBox(height: 22),

          _section('ตั้งค่า & ระบบ', _amber),
          _wrap([
            _toggle('หลบสิ่งกีดขวาง', Icons.sensors, _avoid, () {
              setState(() => _avoid = !_avoid);
              _cmd('avoidance', {'on': _avoid}, _avoid ? 'เปิดหลบสิ่งกีดขวาง' : 'ปิดหลบสิ่งกีดขวาง');
            }),
            _toggle('ล็อกล้อ', Icons.lock, _wheelLock, () {
              setState(() => _wheelLock = !_wheelLock);
              _cmd('wheelLock', {'lock': _wheelLock}, _wheelLock ? 'ล็อกล้อแล้ว' : 'ปลดล็อกล้อ');
            }),
            _action('กลับไปชาร์จ', Icons.battery_charging_full, _green, () => _cmd('charge', null, 'ไปชาร์จก่อนนะ 🔋')),
            _action('หยุด', Icons.stop_circle, _pink, () => _cmd('stop', null, 'หยุด!')),
          ]),
      ],
    );
  }

  // ---------------------------------------------------------------- AI chat
  Future<void> _sendChat(String text) async {
    final t = text.trim();
    if (t.isEmpty || _aiBusy) return;
    if (!_ai.hasKey) { _openKeyDialog(); return; }
    setState(() {
      _chat.add(ChatMessage('user', t));
      _chatCtrl.clear();
      _aiBusy = true;
      if (_live) _liveState = 'thinking';
    });
    if (_live) _react('💭 กำลังคิด…');
    _scrollChat();
    try {
      final reply = await _ai.complete([ChatMessage('system', _systemPrompt), ..._chat]);
      if (!mounted) return;
      setState(() {
        _chat.add(ChatMessage('assistant', reply));
        _aiBusy = false;
        if (_live) _liveState = 'speaking';
      });
      _scrollChat();
      RobotBridge.send('speak', {'text': reply}); // robot speaks the answer
      _react(reply.length > 70 ? '${reply.substring(0, 70)}…' : reply);
      // In live mode the next listen is triggered by the 'spoke' FINISH event.
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _chat.add(ChatMessage('assistant', '⚠️ ผิดพลาด: $e'));
        _aiBusy = false;
      });
      _scrollChat();
      if (_live) _liveListen(); // keep the conversation alive after an error
    }
  }

  // ---- Live hands-free voice conversation ----
  void _toggleLive() => _live ? _stopLive() : _startLive();

  void _startLive() {
    if (!_ai.hasKey) { _openKeyDialog(); return; }
    setState(() => _live = true);
    _liveListen();
  }

  void _stopLive() {
    setState(() { _live = false; _liveState = ''; });
    _listenForChat = false;
    RobotBridge.send('stopListen');
    RobotBridge.send('stopSpeak');
    _react('จบการสนทนาสด 👋');
  }

  void _liveListen() {
    if (!_live) return;
    setState(() => _liveState = 'listening');
    _listenForChat = true;
    RobotBridge.send('listen');
    _react('👂 กำลังฟัง… พูดได้เลย');
  }

  String get _liveLabel => switch (_liveState) {
        'listening' => '👂 กำลังฟัง…',
        'thinking' => '💭 กำลังคิด…',
        'speaking' => '🔊 กำลังพูด…',
        _ => 'โหมดสด',
      };

  void _scrollChat() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (_chatScroll.hasClients) {
        _chatScroll.animateTo(_chatScroll.position.maxScrollExtent,
            duration: const Duration(milliseconds: 250), curve: Curves.easeOut);
      }
    });
  }

  void _micChat() {
    if (!_ai.hasKey) { _openKeyDialog(); return; }
    _listenForChat = true;
    RobotBridge.send('listen');
    _react('กำลังฟัง… พูดได้เลย 🎤');
  }

  void _openKeyDialog() {
    final keyCtrl = TextEditingController(text: _ai.apiKey);
    final modelCtrl = TextEditingController(text: _ai.model);
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: const Color(0xFF141A30),
        title: const Text('ตั้งค่า OpenAI', style: TextStyle(color: Colors.white)),
        content: Column(mainAxisSize: MainAxisSize.min, children: [
          TextField(
            controller: keyCtrl,
            style: const TextStyle(color: Colors.white),
            obscureText: true,
            decoration: const InputDecoration(labelText: 'API Key (sk-…)', labelStyle: TextStyle(color: Colors.white54)),
          ),
          const SizedBox(height: 10),
          TextField(
            controller: modelCtrl,
            style: const TextStyle(color: Colors.white),
            decoration: const InputDecoration(labelText: 'Model', labelStyle: TextStyle(color: Colors.white54)),
          ),
        ]),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('ยกเลิก')),
          TextButton(
            onPressed: () async {
              await _ai.saveKey(keyCtrl.text);
              await _ai.saveModel(modelCtrl.text);
              if (mounted) setState(() {});
              if (ctx.mounted) Navigator.pop(ctx);
            },
            child: const Text('บันทึก', style: TextStyle(color: _cyan)),
          ),
        ],
      ),
    );
  }

  Widget _chatView() {
    return Column(
      children: [
        _liveBar(),
        Expanded(
          child: _chat.isEmpty
              ? _chatEmpty()
              : ListView.builder(
                  controller: _chatScroll,
                  padding: const EdgeInsets.fromLTRB(20, 16, 20, 16),
                  itemCount: _chat.length,
                  itemBuilder: (_, i) => _chatBubble(_chat[i]),
                ),
        ),
        if (_aiBusy)
          const Padding(
            padding: EdgeInsets.only(bottom: 6),
            child: Text('น้องหุ่นกำลังคิด…', style: TextStyle(color: _cyan, fontSize: 12)),
          ),
        _chatInput(),
      ],
    );
  }

  Widget _liveBar() {
    final active = _live;
    return Container(
      margin: const EdgeInsets.fromLTRB(16, 14, 16, 4),
      child: _Tappable(
        onTap: _toggleLive,
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 15),
          decoration: BoxDecoration(
            gradient: LinearGradient(
                colors: active ? const [_pink, _violet] : const [_cyan, _violet]),
            borderRadius: BorderRadius.circular(16),
            boxShadow: [
              BoxShadow(
                  color: (active ? _pink : _cyan).withValues(alpha: 0.5),
                  blurRadius: active ? 26 : 12)
            ],
          ),
          child: Row(children: [
            Icon(active ? Icons.stop_circle : Icons.podcasts, color: _ink, size: 24),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                active ? 'สนทนาสด: $_liveLabel' : 'เริ่มสนทนาสด (แฮนด์ฟรี) 🎙️',
                style: const TextStyle(color: _ink, fontWeight: FontWeight.w900, fontSize: 15.5),
              ),
            ),
            if (active)
              Text('แตะเพื่อหยุด',
                  style: TextStyle(color: _ink.withValues(alpha: 0.7), fontSize: 12, fontWeight: FontWeight.w700)),
          ]),
        ),
      ),
    );
  }

  Widget _chatEmpty() {
    return Center(
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        const Text('💬', style: TextStyle(fontSize: 46)),
        const SizedBox(height: 10),
        const Text('คุยกับน้องหุ่นได้เลย',
            style: TextStyle(color: Colors.white, fontSize: 16, fontWeight: FontWeight.w700)),
        const SizedBox(height: 6),
        Text(_ai.hasKey ? 'กด "เริ่มสนทนาสด" เพื่อคุยด้วยเสียงแบบแฮนด์ฟรี\nหรือพิมพ์/กดไมค์ทีละครั้งก็ได้' : 'ยังไม่ได้ตั้งค่า API Key',
            textAlign: TextAlign.center,
            style: TextStyle(color: Colors.white.withValues(alpha: 0.5), fontSize: 13, height: 1.5)),
        const SizedBox(height: 14),
        if (!_ai.hasKey)
          _action('ตั้งค่า OpenAI Key', Icons.key, _amber, _openKeyDialog),
      ]),
    );
  }

  Widget _chatBubble(ChatMessage m) {
    final isUser = m.role == 'user';
    return Align(
      alignment: isUser ? Alignment.centerRight : Alignment.centerLeft,
      child: Container(
        margin: const EdgeInsets.symmetric(vertical: 5),
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 11),
        constraints: const BoxConstraints(maxWidth: 460),
        decoration: BoxDecoration(
          gradient: isUser ? const LinearGradient(colors: [_cyan, _violet]) : null,
          color: isUser ? null : Colors.white.withValues(alpha: 0.06),
          borderRadius: BorderRadius.circular(16),
          border: isUser ? null : Border.all(color: Colors.white12),
        ),
        child: Text(m.content,
            style: TextStyle(
                color: isUser ? _ink : Colors.white,
                fontSize: 14.5,
                height: 1.4,
                fontWeight: isUser ? FontWeight.w600 : FontWeight.w400)),
      ),
    );
  }

  Widget _chatInput() {
    return Container(
      padding: const EdgeInsets.fromLTRB(16, 10, 16, 16),
      decoration: const BoxDecoration(
        border: Border(top: BorderSide(color: Color(0xFF1E2743))),
      ),
      child: Row(children: [
        _Tappable(
          onTap: _openKeyDialog,
          child: Icon(Icons.settings, color: Colors.white.withValues(alpha: 0.5), size: 24),
        ),
        const SizedBox(width: 10),
        Expanded(
          child: TextField(
            controller: _chatCtrl,
            style: const TextStyle(color: Colors.white),
            textInputAction: TextInputAction.send,
            decoration: InputDecoration(
              hintText: 'พิมพ์คุยกับน้องหุ่น…',
              hintStyle: TextStyle(color: Colors.white.withValues(alpha: 0.4)),
              filled: true,
              fillColor: Colors.white.withValues(alpha: 0.05),
              border: OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: BorderSide.none),
              contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            ),
            onSubmitted: _sendChat,
          ),
        ),
        const SizedBox(width: 10),
        _Tappable(
          onTap: _micChat,
          child: Container(
            width: 48, height: 48,
            decoration: BoxDecoration(
              color: Colors.white.withValues(alpha: 0.06),
              borderRadius: BorderRadius.circular(14),
              border: Border.all(color: _amber.withValues(alpha: 0.5)),
            ),
            child: const Icon(Icons.mic, color: _amber),
          ),
        ),
        const SizedBox(width: 8),
        _Tappable(
          onTap: () => _sendChat(_chatCtrl.text),
          child: Container(
            width: 48, height: 48,
            decoration: BoxDecoration(
              gradient: const LinearGradient(colors: [_cyan, _violet]),
              borderRadius: BorderRadius.circular(14),
            ),
            child: const Icon(Icons.send, color: _ink),
          ),
        ),
      ]),
    );
  }

  void _wiggle() {
    _react('ส่ายตัวหน่อย~');
    RobotBridge.send('rotate', {'angle': 25, 'speed': 1.0});
    Future.delayed(const Duration(milliseconds: 700),
        () => RobotBridge.send('rotate', {'angle': -50, 'speed': 1.0}));
    Future.delayed(const Duration(milliseconds: 1500),
        () => RobotBridge.send('rotate', {'angle': 25, 'speed': 1.0}));
  }

  Widget _speakRow() {
    return Row(children: [
      Expanded(
        child: TextField(
          controller: _speakCtrl,
          style: const TextStyle(color: Colors.white),
          decoration: InputDecoration(
            hintText: 'พิมพ์ข้อความให้หุ่นพูด…',
            hintStyle: TextStyle(color: Colors.white.withValues(alpha: 0.4)),
            filled: true,
            fillColor: Colors.white.withValues(alpha: 0.05),
            border: OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: BorderSide.none),
            contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
          ),
          onSubmitted: _speak,
        ),
      ),
      const SizedBox(width: 10),
      _Tappable(
        onTap: () => _speak(_speakCtrl.text),
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
          decoration: BoxDecoration(
            gradient: const LinearGradient(colors: [_cyan, _violet]),
            borderRadius: BorderRadius.circular(14),
          ),
          child: const Row(mainAxisSize: MainAxisSize.min, children: [
            Icon(Icons.send, color: _ink, size: 18),
            SizedBox(width: 6),
            Text('พูด', style: TextStyle(color: _ink, fontWeight: FontWeight.w800)),
          ]),
        ),
      ),
    ]);
  }

  Widget _placesRow() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        _wrap([
          _action('โหลดสถานที่', Icons.refresh, _violet, () => _cmd('fetchPlaces', null, 'กำลังโหลดสถานที่…')),
          _action('หยุดนำเที่ยว', Icons.pan_tool, _pink, () => _cmd('stopGuide', null, 'หยุดนำเที่ยวแล้ว')),
        ]),
        if (_places.isNotEmpty) ...[
          const SizedBox(height: 12),
          _wrap(_places
              .map((p) => _mini(
                    '${p['name']}  (${(p['points'] as List).length} จุด)',
                    Icons.place,
                    () => _cmd('goPlace', {'id': p['id']}, 'พาไป “${p['name']}” 🚶'),
                  ))
              .toList()),
        ] else
          Padding(
            padding: const EdgeInsets.only(top: 8),
            child: Text('กด "โหลดสถานที่" เพื่อดึงเส้นทางที่บันทึกไว้ในหุ่น',
                style: TextStyle(color: Colors.white.withValues(alpha: 0.45), fontSize: 12)),
          ),
      ],
    );
  }

  Widget _section(String title, Color c) => Padding(
        padding: const EdgeInsets.only(bottom: 10),
        child: Row(children: [
          Container(width: 8, height: 20, decoration: BoxDecoration(color: c, borderRadius: BorderRadius.circular(3))),
          const SizedBox(width: 10),
          Text(title, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w800, color: Colors.white)),
        ]),
      );

  Widget _wrap(List<Widget> children) => Wrap(spacing: 12, runSpacing: 12, children: children);

  Widget _drivePad() {
    Widget hold(IconData ic, double linear, double angular) {
      return _HoldButton(
        icon: ic,
        onDown: () {
          _drive(linear, angular); // mirrored inside _drive
          _react('ลุย!');
        },
        onUp: () => RobotBridge.send('stopDrive'),
      );
    }

    return Center(
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        hold(Icons.keyboard_arrow_up, 0.3, 0.0),
        const SizedBox(height: 12),
        Row(mainAxisSize: MainAxisSize.min, children: [
          hold(Icons.keyboard_arrow_left, 0.0, 0.8),
          const SizedBox(width: 12),
          _HoldButton(icon: Icons.stop, danger: true, onDown: () { RobotBridge.send('stop'); _react('หยุด!'); }, onUp: () {}),
          const SizedBox(width: 12),
          hold(Icons.keyboard_arrow_right, 0.0, -0.8),
        ]),
        const SizedBox(height: 12),
        hold(Icons.keyboard_arrow_down, -0.3, 0.0),
        const SizedBox(height: 8),
        Text('กดค้างเพื่อเคลื่อนที่ ปล่อยเพื่อหยุด',
            style: TextStyle(color: Colors.white.withValues(alpha: 0.45), fontSize: 12)),
      ]),
    );
  }

  Widget _action(String label, IconData ic, Color c, VoidCallback onTap) {
    return _Tappable(
      onTap: onTap,
      child: Container(
        width: 160,
        padding: const EdgeInsets.symmetric(vertical: 14, horizontal: 12),
        decoration: BoxDecoration(
          gradient: LinearGradient(colors: [c.withValues(alpha: 0.22), c.withValues(alpha: 0.08)]),
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: c.withValues(alpha: 0.5)),
        ),
        child: Row(children: [
          Icon(ic, color: c, size: 22),
          const SizedBox(width: 10),
          Expanded(child: Text(label, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13.5, color: Colors.white))),
        ]),
      ),
    );
  }

  Widget _mini(String label, IconData ic, VoidCallback onTap) {
    return _Tappable(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 11, horizontal: 14),
        decoration: BoxDecoration(
          color: Colors.white.withValues(alpha: 0.05),
          borderRadius: BorderRadius.circular(13),
          border: Border.all(color: Colors.white.withValues(alpha: 0.14)),
        ),
        child: Row(mainAxisSize: MainAxisSize.min, children: [
          Icon(ic, color: _cyan, size: 18),
          const SizedBox(width: 8),
          Text(label, style: const TextStyle(fontSize: 13, color: Colors.white)),
        ]),
      ),
    );
  }

  Widget _swatch(Color c, VoidCallback onTap) {
    return _Tappable(
      onTap: onTap,
      child: Container(
        width: 62,
        height: 46,
        decoration: BoxDecoration(
          gradient: LinearGradient(colors: [c, c.withValues(alpha: 0.6)]),
          borderRadius: BorderRadius.circular(13),
          boxShadow: [BoxShadow(color: c.withValues(alpha: 0.5), blurRadius: 16)],
        ),
      ),
    );
  }

  Widget _toggle(String label, IconData ic, bool on, VoidCallback onTap) {
    final c = on ? _green : Colors.white38;
    return _Tappable(
      onTap: onTap,
      child: Container(
        width: 160,
        padding: const EdgeInsets.symmetric(vertical: 14, horizontal: 12),
        decoration: BoxDecoration(
          color: on ? _green.withValues(alpha: 0.14) : Colors.white.withValues(alpha: 0.04),
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: c.withValues(alpha: 0.5)),
        ),
        child: Row(children: [
          Icon(ic, color: c, size: 22),
          const SizedBox(width: 10),
          Expanded(child: Text(label, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13.5, color: Colors.white))),
          Text(on ? 'ON' : 'OFF', style: TextStyle(color: c, fontWeight: FontWeight.w800, fontSize: 12)),
        ]),
      ),
    );
  }
}

// ---------------------------------------------------------------- widgets
class _Tappable extends StatefulWidget {
  final Widget child;
  final VoidCallback onTap;
  const _Tappable({required this.child, required this.onTap});
  @override
  State<_Tappable> createState() => _TappableState();
}

class _TappableState extends State<_Tappable> {
  double _s = 1;
  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTapDown: (_) => setState(() => _s = 0.94),
      onTapUp: (_) => setState(() => _s = 1),
      onTapCancel: () => setState(() => _s = 1),
      onTap: widget.onTap,
      child: AnimatedScale(scale: _s, duration: const Duration(milliseconds: 90), child: widget.child),
    );
  }
}

class _HoldButton extends StatefulWidget {
  final IconData icon;
  final VoidCallback onDown;
  final VoidCallback onUp;
  final bool danger;
  const _HoldButton({required this.icon, required this.onDown, required this.onUp, this.danger = false});
  @override
  State<_HoldButton> createState() => _HoldButtonState();
}

class _HoldButtonState extends State<_HoldButton> {
  bool _down = false;
  @override
  Widget build(BuildContext context) {
    final c = widget.danger ? _pink : _cyan;
    return Listener(
      onPointerDown: (_) { setState(() => _down = true); widget.onDown(); },
      onPointerUp: (_) { setState(() => _down = false); widget.onUp(); },
      onPointerCancel: (_) { setState(() => _down = false); widget.onUp(); },
      child: Container(
        width: 72, height: 72,
        decoration: BoxDecoration(
          gradient: LinearGradient(
            colors: _down ? [c, c.withValues(alpha: 0.7)] : [c.withValues(alpha: 0.2), c.withValues(alpha: 0.08)],
          ),
          borderRadius: BorderRadius.circular(20),
          border: Border.all(color: c.withValues(alpha: 0.6), width: 1.5),
          boxShadow: _down ? [BoxShadow(color: c.withValues(alpha: 0.6), blurRadius: 20)] : null,
        ),
        child: Icon(widget.icon, color: _down ? _ink : c, size: 34),
      ),
    );
  }
}

class _SpeechBubble extends StatelessWidget {
  final String text;
  final double pulse;
  const _SpeechBubble({required this.text, required this.pulse});
  @override
  Widget build(BuildContext context) {
    final scale = 1 + Curves.elasticOut.transform(pulse.clamp(0, 1)) * 0.05;
    return Transform.scale(
      scale: scale,
      child: AnimatedSwitcher(
        duration: const Duration(milliseconds: 250),
        transitionBuilder: (child, anim) => FadeTransition(opacity: anim, child: ScaleTransition(scale: anim, child: child)),
        child: Container(
          key: ValueKey(text),
          constraints: const BoxConstraints(maxWidth: 340),
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 11),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(22),
            gradient: const LinearGradient(colors: [_cyan, _violet]),
            boxShadow: [BoxShadow(color: _cyan.withValues(alpha: 0.5), blurRadius: 22)],
          ),
          child: Text(text,
              textAlign: TextAlign.center,
              style: const TextStyle(color: _ink, fontSize: 16, fontWeight: FontWeight.w800)),
        ),
      ),
    );
  }
}

// ------------------------------------------------------------- scene paint
class _Star {
  Offset pos;
  final double radius, twinkle, speed;
  _Star({required this.pos, required this.radius, required this.twinkle, required this.speed});
}

class _Particle {
  Offset pos, vel;
  double life;
  final double hue, size;
  _Particle({required this.pos, required this.vel, required this.life, required this.hue, required this.size});
}

class _ScenePainter extends CustomPainter {
  final double t, blink, bounce;
  final bool happy;
  final List<_Star> stars;
  final List<_Particle> particles;
  _ScenePainter({
    required this.t,
    required this.blink,
    required this.bounce,
    required this.happy,
    required this.stars,
    required this.particles,
  });

  static const _body = Color(0xFFDFE9FF);
  static const _metal = Color(0xFF9FB4E8);

  @override
  void paint(Canvas canvas, Size size) {
    _aurora(canvas, size);
    _starfield(canvas, size);
    final center = Offset(size.width / 2, size.height * 0.5 + math.sin(t * math.pi * 2) * 8);
    _robot(canvas, center);
    _paintParticles(canvas, center);
  }

  void _aurora(Canvas canvas, Size size) {
    canvas.drawRect(
      Offset.zero & size,
      Paint()
        ..shader = const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFF0B0F2A), Color(0xFF1A0B33), Color(0xFF05060F)],
        ).createShader(Offset.zero & size),
    );
    final blobs = <(Color, double)>[
      (const Color(0xFF6A00FF), 0.0),
      (const Color(0xFF00E5FF), 0.4),
      (const Color(0xFFFF2E97), 0.7),
    ];
    for (final (color, phase) in blobs) {
      final a = (t + phase) * math.pi * 2;
      final cx = size.width * (0.5 + 0.3 * math.cos(a));
      final cy = size.height * (0.4 + 0.24 * math.sin(a * 1.3));
      final r = size.width * 0.6;
      canvas.drawCircle(
        Offset(cx, cy),
        r,
        Paint()
          ..shader = RadialGradient(colors: [color.withValues(alpha: 0.4), color.withValues(alpha: 0)])
              .createShader(Rect.fromCircle(center: Offset(cx, cy), radius: r))
          ..blendMode = BlendMode.screen,
      );
    }
  }

  void _starfield(Canvas canvas, Size size) {
    final p = Paint();
    for (final s in stars) {
      final tw = 0.5 + 0.5 * math.sin(t * math.pi * 2 * s.speed + s.twinkle);
      p.color = Colors.white.withValues(alpha: 0.25 + 0.6 * tw);
      canvas.drawCircle(Offset(s.pos.dx * size.width, s.pos.dy * size.height), s.radius * (0.6 + 0.6 * tw), p);
    }
  }

  void _robot(Canvas canvas, Offset center) {
    final b = Curves.elasticOut.transform(bounce.clamp(0, 1));
    final pop = bounce > 0 ? (1 - bounce) * 0.16 : 0.0;
    final sx = 1 + pop * math.sin(b * math.pi) * 1.2;
    final sy = 1 - pop * math.sin(b * math.pi) * 1.2;

    canvas.save();
    canvas.translate(center.dx, center.dy);
    canvas.scale(sx, sy);
    canvas.translate(-center.dx, -center.dy);

    canvas.drawOval(
      Rect.fromCenter(center: Offset(center.dx, center.dy + 128), width: 130, height: 28),
      Paint()
        ..color = Colors.black.withValues(alpha: 0.35)
        ..maskFilter = const MaskFilter.blur(BlurStyle.normal, 16),
    );

    for (final left in [true, false]) {
      final sh = Offset(center.dx + (left ? -54 : 54), center.dy + 44);
      final ang = left ? math.pi / 2 + 0.5 : math.pi / 2 - 0.5;
      final hand = sh + Offset(math.cos(ang), math.sin(ang)) * 40;
      canvas.drawLine(sh, hand, Paint()..color = _metal..strokeWidth = 11..strokeCap = StrokeCap.round);
      canvas.drawCircle(hand, 9, Paint()..color = _body);
    }

    final bodyRect = RRect.fromRectAndRadius(
      Rect.fromCenter(center: Offset(center.dx, center.dy + 66), width: 112, height: 104), const Radius.circular(30));
    canvas.drawRRect(bodyRect, Paint()..shader = const LinearGradient(colors: [_body, _metal]).createShader(bodyRect.outerRect));
    final coreC = Offset(center.dx, center.dy + 62);
    final coreColor = happy ? _green : _cyan;
    canvas.drawCircle(coreC, 22, Paint()..color = coreColor.withValues(alpha: 0.5)..maskFilter = const MaskFilter.blur(BlurStyle.normal, 14));
    canvas.drawCircle(coreC, 15, Paint()..color = const Color(0xFF0E1633));
    final pulse = 0.5 + 0.5 * math.sin(t * math.pi * 2 * 3);
    canvas.drawCircle(coreC, 7 + pulse * 4, Paint()..color = coreColor);

    final headRect = RRect.fromRectAndRadius(
      Rect.fromCenter(center: Offset(center.dx, center.dy - 40), width: 120, height: 102), const Radius.circular(32));
    canvas.drawRRect(headRect, Paint()..shader = const LinearGradient(colors: [Colors.white, _metal]).createShader(headRect.outerRect));
    canvas.drawRRect(
      RRect.fromRectAndRadius(Rect.fromCenter(center: Offset(center.dx, center.dy - 40), width: 90, height: 70), const Radius.circular(22)),
      Paint()..color = const Color(0xFF0A0E22));

    final eyeColor = happy ? _green : _cyan;
    for (final dx in [-23.0, 23.0]) {
      final ec = Offset(center.dx + dx, center.dy - 44);
      canvas.drawCircle(ec, 14, Paint()..color = eyeColor.withValues(alpha: 0.6)..maskFilter = const MaskFilter.blur(BlurStyle.normal, 9));
      if (happy) {
        final path = Path()
          ..moveTo(ec.dx - 11, ec.dy + 5)
          ..quadraticBezierTo(ec.dx, ec.dy - 11, ec.dx + 11, ec.dy + 5);
        canvas.drawPath(path, Paint()..color = eyeColor..style = PaintingStyle.stroke..strokeWidth = 5..strokeCap = StrokeCap.round);
      } else {
        final open = (1 - blink).clamp(0.06, 1.0);
        canvas.save();
        canvas.translate(ec.dx, ec.dy);
        canvas.scale(1, open);
        canvas.drawCircle(Offset.zero, 11, Paint()..color = eyeColor);
        canvas.drawCircle(const Offset(3, -4), 3, Paint()..color = Colors.white);
        canvas.restore();
      }
    }

    final mc = Offset(center.dx, center.dy - 14);
    final bar = Paint()..color = eyeColor.withValues(alpha: 0.9)..strokeWidth = 3.5..strokeCap = StrokeCap.round;
    for (int i = -2; i <= 2; i++) {
      final h = 3 + 7 * (0.5 + 0.5 * math.sin(t * math.pi * 2 * 4 + i));
      final x = mc.dx + i * 8.0;
      canvas.drawLine(Offset(x, mc.dy - h), Offset(x, mc.dy + h), bar);
    }

    final ab = Offset(center.dx, center.dy - 91);
    final at = Offset(center.dx + math.sin(t * math.pi * 2) * 5, center.dy - 118);
    canvas.drawLine(ab, at, Paint()..color = _metal..strokeWidth = 4..strokeCap = StrokeCap.round);
    final g = 0.5 + 0.5 * math.sin(t * math.pi * 2 * 2);
    canvas.drawCircle(at, 9, Paint()..color = const Color(0xFFFF4D8D).withValues(alpha: 0.5 + 0.5 * g)..maskFilter = const MaskFilter.blur(BlurStyle.normal, 7));
    canvas.drawCircle(at, 5, Paint()..color = const Color(0xFFFF80B0));

    canvas.restore();
  }

  void _paintParticles(Canvas canvas, Offset origin) {
    for (final p in particles) {
      final c = HSVColor.fromAHSV(p.life.clamp(0, 1), p.hue * 360, 0.8, 1).toColor();
      canvas.drawCircle(origin + p.pos, p.size * p.life,
          Paint()..color = c..maskFilter = const MaskFilter.blur(BlurStyle.normal, 2));
    }
  }

  @override
  bool shouldRepaint(covariant _ScenePainter old) => true;
}

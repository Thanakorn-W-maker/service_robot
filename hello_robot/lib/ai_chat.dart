import 'dart:convert';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';

/// One turn in the conversation.
class ChatMessage {
  final String role; // 'user' | 'assistant' | 'system'
  final String content;
  ChatMessage(this.role, this.content);
}

/// Minimal OpenAI Chat Completions client with a locally-persisted API key.
class OpenAIService {
  static const _prefKey = 'openai_api_key';
  static const _prefModel = 'openai_model';

  String apiKey = '';
  String model = 'gpt-5.5';

  bool get hasKey => apiKey.isNotEmpty;

  Future<void> load() async {
    final p = await SharedPreferences.getInstance();
    apiKey = p.getString(_prefKey) ?? '';
    model = p.getString(_prefModel) ?? 'gpt-4o-mini';
  }

  Future<void> saveKey(String k) async {
    apiKey = k.trim();
    final p = await SharedPreferences.getInstance();
    await p.setString(_prefKey, apiKey);
  }

  Future<void> saveModel(String m) async {
    model = m.trim().isEmpty ? 'gpt-5.5' : m.trim();
    final p = await SharedPreferences.getInstance();
    await p.setString(_prefModel, model);
  }

  /// Sends the conversation and returns the assistant's reply text.
  Future<String> complete(List<ChatMessage> history) async {
    // GPT-5 family uses reasoning + `max_completion_tokens` and rejects
    // `max_tokens`/custom `temperature`. Older models keep the classic params.
    final isGpt5 = model.startsWith('gpt-5');
    final payload = <String, dynamic>{
      'model': model,
      'messages':
          history.map((m) => {'role': m.role, 'content': m.content}).toList(),
      'max_completion_tokens': 2000,
    };
    if (isGpt5) {
      payload['reasoning_effort'] = 'low'; // snappier replies for live voice
    } else {
      payload['temperature'] = 0.7;
    }

    final resp = await http
        .post(
          Uri.parse('https://api.openai.com/v1/chat/completions'),
          headers: {
            'Authorization': 'Bearer $apiKey',
            'Content-Type': 'application/json',
          },
          body: jsonEncode(payload),
        )
        .timeout(const Duration(seconds: 45));

    if (resp.statusCode != 200) {
      final body = utf8.decode(resp.bodyBytes);
      String msg = 'HTTP ${resp.statusCode}';
      try {
        final err = jsonDecode(body);
        msg = err['error']?['message']?.toString() ?? msg;
      } catch (_) {}
      throw Exception(msg);
    }

    final data = jsonDecode(utf8.decode(resp.bodyBytes));
    return (data['choices'][0]['message']['content'] as String).trim();
  }
}

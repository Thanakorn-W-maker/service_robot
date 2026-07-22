// Basic smoke test for Robot Commander.

import 'package:flutter_test/flutter_test.dart';

import 'package:hello_robot/main.dart';

void main() {
  testWidgets('Robot Commander renders control console', (tester) async {
    await tester.pumpWidget(const RobotCommanderApp());
    await tester.pump();

    expect(find.text('ROBOT COMMANDER'), findsOneWidget);
    expect(find.text('การขับเคลื่อน'), findsOneWidget);
    expect(find.text('ลูกเล่น'), findsOneWidget);
  });
}

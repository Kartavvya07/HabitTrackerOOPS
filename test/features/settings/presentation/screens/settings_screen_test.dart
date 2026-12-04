import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:habit_tracker/features/settings/presentation/screens/settings_screen.dart';

void main() {
  const channel = MethodChannel('com.habittracker.app/backend');

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
  });

  Widget buildSubject() {
    return const ProviderScope(
      child: MaterialApp(
        home: SettingsScreen(),
      ),
    );
  }

  testWidgets('renders Export backup and Import backup tiles', (tester) async {
    await tester.pumpWidget(buildSubject());
    await tester.pumpAndSettle();

    expect(find.text('Backup & Restore'), findsOneWidget);
    expect(find.text('Export backup'), findsOneWidget);
    expect(find.text('Import backup'), findsOneWidget);
  });

  testWidgets('tapping Export backup invokes exportBackupToFile and shows snackbar',
      (tester) async {
    String? invokedMethod;
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
      invokedMethod = call.method;
      return <String, dynamic>{'cancelled': false};
    });

    await tester.pumpWidget(buildSubject());
    await tester.pumpAndSettle();

    await tester.scrollUntilVisible(find.text('Export backup'), 200);
    await tester.tap(find.text('Export backup'));
    await tester.pumpAndSettle();

    expect(invokedMethod, equals('exportBackupToFile'));
    expect(find.text('Backup exported successfully'), findsOneWidget);
  });

  testWidgets(
      'tapping Import backup shows confirmation dialog and invokes importBackupFromFile',
      (tester) async {
    String? invokedMethod;
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
      invokedMethod = call.method;
      return <String, dynamic>{
        'cancelled': false,
        'habitsImported': 2,
        'logsImported': 5,
      };
    });

    await tester.pumpWidget(buildSubject());
    await tester.pumpAndSettle();

    await tester.scrollUntilVisible(find.text('Import backup'), 200);
    await tester.tap(find.text('Import backup'));
    await tester.pumpAndSettle();

    expect(find.text('Import Backup'), findsOneWidget);
    await tester.tap(find.text('Import'));
    await tester.pumpAndSettle();

    expect(invokedMethod, equals('importBackupFromFile'));
    expect(find.text('Imported 2 habit(s) and 5 log(s)'), findsOneWidget);
  });
}

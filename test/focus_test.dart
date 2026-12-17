import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:habit_tracker/features/focus/focus_screen.dart';

void main() {
  final writes = <Map<Object?, Object?>>[];
  Future<void> open(WidgetTester t) async {
    writes.clear();
    t.view.physicalSize = const Size(360, 800);
    t.view.devicePixelRatio = 1;
    addTearDown(t.view.resetPhysicalSize);
    addTearDown(t.view.resetDevicePixelRatio);
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (MethodCall call) async {
      final args = call.arguments as Map<Object?, Object?>;
      writes.add(args);
      if (args['action'] == 'presets') return [writes.first];
      if (args['action'] == 'history') {
        return writes.where((e) => e['action'] == 'record').toList();
      }
      return null;
    });
    await t.pumpWidget(const MaterialApp(home: FocusScreen(titles: ['Study'])));
  }

  Future<void> tap(WidgetTester t, Finder f) async {
    await t.tap(f);
    await t.pumpAndSettle();
  }

  testWidgets('Saved preset restores duration and break', (t) async {
    await open(t);
    await tap(t, find.text('45 min'));
    await tap(t, find.text('Save timer'));
    await tap(t, find.text('15 min').first);
    await tap(t, find.byTooltip('Saved timers'));
    await tap(t, find.textContaining('Pomodoro · 45'));
    expect(find.text('45:00'), findsOneWidget);
  });
  testWidgets('Pause, resume, extend and log focus only', (t) async {
    await open(t);
    await tap(t, find.textContaining('Start session'));
    await t.pump(const Duration(seconds: 10));
    await tap(t, find.text('Pause'));
    await t.pump(const Duration(seconds: 60));
    expect(find.bySemanticsLabel('Focus 24:50'), findsOneWidget);
    await tap(t, find.text('+1 min'));
    await tap(t, find.text('Resume'));
    await t.pump(const Duration(seconds: 1550));
    expect(find.text('Start break'), findsOneWidget);
    expect(writes.single['seconds'], 1560);
    await tap(t, find.text('Start break'));
    await t.pump(const Duration(minutes: 5));
    expect(find.textContaining('Round 2'), findsOneWidget);
    await tap(t, find.byTooltip('Stop'));
    expect(writes.length, 1);
    await tap(t, find.byTooltip('History'));
    expect(find.text('26:00'), findsOneWidget);
  });
  testWidgets('Auto break and full rounds exclude partial work', (t) async {
    await open(t);
    await tap(t, find.text('Auto-start'));
    await tap(t, find.text('Only count full rounds'));
    await tap(t, find.textContaining('Start session'));
    await t.pump(const Duration(minutes: 25));
    expect(find.text('Break'), findsOneWidget);
    await t.pump(const Duration(minutes: 6));
    await tap(t, find.byTooltip('Stop'));
    expect(writes.single['seconds'], 1500);
  });
}

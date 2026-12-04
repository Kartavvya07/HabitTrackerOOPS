import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:habit_tracker/features/habits/presentation/widgets/schedule_picker.dart';

void main() {
  testWidgets(
      'schedule picker exposes target, interval, weekday and effective date controls',
      (tester) async {
    ScheduleDraft? latest;
    Widget buildPicker({
      String type = 'daily',
      int target = 2,
      int interval = 3,
      int weekdays = 0,
    }) =>
        MaterialApp(
          home: Scaffold(
            body: SchedulePicker(
              type: type,
              targetCount: target,
              intervalDays: interval,
              weekdaysMask: weekdays,
              effectiveFromEpochDay: 0,
              onChanged: (draft) => latest = draft,
            ),
          ),
        );

    await tester.pumpWidget(buildPicker(type: 'weekly_target'));
    expect(find.text('Completions per week'), findsOneWidget);
    await tester.enterText(find.byType(TextFormField), '4');
    expect(latest?.targetCount, 4);

    await tester.pumpWidget(buildPicker(type: 'every_n_days'));
    expect(find.text('Interval in days'), findsOneWidget);
    await tester.enterText(find.byType(TextFormField), '5');
    expect(latest?.intervalDays, 5);

    await tester.pumpWidget(buildPicker(type: 'selected_weekdays'));
    expect(find.text('Choose at least one day'), findsOneWidget);
    await tester.tap(find.byType(FilterChip).first);
    expect(latest?.weekdaysMask, 1);
    expect(find.text('Schedule starts'), findsOneWidget);
  });
}

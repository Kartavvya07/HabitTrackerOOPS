import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:habit_tracker/features/habits/domain/entities/habit.dart';
import 'package:habit_tracker/features/habits/presentation/widgets/past_date_progress_editor.dart';

void main() {
  testWidgets(
      'past date editor labels local date and validates the value before saving',
      (tester) async {
    final date = DateTime(2026, 2, 3);
    final habit = Habit(
      id: 'past-edit',
      title: 'Read',
      createdAt: DateTime(2026, 1, 1),
      updatedAt: DateTime(2026, 1, 1),
    );
    await tester.pumpWidget(MaterialApp(
      home: Scaffold(
        body: PastDateProgressEditor(habit: habit, date: date, log: null),
      ),
    ));

    expect(find.text('Read'), findsOneWidget);
    expect(find.text('2026-02-03'), findsOneWidget);
    await tester.enterText(find.byType(TextField), '-1');
    await tester.tap(find.text('Save'));
    await tester.pump();

    expect(find.text('Enter a valid non-negative value'), findsOneWidget);
  });
}

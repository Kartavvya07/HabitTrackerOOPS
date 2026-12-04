import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:habit_tracker/features/dashboard/presentation/widgets/date_navigation_bar.dart';
import 'package:habit_tracker/features/habits/presentation/providers/habit_completion_provider.dart';

void main() {
  testWidgets(
      'date navigation moves across local dates and cannot advance past today',
      (tester) async {
    await tester.pumpWidget(const ProviderScope(
      child: MaterialApp(home: Scaffold(body: DateNavigationBar())),
    ));
    expect(find.text('Today'), findsOneWidget);

    await tester.tap(find.byTooltip('Previous day'));
    await tester.pumpAndSettle();
    final yesterday = DateTime.now().subtract(const Duration(days: 1));
    final expected =
        '${yesterday.year}-${yesterday.month.toString().padLeft(2, '0')}-${yesterday.day.toString().padLeft(2, '0')}';
    expect(find.text(expected), findsOneWidget);
    expect(find.text('Today'), findsOneWidget); // return-to-today action

    await tester.tap(find.byTooltip('Next day'));
    await tester.pumpAndSettle();
    expect(find.text('Today'), findsOneWidget);
    final container = ProviderScope.containerOf(
        tester.element(find.byType(DateNavigationBar)));
    final selected = container.read(selectedDashboardDateProvider);
    final now = DateTime.now();
    expect(selected, DateTime(now.year, now.month, now.day));
    final nextButton = find.ancestor(
      of: find.byTooltip('Next day'),
      matching: find.byType(IconButton),
    );
    expect(tester.widget<IconButton>(nextButton).onPressed, isNull);
  });
}

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:habit_tracker/app/app.dart';
import 'package:habit_tracker/features/dashboard/presentation/providers/dashboard_provider.dart';
import 'package:habit_tracker/features/dashboard/presentation/providers/dashboard_state.dart';
import 'package:habit_tracker/features/settings/presentation/providers/vacation_mode_provider.dart';
import 'features/settings/presentation/providers/vacation_mode_provider_test.dart';

void main() {
  testWidgets('Theme, vacation and tab state work together on a phone',
      (t) async {
    t.view.physicalSize = const Size(360, 800);
    t.view.devicePixelRatio = 1;
    addTearDown(t.view.resetPhysicalSize);
    addTearDown(t.view.resetDevicePixelRatio);
    final repo = FakeVacationModeRepository();
    await t.pumpWidget(ProviderScope(overrides: [
      vacationModeRepositoryProvider.overrideWithValue(repo),
      dashboardProvider.overrideWithValue(const DashboardEmpty()),
    ], child: const App()));
    await t.pumpAndSettle();
    Future<void> tap(Finder target) async {
      await t.tap(target);
      await t.pumpAndSettle();
    }

    Brightness brightness() =>
        Theme.of(t.element(find.byType(NavigationBar))).brightness;
    final filter = find.ancestor(
        of: find.byType(NavigationBar), matching: find.byType(ColorFiltered));
    expect(brightness(), Brightness.light);
    await tap(find.byTooltip('Switch to dark mode'));
    expect(brightness(), Brightness.dark);
    await tap(find.byTooltip('Turn on Vacation Mode'));
    expect(filter, findsOneWidget);
    expect(await repo.isVacationModeEnabled(), isTrue);
    expect(find.textContaining('Streaks are frozen'), findsNothing);
    await tap(find.text('Focus'));
    await tap(find.text('25:00'));
    await t.enterText(find.byType(TextField), '45');
    await tap(find.text('Set'));
    await tap(find.text('Profile'));
    expect(filter, findsOneWidget);
    await tap(find.text('Edit profile'));
    await t.enterText(find.byType(TextFormField), 'Sam');
    await tap(find.text('Save'));
    expect(find.text('Sam'), findsOneWidget);
    await tap(find.text('Vacation mode'));
    expect(filter, findsNothing);
    expect(brightness(), Brightness.dark);
    await tap(find.text('Focus'));
    expect(find.text('45:00'), findsOneWidget);
    await tap(find.byTooltip('Switch to light mode'));
    expect(brightness(), Brightness.light);
    await tap(find.text('Dashboard'));
    expect(find.text('Habit Tracker'), findsOneWidget);
  });
}

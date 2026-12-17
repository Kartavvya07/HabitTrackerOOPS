import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../features/dashboard/presentation/providers/dashboard_provider.dart';
import '../features/dashboard/presentation/providers/dashboard_state.dart';
import '../features/dashboard/presentation/screens/dashboard_screen.dart';
import '../features/focus/focus_screen.dart';
import '../features/settings/presentation/providers/vacation_mode_provider.dart';
import 'preferences.dart';

class Home extends ConsumerStatefulWidget {
  const Home({super.key});
  @override
  ConsumerState<Home> createState() => _HomeState();
}

class _HomeState extends ConsumerState<Home> {
  int tab = 0;
  @override
  Widget build(BuildContext context) {
    final state = ref.watch(dashboardProvider);
    final habits = state is DashboardLoaded ? state.habits : null;
    return PopScope(
      canPop: tab == 0,
      onPopInvokedWithResult: (popped, _) {
        if (!popped) setState(() => tab = 0);
      },
      child: Scaffold(
        body: IndexedStack(index: tab, children: [
          const DashboardScreen(),
          FocusScreen(
              titles: habits?.map((h) => h.title).toSet().toList() ?? const [],
              themeToggle: const ThemeToggle()),
          _Profile(
              count: habits?.length ?? (state is DashboardEmpty ? 0 : null)),
        ]),
        bottomNavigationBar: NavigationBar(
          height: 70,
          selectedIndex: tab,
          onDestinationSelected: (index) => setState(() => tab = index),
          destinations: const [
            NavigationDestination(
                icon: Icon(Icons.dashboard_outlined),
                selectedIcon: Icon(Icons.dashboard),
                label: 'Dashboard'),
            NavigationDestination(
                icon: Icon(Icons.timer_outlined),
                selectedIcon: Icon(Icons.timer),
                label: 'Focus'),
            NavigationDestination(
                icon: Icon(Icons.person_outline),
                selectedIcon: Icon(Icons.person),
                label: 'Profile'),
          ],
        ),
      ),
    );
  }
}

class _Profile extends ConsumerWidget {
  const _Profile({required this.count});
  final int? count;

  Future<void> editName(
      BuildContext context, WidgetRef ref, String name) async {
    var value = name;
    final result = await showDialog<String>(
        context: context,
        builder: (dialog) => AlertDialog(
              title: const Text('Edit profile'),
              content: TextFormField(
                  initialValue: name,
                  autofocus: true,
                  maxLength: 40,
                  decoration: const InputDecoration(labelText: 'Display name'),
                  onChanged: (text) => value = text,
                  onFieldSubmitted: (text) =>
                      Navigator.pop(dialog, text.trim())),
              actions: [
                TextButton(
                    onPressed: () => Navigator.pop(dialog),
                    child: const Text('Cancel')),
                FilledButton(
                    onPressed: () => Navigator.pop(dialog, value.trim()),
                    child: const Text('Save')),
              ],
            ));
    if (result == null || !context.mounted) return;
    ref.read(profileNameProvider.notifier).state = result;
    await savePreference(context, 'setProfileName', {'name': result});
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final name = ref.watch(profileNameProvider);
    final vacation = ref.watch(vacationModeProvider);
    final theme = Theme.of(context);
    return Scaffold(
      appBar: AppBar(
          title: const Text('Your profile'), actions: const [ThemeToggle()]),
      body: SafeArea(
          child: Center(
              child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 600),
                  child: ListView(
                    padding: const EdgeInsets.symmetric(vertical: 24),
                    children: [
                      Center(
                          child: CircleAvatar(
                              radius: 40,
                              child: name.isEmpty
                                  ? const Icon(Icons.person_outline, size: 42)
                                  : Text(name.characters.first.toUpperCase(),
                                      style: theme.textTheme.headlineMedium))),
                      const SizedBox(height: 14),
                      Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 24),
                          child: Text(name.isEmpty ? 'My profile' : name,
                              textAlign: TextAlign.center,
                              style: theme.textTheme.headlineSmall
                                  ?.copyWith(fontWeight: FontWeight.bold))),
                      if (count != null)
                        Text('$count active ${count == 1 ? "habit" : "habits"}',
                            textAlign: TextAlign.center),
                      Center(
                          child: TextButton.icon(
                              onPressed: () => editName(context, ref, name),
                              icon: const Icon(Icons.edit_outlined, size: 18),
                              label: const Text('Edit profile'))),
                      const SizedBox(height: 20),
                      Card(
                          child: Column(children: [
                        SwitchListTile(
                            secondary: const Icon(Icons.beach_access_outlined),
                            title: const Text('Vacation mode'),
                            subtitle:
                                const Text('Pause streaks and notifications'),
                            value: vacation,
                            onChanged: ref
                                .read(vacationModeProvider.notifier)
                                .setVacationMode),
                        ListTile(
                            leading: const Icon(Icons.archive_outlined),
                            title: const Text('Archived habits'),
                            trailing: const Icon(Icons.chevron_right),
                            onTap: () => context.push('/archived-habits')),
                        ListTile(
                            leading: const Icon(Icons.settings_outlined),
                            title: const Text('Settings'),
                            trailing: const Icon(Icons.chevron_right),
                            onTap: () => context.push('/settings')),
                      ])),
                    ],
                  )))),
    );
  }
}

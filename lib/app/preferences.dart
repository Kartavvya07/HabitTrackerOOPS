import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../core/bridge/backend_channel.dart';

final darkModeProvider = StateProvider<bool>((ref) => false);
final profileNameProvider = StateProvider<String>((ref) => '');

Future<void> loadPreferences(ProviderContainer container) async {
  try {
    final backend = BackendChannel.instance;
    container.read(darkModeProvider.notifier).state =
        await backend.invoke<bool>('isDarkMode') ?? false;
    container.read(profileNameProvider.notifier).state =
        await backend.invoke<String>('getProfileName') ?? '';
  } on PlatformException catch (error) {
    debugPrint('Could not load preferences: ${error.code}');
  } on MissingPluginException {
    // Non-Android hosts use the defaults.
  }
}

Future<void> savePreference(
    BuildContext context, String method, Map<String, dynamic> values) async {
  try {
    await BackendChannel.instance.invoke<void>(method, values);
  } on MissingPluginException {
    // Non-Android hosts keep preferences in memory.
  } on PlatformException {
    if (context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(
          content: Text('Could not save this setting on your device.')));
    }
  }
}

class ThemeToggle extends ConsumerWidget {
  const ThemeToggle({super.key});
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final dark = ref.watch(darkModeProvider);
    return IconButton(
      tooltip: dark ? 'Switch to light mode' : 'Switch to dark mode',
      icon: Icon(dark ? Icons.light_mode_outlined : Icons.dark_mode_outlined),
      onPressed: () {
        ref.read(darkModeProvider.notifier).state = !dark;
        savePreference(context, 'setDarkMode', {'enabled': !dark});
      },
    );
  }
}

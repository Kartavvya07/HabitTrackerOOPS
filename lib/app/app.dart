import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../core/bridge/backend_channel.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../features/settings/presentation/providers/vacation_mode_provider.dart';
import 'preferences.dart';
import 'router.dart';
import 'theme.dart';

class App extends ConsumerStatefulWidget {
  const App({super.key});

  @override
  ConsumerState<App> createState() => _AppState();
}

class _AppState extends ConsumerState<App> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _openIntro());
  }

  Future<void> _openIntro() async {
    if (!mounted || defaultTargetPlatform != TargetPlatform.android) return;
    try {
      final seen =
          await BackendChannel.instance.invoke<bool>('isIntroComplete');
      if (!mounted || seen != false) return;
      if (goRouter.routerDelegate.currentConfiguration.uri.path == '/') {
        goRouter.push('/welcome');
      }
    } on PlatformException catch (error) {
      debugPrint('Could not load welcome preference: ${error.code}');
    } on MissingPluginException {
      // Widget tests can run without the Android host.
    }
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp.router(
      title: 'Habit Tracker',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.lightTheme,
      themeMode: ref.watch(darkModeProvider) ? ThemeMode.dark : ThemeMode.light,
      builder: ref.watch(vacationModeProvider)
          ? (_, child) => ColorFiltered(
                colorFilter: const ColorFilter.matrix([
                  .2126,
                  .7152,
                  .0722,
                  0,
                  0,
                  .2126,
                  .7152,
                  .0722,
                  0,
                  0,
                  .2126,
                  .7152,
                  .0722,
                  0,
                  0,
                  0,
                  0,
                  0,
                  1,
                  0,
                ]),
                child: child!,
              )
          : null,
      darkTheme: AppTheme.darkTheme,
      routerConfig: goRouter,
    );
  }
}

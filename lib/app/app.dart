import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../core/bridge/backend_channel.dart';
import 'router.dart';
import 'theme.dart';

class App extends StatefulWidget {
  const App({super.key});

  @override
  State<App> createState() => _AppState();
}

class _AppState extends State<App> {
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
      themeMode: ThemeMode.light,
      darkTheme: AppTheme.darkTheme,
      routerConfig: goRouter,
    );
  }
}

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';

import '../../core/bridge/backend_channel.dart';

class WelcomeScreen extends StatefulWidget {
  const WelcomeScreen({super.key});

  @override
  State<WelcomeScreen> createState() => _WelcomeScreenState();
}

class _WelcomeScreenState extends State<WelcomeScreen> {
  bool _secondPage = false;
  bool _busy = false;

  Future<void> _finish({required bool create}) async {
    if (_busy) return;
    setState(() => _busy = true);
    try {
      await BackendChannel.instance.invoke<void>('completeIntro');
      if (!mounted) return;
      final router = GoRouter.of(context);
      if (context.canPop()) {
        context.pop();
      } else {
        context.go('/');
      }
      if (create) {
        router.push('/create-habit');
      }
    } on PlatformException {
      if (mounted) {
        setState(() => _busy = false);
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
              content: Text('Could not save your choice. Try again.')),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    const ink = Color(0xFF16454F);
    return Scaffold(
      backgroundColor: const Color(0xFFFFF6EB),
      body: SafeArea(
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 560),
            child: ListView(
              padding: const EdgeInsets.fromLTRB(20, 4, 20, 18),
              children: [
                Align(
                  alignment: AlignmentDirectional.centerEnd,
                  child: TextButton(
                    onPressed: _busy ? null : () => _finish(create: false),
                    child: const Text('Skip'),
                  ),
                ),
                ClipRRect(
                  borderRadius: BorderRadius.circular(24),
                  child: AspectRatio(
                    aspectRatio: _secondPage ? 2 : 1.12,
                    child: Image.asset(
                      'assets/onboarding/lake-trail.webp',
                      fit: BoxFit.cover,
                      alignment: _secondPage
                          ? Alignment.bottomCenter
                          : Alignment.center,
                      excludeFromSemantics: true,
                    ),
                  ),
                ),
                const SizedBox(height: 24),
                Text(
                  _secondPage
                      ? 'Build a habit that fits'
                      : 'Small steps, steady days',
                  style: theme.textTheme.headlineLarge?.copyWith(
                    color: ink,
                    fontWeight: FontWeight.w800,
                    height: 1.08,
                  ),
                ),
                const SizedBox(height: 10),
                Text(
                  _secondPage
                      ? 'Choose a checkmark, a habit to avoid, or an amount to measure. Set a reminder when it helps.'
                      : 'Give the habits you care about a place to live. Start with one you can do today.',
                  style: theme.textTheme.bodyLarge
                      ?.copyWith(color: const Color(0xFF395553)),
                ),
                if (_secondPage) ...[
                  const SizedBox(height: 18),
                  const ListTile(
                    contentPadding: EdgeInsets.zero,
                    leading: Icon(Icons.calendar_month_outlined),
                    title: Text('Review your progress'),
                    subtitle: Text(
                        'Open any habit’s calendar to see how it’s going.'),
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
      bottomNavigationBar: SafeArea(
        minimum: const EdgeInsets.fromLTRB(20, 8, 20, 12),
        child: FilledButton(
          style: FilledButton.styleFrom(
              backgroundColor: const Color(0xFFF4C391), foregroundColor: ink),
          onPressed: _busy
              ? null
              : () {
                  if (_secondPage) {
                    _finish(create: true);
                  } else {
                    setState(() => _secondPage = true);
                  }
                },
          child: Text(_secondPage ? 'Create a habit' : 'Continue'),
        ),
      ),
    );
  }
}

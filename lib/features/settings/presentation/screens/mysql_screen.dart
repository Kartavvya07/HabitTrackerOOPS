import 'package:flutter/material.dart';
import '../../../../core/bridge/backend_channel.dart';

class MySqlScreen extends StatefulWidget {
  const MySqlScreen({super.key});

  @override
  State<MySqlScreen> createState() => _MySqlScreenState();
}

class _MySqlScreenState extends State<MySqlScreen> {
  final address = TextEditingController(text: 'http://127.0.0.1:8787');
  final pairingKey = TextEditingController();
  bool busy = false;
  String server = '';
  String message = '';
  DateTime? last;

  @override
  void initState() {
    super.initState();
    run(load: true);
  }

  @override
  void dispose() {
    address.dispose();
    pairingKey.dispose();
    super.dispose();
  }

  Future<void> run({bool load = false, String? url}) async {
    setState(() => busy = true);
    try {
      final result =
          await BackendChannel.instance.invoke<Map<Object?, Object?>>(
        load ? 'mysqlStatus' : 'mysqlSync',
        {'url': url, 'key': pairingKey.text.trim()},
      );
      if (!mounted || result == null) return;
      if (result['error'] != null) {
        message = result['error'] as String;
        return;
      }
      pairingKey.clear();
      server = result['url'] as String;
      message = result['message'] as String;
      final millis = result['last'] as int;
      last = millis == 0 ? null : DateTime.fromMillisecondsSinceEpoch(millis);
    } catch (_) {
      message = 'Could not reach the sync service. Try again.';
    } finally {
      if (mounted) setState(() => busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final local = MaterialLocalizations.of(context);
    return Scaffold(
      appBar: AppBar(title: const Text('MySQL sync')),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            if (busy) const LinearProgressIndicator(),
            const SizedBox(height: 16),
            Text(message, style: Theme.of(context).textTheme.titleMedium),
            if (last != null)
              Text(
                  'Last synced ${local.formatMediumDate(last!)} at ${TimeOfDay.fromDateTime(last!).format(context)}'),
            const SizedBox(height: 24),
            if (server.isEmpty) ...[
              const Text(
                  'Connect to your private server to sync habits, schedules and history. An empty phone restores the server copy. For USB, keep the address below.'),
              const SizedBox(height: 20),
              TextField(
                  controller: address,
                  keyboardType: TextInputType.url,
                  decoration:
                      const InputDecoration(labelText: 'Server address')),
              const SizedBox(height: 16),
              TextField(
                  controller: pairingKey,
                  obscureText: true,
                  autocorrect: false,
                  enableSuggestions: false,
                  decoration: const InputDecoration(labelText: 'Pairing key')),
              const SizedBox(height: 20),
              FilledButton(
                  onPressed: busy
                      ? null
                      : () {
                          final url = address.text
                              .trim()
                              .replaceFirst(RegExp(r'/+$'), '');
                          if (url.isEmpty) {
                            setState(() => message = 'Enter a server address.');
                            return;
                          }
                          run(url: url);
                        },
                  child: const Text('Connect and sync')),
            ] else ...[
              Text(server),
              const SizedBox(height: 12),
              const Text(
                  'Changes sync while the app is running and when you reopen it. Disconnecting keeps your data on this phone.'),
              const SizedBox(height: 20),
              FilledButton(
                  onPressed: busy ? null : () => run(),
                  child: const Text('Sync now')),
              TextButton(
                  onPressed: busy ? null : () => run(url: ''),
                  child: const Text('Disconnect')),
            ],
          ],
        ),
      ),
    );
  }
}

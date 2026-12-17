import 'dart:async';
import 'dart:math' as math;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

part 'session.dart';

const purple = Color(0xff7b3bed);
const panel = Color(0xff1c1b20);
const channel = MethodChannel('com.habittracker.app/backend');

String clockText(int seconds) =>
    '${(seconds ~/ 60).toString().padLeft(2, '0')}:${(seconds % 60).toString().padLeft(2, '0')}';

class FocusScreen extends StatefulWidget {
  const FocusScreen({super.key, required this.titles, this.themeToggle});
  final Widget? themeToggle;
  final List<String> titles;
  @override
  State<FocusScreen> createState() => _FocusScreenState();
}

class _FocusScreenState extends State<FocusScreen> {
  String mode = 'Pomodoro', label = 'Free session';
  int minutes = 25, rest = 5;
  bool longRest = false, autoNext = false, fullOnly = false;
  bool get pomo => mode == 'Pomodoro';
  bool get flow => mode == 'Flowtime';
  String get duration => flow
      ? 'Open-ended'
      : pomo
          ? '$minutes + $rest min'
          : '$minutes min';

  Future<List<Map<Object?, Object?>>?> request(String action,
      [Map<String, dynamic> data = const {}]) async {
    try {
      final result = await channel.invokeListMethod<Map<Object?, Object?>>(
          'focus', {'action': action, ...data});
      return result ?? [];
    } on PlatformException {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('Could not access focus data.')));
      }
      return null;
    }
  }

  Future<void> save() async {
    final ok = await request('save', {
      'mode': mode,
      'minutes': minutes,
      'rest': pomo ? rest : 5,
      'longRest': pomo && longRest,
      'autoNext': pomo && autoNext,
      'fullOnly': pomo && fullOnly
    });
    if (ok != null && mounted) {
      ScaffoldMessenger.of(context)
          .showSnackBar(const SnackBar(content: Text('Timer saved')));
    }
  }

  Future<void> library(BuildContext context, String title) async {
    final saved = title == 'Saved timers';
    final rows = await request(saved ? 'presets' : 'history');
    if (rows == null || !context.mounted) return;
    final totals = <String, int>{};
    for (final row in rows) {
      if (!saved) {
        totals.update(
            row['label'] as String, (v) => v + (row['seconds'] as int),
            ifAbsent: () => row['seconds'] as int);
      }
    }
    await showModalBottomSheet<void>(
        context: context,
        showDragHandle: true,
        builder: (sheet) => SafeArea(
                child: ListView(shrinkWrap: true, children: [
              ListTile(
                  title: Text(title,
                      style: Theme.of(sheet).textTheme.headlineSmall)),
              if (rows.isEmpty)
                ListTile(
                    title: Text(saved
                        ? 'Save a timer to reuse it here.'
                        : 'Finish a focus session to see it here.')),
              if (title == 'Statistics' && rows.isNotEmpty) ...[
                ListTile(
                    title: Text('${rows.length} sessions'),
                    trailing:
                        Text(clockText(totals.values.reduce((a, b) => a + b)))),
                for (final entry in totals.entries)
                  ListTile(
                      title: Text(entry.key),
                      trailing: Text(clockText(entry.value))),
              ] else
                for (final r in rows)
                  if (saved)
                    ListTile(
                        title: Text("${r['mode']} · ${r['minutes']} min"),
                        subtitle: r['mode'] == 'Pomodoro'
                            ? Text([
                                "${r['rest']} min break",
                                if (r['longRest'] as bool) 'Long break',
                                if (r['autoNext'] as bool) 'Auto',
                                if (r['fullOnly'] as bool) 'Full rounds'
                              ].join(' · '))
                            : null,
                        trailing: IconButton(
                            tooltip: 'Delete timer',
                            icon: const Icon(Icons.delete_outline),
                            onPressed: () async {
                              if (await request('remove', {'id': r['id']}) !=
                                      null &&
                                  sheet.mounted) {
                                Navigator.pop(sheet);
                              }
                            }),
                        onTap: () {
                          setState(() {
                            mode = r['mode'] as String;
                            minutes = r['minutes'] as int;
                            rest = r['rest'] as int;
                            longRest = r['longRest'] as bool;
                            autoNext = r['autoNext'] as bool;
                            fullOnly = r['fullOnly'] as bool;
                          });
                          Navigator.pop(sheet);
                        })
                  else
                    ListTile(
                        title: Text(r['label'] as String),
                        subtitle: Text(
                            "${r['mode']} · ${DateTime.fromMillisecondsSinceEpoch(r['ended'] as int).toString().substring(0, 16)}"),
                        trailing: Text(clockText(r['seconds'] as int))),
            ])));
  }

  Future<void> custom(BuildContext context, bool pause) async {
    int? value;
    final n = await showDialog<int>(
        context: context,
        builder: (ctx) => StatefulBuilder(
            builder: (ctx, refresh) => AlertDialog(
                  title: Text(pause ? 'Break length' : 'Focus length'),
                  content: TextField(
                      autofocus: true,
                      keyboardType: TextInputType.number,
                      inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                      decoration:
                          const InputDecoration(labelText: 'Minutes (1–180)'),
                      onChanged: (s) => refresh(() => value = int.tryParse(s))),
                  actions: [
                    TextButton(
                        onPressed: () => Navigator.pop(ctx),
                        child: const Text('Cancel')),
                    FilledButton(
                        onPressed: (value ?? 0) > 0 && value! <= 180
                            ? () => Navigator.pop(ctx, value)
                            : null,
                        child: const Text('Set'))
                  ],
                )));
    if (n != null && mounted) {
      setState(() {
        if (pause) {
          rest = n;
        } else {
          minutes = n;
        }
      });
    }
  }

  Widget choices(BuildContext context, bool pause) {
    final dark = Theme.of(context).brightness == Brightness.dark;
    final values = pause ? [5, 10, 15] : [15, 25, 45, 60];
    final selected = pause ? rest : minutes;
    return Row(children: [
      if (pause)
        const Padding(padding: EdgeInsets.only(right: 6), child: Text('Break')),
      for (final n in [...values, 0])
        Expanded(
            child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 3),
                child: Builder(builder: (_) {
                  final active =
                      n == selected || n == 0 && !values.contains(selected);
                  return TextButton(
                      style: TextButton.styleFrom(
                          backgroundColor: active
                              ? (dark
                                  ? const Color(0xff27183c)
                                  : const Color(0xffeee6ff))
                              : Theme.of(context).colorScheme.surfaceContainer,
                          foregroundColor: active
                              ? (dark
                                  ? const Color(0xffbb94ff)
                                  : const Color(0xff6020c0))
                              : Theme.of(context).colorScheme.onSurface,
                          side: active
                              ? const BorderSide(color: purple, width: 1.5)
                              : null,
                          shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(13)),
                          padding: const EdgeInsets.all(4),
                          minimumSize: const Size(0, 46)),
                      onPressed: () => n == 0
                          ? custom(context, pause)
                          : setState(() {
                              if (pause) {
                                rest = n;
                              } else {
                                minutes = n;
                              }
                            }),
                      child: n == 0 && !active
                          ? Icon(Icons.edit_outlined,
                              semanticLabel:
                                  pause ? 'Custom break' : 'Custom focus')
                          : FittedBox(
                              child: Text('${n == 0 ? selected : n} min')));
                }))),
    ]);
  }

  Widget option(String title, bool value, ValueChanged<bool> change) =>
      FilterChip(
          label: Text(title),
          selected: value,
          onSelected: (v) => setState(() => change(v)),
          shape: const StadiumBorder(),
          avatar: value ? null : const Icon(Icons.add, size: 16));

  @override
  Widget build(BuildContext context) {
    final dark = Theme.of(context).brightness == Brightness.dark;
    final colors = ColorScheme.fromSeed(
        seedColor: purple, brightness: Theme.of(context).brightness);
    return Theme(
        data: ThemeData(
          colorScheme: colors,
          scaffoldBackgroundColor:
              dark ? const Color(0xff0e0e10) : colors.surface,
          appBarTheme: const AppBarTheme(
              backgroundColor: Colors.transparent,
              surfaceTintColor: Colors.transparent),
        ),
        child: Builder(
            builder: (ctx) => Scaffold(
                  appBar: AppBar(
                      automaticallyImplyLeading: false,
                      title: const Text('Focus',
                          style: TextStyle(
                              fontSize: 26, fontWeight: FontWeight.w900)),
                      actions: [
                        if (widget.themeToggle != null) widget.themeToggle!,
                        for (final item in {
                          'Saved timers': Icons.bookmarks_outlined,
                          'Statistics': Icons.bar_chart_rounded,
                          'History': Icons.history
                        }.entries)
                          IconButton(
                              tooltip: item.key,
                              icon: Icon(item.value),
                              onPressed: () => library(ctx, item.key)),
                      ]),
                  body: SafeArea(
                      child: Center(
                          child: ConstrainedBox(
                              constraints: const BoxConstraints(maxWidth: 480),
                              child: ListView(
                                  padding: const EdgeInsets.symmetric(
                                      horizontal: 14, vertical: 10),
                                  children: [
                                    Center(
                                        child: SizedBox.square(
                                            dimension: math.min(
                                                260,
                                                MediaQuery.sizeOf(ctx).width *
                                                    .64),
                                            child: CustomPaint(
                                                painter: _Dial(
                                                    flow ? 0 : minutes / 120,
                                                    dark),
                                                child: Column(
                                                    mainAxisAlignment:
                                                        MainAxisAlignment
                                                            .center,
                                                    children: [
                                                      FittedBox(
                                                          child: Text(
                                                              clockText(flow
                                                                  ? 0
                                                                  : minutes *
                                                                      60),
                                                              style: const TextStyle(
                                                                  fontSize: 50,
                                                                  fontWeight:
                                                                      FontWeight
                                                                          .w900))),
                                                      Text(
                                                          pomo
                                                              ? 'Break · $rest min'
                                                              : flow
                                                                  ? 'Count up'
                                                                  : 'Countdown',
                                                          style: TextStyle(
                                                              color: colors
                                                                  .onSurfaceVariant,
                                                              fontWeight:
                                                                  FontWeight
                                                                      .w700)),
                                                    ])))),
                                    if (!flow)
                                      Center(
                                          child: OutlinedButton.icon(
                                              onPressed: save,
                                              icon: const Icon(
                                                  Icons.bookmark_add_outlined,
                                                  size: 18),
                                              label: const Text('Save timer'))),
                                    const SizedBox(height: 8),
                                    DecoratedBox(
                                        decoration: BoxDecoration(
                                            color: dark
                                                ? panel
                                                : colors.surfaceContainer,
                                            borderRadius:
                                                BorderRadius.circular(16)),
                                        child: Row(children: [
                                          for (final m in [
                                            'Timer',
                                            'Pomodoro',
                                            'Flowtime'
                                          ])
                                            Expanded(
                                                child: TextButton(
                                                    style: TextButton.styleFrom(
                                                        padding: const EdgeInsets
                                                            .symmetric(
                                                            horizontal: 4),
                                                        backgroundColor:
                                                            mode == m
                                                                ? purple
                                                                : null,
                                                        foregroundColor: mode == m
                                                            ? Colors.white
                                                            : colors.onSurface,
                                                        shape: RoundedRectangleBorder(
                                                            borderRadius:
                                                                BorderRadius.circular(
                                                                    13))),
                                                    onPressed: () =>
                                                        setState(() => mode = m),
                                                    child: FittedBox(child: Text(m, style: const TextStyle(fontWeight: FontWeight.bold))))),
                                        ])),
                                    const SizedBox(height: 10),
                                    if (!flow) choices(ctx, false),
                                    if (pomo) ...[
                                      const SizedBox(height: 8),
                                      choices(ctx, true),
                                      Wrap(
                                          alignment: WrapAlignment.center,
                                          spacing: 6,
                                          children: [
                                            option('Long break', longRest,
                                                (v) => longRest = v),
                                            option('Auto-start', autoNext,
                                                (v) => autoNext = v),
                                            option('Only count full rounds',
                                                fullOnly, (v) => fullOnly = v),
                                          ]),
                                      if (longRest)
                                        Text(
                                            '${math.max(15, rest * 3)} min after every fourth round',
                                            textAlign: TextAlign.center),
                                    ],
                                    const SizedBox(height: 12),
                                    ListTile(
                                        tileColor: panel,
                                        shape: RoundedRectangleBorder(
                                            borderRadius:
                                                BorderRadius.circular(18)),
                                        leading: Icon(Icons.timer_outlined,
                                            color: colors.primary),
                                        title: Text('What are you focusing on?',
                                            style: TextStyle(
                                                fontSize: 13,
                                                color:
                                                    colors.onSurfaceVariant)),
                                        subtitle: Text(label,
                                            style: const TextStyle(
                                                fontSize: 18,
                                                fontWeight: FontWeight.bold)),
                                        trailing: const Icon(Icons.unfold_more),
                                        onTap: () async {
                                          final choice =
                                              await showModalBottomSheet<
                                                      String>(
                                                  context: ctx,
                                                  builder: (sheet) => SafeArea(
                                                          child: ListView(
                                                              shrinkWrap: true,
                                                              children: [
                                                            for (final t in {
                                                              'Free session',
                                                              ...widget.titles
                                                            })
                                                              ListTile(
                                                                  title:
                                                                      Text(t),
                                                                  onTap: () =>
                                                                      Navigator.pop(
                                                                          sheet,
                                                                          t))
                                                          ])));
                                          if (choice != null && mounted) {
                                            setState(() => label = choice);
                                          }
                                        }),
                                  ])))),
                  bottomNavigationBar: SafeArea(
                      child: Padding(
                          padding: const EdgeInsets.all(14),
                          child: FilledButton.icon(
                              style: FilledButton.styleFrom(
                                  backgroundColor: purple,
                                  foregroundColor: Colors.white,
                                  minimumSize: const Size.fromHeight(56),
                                  shape: RoundedRectangleBorder(
                                      borderRadius: BorderRadius.circular(16))),
                              onPressed: () => Navigator.push(
                                  ctx,
                                  MaterialPageRoute<void>(
                                      builder: (_) => Theme(
                                          data: ThemeData.dark(),
                                          child: _Session(config: this)))),
                              icon: const Icon(Icons.play_arrow_outlined),
                              label: Text('Start session · $duration',
                                  style: const TextStyle(
                                      fontSize: 17,
                                      fontWeight: FontWeight.w800))))),
                )));
  }
}

class _Dial extends CustomPainter {
  _Dial(this.fraction, this.dark);
  final bool dark;
  final double fraction;
  @override
  void paint(Canvas canvas, Size size) {
    final c = size.center(Offset.zero), r = c.dx - 13;
    final pen = Paint()
      ..style = PaintingStyle.stroke
      ..strokeCap = StrokeCap.round
      ..strokeWidth = 13
      ..color = dark ? Colors.white10 : Colors.black12;
    canvas.drawCircle(c, r, pen);
    const start = -math.pi / 2;
    final sweep = 2 * math.pi * fraction.clamp(0, 1);
    canvas.drawArc(Rect.fromCircle(center: c, radius: r), start, sweep, false,
        pen..color = purple);
    pen
      ..strokeWidth = 1.5
      ..color = dark ? Colors.white24 : Colors.black38;
    for (int i = 0; i < 60; i++) {
      final a = i * math.pi / 30;
      canvas.drawLine(c + Offset.fromDirection(a, r - 15),
          c + Offset.fromDirection(a, r - (i % 5 == 0 ? 22 : 18)), pen);
    }
    final end = c + Offset.fromDirection(start + sweep, r);
    canvas.drawCircle(end, 10, Paint()..color = purple);
    canvas.drawCircle(end, 4, Paint()..color = panel);
  }

  @override
  bool shouldRepaint(_Dial old) => old.fraction != fraction || old.dark != dark;
}

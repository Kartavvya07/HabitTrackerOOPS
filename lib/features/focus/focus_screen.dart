import 'dart:async';
import 'dart:math' as math;
import 'package:flutter/material.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/services.dart';

part 'session.dart';

const _mode = 'Pomodoro';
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
  String label = 'Free session';
  int minutes = 25, rest = 5;
  bool longRest = false, autoNext = false, fullOnly = false;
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
      'mode': _mode,
      'minutes': minutes,
      'rest': rest,
      'longRest': longRest,
      'autoNext': autoNext,
      'fullOnly': fullOnly
    });
    if (ok != null && mounted) {
      ScaffoldMessenger.of(context)
          .showSnackBar(const SnackBar(content: Text('Timer saved')));
    }
  }

  Future<void> library(BuildContext context, String title) async {
    final saved = title == 'Saved timers';
    final result = await request(saved ? 'presets' : 'history');
    if (result == null || !context.mounted) return;
    final rows =
        saved ? result.where((row) => row['mode'] == _mode).toList() : result;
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

  final controller = TextEditingController();
  @override
  void dispose() {
    controller.dispose();
    super.dispose();
  }

  Future<void> custom(BuildContext context, bool pause) async {
    int? value = pause ? rest : minutes;
    controller.text = value.toString();
    controller.selection =
        TextSelection(baseOffset: 0, extentOffset: controller.text.length);
    final n = await showDialog<int>(
        context: context,
        builder: (ctx) => StatefulBuilder(
            builder: (ctx, refresh) => AlertDialog(
                  title: Text(pause ? 'Break length' : 'Focus length'),
                  content: TextField(
                      controller: controller,
                      autofocus: true,
                      onSubmitted: (_) {
                        if ((value ?? 0) > 0 && value! <= 180) {
                          Navigator.pop(ctx, value);
                        }
                      },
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

  Widget option(String title, bool value, ValueChanged<bool> change) =>
      FilterChip(
          label: Text(title),
          selected: value,
          onSelected: (v) => setState(() => change(v)),
          shape: const StadiumBorder(),
          avatar: value ? null : const Icon(Icons.add, size: 16));

  Future<void> selectLabel() async {
    final choice = await showModalBottomSheet<String>(
      context: context,
      builder: (sheet) => SafeArea(
          child: ListView(shrinkWrap: true, children: [
        for (final title in {'Free session', ...widget.titles})
          ListTile(
              title: Text(title),
              selected: label == title,
              onTap: () => Navigator.pop(sheet, title)),
      ])),
    );
    if (choice != null && mounted) setState(() => label = choice);
  }

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    return Scaffold(
      appBar: AppBar(
        title:
            const Text('Focus', style: TextStyle(fontWeight: FontWeight.w800)),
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
                onPressed: () => library(context, item.key)),
        ],
      ),
      body: SafeArea(
          child: Center(
              child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 480),
                  child: ListView(
                    padding: const EdgeInsets.fromLTRB(16, 6, 16, 18),
                    children: [
                      Center(
                          child: _DurationDial(
                              minutes: minutes,
                              rest: rest,
                              onChange: (n) => setState(() => minutes = n),
                              editFocus: () => custom(context, false),
                              editBreak: () => custom(context, true))),
                      Center(
                          child: TextButton.icon(
                              onPressed: save,
                              icon: const Icon(Icons.bookmark_add_outlined,
                                  size: 19),
                              label: const Text('Save timer'))),
                      const SizedBox(height: 8),
                      Material(
                          color: colors.surfaceContainerLow,
                          borderRadius: BorderRadius.circular(18),
                          clipBehavior: Clip.antiAlias,
                          child: ListTile(
                              contentPadding: const EdgeInsets.symmetric(
                                  horizontal: 16, vertical: 4),
                              leading: CircleAvatar(
                                  backgroundColor: colors.primaryContainer,
                                  foregroundColor: colors.onPrimaryContainer,
                                  child: const Icon(Icons.timer_outlined)),
                              title: Text('What are you focusing on?',
                                  style: Theme.of(context).textTheme.bodySmall),
                              subtitle: Text(label,
                                  style: Theme.of(context)
                                      .textTheme
                                      .titleMedium
                                      ?.copyWith(fontWeight: FontWeight.w700)),
                              trailing: const Icon(Icons.unfold_more),
                              onTap: selectLabel)),
                      const SizedBox(height: 12),
                      Wrap(
                          alignment: WrapAlignment.center,
                          spacing: 8,
                          children: [
                            option('Long break', longRest, (v) => longRest = v),
                            option('Auto-start', autoNext, (v) => autoNext = v),
                            option('Only count full rounds', fullOnly,
                                (v) => fullOnly = v),
                          ]),
                      if (longRest)
                        Text(
                            '${math.max(15, rest * 3)} min after every fourth round',
                            textAlign: TextAlign.center),
                    ],
                  )))),
      bottomNavigationBar: SafeArea(
          top: false,
          child: Padding(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 12),
              child: FilledButton.icon(
                style: FilledButton.styleFrom(
                    minimumSize: const Size.fromHeight(54),
                    padding: const EdgeInsets.symmetric(
                        horizontal: 12, vertical: 12)),
                onPressed: () => Navigator.push(
                    context,
                    MaterialPageRoute<void>(
                        builder: (_) => _Session(config: this))),
                icon: const Icon(Icons.play_arrow_rounded),
                label: Text('Start session · $minutes + $rest min',
                    style: const TextStyle(
                        fontSize: 16, fontWeight: FontWeight.w700)),
              ))),
    );
  }
}

class _DurationDial extends StatelessWidget {
  const _DurationDial(
      {required this.minutes,
      required this.rest,
      required this.onChange,
      required this.editFocus,
      required this.editBreak});
  final int minutes, rest;
  final ValueChanged<int> onChange;
  final VoidCallback editFocus, editBreak;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final size = math.min(310.0, MediaQuery.sizeOf(context).width - 36);
    void update(Offset point, {bool dragging = false}) {
      final delta = point - Offset(size / 2, size / 2);
      if (delta.distance < size * .30) return;
      final fraction = (delta.direction / (2 * math.pi) + .25) % 1;
      var next = (fraction * 180).round();
      // Clamp at twelve o'clock so a small overshoot never jumps across the range.
      if (dragging && (minutes - next).abs() > 90) {
        next = minutes > 90 ? 180 : 1;
      } else if (next == 0 && minutes > 90) {
        next = 180;
      }
      next = next.clamp(1, 180);
      if (next != minutes) onChange(next);
    }

    return SizedBox.square(
        dimension: size,
        child: Stack(alignment: Alignment.center, children: [
          Positioned.fill(
              child: Semantics(
            label: 'Focus duration',
            value: '$minutes minutes',
            slider: true,
            increasedValue: minutes < 180 ? '${minutes + 1} minutes' : null,
            decreasedValue: minutes > 1 ? '${minutes - 1} minutes' : null,
            onIncrease: minutes < 180 ? () => onChange(minutes + 1) : null,
            onDecrease: minutes > 1 ? () => onChange(minutes - 1) : null,
            // Only the ring claims drags. The center and margins can still scroll.
            child: RawGestureDetector(
              key: const Key('focus-dial'),
              gestures: {
                EagerGestureRecognizer: GestureRecognizerFactoryWithHandlers<
                    EagerGestureRecognizer>(EagerGestureRecognizer.new, (_) {}),
              },
              child: Listener(
                onPointerDown: (event) => update(event.localPosition),
                onPointerMove: (event) =>
                    update(event.localPosition, dragging: true),
                child: CustomPaint(
                    painter: _Dial(minutes, theme.colorScheme, size)),
              ),
            ),
          )),
          SizedBox(
              width: size * .59,
              child: FittedBox(
                  fit: BoxFit.scaleDown,
                  child: Column(mainAxisSize: MainAxisSize.min, children: [
                    Text('Pomodoro',
                        style: theme.textTheme.labelLarge?.copyWith(
                            color: theme.colorScheme.primary,
                            fontWeight: FontWeight.w700)),
                    TextButton(
                        onPressed: editFocus,
                        style: TextButton.styleFrom(
                            foregroundColor: theme.colorScheme.onSurface,
                            padding: const EdgeInsets.symmetric(horizontal: 4)),
                        child: Text(clockText(minutes * 60),
                            style: const TextStyle(
                                fontSize: 52,
                                height: 1.12,
                                letterSpacing: -2,
                                fontWeight: FontWeight.w900,
                                fontFeatures: [FontFeature.tabularFigures()]))),
                    TextButton.icon(
                        onPressed: editBreak,
                        icon: const Icon(Icons.edit_outlined, size: 15),
                        label: Text('Break · $rest min')),
                  ]))),
        ]));
  }
}

class _Dial extends CustomPainter {
  const _Dial(this.minutes, this.colors, this.diameter);
  final int minutes;
  final ColorScheme colors;
  final double diameter;
  @override
  bool hitTest(Offset position) {
    final distance = (position - Offset(diameter / 2, diameter / 2)).distance;
    return distance >= diameter * .32 && distance <= diameter / 2;
  }

  @override
  void paint(Canvas canvas, Size size) {
    final c = size.center(Offset.zero), r = c.dx - 18;
    final pen = Paint()
      ..style = PaintingStyle.stroke
      ..strokeCap = StrokeCap.round
      ..strokeWidth = 13
      ..color = colors.surfaceContainerHighest;
    canvas.drawCircle(c, r, pen);
    const start = -math.pi / 2;
    final sweep = 2 * math.pi * minutes / 180;
    canvas.drawArc(Rect.fromCircle(center: c, radius: r), start, sweep, false,
        pen..color = colors.primary);
    pen
      ..strokeWidth = 1.6
      ..color = colors.outline.withValues(alpha: .65);
    for (int i = 0; i < 60; i++) {
      final a = i * math.pi / 30;
      canvas.drawLine(c + Offset.fromDirection(a, r - 15),
          c + Offset.fromDirection(a, r - (i % 5 == 0 ? 23 : 18)), pen);
    }
    final end = c + Offset.fromDirection(start + sweep, r);
    canvas.drawCircle(end, 14, Paint()..color = colors.primary);
    canvas.drawCircle(end, 6, Paint()..color = colors.onPrimary);
  }

  @override
  bool shouldRepaint(_Dial old) =>
      old.minutes != minutes ||
      old.colors != colors ||
      old.diameter != diameter;
}

part of 'focus_screen.dart';

class _Session extends StatefulWidget {
  const _Session({required this.config});
  final _FocusScreenState config;
  @override
  State<_Session> createState() => _SessionState();
}

class _SessionState extends State<_Session> {
  _FocusScreenState get config => widget.config;
  late int length;
  int elapsed = 0, round = 1;
  bool onBreak = false, waiting = false;
  Timer? ticker;
  final tasks = <String, bool>{};
  bool get running => ticker != null;
  int get initial =>
      60 *
      (onBreak
          ? (config.longRest && round % 4 == 0
              ? math.max(15, config.rest * 3)
              : config.rest)
          : config.minutes);
  @override
  void initState() {
    super.initState();
    length = initial;
    start();
  }

  @override
  void dispose() {
    ticker?.cancel();
    super.dispose();
  }

  void start() {
    waiting = false;
    final previous = elapsed;
    // Timer.tick includes missed ticks when the app returns from the background.
    ticker = Timer.periodic(const Duration(seconds: 1), (timer) {
      setState(() {
        elapsed = previous + timer.tick;
        if (config.flow || elapsed < length) return;
        timer.cancel();
        ticker = null;
        SystemSound.play(SystemSoundType.alert);
        while (elapsed >= length) {
          final overrun = elapsed - length;
          elapsed = length;
          if (!onBreak) record(overrun);
          if (!config.pomo) {
            final route = ModalRoute.of(context)!;
            Navigator.popUntil(context, (candidate) => candidate == route);
            Navigator.pop(context);
            return;
          }
          if (onBreak) round++;
          onBreak = !onBreak;
          length = initial;
          if (!config.autoNext) {
            elapsed = 0;
            waiting = true;
            return;
          }
          elapsed = overrun;
        }
        start();
      });
    });
  }

  void record([int overrun = 0]) {
    if (elapsed > 0) {
      unawaited(config.request('record', {
        'mode': config.mode,
        'label': config.label,
        'seconds': elapsed,
        'ended': DateTime.now().millisecondsSinceEpoch - overrun * 1000
      }));
    }
  }

  void stop() {
    ticker?.cancel();
    if (!onBreak && !(config.pomo && config.fullOnly)) record();
    Navigator.pop(context);
  }

  Future<void> addTask() async {
    String value = '';
    final task = await showDialog<String>(
        context: context,
        builder: (ctx) => AlertDialog(
                title: const Text('Add subtask'),
                content: TextField(
                    autofocus: true,
                    onChanged: (v) => value = v,
                    onSubmitted: (v) => Navigator.pop(ctx, v)),
                actions: [
                  TextButton(
                      onPressed: () => Navigator.pop(ctx),
                      child: const Text('Cancel')),
                  FilledButton(
                      onPressed: () => Navigator.pop(ctx, value),
                      child: const Text('Add')),
                ]));
    if (mounted && task != null && task.trim().isNotEmpty) {
      setState(() => tasks[task.trim()] = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final time = clockText(config.flow ? elapsed : length - elapsed);
    final phase = onBreak ? 'Break' : 'Focus';
    final action = running
        ? 'Pause'
        : waiting
            ? 'Start ${phase.toLowerCase()}'
            : 'Resume';
    return PopScope(
        canPop: false,
        onPopInvokedWithResult: (didPop, _) {
          if (!didPop) stop();
        },
        child: Scaffold(
          body: Container(
            decoration: const BoxDecoration(
                image: DecorationImage(
                    image: AssetImage('assets/focus.png'),
                    fit: BoxFit.cover,
                    colorFilter:
                        ColorFilter.mode(Colors.black38, BlendMode.darken))),
            child: SafeArea(
                child: LayoutBuilder(
                    builder: (ctx, box) => SingleChildScrollView(
                        child: ConstrainedBox(
                            constraints:
                                BoxConstraints(minHeight: box.maxHeight),
                            child: IntrinsicHeight(
                                child: Column(children: [
                              ListTile(
                                  leading: IconButton(
                                      tooltip: 'End session',
                                      onPressed: stop,
                                      icon:
                                          const Icon(Icons.arrow_back_ios_new)),
                                  title: Text(phase,
                                      style: const TextStyle(
                                          fontSize: 22,
                                          fontWeight: FontWeight.w900)),
                                  subtitle: Text([
                                    if (!config.flow) '${length ~/ 60} min',
                                    if (config.pomo) 'Round $round',
                                    if (config.label != 'Free session')
                                      config.label
                                  ].join('  ·  '))),
                              const Spacer(flex: 5),
                              Padding(
                                  padding: const EdgeInsets.symmetric(
                                      horizontal: 38, vertical: 30),
                                  child: Semantics(
                                      label: '$phase $time',
                                      child: AspectRatio(
                                          aspectRatio:
                                              (time.length * 6 - 3) / 7,
                                          child: CustomPaint(
                                              painter: _Digits(time))))),
                              const Spacer(flex: 4),
                              if (!config.flow)
                                TextButton(
                                    style: TextButton.styleFrom(
                                        backgroundColor: Colors.white12,
                                        foregroundColor: Colors.white),
                                    onPressed: () =>
                                        setState(() => length += 60),
                                    child: const Text('+1 min')),
                              const SizedBox(height: 12),
                              Row(
                                  mainAxisAlignment: MainAxisAlignment.center,
                                  children: [
                                    IconButton.filled(
                                        tooltip: 'Restart round',
                                        style: IconButton.styleFrom(
                                            backgroundColor: Colors.white24,
                                            foregroundColor: Colors.white,
                                            minimumSize: const Size.square(52)),
                                        onPressed: () => setState(() {
                                              ticker?.cancel();
                                              ticker = null;
                                              elapsed = 0;
                                              length = initial;
                                              start();
                                            }),
                                        icon: const Icon(Icons.restart_alt)),
                                    const SizedBox(width: 12),
                                    Flexible(
                                        child: FilledButton.icon(
                                            style: FilledButton.styleFrom(
                                                backgroundColor: Colors.white24,
                                                foregroundColor: Colors.white,
                                                minimumSize:
                                                    const Size(136, 54)),
                                            icon: Icon(running
                                                ? Icons.pause
                                                : Icons.play_arrow),
                                            onPressed: () => setState(() {
                                                  if (running) {
                                                    ticker!.cancel();
                                                    ticker = null;
                                                  } else {
                                                    start();
                                                  }
                                                }),
                                            label: Text(action))),
                                    const SizedBox(width: 12),
                                    IconButton.filled(
                                        tooltip: 'Stop',
                                        style: IconButton.styleFrom(
                                            backgroundColor: Colors.white24,
                                            foregroundColor: Colors.white,
                                            minimumSize: const Size.square(52)),
                                        onPressed: stop,
                                        icon: const Icon(Icons.stop_outlined)),
                                  ]),
                              const SizedBox(height: 18),
                              for (final task in tasks.keys)
                                CheckboxListTile(
                                    value: tasks[task],
                                    title: Text(task),
                                    onChanged: (v) =>
                                        setState(() => tasks[task] = v!)),
                              TextButton.icon(
                                  style: TextButton.styleFrom(
                                      foregroundColor: Colors.white),
                                  onPressed: addTask,
                                  icon: const Icon(Icons.add),
                                  label: const Text('List subtask')),
                              const SizedBox(height: 28),
                            ])))))),
          ),
        ));
  }
}

class _Digits extends CustomPainter {
  const _Digits(this.time);
  final String time;
  static const glyphs = [
    [14, 17, 17, 17, 17, 17, 14],
    [4, 12, 4, 4, 4, 4, 14],
    [14, 17, 1, 2, 4, 8, 31],
    [30, 1, 1, 14, 1, 1, 30],
    [2, 6, 10, 18, 31, 2, 2],
    [31, 16, 16, 30, 1, 1, 30],
    [14, 16, 16, 30, 17, 17, 14],
    [31, 1, 2, 4, 8, 8, 8],
    [14, 17, 17, 14, 17, 17, 14],
    [14, 17, 17, 15, 1, 1, 14],
    [0, 0, 1, 0, 1, 0, 0],
  ];
  @override
  void paint(Canvas canvas, Size size) {
    final step = size.height / 7;
    final paint = Paint()..color = Colors.white;
    double x = step / 2;
    for (final char in time.split('')) {
      final colon = char == ':';
      final rows = glyphs[colon ? 10 : int.parse(char)];
      final width = colon ? 1 : 5;
      for (int y = 0; y < 7; y++) {
        for (int i = 0; i < width; i++) {
          if (rows[y] & (1 << (width - i - 1)) != 0) {
            canvas.drawCircle(
                Offset(x + i * step, (y + .5) * step), step * .32, paint);
          }
        }
      }
      x += step * (width + 1);
    }
  }

  @override
  bool shouldRepaint(_Digits old) => old.time != time;
}

CREATE TABLE tracking_modes (
  tracking_id INT PRIMARY KEY,
  mode_name VARCHAR(20) NOT NULL
);

CREATE TABLE units (
  unit_id INT PRIMARY KEY,
  unit_name VARCHAR(20) NOT NULL
);

CREATE TABLE habits (
  habit_id INT PRIMARY KEY,
  title VARCHAR(60) NOT NULL,
  tracking_id INT NOT NULL,
  archived INT NOT NULL,
  FOREIGN KEY (tracking_id) REFERENCES tracking_modes(tracking_id)
);

CREATE TABLE goals (
  habit_id INT PRIMARY KEY,
  target INT NOT NULL,
  unit_id INT NOT NULL,
  FOREIGN KEY (habit_id) REFERENCES habits(habit_id),
  FOREIGN KEY (unit_id) REFERENCES units(unit_id)
);

CREATE TABLE schedules (
  schedule_id INT PRIMARY KEY,
  habit_id INT NOT NULL,
  frequency VARCHAR(20) NOT NULL,
  starts_on DATE NOT NULL,
  FOREIGN KEY (habit_id) REFERENCES habits(habit_id)
);

CREATE TABLE reminders (
  habit_id INT PRIMARY KEY,
  remind_at TIME NOT NULL,
  enabled INT NOT NULL,
  FOREIGN KEY (habit_id) REFERENCES habits(habit_id)
);

CREATE TABLE habit_logs (
  log_id INT PRIMARY KEY,
  habit_id INT NOT NULL,
  log_date DATE NOT NULL,
  amount INT NOT NULL,
  status VARCHAR(20) NOT NULL,
  FOREIGN KEY (habit_id) REFERENCES habits(habit_id)
);

CREATE TABLE focus_modes (
  mode_id INT PRIMARY KEY,
  mode_name VARCHAR(20) NOT NULL
);

CREATE TABLE focus_presets (
  preset_id INT PRIMARY KEY,
  mode_id INT NOT NULL,
  work_min INT NOT NULL,
  rest_min INT NOT NULL,
  FOREIGN KEY (mode_id) REFERENCES focus_modes(mode_id)
);

CREATE TABLE focus_sessions (
  session_id INT PRIMARY KEY,
  mode_id INT NOT NULL,
  label VARCHAR(40) NOT NULL,
  session_date DATE NOT NULL,
  seconds INT NOT NULL,
  FOREIGN KEY (mode_id) REFERENCES focus_modes(mode_id)
);

INSERT INTO tracking_modes VALUES
  (1, 'Normal'),
  (2, 'Avoid'),
  (3, 'Custom');

INSERT INTO units VALUES
  (1, 'ml'),
  (2, 'pages'),
  (3, 'minutes');

INSERT INTO habits VALUES
  (1, 'Drink water', 3, 0),
  (2, 'Read', 3, 0),
  (3, 'Walk', 1, 0),
  (4, 'Avoid soda', 2, 1);

INSERT INTO goals VALUES
  (1, 1500, 1),
  (2, 20, 2),
  (3, 30, 3);

INSERT INTO schedules VALUES
  (1, 1, 'Daily', '2026-12-01'),
  (2, 2, 'Daily', '2026-12-01'),
  (3, 3, 'Weekdays', '2026-12-07');

INSERT INTO reminders VALUES
  (1, '09:00:00', 1),
  (2, '20:00:00', 1),
  (3, '07:30:00', 0);

INSERT INTO habit_logs VALUES
  (1, 1, '2026-12-07', 1500, 'Completed'),
  (2, 2, '2026-12-07', 12, 'In progress'),
  (3, 3, '2026-12-07', 30, 'Completed'),
  (4, 1, '2026-12-08', 1000, 'In progress'),
  (5, 2, '2026-12-08', 20, 'Completed');

INSERT INTO focus_modes VALUES
  (1, 'Pomodoro'),
  (2, 'Countdown');

INSERT INTO focus_presets VALUES
  (1, 1, 25, 5),
  (2, 2, 15, 0);

INSERT INTO focus_sessions VALUES
  (1, 1, 'Revision', '2026-12-07', 1500),
  (2, 2, 'Reading', '2026-12-07', 900),
  (3, 1, 'Practice', '2026-12-08', 1500);

SELECT habit_id, title FROM habits
WHERE archived = 0 ORDER BY habit_id;

SELECT h.title, g.target, u.unit_name
FROM habits h JOIN goals g ON h.habit_id = g.habit_id
JOIN units u ON g.unit_id = u.unit_id
ORDER BY h.habit_id;

SELECT h.title, r.remind_at FROM habits h
JOIN reminders r ON h.habit_id = r.habit_id
WHERE r.enabled = 1 ORDER BY r.remind_at;

SELECT h.title, l.amount FROM habits h
JOIN habit_logs l ON h.habit_id = l.habit_id
WHERE l.log_date = '2026-12-07'
  AND l.status = 'In progress';

SELECT log_date, COUNT(*) AS completions
FROM habit_logs WHERE status = 'Completed'
GROUP BY log_date ORDER BY log_date;

SELECT m.mode_name, p.work_min, p.rest_min
FROM focus_presets p
JOIN focus_modes m ON p.mode_id = m.mode_id
ORDER BY p.preset_id;

SELECT m.mode_name, SUM(s.seconds) AS total_seconds
FROM focus_sessions s
JOIN focus_modes m ON s.mode_id = m.mode_id
GROUP BY m.mode_name ORDER BY total_seconds DESC;
-- MySQL 8, single Android installation. Use a fresh database.
CREATE TABLE habits (
    id VARCHAR(512) PRIMARY KEY,
    title LONGTEXT NOT NULL,
    description LONGTEXT NOT NULL,
    icon LONGTEXT NOT NULL,
    color LONGTEXT NOT NULL,
    frequency LONGTEXT NOT NULL,
    habit_type LONGTEXT NOT NULL,
    target_count BIGINT NOT NULL,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL,
    is_archived BOOLEAN NOT NULL,
    reminder_time LONGTEXT,
    is_reminder_enabled BOOLEAN NOT NULL,
    alarm_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    alarm_sound_uri LONGTEXT,
    start_date_epoch_day BIGINT NOT NULL DEFAULT 0,
    tracking_mode VARCHAR(64) NOT NULL DEFAULT 'normal',
    custom_unit LONGTEXT NOT NULL,
    amount_per_tap BIGINT NOT NULL DEFAULT 1,
    has_daily_goal BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE habit_logs (
    id VARCHAR(512) PRIMARY KEY,
    habit_id VARCHAR(512) NOT NULL,
    target_date BIGINT NOT NULL,
    status LONGTEXT NOT NULL,
    current_value BIGINT NOT NULL,
    is_frozen BOOLEAN NOT NULL,
    target_epoch_day BIGINT NOT NULL DEFAULT 0,
    completed_at_millis BIGINT,
    FOREIGN KEY (habit_id) REFERENCES habits(id) ON DELETE CASCADE,
    INDEX by_habit_day (habit_id, target_epoch_day),
    INDEX by_day (target_epoch_day),
    INDEX by_habit_timestamp (habit_id, target_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE habit_schedules (
    id VARCHAR(512) PRIMARY KEY,
    habit_id VARCHAR(512) NOT NULL,
    schedule_type LONGTEXT NOT NULL,
    target_count BIGINT NOT NULL,
    interval_days BIGINT NOT NULL,
    weekdays_mask BIGINT NOT NULL,
    effective_from_epoch_day BIGINT NOT NULL,
    effective_to_epoch_day BIGINT,
    FOREIGN KEY (habit_id) REFERENCES habits(id) ON DELETE CASCADE,
    INDEX by_habit_start (habit_id, effective_from_epoch_day)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

CREATE TABLE IF NOT EXISTS focus_presets (
    id VARCHAR(64) PRIMARY KEY,
    mode LONGTEXT NOT NULL,
    minutes BIGINT NOT NULL,
    rest BIGINT NOT NULL,
    longRest BIGINT NOT NULL,
    autoNext BIGINT NOT NULL,
    fullOnly BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS focus_sessions (
    id VARCHAR(64) PRIMARY KEY,
    mode LONGTEXT NOT NULL,
    label LONGTEXT NOT NULL,
    seconds BIGINT NOT NULL,
    ended BIGINT NOT NULL
);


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

CREATE TABLE email_events (
    event_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    identifier TEXT NOT NULL UNIQUE,
    data JSONB NOT NULL,
    event_date TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('READY', 'COMPLETED', 'FAILED')),
    attempt_count INTEGER DEFAULT 0 NOT NULL CHECK (attempt_count >= 0)
);

CREATE TABLE email_events_tags (
    event_id BIGINT NOT NULL REFERENCES email_events (event_id) ON DELETE CASCADE,
    tag TEXT NOT NULL,
    PRIMARY KEY (event_id, tag)
);

CREATE TABLE email_events_logs (
    log_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id BIGINT NOT NULL REFERENCES email_events (event_id) ON DELETE CASCADE,
    logged_at TIMESTAMP WITH TIME ZONE NOT NULL,
    level VARCHAR(8) NOT NULL CHECK (level IN ('INFO', 'WARN', 'ERROR')),
    message TEXT NOT NULL
);

CREATE INDEX idx_email_events_logs_event_id_log_id ON email_events_logs (event_id, log_id);

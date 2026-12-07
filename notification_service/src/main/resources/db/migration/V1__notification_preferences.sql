CREATE TABLE notification_preferences (
    user_id BIGINT PRIMARY KEY,
    job_alerts_visible BOOLEAN NOT NULL DEFAULT TRUE
);

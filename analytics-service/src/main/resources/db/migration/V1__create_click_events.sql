CREATE TABLE IF NOT EXISTS click_events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    short_code VARCHAR(10) NOT NULL,
    clicked_at TIMESTAMP(3) NOT NULL,
    client_ip VARCHAR(45) NULL,
    user_agent VARCHAR(512) NULL,
    referrer VARCHAR(2048) NULL,
    INDEX idx_short_code (short_code),
    INDEX idx_clicked_at (clicked_at)
);

CREATE TABLE IF NOT EXISTS url_mappings (
    id BIGINT NOT NULL PRIMARY KEY,
    short_code VARCHAR(10) NOT NULL,
    long_url TEXT NOT NULL,
    created_at TIMESTAMP(3) NOT NULL,
    expires_at TIMESTAMP(3) NULL,
    owner_id VARCHAR(64) NULL,
    UNIQUE KEY uk_short_code (short_code),
    INDEX idx_short_code (short_code)
);

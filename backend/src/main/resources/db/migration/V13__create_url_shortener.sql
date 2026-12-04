CREATE TABLE short_urls (
    id UUID PRIMARY KEY,
    original_url VARCHAR(4096) NOT NULL,
    short_code VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE,
    is_active BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_short_urls_code UNIQUE (short_code)
);

CREATE TABLE click_events (
    id UUID PRIMARY KEY,
    short_url_id UUID NOT NULL REFERENCES short_urls(id),
    clicked_at TIMESTAMP WITH TIME ZONE NOT NULL,
    referrer VARCHAR(2048),
    device_type VARCHAR(64),
    browser VARCHAR(64),
    operating_system VARCHAR(64),
    country_code VARCHAR(2)
);

CREATE INDEX idx_short_urls_active ON short_urls(is_active);
CREATE INDEX idx_click_events_url ON click_events(short_url_id);

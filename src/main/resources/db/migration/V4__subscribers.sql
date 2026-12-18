CREATE TABLE subscribers (
    id VARCHAR(255) PRIMARY KEY,
    recipient_id VARCHAR(255) NOT NULL,
    vk_user_id VARCHAR(64) NOT NULL,
    nick VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX subscribers_recipient_vk_user_idx
    ON subscribers (recipient_id, vk_user_id);

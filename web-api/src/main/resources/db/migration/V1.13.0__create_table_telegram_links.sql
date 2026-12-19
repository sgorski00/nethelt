CREATE TABLE telegram_links (
    id bigserial primary key,
    user_id bigint NOT NULL UNIQUE references users(id) ON DELETE CASCADE,
    chat_id bigint UNIQUE,
    link_token_hash varchar(64) UNIQUE,
    link_token_expires_at timestamp(6) with time zone,
    linked_at timestamp(6) with time zone
);

INSERT INTO notification_enabled_channels (preference_id, channel)
SELECT id, 'TELEGRAM'
FROM notification_preferences
ON CONFLICT (preference_id, channel) DO NOTHING;

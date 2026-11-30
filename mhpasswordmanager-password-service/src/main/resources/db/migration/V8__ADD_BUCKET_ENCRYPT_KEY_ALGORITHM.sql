ALTER TABLE users_buckets
    ADD COLUMN encrypt_key_algorithm VARCHAR(50) NOT NULL DEFAULT 'AES-256-GCM';

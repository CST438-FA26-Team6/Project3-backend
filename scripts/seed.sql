INSERT INTO users (id, username, email, password_hash, role)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'demo',
    'demo@example.com',
    '$2y$10$7X2uIKaiklHc4LOGLtjWFeRNLYR9kZgJR27Evs6QzZuHKDb/k6/ZG',
    'USER'
)
ON CONFLICT (email) DO UPDATE SET
    username = EXCLUDED.username,
    password_hash = EXCLUDED.password_hash,
    role = EXCLUDED.role;

-- Local-only administrator account for testing admin screens and endpoints.
-- This seed file is intended for the local Docker database only. Do not run
-- it against Render, Supabase, or another hosted database.
INSERT INTO users (id, username, email, password_hash, role)
VALUES (
    '00000000-0000-0000-0000-000000000002',
    'admin-demo',
    'admin-demo@example.com',
    '$2y$10$V2sZxSDZBEbqWyHTJKLKQ.mQ4QLBpOqZg5e4DSW5OPnzASbNMsZiO',
    'ADMIN'
)
ON CONFLICT (email) DO UPDATE SET
    username = EXCLUDED.username,
    password_hash = EXCLUDED.password_hash,
    role = EXCLUDED.role;

INSERT INTO titles (title, media_type, total_episodes_chapters)
SELECT seed.title, seed.media_type, seed.total
FROM (
    VALUES
        ('Attack on Titan', 'MANGA', 139),
        ('Cowboy Bebop', 'ANIME', 26),
        ('Death Note', 'ANIME', 37),
        ('Death Note', 'MANGA', 108),
        ('Demon Slayer: Kimetsu no Yaiba', 'MANGA', 205),
        ('Fullmetal Alchemist', 'MANGA', 116),
        ('Fullmetal Alchemist: Brotherhood', 'ANIME', 64),
        ('Hunter x Hunter', 'ANIME', 148),
        ('Naruto', 'ANIME', 220),
        ('Neon Genesis Evangelion', 'ANIME', 26),
        ('Samurai Champloo', 'ANIME', 26),
        ('Steins;Gate', 'ANIME', 24)
) AS seed(title, media_type, total)
WHERE NOT EXISTS (
    SELECT 1
    FROM titles existing
    WHERE LOWER(existing.title) = LOWER(seed.title)
      AND existing.media_type = seed.media_type
);

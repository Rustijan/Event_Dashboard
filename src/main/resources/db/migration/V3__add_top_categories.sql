-- V3: categories shown in the top category bar.
-- Skips any category that already exists (for example, one created by hand).

INSERT INTO categories (name)
SELECT v.name
FROM (VALUES ('Conferences'), ('Exhibitions'), ('Forums'), ('Offline'),
             ('Online'), ('Blog'), ('Catering'), ('Venue Directory')) AS v(name)
WHERE NOT EXISTS (SELECT 1 FROM categories c WHERE LOWER(c.name) = LOWER(v.name));

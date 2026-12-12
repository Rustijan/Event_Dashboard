-- Adds the categories shown in the top category bar.
-- Safe to run more than once: a category that already exists is skipped.
-- Run after schema.sql and data.sql, for example:
--   psql -U eventhub_user -d eventhub -f database/add-top-categories.sql

INSERT INTO categories (name)
SELECT v.name
FROM (VALUES ('Conferences'), ('Exhibitions'), ('Forums'), ('Offline'),
             ('Online'), ('Blog'), ('Catering'), ('Venue Directory')) AS v(name)
WHERE NOT EXISTS (SELECT 1 FROM categories c WHERE LOWER(c.name) = LOWER(v.name));

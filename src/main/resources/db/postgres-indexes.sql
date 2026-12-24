CREATE UNIQUE INDEX IF NOT EXISTS uk_users_lower_email ON users (lower(email));

CREATE UNIQUE INDEX IF NOT EXISTS uk_categories_lower_name ON categories (lower(name));

CREATE UNIQUE INDEX IF NOT EXISTS uk_tags_lower_name ON tags (lower(name));

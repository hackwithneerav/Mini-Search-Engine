-- Mini Search Engine : database schema (SQLite)
-- These tables are created automatically by DatabaseManager.java

PRAGMA foreign_keys = ON;

-- Documents that have been indexed
CREATE TABLE IF NOT EXISTS documents (
    doc_id      INTEGER PRIMARY KEY,
    title       TEXT    NOT NULL,
    file_path   TEXT    NOT NULL,
    word_count  INTEGER NOT NULL,
    indexed_at  TEXT    DEFAULT (datetime('now','localtime'))
);

-- Inverted index: which word occurs in which document, and how many times
CREATE TABLE IF NOT EXISTS inverted_index (
    term       TEXT    NOT NULL,
    doc_id     INTEGER NOT NULL,
    frequency  INTEGER NOT NULL,
    PRIMARY KEY (term, doc_id),
    FOREIGN KEY (doc_id) REFERENCES documents(doc_id)
);

-- Every search made by the user
CREATE TABLE IF NOT EXISTS search_history (
    search_id     INTEGER PRIMARY KEY AUTOINCREMENT,
    query_text    TEXT    NOT NULL,
    result_count  INTEGER NOT NULL,
    searched_at   TEXT    DEFAULT (datetime('now','localtime'))
);

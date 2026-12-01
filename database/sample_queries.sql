-- Mini Search Engine : useful SQL queries (run them in DB Browser for SQLite)

-- 1. List all indexed documents
SELECT doc_id, title, word_count FROM documents ORDER BY doc_id;

-- 2. In which documents does a word occur? (inverted index lookup)
SELECT d.title, i.frequency
FROM inverted_index i
JOIN documents d ON d.doc_id = i.doc_id
WHERE i.term = 'solar'
ORDER BY i.frequency DESC;

-- 3. Number of unique indexed words
SELECT COUNT(DISTINCT term) AS unique_words FROM inverted_index;

-- 4. Five most frequent words in all documents
SELECT term, SUM(frequency) AS total
FROM inverted_index
GROUP BY term
ORDER BY total DESC
LIMIT 5;

-- 5. Last 10 searches
SELECT query_text, result_count, searched_at
FROM search_history
ORDER BY search_id DESC
LIMIT 10;

-- 6. Most searched queries
SELECT query_text, COUNT(*) AS times
FROM search_history
GROUP BY query_text
ORDER BY times DESC, query_text;

-- 7. Clear the search history
DELETE FROM search_history;

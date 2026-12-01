import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Handles all database work using JDBC and SQLite.
 * The database file (searchengine.db) is created automatically in the project folder.
 * It stores the indexed documents, the inverted index and the search history.
 * If the SQLite driver is missing, connect() returns false and the application
 * still works without the database.
 */
public class DatabaseManager {

    private static final String DB_URL = "jdbc:sqlite:searchengine.db";

    private static final String CREATE_DOCUMENTS =
            "CREATE TABLE IF NOT EXISTS documents ("
            + "doc_id INTEGER PRIMARY KEY, "
            + "title TEXT NOT NULL, "
            + "file_path TEXT NOT NULL, "
            + "word_count INTEGER NOT NULL, "
            + "indexed_at TEXT DEFAULT (datetime('now','localtime')))";

    private static final String CREATE_INDEX_TABLE =
            "CREATE TABLE IF NOT EXISTS inverted_index ("
            + "term TEXT NOT NULL, "
            + "doc_id INTEGER NOT NULL, "
            + "frequency INTEGER NOT NULL, "
            + "PRIMARY KEY (term, doc_id), "
            + "FOREIGN KEY (doc_id) REFERENCES documents(doc_id))";

    private static final String CREATE_HISTORY =
            "CREATE TABLE IF NOT EXISTS search_history ("
            + "search_id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "query_text TEXT NOT NULL, "
            + "result_count INTEGER NOT NULL, "
            + "searched_at TEXT DEFAULT (datetime('now','localtime')))";

    private static final String DELETE_INDEX = "DELETE FROM inverted_index";
    private static final String DELETE_DOCUMENTS = "DELETE FROM documents";
    private static final String INSERT_DOCUMENT =
            "INSERT INTO documents (doc_id, title, file_path, word_count) VALUES (?, ?, ?, ?)";
    private static final String INSERT_TERM =
            "INSERT INTO inverted_index (term, doc_id, frequency) VALUES (?, ?, ?)";
    private static final String INSERT_SEARCH =
            "INSERT INTO search_history (query_text, result_count) VALUES (?, ?)";
    private static final String SELECT_RECENT =
            "SELECT query_text FROM search_history GROUP BY query_text "
            + "ORDER BY MAX(search_id) DESC LIMIT ?";
    private static final String SELECT_HISTORY =
            "SELECT query_text, result_count, searched_at FROM search_history "
            + "ORDER BY search_id DESC LIMIT ?";
    private static final String SELECT_TOP =
            "SELECT query_text, COUNT(*) AS times FROM search_history "
            + "GROUP BY query_text ORDER BY times DESC, query_text LIMIT ?";
    private static final String COUNT_DOCUMENTS = "SELECT COUNT(*) FROM documents";
    private static final String COUNT_TERMS = "SELECT COUNT(DISTINCT term) FROM inverted_index";
    private static final String COUNT_SEARCHES = "SELECT COUNT(*) FROM search_history";
    private static final String DELETE_HISTORY = "DELETE FROM search_history";

    private Connection connection;
    private String lastError = "";

    /** Opens the database and creates the tables if they do not exist. */
    public boolean connect() {
        try {
            connection = DriverManager.getConnection(DB_URL);
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                st.executeUpdate(CREATE_DOCUMENTS);
                st.executeUpdate(CREATE_INDEX_TABLE);
                st.executeUpdate(CREATE_HISTORY);
            }
            return true;
        } catch (SQLException | RuntimeException | LinkageError e) {
            lastError = e.getMessage();
            connection = null;
            return false;
        }
    }

    public boolean isConnected() { return connection != null; }

    public String getLastError() { return lastError; }

    public void close() {
        try {
            if (connection != null) connection.close();
        } catch (SQLException ignored) { }
        connection = null;
    }

    /** Replaces the stored documents and inverted index with the current ones (one transaction). */
    public boolean saveIndex(List<Document> documents, Map<String, Map<Integer, Integer>> index) {
        if (!isConnected()) return false;
        try {
            connection.setAutoCommit(false);
            try (Statement st = connection.createStatement()) {
                st.executeUpdate(DELETE_INDEX);
                st.executeUpdate(DELETE_DOCUMENTS);
            }
            try (PreparedStatement ps = connection.prepareStatement(INSERT_DOCUMENT)) {
                for (Document d : documents) {
                    ps.setInt(1, d.getId());
                    ps.setString(2, d.getTitle());
                    ps.setString(3, d.getFile().getPath());
                    ps.setInt(4, d.getWordCount());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = connection.prepareStatement(INSERT_TERM)) {
                for (Map.Entry<String, Map<Integer, Integer>> word : index.entrySet()) {
                    for (Map.Entry<Integer, Integer> posting : word.getValue().entrySet()) {
                        ps.setString(1, word.getKey());
                        ps.setInt(2, posting.getKey());
                        ps.setInt(3, posting.getValue());
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            }
            connection.commit();
            return true;
        } catch (SQLException e) {
            lastError = e.getMessage();
            try { connection.rollback(); } catch (SQLException ignored) { }
            return false;
        } finally {
            try { connection.setAutoCommit(true); } catch (SQLException ignored) { }
        }
    }

    /** Saves one search (query text and number of results) in the history table. */
    public void logSearch(String query, int resultCount) {
        if (!isConnected()) return;
        try (PreparedStatement ps = connection.prepareStatement(INSERT_SEARCH)) {
            ps.setString(1, query);
            ps.setInt(2, resultCount);
            ps.executeUpdate();
        } catch (SQLException e) {
            lastError = e.getMessage();
        }
    }

    /** Most recent distinct queries, newest first. */
    public List<String> getRecentSearches(int limit) {
        List<String> list = new ArrayList<>();
        for (String[] row : queryRows(SELECT_RECENT, limit, 1)) list.add(row[0]);
        return list;
    }

    /** Last searches as rows of {query, number of results, time}. */
    public List<String[]> getHistoryRows(int limit) {
        return queryRows(SELECT_HISTORY, limit, 3);
    }

    /** Most searched queries as rows of {query, times searched}. */
    public List<String[]> getTopSearches(int limit) {
        return queryRows(SELECT_TOP, limit, 2);
    }

    /** Runs a SELECT that takes one LIMIT parameter and returns the given number of columns per row. */
    private List<String[]> queryRows(String sql, int limit, int columns) {
        List<String[]> rows = new ArrayList<>();
        if (!isConnected()) return rows;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String[] row = new String[columns];
                    for (int c = 0; c < columns; c++) row[c] = rs.getString(c + 1);
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            lastError = e.getMessage();
        }
        return rows;
    }

    /** Returns {stored documents, unique indexed words, total searches}. */
    public int[] getStats() {
        return new int[]{scalar(COUNT_DOCUMENTS), scalar(COUNT_TERMS), scalar(COUNT_SEARCHES)};
    }

    private int scalar(String sql) {
        if (!isConnected()) return 0;
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            lastError = e.getMessage();
            return 0;
        }
    }

    /** Deletes all rows of the search history table. */
    public void clearHistory() {
        if (!isConnected()) return;
        try (Statement st = connection.createStatement()) {
            st.executeUpdate(DELETE_HISTORY);
        } catch (SQLException e) {
            lastError = e.getMessage();
        }
    }
}

import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Swing based graphical interface of the Mini Search Engine. */
public class SearchGUI extends JFrame {

    private static final Color PRIMARY = new Color(37, 99, 235);
    private static final Color DARK = new Color(30, 41, 59);
    private static final Color BG = new Color(238, 242, 249);

    private final Indexer indexer = new Indexer();
    private final LinkedList<String> history = new LinkedList<>();

    private final JTextField searchField = new JTextField();
    private final JButton searchButton = new JButton("Search");
    private final JButton folderButton = new JButton("Load Folder");
    private final JButton clearButton = new JButton("Clear");
    private final JComboBox<String> historyBox = new JComboBox<>();
    private final JButton historyButton = new JButton("History");
    private final JLabel dbStatus = new JLabel(" ");
    private final DatabaseManager db = new DatabaseManager();
    private final DefaultListModel<SearchResult> listModel = new DefaultListModel<>();
    private final JList<SearchResult> resultList = new JList<>(listModel);
    private final JEditorPane viewer = new JEditorPane("text/html", "");
    private final JButton openButton = new JButton("Open File");
    private final JLabel statusBar = new JLabel(" ");
    private final JLabel resultsHeader = new JLabel("Results");
    private boolean updatingHistory = false;
    private List<String> currentTerms = new java.util.ArrayList<>();

    public SearchGUI() {
        super("Mini Search Engine");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 650);
        setMinimumSize(new Dimension(800, 500));
        setLocationRelativeTo(null);
        buildUI();
        wireEvents();
        showWelcome();
        connectDatabase();
        loadDefaultFolder();
    }

    // ------------------------------------------------------------------ UI
    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        setContentPane(root);

        // Header
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setBackground(DARK);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel("\uD83D\uDD0D  Mini Search Engine");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Search your text documents using an inverted index and TF-IDF ranking");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        sub.setForeground(new Color(180, 195, 220));
        header.add(title);
        header.add(sub);

        // Search bar
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 16));
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 210, 225)), new EmptyBorder(6, 10, 6, 10)));
        styleButton(searchButton, PRIMARY, Color.WHITE);
        styleButton(folderButton, Color.WHITE, DARK);
        styleButton(clearButton, Color.WHITE, DARK);
        styleButton(historyButton, Color.WHITE, DARK);
        historyBox.setPrototypeDisplayValue("Recent searches        ");
        historyBox.addItem("Recent searches");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(searchButton);
        buttons.add(clearButton);
        buttons.add(historyBox);
        buttons.add(historyButton);
        buttons.add(folderButton);

        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(14, 20, 8, 20));
        bar.add(searchField, BorderLayout.CENTER);
        bar.add(buttons, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout());
        top.add(header, BorderLayout.NORTH);
        top.add(bar, BorderLayout.CENTER);
        top.setBackground(BG);
        root.add(top, BorderLayout.NORTH);

        // Results list (left)
        resultList.setCellRenderer(new ResultRenderer());
        resultList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsHeader.setFont(new Font("SansSerif", Font.BOLD, 14));
        resultsHeader.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel left = new JPanel(new BorderLayout());
        left.add(resultsHeader, BorderLayout.NORTH);
        left.add(new JScrollPane(resultList), BorderLayout.CENTER);

        // Document viewer (right)
        viewer.setEditable(false);
        styleButton(openButton, PRIMARY, Color.WHITE);
        openButton.setEnabled(false);
        JPanel openPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        openPanel.add(openButton);
        JPanel right = new JPanel(new BorderLayout());
        right.add(new JScrollPane(viewer), BorderLayout.CENTER);
        right.add(openPanel, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(380);
        split.setBorder(new EmptyBorder(0, 20, 0, 20));
        split.setOpaque(false);
        root.add(split, BorderLayout.CENTER);

        // Status bar
        statusBar.setFont(new Font("SansSerif", Font.PLAIN, 12));
        dbStatus.setFont(new Font("SansSerif", Font.BOLD, 12));
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setOpaque(false);
        statusPanel.setBorder(new EmptyBorder(8, 20, 8, 20));
        statusPanel.add(statusBar, BorderLayout.CENTER);
        statusPanel.add(dbStatus, BorderLayout.EAST);
        root.add(statusPanel, BorderLayout.SOUTH);
    }

    private void styleButton(JButton b, Color bg, Color fg) {
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 210, 225)), new EmptyBorder(8, 16, 8, 16)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
    }

    // -------------------------------------------------------------- events
    private void wireEvents() {
        searchButton.addActionListener(e -> doSearch());
        searchField.addKeyListener(new KeyAdapter() {       //Pressing Enter in the search field
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) doSearch();
            }
        });
        clearButton.addActionListener(e -> {
            searchField.setText("");
            listModel.clear();
            resultsHeader.setText("Results");
            openButton.setEnabled(false);
            showWelcome();
            setStatus("Cleared.");
        });
        folderButton.addActionListener(e -> chooseFolder());
        historyBox.addActionListener(e -> {         //Search history dropdown
            int i = historyBox.getSelectedIndex();
            if (!updatingHistory && i > 0) {
                searchField.setText((String) historyBox.getSelectedItem());
                doSearch();
            }
        });
        resultList.addListSelectionListener(e -> {      //Selecting a search result
            if (!e.getValueIsAdjusting()) showSelected();
        });
        openButton.addActionListener(e -> openSelectedFile());
        historyButton.addActionListener(e -> showHistoryDialog());
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { db.close(); }
        });
    }

    private void loadDefaultFolder() {
        File def = new File("documents");
        if (def.isDirectory()) loadFolder(def);
        else setStatus("No 'documents' folder found. Click 'Load Folder' to choose one.");
    }

    private void chooseFolder() {
        JFileChooser fc = new JFileChooser(new File("."));
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setDialogTitle("Choose a folder containing .txt files");
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) loadFolder(fc.getSelectedFile());
    }

    private void loadFolder(File folder) {      //connects your GUI with the Indexer and DatabaseManager classes
        try {
            int n = indexer.loadFolder(folder);     //Load and index the folder
            listModel.clear();      //Reset the previous results
            resultsHeader.setText("Results");
            showWelcome();
            if (n == 0) {       //if no text files found
                setStatus("No .txt files found in: " + folder.getName());
                JOptionPane.showMessageDialog(this, "That folder has no .txt files.",
                        "Nothing to index", JOptionPane.WARNING_MESSAGE);
            } else {
                boolean saved = db.isConnected()        //save the index to SQLite
                        && db.saveIndex(indexer.getDocuments(), indexer.getInvertedIndex());
                setStatus("Indexed " + n + " documents  |  " + indexer.getVocabularySize()
                        + " unique words  |  Folder: " + folder.getName()
                        + (saved ? "  |  Index saved to database" : ""));
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not read folder:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doSearch() {
        String query = searchField.getText().trim();    //trim spaces remove
        if (query.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please type something to search for.",
                    "Empty query", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (indexer.getDocumentCount() == 0) {      //if docs are loaded in index
            JOptionPane.showMessageDialog(this, "No documents are loaded. Click 'Load Folder' first.",
                    "No documents", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long start = System.nanoTime();     //measures search time in ns, high resolution timing
        List<SearchResult> results = indexer.search(query);     //from indexer class
        double ms = (System.nanoTime() - start) / 1_000_000.0;
        currentTerms = indexer.queryTerms(query);
        db.logSearch(query, results.size());
        addToHistory(query);

        listModel.clear();      //Displaying the search results
        for (SearchResult r : results) listModel.addElement(r);

        if (results.isEmpty()) {
            resultsHeader.setText("Results (0)");
            openButton.setEnabled(false);
            viewer.setText(wrap("<h2 style='color:#1e293b'>No results found</h2>"
                    + "<p>Nothing matched <b>" + escape(query) + "</b>.</p>"        //converts special HTML characters into safe HTML entities.
                    + "<p>Try different or fewer keywords.</p>"));
            setStatus("0 results for \"" + query + "\"");
        } else {        //shows no. of results, selects first result
            resultsHeader.setText("Results (" + results.size() + ")");
            resultList.setSelectedIndex(0);
            setStatus(String.format("%d result(s) for \"%s\" in %.2f ms  |  %d documents searched",
                    results.size(), query, ms, indexer.getDocumentCount()));        //displays searched query, time
        }
    }

    //search history methods

    private void addToHistory(String q) {       
        history.remove(q);      //removes existing occurence    
        history.addFirst(q);
        while (history.size() > 8) history.removeLast();
        refreshHistoryBox();
    }

    private void refreshHistoryBox() {      //refresh drop down list
        updatingHistory = true;
        historyBox.removeAllItems();
        historyBox.addItem("Recent searches");
        for (String h : history) historyBox.addItem(h);
        historyBox.setSelectedIndex(0);
        updatingHistory = false;
    }

    /** Connects to the SQLite database and loads the saved search history. */
    private void connectDatabase() {
        if (db.connect()) {
            dbStatus.setText("Database: connected");
            history.addAll(db.getRecentSearches(8));
            refreshHistoryBox();
        } else {
            dbStatus.setText("Database: not connected");
        }
    }

    /** Shows the saved searches and statistics read from the database. */
    private void showHistoryDialog() {
        if (!db.isConnected()) {
            JOptionPane.showMessageDialog(this,
                    "The database is not connected.\nPut the sqlite-jdbc jar file in the 'lib' folder "
                    + "and restart the program (see README.txt).\n\nDetails: " + db.getLastError(),
                    "Database not connected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        //creating history table
        DefaultTableModel model = new DefaultTableModel(new String[]{"Search query", "Results", "Time"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        for (String[] row : db.getHistoryRows(20)) model.addRow(row);
        JScrollPane scroll = new JScrollPane(new JTable(model));
        scroll.setPreferredSize(new Dimension(480, 240));

        int[] stats = db.getStats();
        StringBuilder top = new StringBuilder();
        for (String[] t : db.getTopSearches(3)) top.append(t[0]).append(" (").append(t[1]).append("x)   ");
        JLabel info = new JLabel("<html>Documents stored: <b>" + stats[0] + "</b> &nbsp;|&nbsp; Indexed words: <b>"
                + stats[1] + "</b> &nbsp;|&nbsp; Total searches: <b>" + stats[2]
                + "</b><br>Most searched: " + escape(top.toString()) + "</html>");
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(info, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);

        Object[] options = {"Close", "Clear History"};
        int choice = JOptionPane.showOptionDialog(this, panel, "Search History (from database)",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (choice == 1) {
            db.clearHistory();
            history.clear();
            refreshHistoryBox();
            setStatus("Search history cleared from the database.");
        }
    }

    private void showSelected() {       //displaying selected document
        SearchResult r = resultList.getSelectedValue();
        if (r == null) return;
        Document d = r.getDocument();
        String body = highlight(d.getContent());
        viewer.setText(wrap("<h2 style='color:#1e293b'>" + escape(d.getTitle()) + "</h2>"
                + "<p style='color:#64748b'>" + d.getWordCount() + " words &nbsp;|&nbsp; relevance score "
                + String.format("%.2f", r.getScore()) + " &nbsp;|&nbsp; matched "
                + r.getMatchedTerms() + " of " + currentTerms.size() + " search word(s)</p><hr>"
                + "<p>" + body + "</p>"));
        viewer.setCaretPosition(0);
        openButton.setEnabled(true);
    }

    private void openSelectedFile() {
        SearchResult r = resultList.getSelectedValue();
        if (r == null) return;
        try {
            Desktop.getDesktop().open(r.getDocument().getFile());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not open file:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showWelcome() {
        viewer.setText(wrap("<h2 style='color:#1e293b'>Welcome</h2>"
                + "<p>Type one or more keywords above and press <b>Enter</b> or click <b>Search</b>.</p>"
                + "<p>Documents are ranked by relevance. Select a result to read it with your "
                + "search words <span style='background:#fde047'>highlighted</span>.</p>"));
    }

    private void setStatus(String s) { statusBar.setText(s); }

    // ------------------------------------------------------------- helpers
    private static String wrap(String html) {
        return "<html><body style='font-family:SansSerif; font-size:13px; margin:12px'>" + html + "</body></html>";
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Converts text to HTML and highlights every word matching the search terms. */
    private String highlight(String text) {
        StringBuilder out = new StringBuilder();
        Matcher m = Pattern.compile("[\\p{L}\\p{N}]+").matcher(text);
        int last = 0;
        while (m.find()) {
            out.append(escape(text.substring(last, m.start())).replace("\n", "<br>"));
            String word = m.group();
            if (currentTerms.contains(Indexer.normalise(word.toLowerCase()))) {
                out.append("<span style='background:#fde047'><b>").append(escape(word)).append("</b></span>");
            } else {
                out.append(escape(word));
            }
            last = m.end();
        }
        out.append(escape(text.substring(last)).replace("\n", "<br>"));
        return out.toString();
    }

    /** Draws each search result as a small card. */
    private class ResultRenderer extends JPanel implements ListCellRenderer<SearchResult> {
        private final JLabel label = new JLabel();

        ResultRenderer() {
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(8, 10, 8, 10));
            add(label, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends SearchResult> list, SearchResult r,       //displays the document title, a short snippet and its relevance score
                                                      int index, boolean selected, boolean focus) {
            String snip = escape(r.getSnippet());
            label.setText("<html><div style='width:300px'><b style='font-size:13px'>" + escape(r.getDocument().getTitle())
                    + "</b><br><span style='color:#64748b'>" + snip + "</span><br>"
                    + "<span style='color:#2563eb'>Score: " + String.format("%.2f", r.getScore()) + "</span></div></html>");
            setBackground(selected ? new Color(219, 234, 254) : Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                    new EmptyBorder(8, 10, 8, 10)));
            return this;
        }
    }
}

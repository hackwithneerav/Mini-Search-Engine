import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/**
 * Core of the mini search engine.
 * Builds an inverted index (word -> {document -> frequency}) and ranks
 * documents for a query using the TF-IDF scoring technique.
 */
public class Indexer {

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "a", "an", "the", "is", "are", "was", "were", "be", "been", "of", "to", "in",
            "on", "at", "for", "and", "or", "but", "with", "as", "by", "it", "its", "this",
            "that", "from", "has", "have", "had", "can", "will", "than", "then", "so"));

    private final List<Document> documents = new ArrayList<>();
    // word -> (document id -> number of times the word occurs in that document)
    private final Map<String, Map<Integer, Integer>> invertedIndex = new HashMap<>();

    /** Splits text into lower-case word tokens (letters and digits only). */
    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (char c : text.toLowerCase().toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
            } else if (sb.length() > 0) {
                tokens.add(sb.toString());
                sb.setLength(0);
            }
        }
        if (sb.length() > 0) tokens.add(sb.toString());
        return tokens;
    }

    /** Light normalisation so that "engines" matches "engine". */
    public static String normalise(String word) {
        if (word.length() > 4 && word.endsWith("ies")) return word.substring(0, word.length() - 3) + "y";
        if (word.length() > 3 && word.endsWith("s") && !word.endsWith("ss")) return word.substring(0, word.length() - 1);
        return word;
    }

    private static boolean isStopWord(String w) { return STOP_WORDS.contains(w); }

    /** Clears the old index and indexes every .txt file in the given folder. */
    public int loadFolder(File folder) throws IOException {
        documents.clear();
        invertedIndex.clear();
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".txt"));
        if (files == null) return 0;
        Arrays.sort(files);
        for (File f : files) {
            String content = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            addDocument(new Document(documents.size(), f, content));
        }
        return documents.size();
    }

    private void addDocument(Document doc) {
        documents.add(doc);
        List<String> tokens = tokenize(doc.getContent());
        doc.setWordCount(tokens.size());
        for (String t : tokens) {
            if (isStopWord(t)) continue;
            String term = normalise(t);
            invertedIndex.computeIfAbsent(term, k -> new HashMap<>()).merge(doc.getId(), 1, Integer::sum);
        }
    }

    public int getDocumentCount() { return documents.size(); }
    public int getVocabularySize() { return invertedIndex.size(); }
    public List<Document> getDocuments() { return Collections.unmodifiableList(documents); }
    public Map<String, Map<Integer, Integer>> getInvertedIndex() { return Collections.unmodifiableMap(invertedIndex); }

    /** Returns the normalised, stop-word-free search terms of a query. */
    public List<String> queryTerms(String query) {
        List<String> terms = new ArrayList<>();
        for (String t : tokenize(query)) {
            if (!isStopWord(t)) {
                String n = normalise(t);
                if (!terms.contains(n)) terms.add(n);
            }
        }
        return terms;
    }

    /** Searches the index and returns results ranked by TF-IDF score (best first). */
    public List<SearchResult> search(String query) {
        List<String> terms = queryTerms(query);
        Map<Integer, Double> scores = new HashMap<>();
        Map<Integer, Integer> matched = new HashMap<>();
        int n = documents.size();

        for (String term : terms) {
            Map<Integer, Integer> postings = invertedIndex.get(term);
            if (postings == null) continue;
            double idf = Math.log(1.0 + (double) n / postings.size());
            for (Map.Entry<Integer, Integer> e : postings.entrySet()) {
                Document d = documents.get(e.getKey());
                double tf = (double) e.getValue() / Math.max(1, d.getWordCount());
                scores.merge(e.getKey(), tf * idf * 100.0, Double::sum);
                matched.merge(e.getKey(), 1, Integer::sum);
            }
        }

        List<SearchResult> results = new ArrayList<>();
        for (Map.Entry<Integer, Double> e : scores.entrySet()) {
            Document d = documents.get(e.getKey());
            int m = matched.get(e.getKey());
            // Documents containing ALL query words are boosted.
            double finalScore = e.getValue() * (1.0 + (double) m / terms.size());
            results.add(new SearchResult(d, finalScore, buildSnippet(d.getContent(), terms), m));
        }
        Collections.sort(results);
        return results;
    }

    /** Takes a short piece of text around the first matching word. */
    private String buildSnippet(String content, List<String> terms) {
        String flat = content.replaceAll("\\s+", " ").trim();
        String lower = flat.toLowerCase();
        int pos = -1;
        for (String t : terms) {
            int p = lower.indexOf(t);
            if (p >= 0 && (pos < 0 || p < pos)) pos = p;
        }
        if (pos < 0) pos = 0;
        int start = Math.max(0, pos - 50);
        int end = Math.min(flat.length(), start + 170);
        String s = flat.substring(start, end);
        return (start > 0 ? "..." : "") + s + (end < flat.length() ? "..." : "");
    }
}

/** One ranked search hit: the document, its relevance score and a text snippet. */
public class SearchResult implements Comparable<SearchResult> {
    private final Document document;
    private final double score;
    private final String snippet;
    private final int matchedTerms;

    public SearchResult(Document document, double score, String snippet, int matchedTerms) {
        this.document = document;
        this.score = score;
        this.snippet = snippet;
        this.matchedTerms = matchedTerms;
    }

    public Document getDocument() { return document; }
    public double getScore() { return score; }
    public String getSnippet() { return snippet; }
    public int getMatchedTerms() { return matchedTerms; }

    /** Higher score first. */
    @Override
    public int compareTo(SearchResult other) {
        return Double.compare(other.score, this.score);
    }
}

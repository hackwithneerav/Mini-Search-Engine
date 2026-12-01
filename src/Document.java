import java.io.File;

/** Represents one text document loaded into the search engine. */
public class Document {
    private final int id;
    private final File file;
    private final String title;
    private final String content;
    private int wordCount;

    public Document(int id, File file, String content) {
        this.id = id;
        this.file = file;
        this.content = content;
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        this.title = (dot > 0 ? name.substring(0, dot) : name).replace('_', ' ');
    }

    public int getId() { return id; }
    public File getFile() { return file; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public int getWordCount() { return wordCount; }
    public void setWordCount(int wordCount) { this.wordCount = wordCount; }

    @Override
    public String toString() { return title; }
}

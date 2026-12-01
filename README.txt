
# Mini Search Engine

A Java-based desktop search application that searches text documents using an Inverted Index and ranks results using the TF-IDF (Term Frequency–Inverse Document Frequency) technique.

## Overview

Mini Search Engine allows users to load a folder containing `.txt` files, search for keywords, and view relevant documents ranked by their search scores.

The application uses Java Swing for its graphical interface, a HashMap-based inverted index for efficient searching, and SQLite for storing indexed data and search history.

## Features

- **Folder indexing:** Load a folder containing text files.
- **Inverted Index:** Maps words to the documents in which they appear.
- **TF-IDF ranking:** Ranks matching documents according to their relevance.
- **Stop-word removal:** Filters common words such as "the", "is", and "and".
- **Word normalization:** Handles basic word variations such as singular and plural forms.
- **Search history:** Keeps track of recent searches.
- **Document preview:** Displays document content and highlights matching keywords.
- **Open document:** Open a selected result from the application.
- **SQLite integration:** Stores document index information and search history.

## Technologies Used

| Technology | Purpose |
|---|---|
| Java | Core application logic |
| Java Swing | Graphical user interface |
| HashMap | Inverted index implementation |
| TF-IDF | Search result ranking |
| SQLite | Persistent data storage |
| JDBC | Java database connectivity |

## Project Structure

```text
MiniSearchEngine/
├── src/
│   ├── Main.java
│   ├── SearchGUI.java
│   ├── Indexer.java
│   ├── DatabaseManager.java
│   ├── Document.java
│   └── SearchResult.java
├── database/
│   ├── schema.sql
│   └── sample_queries.sql
├── documents/
├── lib/
├── README.md
└── .gitignore
```

## How to Run

### Prerequisites

- Java Development Kit (JDK) installed.
- SQLite JDBC driver available in the project's `lib` folder.
- Visual Studio Code or another Java IDE.

### Steps

1. Clone or download this repository.
2. Open the project folder in VS Code.
3. Make sure the SQLite JDBC driver is available and configured in the project.
4. Ensure the required `.txt` documents are present in the `documents` folder.
5. Run `Main.java`.
6. Use **Load Folder** to select a folder containing `.txt` files if required.
7. Enter a search query and click **Search**.

## Search Algorithm

The application uses an inverted index to map each term to the documents containing it.

The search ranking uses:

- **Term Frequency (TF):** Frequency of a term in a document, divided by the document's word count.
- **Inverse Document Frequency (IDF):** Gives greater weight to terms that occur in fewer documents.

The calculated TF-IDF scores are used to rank matching documents, with higher-scoring results displayed first.

## Screenshots

Application screenshots will be added here.

## Author

**Neerav**

GitHub: [hackwithneerav](https://github.com/hackwithneerav)


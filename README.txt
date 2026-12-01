MINI SEARCH ENGINE  -  Java Swing + SQLite
Author: Neerav Thukral (24BCAM038)

STEP 1 - ONE-TIME SETUP (DATABASE DRIVER)
  Download the SQLite JDBC driver (one .jar file) and put it in the "lib" folder:
  https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.36.0.3/sqlite-jdbc-3.36.0.3.jar
  (If the link does not work: search "sqlite-jdbc" on mvnrepository.com and
   download the jar of any version.)
  Without this file the search engine still works, but the database is "not connected".

STEP 2 - RUN
  Windows : double-click run.bat   (or run the 2 commands below)
  Mac/Linux: ./run.sh

  Manual commands (inside this folder):
      javac -d out src/*.java
      java -cp "out;lib/*" Main          (on Mac/Linux use  "out:lib/*"  )

  Needs JDK 8 or higher (check with:  javac -version)
  Run from THIS folder so the program finds the "documents" and "lib" folders.

DATABASE
  File       : searchengine.db  (created automatically on first run)
  Tables     : documents, inverted_index, search_history
  SQL scripts: database/schema.sql, database/sample_queries.sql
  What it does:
    - saves the indexed documents and the inverted index when a folder is loaded
    - saves every search in search_history
    - reloads "Recent searches" from the database when the program starts
    - History button shows the saved searches and statistics (Clear History available)
  To look inside the database use the free tool "DB Browser for SQLite"
  (sqlitebrowser.org): open searchengine.db and run the queries in sample_queries.sql.

FILES
  src/Main.java             - starts the application
  src/SearchGUI.java        - Swing graphical interface
  src/Indexer.java          - inverted index + TF-IDF ranking (core logic)
  src/DatabaseManager.java  - all JDBC / SQL code (SQLite)
  src/Document.java         - one loaded text file
  src/SearchResult.java     - one ranked result (score + snippet)
  documents/                - 10 sample .txt files to search
  database/                 - SQL scripts
  lib/                      - put the sqlite-jdbc jar here

TRY THESE SEARCHES
  search engine | java | solar electricity bill | engines | xyzabc
  Then click "History", close the program, run it again and check Recent searches.

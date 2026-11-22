package cafe.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

// This class reads and writes the text files of the app.
// Each row is saved as one line, and the parts of the row are split by a tab.
final class DataStore {
    // the folder where the files are saved
    private final Path dir;

    // make the data store and use the folder given
    DataStore(Path dir) {
        this.dir = dir;
    }

    // check if a file exists in the folder
    boolean exists(String fileName) {
        return Files.exists(dir.resolve(fileName));
    }

    // read a file and give back its rows
    // if the file is not there, it gives an empty list
    List<String[]> read(String fileName) throws IOException {
        List<String[]> rows = new ArrayList<>();
        Path file = dir.resolve(fileName);
        if (!Files.exists(file)) {
            return rows;
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            // skip the empty lines
            if (line.isEmpty()) {
                continue;
            }
            // split the line by tab, then fix the special characters
            String[] parts = line.split("\t", -1);
            for (int i = 0; i < parts.length; i++) {
                parts[i] = unescape(parts[i]);
            }
            rows.add(parts);
        }
        return rows;
    }

    // write all the rows to a file (the old content is replaced)
    void write(String fileName, List<String[]> rows) throws IOException {
        Files.createDirectories(dir);
        List<String> lines = new ArrayList<>();
        for (String[] row : rows) {
            // join the parts of the row with a tab
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < row.length; i++) {
                if (i > 0) {
                    sb.append('\t');
                }
                sb.append(escape(row[i]));
            }
            lines.add(sb.toString());
        }
        Path target = dir.resolve(fileName);
        Path temp = dir.resolve(fileName + ".tmp");
        // write to a temp file first, then replace the real file
        // so the real file is not broken if something goes wrong
        Files.write(temp, lines, StandardCharsets.UTF_8);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    // add one row at the end of a file (we use this for the system log)
    void append(String fileName, String[] row) throws IOException {
        Files.createDirectories(dir);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < row.length; i++) {
            if (i > 0) {
                sb.append('\t');
            }
            sb.append(escape(row[i]));
        }
        Files.write(dir.resolve(fileName), List.of(sb.toString()), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    // change the special characters (backslash, tab, new line) so they are safe to save
    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "");
    }

    // change the saved text back to the real characters
    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                // look at the next character to know what it means
                char next = s.charAt(++i);
                if (next == 't') {
                    sb.append('\t');
                } else if (next == 'n') {
                    sb.append('\n');
                } else {
                    sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
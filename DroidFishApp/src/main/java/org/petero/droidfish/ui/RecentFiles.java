package org.petero.droidfish.ui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Only file references are retained. The first character distinguishes PGN and FEN. */
public final class RecentFiles {
    private final List<String> entries = new ArrayList<>();

    public RecentFiles(String saved) {
        for (String entry : saved.split("\n"))
            if (entry.length() > 1 && (entry.startsWith("P") || entry.startsWith("F"))
                    && !entries.contains(entry) && entries.size() < 10)
                entries.add(entry);
    }

    public void add(String path, boolean fen) {
        if (path == null || path.isEmpty() || path.contains("\n")) return;
        String entry = (fen ? "F" : "P") + path;
        entries.remove(entry);
        entries.add(0, entry);
        if (entries.size() > 10) entries.remove(10);
    }

    public List<String> list() { return new ArrayList<>(entries); }

    public static boolean available(String entry) {
        File file = new File(entry.substring(1));
        return file.isFile() && file.canRead();
    }

    public void clear() { entries.clear(); }

    public String save() {
        StringBuilder result = new StringBuilder();
        for (String entry : entries) result.append(entry).append('\n');
        return result.toString();
    }
}

package dev.lemoyne.comfort;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** App-private, bounded rotating journal. Caller must establish current diagnostic consent. */
final class DiagnosticStore {
    static final int FILE_BYTES = 256 * 1024;
    static final int MAX_LINE_BYTES = 2048;
    private final File parent;
    private final int limit;
    DiagnosticStore(File parent) { this(parent, FILE_BYTES); }
    DiagnosticStore(File parent, int limit) {
        if (limit < 64 || limit > FILE_BYTES) throw new IllegalArgumentException("limit");
        this.parent = parent;
        this.limit = limit;
    }

    static String singleLine(String message) {
        if (message == null) return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < message.length() && out.length() < 480; i++) {
            char ch = message.charAt(i);
            out.append(Character.isISOControl(ch) || ch == '\u2028' || ch == '\u2029' ? ' ' : ch);
        }
        return out.toString();
    }

    private static void safe(File path) throws IOException {
        if (!path.equals(path.getCanonicalFile()) || (path.exists() && !path.isFile()))
            throw new IOException("unsafe journal path");
    }
    synchronized byte[] snapshot() throws IOException {
        File directory = new File(parent, "comfort-diagnostics");
        if (!directory.equals(directory.getCanonicalFile())) throw new IOException("unsafe journal directory");
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        for (String name : new String[]{"comfort.log.1", "comfort.log"}) {
            File file = new File(directory, name);
            safe(file);
            if (!file.exists()) continue;
            if (file.length() > limit) throw new IOException("oversized journal");
            try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
                byte[] buffer = new byte[4096];
                int total = 0, n;
                while ((n = in.read(buffer)) != -1) {
                    total += n;
                    if (total > limit) throw new IOException("oversized journal");
                    out.write(buffer, 0, n);
                }
            }
        }
        return out.toByteArray();
    }
    synchronized void append(long time, String level, String message) throws IOException {
        byte[] line = (time + " " + level + " " + singleLine(message) + "\n").getBytes("UTF-8");
        if (line.length > limit || line.length > MAX_LINE_BYTES) return;
        File directory = new File(parent, "comfort-diagnostics");
        if (!directory.equals(directory.getCanonicalFile())) throw new IOException("unsafe journal directory");
        if (!directory.isDirectory() && !directory.mkdir()) throw new IOException("journal directory unavailable");
        File active = new File(directory, "comfort.log"), previous = new File(directory, "comfort.log.1");
        safe(active); safe(previous);
        // Unexpected oversized files are not preserved as part of a bounded journal.
        if (previous.length() > limit && !previous.delete()) throw new IOException("cannot prune journal");
        if (active.length() > limit) {
            if (!active.delete()) throw new IOException("cannot prune journal");
        } else if (active.length() + line.length > limit) {
            if (previous.exists() && !previous.delete()) throw new IOException("cannot rotate journal");
            if (!active.renameTo(previous)) throw new IOException("cannot rotate journal");
        }
        try (FileOutputStream out = new FileOutputStream(active, true)) {
            out.write(line);
        }
    }
}

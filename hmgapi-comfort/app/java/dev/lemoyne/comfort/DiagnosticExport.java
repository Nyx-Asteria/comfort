package dev.lemoyne.comfort;

import java.io.*;
import java.util.List;
import java.util.UUID;

/** Explicit single-export operation. No automatic trigger, system logcat or vehicle reads. */
final class DiagnosticExport {
    static final String FOLDER = "ComfortLogs";
    static final int DAEMON_LIMIT = 64 * 1024;
    static final int APP_LIMIT = 2 * DiagnosticStore.FILE_BYTES;
    private DiagnosticExport() {}

    static boolean registeredPath(String path) {
        return path != null && path.matches("/storage/usb[012]/ComfortLogs");
    }

    // Only records in our timestamp/severity/prefix format; never forward supervisor output.
    static byte[] daemonRecords(String raw) throws IOException {
        if (raw == null || raw.isEmpty()) return new byte[0];
        if (raw.length() > DAEMON_LIMIT * 2) raw = raw.substring(raw.length() - DAEMON_LIMIT * 2);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String[] lines = raw.split("\n", -1);
        for (int i = lines.length - 2; i >= 0; i--) {
            String l = lines[i];
            if (!l.matches("[0-9]{10,17} [IW] \\[hmgapi-comfort\\] .{0,480}")) continue;
            byte[] bytes = (DiagnosticStore.singleLine(l) + "\n").getBytes("UTF-8");
            if (out.size() + bytes.length > DAEMON_LIMIT) break;
            // Build newest-first bounded records, then restore chronological order below.
            out.write(bytes);
        }
        String[] selected = new String(out.toByteArray(), "UTF-8").split("\n");
        ByteArrayOutputStream ordered = new ByteArrayOutputStream();
        for (int i = selected.length - 1; i >= 0; i--)
            if (!selected[i].isEmpty()) ordered.write((selected[i] + "\n").getBytes("UTF-8"));
        return ordered.toByteArray();
    }

    static String publish(List<String> paths, byte[] app, byte[] daemon) throws IOException {
        if (app.length > APP_LIMIT || daemon.length > DAEMON_LIMIT) throw new IOException("Diagnostic size limit");
        if (app.length == 0 && daemon.length == 0) return "No recorded Comfort diagnostics";
        UsbMount mount = null;
        for (String path : paths) {
            if (!registeredPath(path)) continue;
            File folder = new File(path);
            try {
                UsbMount candidate = UsbMount.capture(folder);
                if (!candidate.directory().getPath().matches("/(?:storage|mnt/media_rw)/usb[012]/ComfortLogs")) continue;
                if (folder.isDirectory() && folder.canWrite()) { mount = candidate; break; }
            } catch (IOException ignored) {}
        }
        if (mount == null) return "No writable Comfort USB folder";
        return publish(mount, app, daemon);
    }

    private static String publish(UsbMount mount, byte[] app, byte[] daemon) throws IOException {
        File root = mount.directory();
        mount.check();
        String name = "comfort-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString() + ".txt";
        File partial = new File(root, name + ".partial"), target = new File(root, name);
        if (!partial.equals(partial.getCanonicalFile()) || !target.equals(target.getCanonicalFile())
                || target.exists() || !partial.createNewFile()) throw new IOException("Export path unavailable");
        boolean complete = false;
        try {
            mount.check();
            try (FileOutputStream out = new FileOutputStream(partial)) {
                write(out, mount, "Comfort diagnostics\n--- App journal ---\n".getBytes("UTF-8"));
                write(out, mount, app);
                write(out, mount, "\n--- Cabin service (available recent records) ---\n".getBytes("UTF-8"));
                write(out, mount, daemon);
                out.getFD().sync();
            }
            mount.check();
            if (target.exists() || !partial.renameTo(target)) throw new IOException("Cannot publish export");
            mount.check();
            complete = true;
            return "Saved to " + FOLDER + "/" + name;
        } finally {
            if (!complete && mount.valid()) partial.delete();
        }
    }

    private static void write(FileOutputStream out, UsbMount mount, byte[] bytes) throws IOException {
        for (int i = 0; i < bytes.length; i += 8192) {
            mount.check();
            out.write(bytes, i, Math.min(8192, bytes.length - i));
        }
    }
}

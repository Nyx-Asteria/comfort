package dev.lemoyne.comfort;

import java.io.File;
import java.nio.file.Files;

public final class DiagnosticStoreTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        File root = Files.createTempDirectory("comfort-diag").toFile().getCanonicalFile();
        File dir = new File(root, "comfort-diagnostics");
        File current = new File(dir, "comfort.log"), old = new File(dir, "comfort.log.1");
        try {
            DiagnosticStore store = new DiagnosticStore(root, 128);
            check(!dir.exists());
            check(store.snapshot().length == 0);
            check(!dir.exists());
            store.append(123, "I", "first\nline\rtest\u2028end");
            check(new String(Files.readAllBytes(current.toPath()), "UTF-8").equals("123 I first line test end\n"));
            for (int i = 0; i < 30; i++) store.append(i, "W", "event " + i + " abcdefghijklmnopqrstuvwxyz");
            check(current.length() <= 128 && old.length() <= 128);
            check(dir.list().length == 2);
            check(store.snapshot().length == current.length() + old.length());
            check(new String(Files.readAllBytes(current.toPath()), "UTF-8").contains("event 29"));
            new DiagnosticStore(root, 128).append(999, "I", "restart");
            check(current.length() <= 128 && old.length() <= 128);
            Files.write(current.toPath(), new byte[200]);
            store.append(111, "I", "pruned");
            check(current.length() <= 128);
            StringBuilder large = new StringBuilder();
            for (int i = 0; i < 1000; i++) large.append("X");
            check(DiagnosticStore.singleLine(large.toString()).length() == 480);
            long size = current.length();
            store.append(123, "I", large.toString());
            check(current.length() == size);
            current.delete();
            Files.createSymbolicLink(current.toPath(), old.toPath());
            try { store.append(123, "I", "unsafe"); throw new AssertionError(); }
            catch (java.io.IOException expected) {}
            System.out.println("DiagnosticStore tests passed");
        } finally { current.delete(); old.delete(); dir.delete(); root.delete(); }
    }
}

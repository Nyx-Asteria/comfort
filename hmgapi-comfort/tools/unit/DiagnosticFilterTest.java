package dev.lemoyne.comfort;

public final class DiagnosticFilterTest {
    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        System.out.println("ok " + label);
    }
    public static void main(String[] args) {
        DiagnosticFilter f = new DiagnosticFilter();
        check("[hmgapi-comfort] test line".equals(f.accept("I", "test\nline", 100)), "prefix and flatten");
        check(f.accept("I", "[hmgapi-comfort] test line", 101) == null, "duplicate suppressed");
        check(f.accept("W", "test line", 102) != null, "severity independent");
        check(f.accept("I", "test line", 30100) != null, "repeat after interval");
        f.clear();
        check(f.size() == 0 && f.accept("I", "test line", 30101) != null, "disable clears history");
        for (int i=0;i<100;i++) f.accept("I", "distinct "+i, 30200+i);
        check(f.size()==64, "bounded history");
        StringBuilder longMessage = new StringBuilder();
        for(int i=0;i<1000;i++) longMessage.append('x');
        check(f.accept("I", longMessage.toString(), 40000).length()==480, "bounded message");
    }
}

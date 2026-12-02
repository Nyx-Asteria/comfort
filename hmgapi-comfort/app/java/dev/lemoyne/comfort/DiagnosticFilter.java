package dev.lemoyne.comfort;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded opt-in deduplication and single-line messages for the HMG-API log keeper. */
final class DiagnosticFilter {
    private static final String PREFIX = "[hmgapi-comfort] ";
    private static final long REPEAT_MS = 30000;
    private final Map<String, Long> recent = new LinkedHashMap<String, Long>();
    void clear() { recent.clear(); }
    int size() { return recent.size(); }
    String accept(String level, String message, long now) {
        String raw = message == null ? "" : message;
        if (raw.startsWith(PREFIX)) raw = raw.substring(PREFIX.length());
        StringBuilder out = new StringBuilder(PREFIX);
        for (int i = 0; i < raw.length() && out.length() < 480; i++) {
            char ch = raw.charAt(i);
            out.append(Character.isISOControl(ch) || ch == '\u2028' || ch == '\u2029' ? ' ' : ch);
        }
        String safe = out.toString(), key = level + " " + safe;
        Long last = recent.get(key);
        if (last != null && now >= last && now - last < REPEAT_MS) return null;
        if (recent.size() >= 64 && !recent.containsKey(key)) recent.remove(recent.keySet().iterator().next());
        recent.put(key, now);
        return safe;
    }
}

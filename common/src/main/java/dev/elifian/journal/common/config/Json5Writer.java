package dev.elifian.journal.common.config;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Writes a commented JSON5 document: 4-space indent, LF, a comma after every entry but the last of its object. */
final class Json5Writer {
    private static final String INDENT = "    ";
    private final List<String> lines = new ArrayList<>();
    /** Per open object, the line that ends its last entry, or -1 before the first one. */
    private final Deque<Integer> lastEntries = new ArrayDeque<>();

    Json5Writer(String header) {
        lines.add("// " + header);
        lines.add("{");
        lastEntries.push(-1);
    }

    Json5Writer comment(String text) {
        lines.add(indent() + "// " + text);
        return this;
    }

    Json5Writer value(String key, String literal) {
        entry(key + ": " + literal);
        return this;
    }

    Json5Writer object(String key) {
        entry(key + ": {");
        lastEntries.push(-1);
        return this;
    }

    Json5Writer close() {
        lastEntries.pop();
        lines.add(indent() + "}");
        lastEntries.pop();
        lastEntries.push(lines.size() - 1);
        return this;
    }

    String text() {
        return String.join("\n", lines) + "\n}\n";
    }

    static String string(String text) {
        StringBuilder quoted = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            switch (character) {
                case '"' -> quoted.append("\\\"");
                case '\\' -> quoted.append("\\\\");
                case '\n' -> quoted.append("\\n");
                case '\r' -> quoted.append("\\r");
                case '\t' -> quoted.append("\\t");
                case '\b' -> quoted.append("\\b");
                case '\f' -> quoted.append("\\f");
                default -> {
                    if (character < 0x20) quoted.append(String.format("\\u%04x", (int) character));
                    else quoted.append(character);
                }
            }
        }
        return quoted.append('"').toString();
    }

    /** {@code 2}, {@code 0.25}, {@code 0.0025}: no exponent, no trailing zeros. */
    static String number(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private void entry(String line) {
        String indent = indent();
        int previous = lastEntries.pop();
        if (previous >= 0) lines.set(previous, lines.get(previous) + ",");
        lines.add(indent + line);
        lastEntries.push(lines.size() - 1);
    }

    private String indent() {
        return INDENT.repeat(lastEntries.size());
    }
}

package io.github.teamcreating.mtrmap.extension;

import java.util.regex.Pattern;

/** Normalizes MTR multi-language/branch pipe delimiters for clean map UI presentation. */
public final class MtrNameFormat {
    static final String BRANCH_GAP = "  ";
    private static final Pattern DOUBLE_PIPE = Pattern.compile("\\s*\\|\\|\\s*");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s{2,}");

    private MtrNameFormat() {}

    public static String format(String raw) {
        if (raw == null || raw.isBlank()) return "";
        String[] parts = DOUBLE_PIPE.split(raw, -1);
        var joined = new StringBuilder();
        for (String part : parts) {
            String cleaned = MULTI_SPACE.matcher(part.replace('|', ' ')).replaceAll(" ").trim();
            if (!cleaned.isEmpty()) {
                if (!joined.isEmpty()) joined.append(BRANCH_GAP);
                joined.append(cleaned);
            }
        }
        return joined.toString();
    }

    public static String formatOrDash(String raw) {
        String formatted = format(raw);
        return formatted.isEmpty() ? "—" : formatted;
    }
}

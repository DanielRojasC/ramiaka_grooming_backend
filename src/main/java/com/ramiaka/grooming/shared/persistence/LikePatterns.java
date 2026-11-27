package com.ramiaka.grooming.shared.persistence;

import java.util.Locale;

/**
 * Builds {@code LIKE} patterns from user text. {@code %}, {@code _} and {@code \} are escaped, so queries must use
 * {@link #ESCAPE} as the escape character.
 */
public final class LikePatterns {

    public static final char ESCAPE = '\\';

    private LikePatterns() {}

    /** Lower-cased "contains" pattern: {@code %term%}. */
    public static String contains(String term) {
        return "%" + escape(term.toLowerCase(Locale.ROOT)) + "%";
    }

    /** Like {@link #contains} but ignoring spaces, hyphens and parentheses in the term. */
    public static String phone(String term) {
        return contains(stripPhoneFormatting(term));
    }

    /** Removes the characters ignored when comparing phone numbers. */
    public static String stripPhoneFormatting(String term) {
        var cleaned = new StringBuilder(term.length());
        for (var i = 0; i < term.length(); i++) {
            var c = term.charAt(i);
            if (!Character.isWhitespace(c) && c != '-' && c != '(' && c != ')') {
                cleaned.append(c);
            }
        }
        return cleaned.toString();
    }

    private static String escape(String text) {
        var escaped = new StringBuilder(text.length() + 4);
        for (var i = 0; i < text.length(); i++) {
            var c = text.charAt(i);
            if (c == '%' || c == '_' || c == ESCAPE) {
                escaped.append(ESCAPE);
            }
            escaped.append(c);
        }
        return escaped.toString();
    }
}

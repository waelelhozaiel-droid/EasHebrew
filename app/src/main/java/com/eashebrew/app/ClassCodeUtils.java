package com.eashebrew.app;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

public final class ClassCodeUtils {

    private ClassCodeUtils() {
    }

    /** מזהה מסמך ב-Firestore: trim, אותיות גדולות, "/" → "-". */
    @NonNull
    public static String normalize(@Nullable String raw) {
        if (raw == null) return "";
        String t = raw.trim().replace('/', '-');
        if (t.isEmpty()) return "";
        return t.toUpperCase(Locale.ROOT);
    }

    /**
     * קוד כיתה מספרי: משאיר רק ספרות (מאפשר הזנה עם רווחים).
     * מזהה המסמך ב־{@code class_codes} הוא מחרוזת ספרות בלבד.
     */
    @NonNull
    public static String normalizeNumericClassCode(@Nullable String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}

package com.eashebrew.app;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class StudentSession {

    private static final String PREFS = "eashebrew_student";
    private static final String KEY_NAME = "student_display_name";
    private static final String KEY_CLASS_CODE = "class_code";
    private static final String KEY_TEACHER_UID = "teacher_uid";

    private StudentSession() {
    }

    private static SharedPreferences prefs(@NonNull Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean hasSession(@NonNull Context c) {
        SharedPreferences p = prefs(c);
        return !p.getString(KEY_NAME, "").trim().isEmpty()
                && !p.getString(KEY_CLASS_CODE, "").trim().isEmpty()
                && !p.getString(KEY_TEACHER_UID, "").trim().isEmpty();
    }

    @Nullable
    public static String getStudentDisplayName(@NonNull Context c) {
        return prefs(c).getString(KEY_NAME, null);
    }

    @Nullable
    public static String getClassCode(@NonNull Context c) {
        return prefs(c).getString(KEY_CLASS_CODE, null);
    }

    @Nullable
    public static String getTeacherUid(@NonNull Context c) {
        return prefs(c).getString(KEY_TEACHER_UID, null);
    }

    public static void save(@NonNull Context c, @NonNull String displayName,
                            @NonNull String classCodeDocId, @NonNull String teacherUid) {
        prefs(c).edit()
                .putString(KEY_NAME, displayName.trim())
                .putString(KEY_CLASS_CODE, classCodeDocId.trim())
                .putString(KEY_TEACHER_UID, teacherUid.trim())
                .apply();
    }

    public static void clear(@NonNull Context c) {
        prefs(c).edit().clear().apply();
    }
}

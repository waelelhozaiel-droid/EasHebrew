package com.eashebrew.app;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * דיווח אנונימי לתלמיד (ללא Auth) — נשמר ב-{@link FirestoreCollections#PRACTICE_EVENTS}.
 */
public final class PracticeAnalytics {

    private static final String TAG = "PracticeAnalytics";

    private PracticeAnalytics() {
    }

    public static void report(
            @NonNull Context context,
            @NonNull String mode,
            int level,
            @NonNull String focus,
            boolean correct
    ) {
        if (!StudentSession.hasSession(context)) return;
        String teacherUid = StudentSession.getTeacherUid(context);
        String classCode = StudentSession.getClassCode(context);
        String studentName = StudentSession.getStudentDisplayName(context);
        if (teacherUid == null || classCode == null || studentName == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put(FirestoreCollections.FIELD_TEACHER_UID, teacherUid);
        data.put(FirestoreCollections.FIELD_CLASS_CODE, classCode);
        data.put(FirestoreCollections.FIELD_STUDENT_NAME, studentName);
        data.put(FirestoreCollections.FIELD_MODE, mode);
        data.put(FirestoreCollections.FIELD_LEVEL, level);
        data.put(FirestoreCollections.FIELD_FOCUS, focus.length() > 120 ? focus.substring(0, 120) : focus);
        data.put(FirestoreCollections.FIELD_CORRECT, correct);
        data.put(FirestoreCollections.FIELD_TS, Timestamp.now());

        FirebaseFirestore.getInstance()
                .collection(FirestoreCollections.PRACTICE_EVENTS)
                .add(data)
                .addOnFailureListener(e -> Log.w(TAG, "report failed", e));
    }
}

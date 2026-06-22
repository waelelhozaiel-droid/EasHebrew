package com.eashebrew.app;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * דיווח אנונימי לתלמיד (ללא Auth) — נשמר ב-{@link AppwriteCollections#LESSON_RESULTS}.
 * נקרא מ-{@link PracticeFragment} ו-{@link ItemFragment} בכל לחיצה/בחירה.
 */
public final class PracticeAnalytics {

    private static final String TAG = "PracticeAnalytics";

    private PracticeAnalytics() {}

    /**
     * שולח אירוע בודד ל-Appwrite Database.
     *
     * @param context  context (לקריאת נתוני הסשן)
     * @param mode     {@link AppwriteCollections#MODE_PRACTICE} / {@link AppwriteCollections#MODE_LEARNING}
     * @param level    מספר הרמה הנוכחית
     * @param focus    האות/מילה שתורגלה (עד 120 תווים)
     * @param correct  האם התשובה הייתה נכונה
     */
    public static void report(
            @NonNull Context context,
            @NonNull String mode,
            int level,
            @NonNull String focus,
            boolean correct
    ) {
        if (!StudentSession.hasSession(context)) return;

        String teacherId   = StudentSession.getTeacherUid(context);
        String classCode   = StudentSession.getClassCode(context);
        String studentName = StudentSession.getStudentDisplayName(context);

        if (teacherId == null || classCode == null || studentName == null) return;

        Log.d(TAG, "report → mode=" + mode + " level=" + level + " focus=" + focus
                + " correct=" + correct + " student=" + studentName);

        Map<String, Object> data = new HashMap<>();
        data.put(AppwriteCollections.FIELD_STUDENT_NAME,  studentName);
        data.put(AppwriteCollections.FIELD_CLASS_CODE_ID, classCode);
        data.put(AppwriteCollections.FIELD_TEACHER_ID,    teacherId);
        data.put(AppwriteCollections.FIELD_MODE,          mode);
        data.put(AppwriteCollections.FIELD_LEVEL,         level);
        // correctCount = 1 إذا صح، 0 إذا خطأ (كل حدث = سؤال واحد)
        data.put(AppwriteCollections.FIELD_CORRECT_COUNT, correct ? 1 : 0);
        data.put(AppwriteCollections.FIELD_TOTAL_COUNT,   1);
        data.put(AppwriteCollections.FIELD_COMPLETED_AT,  Instant.now().toString());

        AppwriteOps.createDocument(
                AppwriteCollections.DATABASE_ID,
                AppwriteCollections.LESSON_RESULTS,
                AppwriteOps.uniqueId(),
                data,
                new AppwriteOps.Cb<io.appwrite.models.Document<Map<String, Object>>>() {
                    @Override public void onSuccess(io.appwrite.models.Document<Map<String, Object>> r) {
                        Log.d(TAG, "✓ אירוע נשמר: " + (r != null ? r.getId() : ""));
                    }
                    @Override public void onFailure(String msg) {
                        Log.e(TAG, "✗ שגיאה בשמירת אירוע: " + msg);
                    }
                }
        );
    }
}

package com.eashebrew.app;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.eashebrew.app.model.ClassCode;
import com.eashebrew.app.model.LessonResult;
import com.eashebrew.app.model.Student;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.appwrite.models.Document;
import io.appwrite.models.DocumentList;

/**
 * طبقة الوصول إلى بيانات Appwrite — مكتوبة بالجافا بالكامل.
 *
 * <p>تستخدم {@link AppwriteOps} (Kotlin bridge) لتجنّب مشكلة
 * bridge-method ambiguity بين Java وKotlin SDK.</p>
 *
 * <h3>الجداول:</h3>
 * <ul>
 *   <li>{@code class_codes}    — كودات الفصول (إنشاء + قراءة)</li>
 *   <li>{@code students}       — الطلاب (إنشاء + تحديث)</li>
 *   <li>{@code lesson_results} — نتائج الدروس (إنشاء + قراءة)</li>
 * </ul>
 */
public final class AppwriteRepository {

    private static final String TAG = "AppwriteRepository";
    private static final String DB  = AppwriteCollections.DATABASE_ID;

    // ════════════════════════════════════════════════════════════════════
    // class_codes
    // ════════════════════════════════════════════════════════════════════

    /**
     * يُنشئ كود فصل جديد في Appwrite.
     *
     * @param classCode كائن {@link ClassCode}
     * @param callback  نجاح أو فشل
     */
    public void createClassCode(@NonNull ClassCode classCode,
                                @Nullable OperationCallback callback) {
        Map<String, Object> data = new HashMap<>();
        data.put(AppwriteCollections.FIELD_TEACHER_ID, classCode.getTeacherId());
        data.put(AppwriteCollections.FIELD_LABEL,      classCode.getLabel());
        data.put(AppwriteCollections.FIELD_ACTIVE,     classCode.isActive());
        data.put(AppwriteCollections.FIELD_CREATED_AT, classCode.getCreatedAt());

        // نستخدم createPublicDocument حتى يتمكن الطالب (بدون Auth) من قراءة الكود
        AppwriteOps.createPublicDocument(DB, AppwriteCollections.CLASS_CODES,
                classCode.getId(), data,
                new AppwriteOps.Cb<Document<Map<String, Object>>>() {
                    @Override public void onSuccess(Document<Map<String, Object>> r) {
                        Log.d(TAG, "✓ createClassCode: " + classCode.getId());
                        if (callback != null) callback.onSuccess();
                    }
                    @Override public void onFailure(String msg) {
                        Log.e(TAG, "✗ createClassCode: " + msg);
                        if (callback != null) callback.onFailure(msg);
                    }
                });
    }

    /**
     * يجلب كل كودات الفصول لمعلمة معيّنة.
     *
     * @param teacherId معرّف المعلمة
     * @param callback  قائمة المستندات
     */
    public void getClassCodesForTeacher(@NonNull String teacherId,
                                        @NonNull ListCallback callback) {
        List<String> queries = List.of(
                AppwriteOps.queryEqual(AppwriteCollections.FIELD_TEACHER_ID, teacherId)
        );
        AppwriteOps.listDocuments(DB, AppwriteCollections.CLASS_CODES, queries,
                new AppwriteOps.Cb<DocumentList<Map<String, Object>>>() {
                    @Override public void onSuccess(DocumentList<Map<String, Object>> list) {
                        Log.d(TAG, "✓ getClassCodesForTeacher: " + (list != null ? list.getTotal() : 0));
                        callback.onSuccess(list);
                    }
                    @Override public void onFailure(String msg) {
                        Log.e(TAG, "✗ getClassCodesForTeacher: " + msg);
                        callback.onFailure(msg);
                    }
                });
    }

    // ════════════════════════════════════════════════════════════════════
    // students
    // ════════════════════════════════════════════════════════════════════

    /**
     * ينشئ سجل طالب جديد. إذا وُجد مسبقاً يُحدِّث جلساته.
     *
     * @param student  كائن {@link Student}
     * @param callback نجاح أو فشل
     */
    public void upsertStudent(@NonNull Student student,
                              @Nullable OperationCallback callback) {
        String docId = (student.getClassCodeId() + "_" +
                student.getDisplayName().replaceAll("\\s+", "_"))
                .toLowerCase();

        Map<String, Object> data = new HashMap<>();
        data.put(AppwriteCollections.FIELD_STUDENT_DISPLAY_NAME, student.getDisplayName());
        data.put(AppwriteCollections.FIELD_CLASS_CODE_ID,        student.getClassCodeId());
        data.put(AppwriteCollections.FIELD_TEACHER_ID,           student.getTeacherId());
        data.put(AppwriteCollections.FIELD_TOTAL_SESSIONS,       student.getTotalSessions());
        data.put(AppwriteCollections.FIELD_FIRST_SEEN_AT,        student.getFirstSeenAt());
        data.put(AppwriteCollections.FIELD_LAST_SEEN_AT,         student.getLastSeenAt());

        AppwriteOps.createDocument(DB, AppwriteCollections.STUDENTS, docId, data,
                new AppwriteOps.Cb<Document<Map<String, Object>>>() {
                    @Override public void onSuccess(Document<Map<String, Object>> r) {
                        Log.d(TAG, "✓ upsertStudent (جديد): " + docId);
                        if (callback != null) callback.onSuccess();
                    }
                    @Override public void onFailure(String msg) {
                        // موجود مسبقاً — حدِّث الجلسات
                        updateStudentSession(docId, student, callback);
                    }
                });
    }

    private void updateStudentSession(@NonNull String docId,
                                      @NonNull Student student,
                                      @Nullable OperationCallback callback) {
        Map<String, Object> data = new HashMap<>();
        data.put(AppwriteCollections.FIELD_TOTAL_SESSIONS, student.getTotalSessions());
        data.put(AppwriteCollections.FIELD_LAST_SEEN_AT,   student.getLastSeenAt());

        AppwriteOps.updateDocument(DB, AppwriteCollections.STUDENTS, docId, data,
                new AppwriteOps.Cb<Document<Map<String, Object>>>() {
                    @Override public void onSuccess(Document<Map<String, Object>> r) {
                        Log.d(TAG, "✓ updateStudentSession: " + docId);
                        if (callback != null) callback.onSuccess();
                    }
                    @Override public void onFailure(String msg) {
                        Log.e(TAG, "✗ updateStudentSession: " + msg);
                        if (callback != null) callback.onFailure(msg);
                    }
                });
    }

    // ════════════════════════════════════════════════════════════════════
    // lesson_results
    // ════════════════════════════════════════════════════════════════════

    /**
     * يحفظ نتيجة درس جديدة في نهاية جلسة التدريب.
     *
     * @param result   كائن {@link LessonResult}
     * @param callback نجاح أو فشل
     */
    public void saveLessonResult(@NonNull LessonResult result,
                                 @Nullable OperationCallback callback) {
        Map<String, Object> data = new HashMap<>();
        data.put(AppwriteCollections.FIELD_STUDENT_NAME,   result.getStudentName());
        data.put(AppwriteCollections.FIELD_CLASS_CODE_ID,  result.getClassCodeId());
        data.put(AppwriteCollections.FIELD_TEACHER_ID,     result.getTeacherId());
        data.put(AppwriteCollections.FIELD_MODE,           result.getMode());
        data.put(AppwriteCollections.FIELD_LEVEL,          result.getLevel());
        data.put(AppwriteCollections.FIELD_CORRECT_COUNT,  result.getCorrectCount());
        data.put(AppwriteCollections.FIELD_TOTAL_COUNT,    result.getTotalCount());
        data.put(AppwriteCollections.FIELD_COMPLETED_AT,   result.getCompletedAt());

        AppwriteOps.createDocument(DB, AppwriteCollections.LESSON_RESULTS,
                AppwriteOps.uniqueId(), data,
                new AppwriteOps.Cb<Document<Map<String, Object>>>() {
                    @Override public void onSuccess(Document<Map<String, Object>> doc) {
                        Log.d(TAG, "✓ saveLessonResult: " + (doc != null ? doc.getId() : ""));
                        if (callback != null) callback.onSuccess();
                    }
                    @Override public void onFailure(String msg) {
                        Log.e(TAG, "✗ saveLessonResult: " + msg);
                        if (callback != null) callback.onFailure(msg);
                    }
                });
    }

    /**
     * يجلب كل نتائج الدروس لكود فصل معيّن.
     *
     * @param classCodeId معرّف الكود
     * @param callback    قائمة المستندات
     */
    public void getLessonResultsForClass(@NonNull String classCodeId,
                                         @NonNull ListCallback callback) {
        List<String> queries = List.of(
                AppwriteOps.queryEqual(AppwriteCollections.FIELD_CLASS_CODE_ID, classCodeId)
        );
        AppwriteOps.listDocuments(DB, AppwriteCollections.LESSON_RESULTS, queries,
                new AppwriteOps.Cb<DocumentList<Map<String, Object>>>() {
                    @Override public void onSuccess(DocumentList<Map<String, Object>> list) {
                        Log.d(TAG, "✓ getLessonResultsForClass: " + (list != null ? list.getTotal() : 0));
                        callback.onSuccess(list);
                    }
                    @Override public void onFailure(String msg) {
                        Log.e(TAG, "✗ getLessonResultsForClass: " + msg);
                        callback.onFailure(msg);
                    }
                });
    }

    // ════════════════════════════════════════════════════════════════════
    // Callback interfaces
    // ════════════════════════════════════════════════════════════════════

    /** Callback لعمليات الكتابة */
    public interface OperationCallback {
        void onSuccess();
        void onFailure(@Nullable String errorMessage);
    }

    /** Callback لجلب قائمة مستندات */
    public interface ListCallback {
        void onSuccess(@Nullable DocumentList<Map<String, Object>> documents);
        void onFailure(@Nullable String errorMessage);
    }

}

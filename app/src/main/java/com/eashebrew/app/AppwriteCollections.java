package com.eashebrew.app;

/**
 * ثوابت أسماء الجداول (Collections) والحقول (Attributes) في Appwrite Database.
 *
 * <h3>الجداول الأربعة:</h3>
 * <pre>
 *  teachers       — حسابات المعلمات
 *  class_codes    — كودات الفصول
 *  students       — ملفات الطلاب
 *  lesson_results — نتائج الدروس
 * </pre>
 *
 * <p>معرّف قاعدة البيانات ({@link #DATABASE_ID}) يجب أن يطابق
 * الـ Database الذي أنشأته في Appwrite Console.</p>
 */
public final class AppwriteCollections {

    /** معرّف قاعدة البيانات الرئيسية في Appwrite */
    public static final String DATABASE_ID = "690c622800160de90e4f";

    // ── أسماء الجداول ──────────────────────────────────────────────────

    /** جدول المعلمات */
    public static final String TEACHERS       = "teachers";
    /** جدول كودات الفصول */
    public static final String CLASS_CODES    = "class_codes";
    /** جدول الطلاب */
    public static final String STUDENTS       = "students";
    /** جدول نتائج الدروس */
    public static final String LESSON_RESULTS = "lesson_results";

    // ── حقول جدول teachers ────────────────────────────────────────────

    public static final String FIELD_AUTH_USER_ID  = "authUserId";
    public static final String FIELD_DISPLAY_NAME  = "displayName";
    public static final String FIELD_EMAIL         = "email";
    public static final String FIELD_CREATED_AT    = "createdAt";

    // ── حقول جدول class_codes ─────────────────────────────────────────

    public static final String FIELD_TEACHER_ID    = "teacherId";
    public static final String FIELD_LABEL         = "label";
    public static final String FIELD_ACTIVE        = "active";

    // ── حقول جدول students ────────────────────────────────────────────

    public static final String FIELD_STUDENT_DISPLAY_NAME = "displayName";
    public static final String FIELD_CLASS_CODE_ID        = "classCodeId";
    public static final String FIELD_TOTAL_SESSIONS       = "totalSessions";
    public static final String FIELD_FIRST_SEEN_AT        = "firstSeenAt";
    public static final String FIELD_LAST_SEEN_AT         = "lastSeenAt";

    // ── حقول جدول lesson_results ──────────────────────────────────────

    public static final String FIELD_STUDENT_NAME  = "studentName";   // اسم الطالب في lesson_results
    public static final String FIELD_MODE          = "mode";
    public static final String FIELD_LEVEL         = "level";
    public static final String FIELD_CORRECT_COUNT = "correctCount";
    public static final String FIELD_TOTAL_COUNT   = "totalCount";
    public static final String FIELD_COMPLETED_AT  = "completedAt";

    // ── قيم حقل mode ──────────────────────────────────────────────────

    /** وضع التدريب */
    public static final String MODE_PRACTICE = "practice";
    /** وضع التعلم */
    public static final String MODE_LEARNING = "learning";

    private AppwriteCollections() {}
}

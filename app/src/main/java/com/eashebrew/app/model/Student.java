package com.eashebrew.app.model;

/**
 * طالب — يمثّل ملف التلميذ المرتبط بكود فصل معيّن.
 *
 * <p>الجدول المقابل في Appwrite: {@code students}</p>
 *
 * <h3>الحقول:</h3>
 * <ul>
 *   <li>{@code id}           — معرّف المستند (مولَّد تلقائياً)</li>
 *   <li>{@code displayName}  — اسم الطالب المُدخَل عند الدخول</li>
 *   <li>{@code classCodeId}  — معرّف كود الفصل المرتبط</li>
 *   <li>{@code teacherId}    — معرّف المعلمة (لتسهيل الاستعلام)</li>
 *   <li>{@code totalSessions}— إجمالي جلسات الدخول</li>
 *   <li>{@code firstSeenAt}  — تاريخ أول دخول (ISO 8601)</li>
 *   <li>{@code lastSeenAt}   — تاريخ آخر دخول (ISO 8601)</li>
 * </ul>
 */
public class Student {

    private String id;
    private String displayName;
    private String classCodeId;
    private String teacherId;
    private int    totalSessions;
    private String firstSeenAt;
    private String lastSeenAt;

    /** بنّاء افتراضي — مطلوب لإلغاء تسلسل البيانات */
    public Student() {}

    /**
     * بنّاء كامل لإنشاء سجل طالب جديد.
     *
     * @param id            معرّف المستند
     * @param displayName   اسم الطالب
     * @param classCodeId   معرّف كود الفصل
     * @param teacherId     معرّف المعلمة
     * @param totalSessions إجمالي الجلسات
     * @param firstSeenAt   تاريخ أول دخول
     * @param lastSeenAt    تاريخ آخر دخول
     */
    public Student(String id, String displayName, String classCodeId,
                   String teacherId, int totalSessions,
                   String firstSeenAt, String lastSeenAt) {
        this.id            = id;
        this.displayName   = displayName;
        this.classCodeId   = classCodeId;
        this.teacherId     = teacherId;
        this.totalSessions = totalSessions;
        this.firstSeenAt   = firstSeenAt;
        this.lastSeenAt    = lastSeenAt;
    }

    // ─── Getters ────────────────────────────────────────────────────────

    public String getId()            { return id; }
    public String getDisplayName()   { return displayName; }
    public String getClassCodeId()   { return classCodeId; }
    public String getTeacherId()     { return teacherId; }
    public int    getTotalSessions() { return totalSessions; }
    public String getFirstSeenAt()   { return firstSeenAt; }
    public String getLastSeenAt()    { return lastSeenAt; }

    // ─── Setters ────────────────────────────────────────────────────────

    public void setId(String id)                       { this.id = id; }
    public void setDisplayName(String displayName)     { this.displayName = displayName; }
    public void setClassCodeId(String classCodeId)     { this.classCodeId = classCodeId; }
    public void setTeacherId(String teacherId)         { this.teacherId = teacherId; }
    public void setTotalSessions(int totalSessions)    { this.totalSessions = totalSessions; }
    public void setFirstSeenAt(String firstSeenAt)     { this.firstSeenAt = firstSeenAt; }
    public void setLastSeenAt(String lastSeenAt)       { this.lastSeenAt = lastSeenAt; }

    @Override
    public String toString() {
        return "Student{id='" + id + "', displayName='" + displayName
                + "', classCodeId='" + classCodeId + "', sessions=" + totalSessions + "}";
    }
}

package com.eashebrew.app.model;

/**
 * نتيجة درس — تُسجَّل في نهاية كل جلسة تدريب للطالب.
 *
 * <p>الجدول المقابل في Appwrite: {@code lesson_results}</p>
 *
 * <h3>الحقول:</h3>
 * <ul>
 *   <li>{@code id}           — معرّف المستند (مولَّد تلقائياً)</li>
 *   <li>{@code studentName}  — اسم الطالب</li>
 *   <li>{@code classCodeId}  — معرّف كود الفصل</li>
 *   <li>{@code teacherId}    — معرّف المعلمة (لتسهيل الاستعلام)</li>
 *   <li>{@code mode}         — نوع النشاط: {@code "practice"} أو {@code "learning"}</li>
 *   <li>{@code level}        — رقم المستوى (1، 2، 3)</li>
 *   <li>{@code correctCount} — عدد الإجابات الصحيحة</li>
 *   <li>{@code totalCount}   — إجمالي عدد الأسئلة</li>
 *   <li>{@code completedAt}  — تاريخ إتمام الدرس (ISO 8601)</li>
 * </ul>
 */
public class LessonResult {

    private String id;
    private String studentName;
    private String classCodeId;
    private String teacherId;
    private String mode;
    private int    level;
    private int    correctCount;
    private int    totalCount;
    private String completedAt;

    /** بنّاء افتراضي — مطلوب لإلغاء تسلسل البيانات */
    public LessonResult() {}

    /**
     * بنّاء كامل لإنشاء سجل نتيجة درس.
     *
     * @param id           معرّف المستند
     * @param studentName  اسم الطالب
     * @param classCodeId  معرّف كود الفصل
     * @param teacherId    معرّف المعلمة
     * @param mode         نوع النشاط
     * @param level        رقم المستوى
     * @param correctCount عدد الإجابات الصحيحة
     * @param totalCount   إجمالي الأسئلة
     * @param completedAt  تاريخ الإتمام
     */
    public LessonResult(String id, String studentName, String classCodeId,
                        String teacherId, String mode, int level,
                        int correctCount, int totalCount, String completedAt) {
        this.id           = id;
        this.studentName  = studentName;
        this.classCodeId  = classCodeId;
        this.teacherId    = teacherId;
        this.mode         = mode;
        this.level        = level;
        this.correctCount = correctCount;
        this.totalCount   = totalCount;
        this.completedAt  = completedAt;
    }

    // ─── Getters ────────────────────────────────────────────────────────

    public String getId()            { return id; }
    public String getStudentName()   { return studentName; }
    public String getClassCodeId()   { return classCodeId; }
    public String getTeacherId()     { return teacherId; }
    public String getMode()          { return mode; }
    public int    getLevel()         { return level; }
    public int    getCorrectCount()  { return correctCount; }
    public int    getTotalCount()    { return totalCount; }
    public String getCompletedAt()   { return completedAt; }

    // ─── Setters ────────────────────────────────────────────────────────

    public void setId(String id)                       { this.id = id; }
    public void setStudentName(String studentName)     { this.studentName = studentName; }
    public void setClassCodeId(String classCodeId)     { this.classCodeId = classCodeId; }
    public void setTeacherId(String teacherId)         { this.teacherId = teacherId; }
    public void setMode(String mode)                   { this.mode = mode; }
    public void setLevel(int level)                    { this.level = level; }
    public void setCorrectCount(int correctCount)      { this.correctCount = correctCount; }
    public void setTotalCount(int totalCount)          { this.totalCount = totalCount; }
    public void setCompletedAt(String completedAt)     { this.completedAt = completedAt; }

    /**
     * يحسب نسبة الإجابات الصحيحة.
     *
     * @return نسبة مئوية بين 0 و 100، أو 0 إذا كانت totalCount صفراً
     */
    public int scorePercent() {
        if (totalCount == 0) return 0;
        return (int) Math.round((correctCount * 100.0) / totalCount);
    }

    @Override
    public String toString() {
        return "LessonResult{studentName='" + studentName + "', mode='" + mode
                + "', level=" + level + ", score=" + correctCount + "/" + totalCount + "}";
    }
}

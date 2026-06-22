package com.eashebrew.app.model;

/**
 * كود الفصل — يربط بين المعلمة ومجموعة من الطلاب.
 *
 * <p>الجدول المقابل في Appwrite: {@code class_codes}</p>
 *
 * <h3>الحقول:</h3>
 * <ul>
 *   <li>{@code id}         — معرّف المستند (6 أرقام)</li>
 *   <li>{@code teacherId}  — معرّف المعلمة في جدول {@code teachers}</li>
 *   <li>{@code label}      — وصف أو اسم المهمة</li>
 *   <li>{@code active}     — هل الكود نشط (true/false)</li>
 *   <li>{@code createdAt}  — تاريخ الإنشاء (ISO 8601)</li>
 * </ul>
 */
public class ClassCode {

    private String id;
    private String teacherId;
    private String label;
    private boolean active;
    private String createdAt;

    /** بنّاء افتراضي — مطلوب لإلغاء تسلسل البيانات */
    public ClassCode() {}

    /**
     * بنّاء كامل لإنشاء كود فصل جديد.
     *
     * @param id        معرّف المستند (6 أرقام)
     * @param teacherId معرّف المعلمة
     * @param label     وصف المهمة
     * @param active    هل الكود نشط
     * @param createdAt تاريخ الإنشاء
     */
    public ClassCode(String id, String teacherId, String label,
                     boolean active, String createdAt) {
        this.id        = id;
        this.teacherId = teacherId;
        this.label     = label;
        this.active    = active;
        this.createdAt = createdAt;
    }

    // ─── Getters ────────────────────────────────────────────────────────

    public String getId()         { return id; }
    public String getTeacherId()  { return teacherId; }
    public String getLabel()      { return label; }
    public boolean isActive()     { return active; }
    public String getCreatedAt()  { return createdAt; }

    // ─── Setters ────────────────────────────────────────────────────────

    public void setId(String id)               { this.id = id; }
    public void setTeacherId(String teacherId) { this.teacherId = teacherId; }
    public void setLabel(String label)         { this.label = label; }
    public void setActive(boolean active)      { this.active = active; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "ClassCode{id='" + id + "', label='" + label
                + "', active=" + active + "}";
    }
}

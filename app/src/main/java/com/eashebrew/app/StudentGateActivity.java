package com.eashebrew.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

import com.eashebrew.app.model.Student;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.time.Instant;
import java.util.Map;

import io.appwrite.models.Document;

/**
 * مسك كني سه (دخول الطالب) — الطالب يُدخل اسمه وكود الفصل.
 *
 * <p>الزرم:</p>
 * <ol>
 *   <li>يتحقق من وجود كود الفصل في Appwrite ({@code class_codes}).</li>
 *   <li>يحفظ بيانات الطالب في {@link StudentSession} محلياً.</li>
 *   <li>يُنشئ/يُحدِّث سجل الطالب في Appwrite ({@code students}).</li>
 *   <li>ينتقل إلى {@link BeginActivity}.</li>
 * </ol>
 */
public class StudentGateActivity extends AppCompatActivity {

    private static final String TAG = "StudentGate";

    private TextInputLayout layoutName;
    private TextInputLayout layoutCode;
    private TextInputEditText inputName;
    private TextInputEditText inputCode;
    private MaterialButton btnEnter;
    private ProgressBar progress;

    private final AppwriteRepository repository = new AppwriteRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        if (StudentSession.hasSession(this)) {
            goMain();
            return;
        }
        setContentView(R.layout.activity_student_gate);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_gate);
        toolbar.setNavigationOnClickListener(v -> finish());

        layoutName = findViewById(R.id.layout_student_name);
        layoutCode = findViewById(R.id.layout_class_code);
        inputName  = findViewById(R.id.input_student_name);
        inputCode  = findViewById(R.id.input_class_code);
        btnEnter   = findViewById(R.id.btn_student_enter);
        progress   = findViewById(R.id.progress_gate);

        btnEnter.setOnClickListener(v -> attemptEnter());
    }

    private void attemptEnter() {
        layoutName.setError(null);
        layoutCode.setError(null);

        String name    = textOf(inputName);
        String rawCode = textOf(inputCode);

        if (TextUtils.isEmpty(name)) {
            layoutName.setError(getString(R.string.student_gate_error_name));
            return;
        }
        if (name.length() > 80) {
            layoutName.setError(getString(R.string.student_gate_error_name_long));
            return;
        }
        if (TextUtils.isEmpty(rawCode)) {
            layoutCode.setError(getString(R.string.student_gate_error_code));
            return;
        }
        final String codeId = ClassCodeUtils.normalizeNumericClassCode(rawCode);
        if (codeId.isEmpty()) {
            layoutCode.setError(getString(R.string.student_gate_error_code_invalid));
            return;
        }

        setLoading(true);
        Log.d(TAG, "جاري التحقق من الكود: " + codeId);

        // التحقق من كود الفصل في Appwrite
        AppwriteOps.getDocument(
                AppwriteCollections.DATABASE_ID,
                AppwriteCollections.CLASS_CODES,
                codeId,
                new AppwriteOps.Cb<io.appwrite.models.Document<Map<String, Object>>>() {
                    @Override
                    public void onSuccess(@Nullable io.appwrite.models.Document<Map<String, Object>> document) {
                        runOnUiThread(() -> {
                            setLoading(false);
                            Log.d(TAG, "✓ الكود موجود: " + codeId);

                            Map<String, Object> data = document.getData();

                            // التحقق من أن الكود نشط
                            Object activeVal = data.get(AppwriteCollections.FIELD_ACTIVE);
                            if (Boolean.FALSE.equals(activeVal)) {
                                Log.d(TAG, "الكود غير نشط");
                                layoutCode.setError(getString(R.string.student_gate_error_code_inactive));
                                return;
                            }

                            Object teacherIdVal = data.get(AppwriteCollections.FIELD_TEACHER_ID);
                            String teacherId = teacherIdVal != null ? teacherIdVal.toString() : "";
                            if (TextUtils.isEmpty(teacherId)) {
                                Log.e(TAG, "teacherId فارغ في الكود");
                                layoutCode.setError(getString(R.string.student_gate_error_code_invalid));
                                return;
                            }

                            Log.d(TAG, "✓ teacherId=" + teacherId + " — جاري الدخول");

                            // حفظ الجلسة محلياً
                            StudentSession.save(StudentGateActivity.this, name, codeId, teacherId);

                            // حفظ/تحديث سجل الطالب في Appwrite
                            String now = Instant.now().toString();
                            Student student = new Student(null, name, codeId, teacherId, 1, now, now);
                            repository.upsertStudent(student, null);

                            goMain();
                        });
                    }

                    @Override
                    public void onFailure(@Nullable String errorMessage) {
                        Log.e(TAG, "✗ getDocument فشل: " + errorMessage);
                        runOnUiThread(() -> {
                            setLoading(false);
                            // إذا كان الكود غير موجود نعرض رسالة واضحة
                            if (errorMessage != null && (
                                    errorMessage.contains("not found") ||
                                    errorMessage.contains("404") ||
                                    errorMessage.contains("could not be found"))) {
                                layoutCode.setError(getString(R.string.student_gate_error_code_unknown));
                            } else {
                                Toast.makeText(StudentGateActivity.this,
                                        getString(R.string.student_gate_error_network)
                                                + "\n" + errorMessage,
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                });
    }

    private void goMain() {
        startActivity(new Intent(this, BeginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnEnter.setEnabled(!loading);
    }

    private static String textOf(@Nullable TextInputEditText field) {
        if (field == null || field.getText() == null) return "";
        return field.getText().toString().trim();
    }
}

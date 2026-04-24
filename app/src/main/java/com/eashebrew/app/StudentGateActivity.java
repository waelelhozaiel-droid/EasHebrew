package com.eashebrew.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class StudentGateActivity extends AppCompatActivity {

    private TextInputLayout layoutName;
    private TextInputLayout layoutCode;
    private TextInputEditText inputName;
    private TextInputEditText inputCode;
    private MaterialButton btnEnter;
    private ProgressBar progress;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (StudentSession.hasSession(this)) {
            goMain();
            return;
        }
        setContentView(R.layout.activity_student_gate);
        layoutName = findViewById(R.id.layout_student_name);
        layoutCode = findViewById(R.id.layout_class_code);
        inputName = findViewById(R.id.input_student_name);
        inputCode = findViewById(R.id.input_class_code);
        btnEnter = findViewById(R.id.btn_student_enter);
        progress = findViewById(R.id.progress_gate);

        btnEnter.setOnClickListener(v -> attemptEnter());
    }

    private void attemptEnter() {
        layoutName.setError(null);
        layoutCode.setError(null);
        String name = textOf(inputName);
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
        FirebaseFirestore.getInstance()
                .collection(FirestoreCollections.CLASS_CODES)
                .document(codeId)
                .get()
                .addOnCompleteListener(this, task -> {
                    setLoading(false);
                    if (!task.isSuccessful() || task.getResult() == null) {
                        Toast.makeText(this, R.string.student_gate_error_network, Toast.LENGTH_LONG).show();
                        return;
                    }
                    DocumentSnapshot doc = task.getResult();
                    if (!doc.exists()) {
                        layoutCode.setError(getString(R.string.student_gate_error_code_unknown));
                        return;
                    }
                    Boolean active = doc.getBoolean(FirestoreCollections.FIELD_ACTIVE);
                    if (Boolean.FALSE.equals(active)) {
                        layoutCode.setError(getString(R.string.student_gate_error_code_inactive));
                        return;
                    }
                    String teacherUid = doc.getString(FirestoreCollections.FIELD_TEACHER_UID);
                    if (TextUtils.isEmpty(teacherUid)) {
                        layoutCode.setError(getString(R.string.student_gate_error_code_invalid));
                        return;
                    }
                    StudentSession.save(this, name, codeId, teacherUid);
                    goMain();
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

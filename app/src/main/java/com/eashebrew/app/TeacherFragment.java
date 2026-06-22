package com.eashebrew.app;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.eashebrew.app.model.ClassCode;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import io.appwrite.models.Document;
import io.appwrite.models.DocumentList;
import io.appwrite.models.User;

/**
 * לשונית המורה — ניהול קודי משימה וצפייה בסטטיסטיקה.
 * משתמש ב-Appwrite Authentication ו-Appwrite Database בלבד.
 */
public class TeacherFragment extends Fragment {

    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int NUMERIC_CODE_MIN    = 100_000;
    private static final int NUMERIC_CODE_RANGE  = 900_000;

    private final Random random = new Random();

    // ── מצב ──────────────────────────────────────────────────────────
    /** מזהה המשתמש הנוכחי (מ-Appwrite Account) */
    private @Nullable String currentUserId;
    /** אימייל המשתמש הנוכחי */
    private @Nullable String currentUserEmail;
    /** שם התצוגה */
    private @Nullable String currentDisplayName;

    private boolean registerMode;

    // ── Views ─────────────────────────────────────────────────────────
    private View panelAuth;
    private View panelSignedIn;
    private TextView textSignedIn;
    private MaterialButtonToggleGroup toggleMode;
    private TextInputLayout layoutDisplayName;
    private TextInputLayout layoutEmail;
    private TextInputLayout layoutPassword;
    private TextInputLayout layoutConfirmPassword;
    private TextInputLayout layoutPurchaseCode;
    private TextInputEditText inputDisplayName;
    private TextInputEditText inputEmail;
    private TextInputEditText inputPassword;
    private TextInputEditText inputConfirmPassword;
    private TextInputEditText inputPurchaseCode;
    private MaterialButton btnSubmit;
    private ProgressBar progressAuth;

    private MaterialButton btnCreateClassCode;
    private MaterialButton btnShowStats;
    private TextView textCodesList;
    private TextView textStats;
    private TextInputEditText inputNewCodeLabel;
    private TextInputLayout layoutNewCodeLabel;
    private TextInputLayout layoutStatsClassCode;
    private TextInputEditText inputStatsClassCode;
    private ProgressBar progressDashboard;

    // ── AppwriteRepository ────────────────────────────────────────────
    private final AppwriteRepository repository = new AppwriteRepository();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_teacher, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        panelAuth          = view.findViewById(R.id.teacher_panel_auth);
        panelSignedIn      = view.findViewById(R.id.teacher_panel_signed_in);
        textSignedIn       = view.findViewById(R.id.text_teacher_signed_in);
        toggleMode         = view.findViewById(R.id.toggle_auth_mode);
        layoutDisplayName  = view.findViewById(R.id.layout_display_name);
        layoutEmail        = view.findViewById(R.id.layout_email);
        layoutPassword     = view.findViewById(R.id.layout_password);
        layoutConfirmPassword = view.findViewById(R.id.layout_confirm_password);
        layoutPurchaseCode = view.findViewById(R.id.layout_purchase_code);
        inputDisplayName   = view.findViewById(R.id.input_display_name);
        inputEmail         = view.findViewById(R.id.input_email);
        inputPassword      = view.findViewById(R.id.input_password);
        inputConfirmPassword = view.findViewById(R.id.input_confirm_password);
        inputPurchaseCode  = view.findViewById(R.id.input_purchase_code);
        btnSubmit          = view.findViewById(R.id.btn_submit);
        progressAuth       = view.findViewById(R.id.progress_auth);

        btnCreateClassCode = view.findViewById(R.id.btn_create_class_code);
        btnShowStats       = view.findViewById(R.id.btn_show_teacher_stats);
        textCodesList      = view.findViewById(R.id.text_teacher_codes_list);
        textStats          = view.findViewById(R.id.text_teacher_stats);
        inputNewCodeLabel  = view.findViewById(R.id.input_new_code_label);
        layoutNewCodeLabel = view.findViewById(R.id.layout_new_code_label);
        layoutStatsClassCode = view.findViewById(R.id.layout_stats_class_code);
        inputStatsClassCode  = view.findViewById(R.id.input_stats_class_code);
        progressDashboard  = view.findViewById(R.id.progress_teacher_dashboard);

        view.findViewById(R.id.btn_teacher_logout).setOnClickListener(v -> attemptLogout());
        btnCreateClassCode.setOnClickListener(v -> createClassCodeClicked());
        btnShowStats.setOnClickListener(v -> loadStatsForClass());

        toggleMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            registerMode = checkedId == R.id.btn_mode_register;
            updateModeUi();
        });
        registerMode = toggleMode.getCheckedButtonId() == R.id.btn_mode_register;
        updateModeUi();

        btnSubmit.setOnClickListener(v -> {
            if (registerMode) attemptRegister();
            else              attemptLogin();
        });

        // فحص الجلسة الحالية عند فتح اللسونية
        checkCurrentSession();
    }

    // ════════════════════════════════════════════════════════════════════
    // Auth
    // ════════════════════════════════════════════════════════════════════

    /** يتحقق إذا كان هناك جلسة نشطة في Appwrite */
    private void checkCurrentSession() {
        AppwriteOps.getAccount(new AppwriteOps.Cb<User<Map<String, Object>>>() {
            @Override
            public void onSuccess(User<Map<String, Object>> user) {
                if (user == null || !isAdded()) return;
                requireActivity().runOnUiThread(() -> onSignedIn(user));
            }
            @Override
            public void onFailure(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> showAuthPanel());
            }
        });
    }

    private void attemptLogin() {
        clearFieldErrors();
        String email    = textOf(inputEmail);
        String password = textOf(inputPassword);
        if (!validateEmail(email) || !validatePasswordPresent(password)) return;

        setAuthLoading(true);
        AppwriteOps.createEmailSession(email, password, new AppwriteOps.Cb<Object>() {
            @Override public void onSuccess(Object result) {
                // جلب بيانات الحساب بعد تسجيل الدخول
                AppwriteOps.getAccount(new AppwriteOps.Cb<User<Map<String, Object>>>() {
                    @Override public void onSuccess(User<Map<String, Object>> user) {
                        if (!isAdded()) return;
                        requireActivity().runOnUiThread(() -> {
                            setAuthLoading(false);
                            if (user != null) onSignedIn(user);
                        });
                    }
                    @Override public void onFailure(String msg) {
                        if (!isAdded()) return;
                        requireActivity().runOnUiThread(() -> {
                            setAuthLoading(false);
                            showAuthError(msg);
                        });
                    }
                });
            }
            @Override public void onFailure(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    setAuthLoading(false);
                    showAuthError(message);
                });
            }
        });
    }

    private void attemptRegister() {
        clearFieldErrors();
        String displayName = textOf(inputDisplayName);
        String email       = textOf(inputEmail);
        String password    = textOf(inputPassword);
        String confirm     = textOf(inputConfirmPassword);
        String purchaseCode = textOf(inputPurchaseCode);

        if (!validateEmail(email))             return;
        if (!validatePasswordPresent(password)) return;
        if (password.length() < MIN_PASSWORD_LENGTH) {
            layoutPassword.setError(getString(R.string.teacher_error_password_short));
            return;
        }
        if (!password.equals(confirm)) {
            layoutConfirmPassword.setError(getString(R.string.teacher_error_password_mismatch));
            return;
        }
        if (TextUtils.isEmpty(purchaseCode)) {
            layoutPurchaseCode.setError(getString(R.string.teacher_error_purchase_code_required));
            return;
        }
        if (!BeginActivity.isValidTeacherPurchaseCode(purchaseCode)) {
            layoutPurchaseCode.setError(getString(R.string.teacher_error_purchase_code_invalid));
            return;
        }

        setAuthLoading(true);
        AppwriteOps.createAccount(email, password, displayName,
                new AppwriteOps.Cb<User<Map<String, Object>>>() {
                    @Override public void onSuccess(User<Map<String, Object>> user) {
                        // تسجيل دخول تلقائي بعد إنشاء الحساب
                        AppwriteOps.createEmailSession(email, password, new AppwriteOps.Cb<Object>() {
                            @Override public void onSuccess(Object r) {
                                if (!isAdded()) return;
                                requireActivity().runOnUiThread(() -> {
                                    setAuthLoading(false);
                                    if (user != null) onSignedIn(user);
                                });
                            }
                            @Override public void onFailure(String msg) {
                                if (!isAdded()) return;
                                requireActivity().runOnUiThread(() -> {
                                    setAuthLoading(false);
                                    showAuthError(msg);
                                });
                            }
                        });
                    }
                    @Override public void onFailure(String message) {
                        if (!isAdded()) return;
                        requireActivity().runOnUiThread(() -> {
                            setAuthLoading(false);
                            showAuthError(message);
                        });
                    }
                });
    }

    private void attemptLogout() {
        AppwriteOps.deleteSession(new AppwriteOps.Cb<Object>() {
            @Override public void onSuccess(Object r) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    currentUserId      = null;
                    currentUserEmail   = null;
                    currentDisplayName = null;
                    showAuthPanel();
                });
            }
            @Override public void onFailure(String msg) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show());
            }
        });
    }

    /** يُستدعى بعد تسجيل دخول ناجح */
    private void onSignedIn(@NonNull User<Map<String, Object>> user) {
        currentUserId      = user.getId();
        currentUserEmail   = user.getEmail();
        currentDisplayName = user.getName();

        panelAuth.setVisibility(View.GONE);
        panelSignedIn.setVisibility(View.VISIBLE);

        String display = TextUtils.isEmpty(currentDisplayName) ? currentUserEmail : currentDisplayName;
        textSignedIn.setText(getString(R.string.teacher_signed_in_line, display, currentUserEmail));
        textStats.setText(getString(R.string.teacher_stats_flow_hint));

        loadTeacherCodes();
    }

    private void showAuthPanel() {
        if (panelAuth != null) panelAuth.setVisibility(View.VISIBLE);
        if (panelSignedIn != null) panelSignedIn.setVisibility(View.GONE);
    }

    // ════════════════════════════════════════════════════════════════════
    // class_codes
    // ════════════════════════════════════════════════════════════════════

    private void createClassCodeClicked() {
        if (TextUtils.isEmpty(currentUserId) || getContext() == null) return;
        layoutNewCodeLabel.setError(null);
        String label = textOf(inputNewCodeLabel);
        if (label.length() > 120) {
            layoutNewCodeLabel.setError(getString(R.string.teacher_new_code_label_long));
            return;
        }
        if (TextUtils.isEmpty(label)) {
            label = getString(R.string.teacher_default_task_label);
        }
        setDashboardLoading(true);
        tryCreateUniqueClassCode(currentUserId, label, 0);
    }

    private void tryCreateUniqueClassCode(@NonNull String teacherId,
                                          @NonNull String label, int depth) {
        if (depth > 28) {
            setDashboardLoading(false);
            Toast.makeText(requireContext(), R.string.teacher_create_code_failed, Toast.LENGTH_LONG).show();
            return;
        }
        final String codeId = String.valueOf(NUMERIC_CODE_MIN + random.nextInt(NUMERIC_CODE_RANGE));

        // تحقق من أن الكود غير موجود
        AppwriteOps.getDocument(
                AppwriteCollections.DATABASE_ID,
                AppwriteCollections.CLASS_CODES,
                codeId,
                new AppwriteOps.Cb<Document<Map<String, Object>>>() {
                    @Override public void onSuccess(Document<Map<String, Object>> doc) {
                        // الكود موجود — جرب غيره
                        if (!isAdded()) return;
                        requireActivity().runOnUiThread(() ->
                                tryCreateUniqueClassCode(teacherId, label, depth + 1));
                    }
                    @Override public void onFailure(String msg) {
                        // الكود غير موجود — أنشئه
                        ClassCode classCode = new ClassCode(
                                codeId, teacherId, label, true, Instant.now().toString()
                        );
                        repository.createClassCode(classCode, new AppwriteRepository.OperationCallback() {
                            @Override public void onSuccess() {
                                if (!isAdded()) return;
                                requireActivity().runOnUiThread(() -> {
                                    setDashboardLoading(false);
                                    Toast.makeText(requireContext(),
                                            getString(R.string.teacher_create_code_success, codeId),
                                            Toast.LENGTH_LONG).show();
                                    loadTeacherCodes();
                                });
                            }
                            @Override public void onFailure(String error) {
                                if (!isAdded()) return;
                                requireActivity().runOnUiThread(() -> {
                                    setDashboardLoading(false);
                                    Toast.makeText(requireContext(),
                                            R.string.teacher_create_code_failed, Toast.LENGTH_LONG).show();
                                });
                            }
                        });
                    }
                });
    }

    private void loadTeacherCodes() {
        if (TextUtils.isEmpty(currentUserId) || textCodesList == null) return;
        setDashboardLoading(true);

        repository.getClassCodesForTeacher(currentUserId, new AppwriteRepository.ListCallback() {
            @Override
            public void onSuccess(@Nullable DocumentList<Map<String, Object>> documents) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    setDashboardLoading(false);
                    if (documents == null || documents.getTotal() == 0) {
                        textCodesList.setText(getString(R.string.teacher_codes_empty));
                        return;
                    }
                    // ترتيب بالأحدث أولاً
                    List<Document<Map<String, Object>>> docs = new ArrayList<>(documents.getDocuments());
                    docs.sort((a, b) -> {
                        String ca = (String) a.getData().get(AppwriteCollections.FIELD_CREATED_AT);
                        String cb2 = (String) b.getData().get(AppwriteCollections.FIELD_CREATED_AT);
                        if (ca == null) return 1;
                        if (cb2 == null) return -1;
                        return cb2.compareTo(ca);
                    });
                    StringBuilder sb = new StringBuilder();
                    sb.append("↓ הקוד לתלמידים — שם המשימה\n\n");
                    for (Document<Map<String, Object>> d : docs) {
                        String id  = d.getId();
                        Object lbl = d.getData().get(AppwriteCollections.FIELD_LABEL);
                        sb.append("📋 ").append(id);
                        if (lbl != null && !lbl.toString().isEmpty()) {
                            sb.append("  ←  ").append(lbl);
                        }
                        sb.append('\n');
                    }
                    textCodesList.setText(sb.toString().trim());
                });
            }
            @Override
            public void onFailure(@Nullable String errorMessage) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    setDashboardLoading(false);
                    textCodesList.setText(getString(R.string.teacher_codes_load_error));
                });
            }
        });
    }

    // ════════════════════════════════════════════════════════════════════
    // إحصائيات
    // ════════════════════════════════════════════════════════════════════

    private void loadStatsForClass() {
        if (TextUtils.isEmpty(currentUserId) || textStats == null) return;
        layoutStatsClassCode.setError(null);

        String codeId = ClassCodeUtils.normalizeNumericClassCode(textOf(inputStatsClassCode));
        if (codeId.isEmpty()) {
            layoutStatsClassCode.setError(getString(R.string.teacher_stats_error_code));
            return;
        }

        setDashboardLoading(true);

        repository.getLessonResultsForClass(codeId, new AppwriteRepository.ListCallback() {
            @Override
            public void onSuccess(@Nullable DocumentList<Map<String, Object>> documents) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    setDashboardLoading(false);
                    if (documents == null || documents.getTotal() == 0) {
                        textStats.setText(getString(R.string.teacher_stats_class_header, codeId)
                                + "\n\n" + getString(R.string.teacher_stats_empty_class));
                        return;
                    }

                    List<Document<Map<String, Object>>> docs = documents.getDocuments();

                    // تجميع النتائج حسب الطالب
                    Map<String, List<Document<Map<String, Object>>>> byStudent = new HashMap<>();
                    for (Document<Map<String, Object>> d : docs) {
                        Object nameObj = d.getData().get(AppwriteCollections.FIELD_STUDENT_NAME);
                        String name = nameObj != null ? nameObj.toString().trim() : "";
                        if (name.isEmpty()) name = getString(R.string.teacher_stats_unknown_student);
                        byStudent.computeIfAbsent(name, k -> new ArrayList<>()).add(d);
                    }

                    List<String> names = new ArrayList<>(byStudent.keySet());
                    Collections.sort(names, java.text.Collator.getInstance(new Locale("he", "IL")));

                    StringBuilder sb = new StringBuilder();
                    sb.append(getString(R.string.teacher_stats_class_header, codeId));
                    sb.append('\n');
                    sb.append(getString(R.string.teacher_stats_students_count, names.size()));

                    for (String studentName : names) {
                        List<Document<Map<String, Object>>> studentDocs = byStudent.get(studentName);
                        if (studentDocs == null) continue;
                        sb.append("\n\n— ").append(studentName).append(" —\n");
                        appendStudentStats(sb, studentDocs);
                    }
                    textStats.setText(sb.toString().trim());
                });
            }
            @Override
            public void onFailure(@Nullable String errorMessage) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    setDashboardLoading(false);
                    textStats.setText(getString(R.string.teacher_stats_load_error));
                });
            }
        });
    }

    private void appendStudentStats(
            @NonNull StringBuilder sb,
            @NonNull List<Document<Map<String, Object>>> docs) {

        Map<Integer, int[]> byLevel = new LinkedHashMap<>();
        for (Document<Map<String, Object>> d : docs) {
            Object lvlObj = d.getData().get(AppwriteCollections.FIELD_LEVEL);
            Object corObj = d.getData().get(AppwriteCollections.FIELD_CORRECT_COUNT);
            Object totObj = d.getData().get(AppwriteCollections.FIELD_TOTAL_COUNT);
            int lvl = lvlObj instanceof Number ? ((Number) lvlObj).intValue() : 0;
            int cor = corObj instanceof Number ? ((Number) corObj).intValue() : 0;
            int tot = totObj instanceof Number ? ((Number) totObj).intValue() : 0;
            int[] agg = byLevel.computeIfAbsent(lvl, k -> new int[]{0, 0});
            agg[0] += cor;
            agg[1] += tot;
        }
        sb.append(getString(R.string.teacher_stats_section_practice)).append(":\n");
        for (Map.Entry<Integer, int[]> e : byLevel.entrySet()) {
            int[] v = e.getValue();
            int pct = v[1] > 0 ? (int) Math.round(v[0] * 100.0 / v[1]) : 0;
            sb.append("  • ").append(getString(R.string.teacher_stats_student_block, ""))
              .append("רמה ").append(e.getKey()).append(": ")
              .append(v[0]).append("/").append(v[1])
              .append(" (").append(pct).append("%)\n");
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // UI helpers
    // ════════════════════════════════════════════════════════════════════

    private void updateModeUi() {
        int v = registerMode ? View.VISIBLE : View.GONE;
        layoutPurchaseCode.setVisibility(v);
        layoutDisplayName.setVisibility(v);
        layoutConfirmPassword.setVisibility(v);
        btnSubmit.setText(registerMode
                ? getString(R.string.teacher_register_submit)
                : getString(R.string.teacher_login_submit));
        clearFieldErrors();
    }

    private void clearFieldErrors() {
        layoutEmail.setError(null);
        layoutPassword.setError(null);
        layoutConfirmPassword.setError(null);
        layoutDisplayName.setError(null);
        layoutPurchaseCode.setError(null);
    }

    private void setAuthLoading(boolean loading) {
        if (progressAuth == null) return;
        progressAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!loading);
        toggleMode.setEnabled(!loading);
    }

    private void setDashboardLoading(boolean loading) {
        if (progressDashboard != null)
            progressDashboard.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (btnCreateClassCode != null) btnCreateClassCode.setEnabled(!loading);
        if (btnShowStats != null)       btnShowStats.setEnabled(!loading);
        if (inputStatsClassCode != null) inputStatsClassCode.setEnabled(!loading);
    }

    private void showAuthError(@Nullable String message) {
        if (message == null) message = getString(R.string.teacher_error_unknown);
        // ترجمة رسائل Appwrite الشائعة
        String msg = message.toLowerCase(Locale.ROOT);
        String display;
        if (msg.contains("invalid credentials") || msg.contains("invalid email") || msg.contains("password")) {
            display = getString(R.string.teacher_error_invalid_credentials);
        } else if (msg.contains("already exists") || msg.contains("email already")) {
            display = getString(R.string.teacher_error_email_in_use);
        } else if (msg.contains("user not found") || msg.contains("not found")) {
            display = getString(R.string.teacher_error_user_not_found);
        } else {
            display = getString(R.string.teacher_error_generic, message);
        }
        Toast.makeText(requireContext(), display, Toast.LENGTH_LONG).show();
    }

    private boolean validateEmail(String email) {
        if (TextUtils.isEmpty(email)) {
            layoutEmail.setError(getString(R.string.teacher_error_email_required));
            return false;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError(getString(R.string.teacher_error_email_invalid));
            return false;
        }
        return true;
    }

    private boolean validatePasswordPresent(String password) {
        if (TextUtils.isEmpty(password)) {
            layoutPassword.setError(getString(R.string.teacher_error_password_required));
            return false;
        }
        return true;
    }

    @NonNull
    private static String textOf(@Nullable TextInputEditText field) {
        if (field == null || field.getText() == null) return "";
        return field.getText().toString().trim();
    }
}

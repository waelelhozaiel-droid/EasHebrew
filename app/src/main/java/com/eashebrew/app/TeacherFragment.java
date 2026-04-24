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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class TeacherFragment extends Fragment {

    private static final int MIN_PASSWORD_LENGTH = 6;
    /** קוד כיתה: 6 ספרות, טווח כולל [100000, 999999] */
    private static final int NUMERIC_CODE_MIN = 100_000;
    private static final int NUMERIC_CODE_RANGE = 900_000;
    /** מקסימום אירועים לשאילתה אחת — קיבוץ לפי תלמיד בצד הלקוח. */
    private static final int STATS_QUERY_LIMIT = 2000;

    private final Random random = new Random();

    private FirebaseAuth auth;
    private final FirebaseAuth.AuthStateListener authStateListener =
            firebaseAuth -> updateSignedInPanels();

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

    private boolean registerMode;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_teacher, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        auth = FirebaseAuth.getInstance();

        panelAuth = view.findViewById(R.id.teacher_panel_auth);
        panelSignedIn = view.findViewById(R.id.teacher_panel_signed_in);
        textSignedIn = view.findViewById(R.id.text_teacher_signed_in);
        toggleMode = view.findViewById(R.id.toggle_auth_mode);
        layoutDisplayName = view.findViewById(R.id.layout_display_name);
        layoutEmail = view.findViewById(R.id.layout_email);
        layoutPassword = view.findViewById(R.id.layout_password);
        layoutConfirmPassword = view.findViewById(R.id.layout_confirm_password);
        layoutPurchaseCode = view.findViewById(R.id.layout_purchase_code);
        inputDisplayName = view.findViewById(R.id.input_display_name);
        inputEmail = view.findViewById(R.id.input_email);
        inputPassword = view.findViewById(R.id.input_password);
        inputConfirmPassword = view.findViewById(R.id.input_confirm_password);
        inputPurchaseCode = view.findViewById(R.id.input_purchase_code);
        btnSubmit = view.findViewById(R.id.btn_submit);
        progressAuth = view.findViewById(R.id.progress_auth);

        btnCreateClassCode = view.findViewById(R.id.btn_create_class_code);
        btnShowStats = view.findViewById(R.id.btn_show_teacher_stats);
        textCodesList = view.findViewById(R.id.text_teacher_codes_list);
        textStats = view.findViewById(R.id.text_teacher_stats);
        inputNewCodeLabel = view.findViewById(R.id.input_new_code_label);
        layoutNewCodeLabel = view.findViewById(R.id.layout_new_code_label);
        layoutStatsClassCode = view.findViewById(R.id.layout_stats_class_code);
        inputStatsClassCode = view.findViewById(R.id.input_stats_class_code);
        progressDashboard = view.findViewById(R.id.progress_teacher_dashboard);

        view.findViewById(R.id.btn_teacher_logout).setOnClickListener(v -> auth.signOut());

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
            if (registerMode) {
                attemptRegister();
            } else {
                attemptLogin();
            }
        });

        updateSignedInPanels();
    }

    @Override
    public void onStart() {
        super.onStart();
        auth.addAuthStateListener(authStateListener);
    }

    @Override
    public void onStop() {
        auth.removeAuthStateListener(authStateListener);
        super.onStop();
    }

    private void updateSignedInPanels() {
        if (panelAuth == null || panelSignedIn == null) return;
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            panelAuth.setVisibility(View.GONE);
            panelSignedIn.setVisibility(View.VISIBLE);
            String email = user.getEmail() != null ? user.getEmail() : "";
            String display = user.getDisplayName();
            if (!TextUtils.isEmpty(display)) {
                textSignedIn.setText(getString(R.string.teacher_signed_in_line, display, email));
            } else {
                textSignedIn.setText(getString(R.string.teacher_signed_in_message, email));
            }
            loadTeacherCodes();
            textStats.setText(getString(R.string.teacher_stats_flow_hint));
        } else {
            panelAuth.setVisibility(View.VISIBLE);
            panelSignedIn.setVisibility(View.GONE);
        }
    }

    private void createClassCodeClicked() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || getContext() == null) return;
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
        tryCreateUniqueClassCode(user.getUid(), label, 0);
    }

    private void tryCreateUniqueClassCode(@NonNull String teacherUid, @NonNull String label, int depth) {
        if (depth > 28) {
            setDashboardLoading(false);
            Toast.makeText(requireContext(), R.string.teacher_create_code_failed, Toast.LENGTH_LONG).show();
            return;
        }
        final String codeId = randomSixDigitClassCode();
        FirebaseFirestore.getInstance()
                .collection(FirestoreCollections.CLASS_CODES)
                .document(codeId)
                .get()
                .addOnCompleteListener(requireActivity(), task -> {
                    if (!task.isSuccessful() || task.getResult() == null) {
                        setDashboardLoading(false);
                        Toast.makeText(requireContext(), R.string.teacher_codes_load_error, Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (task.getResult().exists()) {
                        tryCreateUniqueClassCode(teacherUid, label, depth + 1);
                        return;
                    }
                    Map<String, Object> data = new HashMap<>();
                    data.put(FirestoreCollections.FIELD_TEACHER_UID, teacherUid);
                    data.put(FirestoreCollections.FIELD_LABEL, label);
                    data.put(FirestoreCollections.FIELD_ACTIVE, true);
                    data.put(FirestoreCollections.FIELD_CREATED_AT, FieldValue.serverTimestamp());
                    FirebaseFirestore.getInstance()
                            .collection(FirestoreCollections.CLASS_CODES)
                            .document(codeId)
                            .set(data)
                            .addOnCompleteListener(requireActivity(), setTask -> {
                                setDashboardLoading(false);
                                if (!setTask.isSuccessful()) {
                                    Toast.makeText(requireContext(), R.string.teacher_create_code_failed, Toast.LENGTH_LONG).show();
                                    return;
                                }
                                Toast.makeText(requireContext(),
                                        getString(R.string.teacher_create_code_success, codeId),
                                        Toast.LENGTH_LONG).show();
                                loadTeacherCodes();
                            });
                });
    }

    /** 6 ספרות, ללא כפילות — נבדק מול Firestore לפני שמירה. */
    @NonNull
    private String randomSixDigitClassCode() {
        return String.valueOf(NUMERIC_CODE_MIN + random.nextInt(NUMERIC_CODE_RANGE));
    }

    private void loadTeacherCodes() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || textCodesList == null) return;
        setDashboardLoading(true);
        FirebaseFirestore.getInstance()
                .collection(FirestoreCollections.CLASS_CODES)
                .whereEqualTo(FirestoreCollections.FIELD_TEACHER_UID, user.getUid())
                .get()
                .addOnCompleteListener(requireActivity(), task -> {
                    setDashboardLoading(false);
                    if (!task.isSuccessful() || task.getResult() == null) {
                        textCodesList.setText(getString(R.string.teacher_codes_load_error));
                        return;
                    }
                    List<DocumentSnapshot> docs = new ArrayList<>(task.getResult().getDocuments());
                    docs.sort((a, b) -> {
                        Timestamp ta = a.getTimestamp(FirestoreCollections.FIELD_CREATED_AT);
                        Timestamp tb = b.getTimestamp(FirestoreCollections.FIELD_CREATED_AT);
                        if (ta == null) return tb == null ? 0 : 1;
                        if (tb == null) return -1;
                        return tb.compareTo(ta);
                    });
                    if (docs.isEmpty()) {
                        textCodesList.setText(getString(R.string.teacher_codes_empty));
                        return;
                    }
                    StringBuilder sb = new StringBuilder();
                    for (DocumentSnapshot d : docs) {
                        String id = d.getId();
                        String lab = d.getString(FirestoreCollections.FIELD_LABEL);
                        if (lab == null) lab = "";
                        sb.append("• ").append(id);
                        if (!lab.isEmpty()) {
                            sb.append(" — ").append(lab);
                        }
                        sb.append('\n');
                    }
                    textCodesList.setText(sb.toString().trim());
                });
    }

    private void loadStatsForClass() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || textStats == null) return;
        layoutStatsClassCode.setError(null);

        String codeId = ClassCodeUtils.normalizeNumericClassCode(textOf(inputStatsClassCode));
        if (codeId.isEmpty()) {
            layoutStatsClassCode.setError(getString(R.string.teacher_stats_error_code));
            return;
        }

        setDashboardLoading(true);
        final String uid = user.getUid();

        FirebaseFirestore.getInstance()
                .collection(FirestoreCollections.CLASS_CODES)
                .document(codeId)
                .get()
                .addOnCompleteListener(requireActivity(), codeTask -> {
                    if (!codeTask.isSuccessful() || codeTask.getResult() == null) {
                        setDashboardLoading(false);
                        textStats.setText(getString(R.string.teacher_stats_load_error));
                        return;
                    }
                    DocumentSnapshot codeDoc = codeTask.getResult();
                    if (!codeDoc.exists()) {
                        setDashboardLoading(false);
                        layoutStatsClassCode.setError(getString(R.string.teacher_stats_wrong_code));
                        return;
                    }
                    if (!uid.equals(codeDoc.getString(FirestoreCollections.FIELD_TEACHER_UID))) {
                        setDashboardLoading(false);
                        layoutStatsClassCode.setError(getString(R.string.teacher_stats_wrong_code));
                        return;
                    }
                    if (Boolean.FALSE.equals(codeDoc.getBoolean(FirestoreCollections.FIELD_ACTIVE))) {
                        setDashboardLoading(false);
                        layoutStatsClassCode.setError(getString(R.string.teacher_stats_wrong_code));
                        return;
                    }

                    FirebaseFirestore.getInstance()
                            .collection(FirestoreCollections.PRACTICE_EVENTS)
                            .whereEqualTo(FirestoreCollections.FIELD_TEACHER_UID, uid)
                            .whereEqualTo(FirestoreCollections.FIELD_CLASS_CODE, codeId)
                            .limit(STATS_QUERY_LIMIT)
                            .get()
                            .addOnCompleteListener(requireActivity(), evTask -> {
                                setDashboardLoading(false);
                                if (!evTask.isSuccessful() || evTask.getResult() == null) {
                                    textStats.setText(getString(R.string.teacher_stats_load_error));
                                    return;
                                }
                                List<DocumentSnapshot> docs = evTask.getResult().getDocuments();
                                if (docs.isEmpty()) {
                                    textStats.setText(getString(R.string.teacher_stats_class_header, codeId)
                                            + "\n\n" + getString(R.string.teacher_stats_empty_class));
                                    return;
                                }

                                Map<String, List<DocumentSnapshot>> byStudent = new HashMap<>();
                                for (DocumentSnapshot d : docs) {
                                    String name = d.getString(FirestoreCollections.FIELD_STUDENT_NAME);
                                    if (name == null || name.trim().isEmpty()) {
                                        name = getString(R.string.teacher_stats_unknown_student);
                                    }
                                    byStudent.computeIfAbsent(name, k -> new ArrayList<>()).add(d);
                                }

                                Collator collator = Collator.getInstance(new Locale("he", "IL"));
                                List<String> names = new ArrayList<>(byStudent.keySet());
                                Collections.sort(names, collator);

                                StringBuilder sb = new StringBuilder();
                                sb.append(getString(R.string.teacher_stats_class_header, codeId));
                                sb.append('\n');
                                sb.append(getString(R.string.teacher_stats_students_count, names.size()));
                                if (docs.size() >= STATS_QUERY_LIMIT) {
                                    sb.append('\n');
                                    sb.append(getString(R.string.teacher_stats_truncated, STATS_QUERY_LIMIT));
                                }
                                for (String studentName : names) {
                                    List<DocumentSnapshot> studentDocs = byStudent.get(studentName);
                                    if (studentDocs == null) continue;
                                    sb.append("\n\n");
                                    sb.append("— ").append(getString(R.string.teacher_stats_student_block, studentName))
                                            .append(" —\n");
                                    appendPracticeLearningStats(sb, studentDocs);
                                }

                                textStats.setText(sb.toString().trim());
                            });
                });
    }

    /** מפריד אירועי תלמיד לתרגול / לימוד ומוסיף סיכומים ל־sb. */
    private void appendPracticeLearningStats(
            @NonNull StringBuilder sb,
            @NonNull List<DocumentSnapshot> docs
    ) {
        List<DocumentSnapshot> practice = new ArrayList<>();
        List<DocumentSnapshot> learning = new ArrayList<>();
        for (DocumentSnapshot d : docs) {
            String mode = d.getString(FirestoreCollections.FIELD_MODE);
            if (FirestoreCollections.MODE_LEARNING.equals(mode)) {
                learning.add(d);
            } else {
                practice.add(d);
            }
        }

        sb.append("— ").append(getString(R.string.teacher_stats_section_practice)).append(" —\n");
        if (practice.isEmpty()) {
            sb.append(getString(R.string.teacher_stats_section_empty)).append('\n');
        } else {
            sb.append(getString(R.string.teacher_stats_practice_total, practice.size())).append('\n');
            sb.append(getString(R.string.teacher_stats_by_focus)).append('\n');
            appendFocusLines(sb, practice, true);
        }

        sb.append("\n— ").append(getString(R.string.teacher_stats_section_learning)).append(" —\n");
        if (learning.isEmpty()) {
            sb.append(getString(R.string.teacher_stats_section_empty)).append('\n');
        } else {
            sb.append(getString(R.string.teacher_stats_learning_total, learning.size())).append('\n');
            sb.append(getString(R.string.teacher_stats_by_focus)).append('\n');
            appendFocusLines(sb, learning, false);
        }
    }

    private void appendFocusLines(
            @NonNull StringBuilder sb,
            @NonNull List<DocumentSnapshot> docs,
            boolean includeCorrect
    ) {
        Map<String, int[]> byFocus = new LinkedHashMap<>();
        for (DocumentSnapshot d : docs) {
            String focus = d.getString(FirestoreCollections.FIELD_FOCUS);
            if (focus == null) focus = "?";
            int[] agg = byFocus.computeIfAbsent(focus, k -> new int[]{0, 0});
            agg[0]++;
            if (includeCorrect) {
                Boolean ok = d.getBoolean(FirestoreCollections.FIELD_CORRECT);
                if (Boolean.TRUE.equals(ok)) {
                    agg[1]++;
                }
            }
        }
        for (Map.Entry<String, int[]> e : byFocus.entrySet()) {
            int[] v = e.getValue();
            sb.append("• ").append(e.getKey()).append(": ").append(v[0])
                    .append(" ").append(getString(R.string.teacher_stats_attempts));
            if (includeCorrect && v[1] > 0) {
                sb.append(" — ").append(getString(R.string.teacher_stats_correct_count, v[1]));
            }
            sb.append('\n');
        }
    }

    private void setDashboardLoading(boolean loading) {
        if (progressDashboard != null) {
            progressDashboard.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        if (btnCreateClassCode != null) btnCreateClassCode.setEnabled(!loading);
        if (btnShowStats != null) btnShowStats.setEnabled(!loading);
        if (inputStatsClassCode != null) inputStatsClassCode.setEnabled(!loading);
    }

    private void updateModeUi() {
        int extraVisibility = registerMode ? View.VISIBLE : View.GONE;
        layoutPurchaseCode.setVisibility(extraVisibility);
        layoutDisplayName.setVisibility(extraVisibility);
        layoutConfirmPassword.setVisibility(extraVisibility);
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

    private void attemptLogin() {
        clearFieldErrors();
        String email = textOf(inputEmail);
        String password = textOf(inputPassword);

        if (!validateEmail(email)) return;
        if (!validatePasswordPresent(password)) return;

        setLoading(true);
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity(), task -> {
                    setLoading(false);
                    if (!task.isSuccessful()) {
                        toastAuthError(task.getException());
                    }
                });
    }

    private void attemptRegister() {
        clearFieldErrors();
        String displayName = textOf(inputDisplayName);
        String email = textOf(inputEmail);
        String password = textOf(inputPassword);
        String confirm = textOf(inputConfirmPassword);

        if (!validateEmail(email)) return;
        if (!validatePasswordPresent(password)) return;
        if (password.length() < MIN_PASSWORD_LENGTH) {
            layoutPassword.setError(getString(R.string.teacher_error_password_short));
            return;
        }
        if (!password.equals(confirm)) {
            layoutConfirmPassword.setError(getString(R.string.teacher_error_password_mismatch));
            return;
        }

        String rawPurchaseCode = textOf(inputPurchaseCode);
        if (TextUtils.isEmpty(rawPurchaseCode)) {
            layoutPurchaseCode.setError(getString(R.string.teacher_error_purchase_code_required));
            return;
        }
        if (!BeginActivity.isValidTeacherPurchaseCode(rawPurchaseCode)) {
            layoutPurchaseCode.setError(getString(R.string.teacher_error_purchase_code_invalid));
            return;
        }

        setLoading(true);
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity(), task -> {
                    if (!task.isSuccessful()) {
                        setLoading(false);
                        toastAuthError(task.getException());
                        return;
                    }
                    FirebaseUser user = auth.getCurrentUser();
                    if (user == null) {
                        setLoading(false);
                        Toast.makeText(requireContext(), R.string.teacher_error_unknown, Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!TextUtils.isEmpty(displayName.trim())) {
                        UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder()
                                .setDisplayName(displayName.trim())
                                .build();
                        user.updateProfile(profile)
                                .addOnCompleteListener(requireActivity(), t -> setLoading(false));
                    } else {
                        setLoading(false);
                    }
                });
    }

    private void setLoading(boolean loading) {
        if (progressAuth == null) return;
        progressAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!loading);
        toggleMode.setEnabled(!loading);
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

    private void toastAuthError(@Nullable Exception e) {
        String message = getString(R.string.teacher_error_unknown);
        if (e instanceof FirebaseAuthWeakPasswordException) {
            message = getString(R.string.teacher_error_weak_password);
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            message = getString(R.string.teacher_error_invalid_credentials);
        } else if (e instanceof FirebaseAuthInvalidUserException) {
            message = getString(R.string.teacher_error_user_not_found);
        } else if (e instanceof FirebaseAuthUserCollisionException) {
            message = getString(R.string.teacher_error_email_in_use);
        } else if (e != null && e.getLocalizedMessage() != null && !e.getLocalizedMessage().isEmpty()) {
            message = getString(R.string.teacher_error_generic, e.getLocalizedMessage());
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }
}

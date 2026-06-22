package com.eashebrew.app;

import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class BeginActivity extends AppCompatActivity {

    /** כניסה ממסך «כניסת מורה» — ללא חובת סשן תלמיד. */
    public static final String EXTRA_BYPASS_STUDENT_GATE = "extra_bypass_student_gate";
    /** יחד עם {@link #EXTRA_BYPASS_STUDENT_GATE} — פותח את לשונית המורה. */
    public static final String EXTRA_OPEN_TEACHER_TAB = "extra_open_teacher_tab";

    private static final String STATE_BYPASS_STUDENT_GATE = "state_bypass_student_gate";

    private boolean bypassStudentGate;

    /**
     * קודי רכישה להרשמת מורה — קבועים באפליקציה (אחרי trim, "/" ← "-", אותיות גדולות).
     * לעריכה: עדכן את המערך לפני בניית גרסה.
     */
    private static final String[] TEACHER_PURCHASE_CODES_RAW = {
            "EH-REG-2025-01",
            "EH-REG-2025-02",
            "EH-REG-2025-03",
            "EH-REG-2025-04",
            "EH-REG-2025-05",
    };

    private static final Set<String> TEACHER_PURCHASE_CODES_NORMALIZED;

    static {
        HashSet<String> set = new HashSet<>();
        for (String code : TEACHER_PURCHASE_CODES_RAW) {
            String n = ClassCodeUtils.normalize(code);
            if (!n.isEmpty()) {
                set.add(n);
            }
        }
        TEACHER_PURCHASE_CODES_NORMALIZED = Collections.unmodifiableSet(set);
    }

    /** האם קוד הרכישה שהוזן תואם לאחד מהקודים הקבועים ב־{@link #TEACHER_PURCHASE_CODES_RAW}. */
    public static boolean isValidTeacherPurchaseCode(@Nullable String raw) {
        String n = ClassCodeUtils.normalize(raw);
        return !n.isEmpty() && TEACHER_PURCHASE_CODES_NORMALIZED.contains(n);
    }

    public static final String TAG_HOME = "home";
    public static final String TAG_LEARNING = "learning";
    public static final String TAG_PRACTICE = "practice";
    public static final String TAG_TEACHER = "teacher";

    private static final int TAB_HOME = 0;
    private static final int TAB_LEARNING = 1;
    private static final int TAB_PRACTICE = 2;
    private static final int TAB_TEACHER = 3;

    private MaterialButton btnHome;
    private MaterialButton btnLearning;
    private MaterialButton btnPractice;
    private MaterialButton btnTeacher;

    private @Nullable HomeFragment homeFragment;
    private @Nullable ItemFragment itemFragment;
    private @Nullable PracticeFragment practiceFragment;
    private @Nullable TeacherFragment teacherFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            bypassStudentGate = savedInstanceState.getBoolean(STATE_BYPASS_STUDENT_GATE, false);
        } else {
            bypassStudentGate = getIntent().getBooleanExtra(EXTRA_BYPASS_STUDENT_GATE, false);
        }
        setContentView(R.layout.activity_begin);

        applyEdgeToEdgeInsets();

        btnHome = findViewById(R.id.btn_tab_home);
        btnLearning = findViewById(R.id.btn_tab_learning);
        btnPractice = findViewById(R.id.btn_tab_practice);
        btnTeacher = findViewById(R.id.btn_tab_teacher);

        FragmentManager fm = getSupportFragmentManager();

        if (savedInstanceState == null) {
            homeFragment = new HomeFragment();
            itemFragment = new ItemFragment();
            practiceFragment = new PracticeFragment();
            teacherFragment = new TeacherFragment();
            fm.beginTransaction()
                    .add(R.id.fragment_container, homeFragment, TAG_HOME)
                    .add(R.id.fragment_container, itemFragment, TAG_LEARNING)
                    .add(R.id.fragment_container, practiceFragment, TAG_PRACTICE)
                    .add(R.id.fragment_container, teacherFragment, TAG_TEACHER)
                    .hide(itemFragment)
                    .hide(practiceFragment)
                    .hide(teacherFragment)
                    .commit();
            fm.executePendingTransactions();
            if (getIntent().getBooleanExtra(EXTRA_OPEN_TEACHER_TAB, false)) {
                showTab(TAB_TEACHER);
            } else {
                showTab(TAB_HOME);
            }
        } else {
            homeFragment = (HomeFragment) fm.findFragmentByTag(TAG_HOME);
            itemFragment = (ItemFragment) fm.findFragmentByTag(TAG_LEARNING);
            practiceFragment = (PracticeFragment) fm.findFragmentByTag(TAG_PRACTICE);
            teacherFragment = (TeacherFragment) fm.findFragmentByTag(TAG_TEACHER);
            int tab = TAB_HOME;
            if (teacherFragment != null && teacherFragment.isVisible()) {
                tab = TAB_TEACHER;
            } else if (practiceFragment != null && practiceFragment.isVisible()) {
                tab = TAB_PRACTICE;
            } else if (itemFragment != null && itemFragment.isVisible()) {
                tab = TAB_LEARNING;
            } else if (homeFragment != null && homeFragment.isVisible()) {
                tab = TAB_HOME;
            }
            updateTabStyle(tab);
        }

        btnHome.setOnClickListener(v -> showTab(TAB_HOME));
        btnLearning.setOnClickListener(v -> showTab(TAB_LEARNING));
        btnPractice.setOnClickListener(v -> showTab(TAB_PRACTICE));
        btnTeacher.setOnClickListener(v -> showTab(TAB_TEACHER));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (bypassStudentGate) {
                    // المعلم: العودة لشاشة الترحيب
                    startActivity(new Intent(BeginActivity.this, WelcomeActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                    finish();
                } else {
                    // الطالب: لا شيء (البقاء في التطبيق)
                }
            }
        });

        MaterialToolbar toolbar = findViewById(R.id.top_toolbar);
        toolbar.inflateMenu(R.menu.menu_begin);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_change_student) {
                StudentSession.clear(this);
                startActivity(new Intent(this, WelcomeActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                finish();
                return true;
            }
            return false;
        });
    }

    /**
     * מנקה סשן תלמיד (שם + קוד משימה) ופותח מחדש את מסך הזנת הקוד.
     */
    public void clearStudentMissionAndReenterGate() {
        StudentSession.clear(this);
        Intent i = new Intent(this, StudentGateActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_BYPASS_STUDENT_GATE, bypassStudentGate);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!bypassStudentGate && !StudentSession.hasSession(this)) {
            startActivity(new Intent(this, WelcomeActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        }
    }

    private void applyEdgeToEdgeInsets() {
        // AppBarLayout + fitsSystemWindows handles the status bar automatically.
        // We only need to handle the navigation bar inset for the bottom bar.
        View bottomBar = findViewById(R.id.bottom_bar);
        int padH = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 8,
                getResources().getDisplayMetrics());
        int padV = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 12,
                getResources().getDisplayMetrics());
        ViewCompat.setOnApplyWindowInsetsListener(bottomBar, (v, windowInsets) -> {
            Insets nav = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(padH, padV, padH, padV + nav.bottom);
            return windowInsets;
        });
    }

    private void showTab(int tab) {
        if (homeFragment == null || itemFragment == null || practiceFragment == null || teacherFragment == null) {
            return;
        }
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        ft.hide(homeFragment);
        ft.hide(itemFragment);
        ft.hide(practiceFragment);
        ft.hide(teacherFragment);
        switch (tab) {
            case TAB_LEARNING:
                ft.show(itemFragment);
                break;
            case TAB_PRACTICE:
                ft.show(practiceFragment);
                break;
            case TAB_TEACHER:
                ft.show(teacherFragment);
                break;
            case TAB_HOME:
            default:
                ft.show(homeFragment);
                break;
        }
        ft.commit();
        updateTabStyle(tab);
    }

    private void updateTabStyle(int selected) {
        btnHome.setAlpha(selected == TAB_HOME ? 1f : 0.72f);
        btnLearning.setAlpha(selected == TAB_LEARNING ? 1f : 0.72f);
        btnPractice.setAlpha(selected == TAB_PRACTICE ? 1f : 0.72f);
        btnTeacher.setAlpha(selected == TAB_TEACHER ? 1f : 0.72f);
    }
}

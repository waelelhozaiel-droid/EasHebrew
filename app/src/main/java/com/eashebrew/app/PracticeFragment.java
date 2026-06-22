package com.eashebrew.app;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.eashebrew.app.model.LessonResult;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class PracticeFragment extends Fragment {

    private static final int QUESTIONS_PER_LEVEL = 6;

    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int level = 1;
    private int questionIndex;
    private int score;
    private String currentWord = "";
    private List<String> currentOptions = new ArrayList<>();
    private boolean answered;

    private TextToSpeech tts;
    private boolean ttsReady;
    private String pendingSpeak;

    private LinearLayout groupPickLevel;
    private LinearLayout groupSummary;
    private View cardQuizWrap;
    private View cardSummaryWrap;
    private TextView tvProgress;
    private TextView tvInstruction;
    private TextView tvSummary;
    private MaterialButton btnPlay;
    private MaterialButton btnNext;
    private MaterialButton btnSummaryAgain;
    private MaterialButton[] optionButtons;

    private FrameLayout overlayAnswerFeedback;
    private MaterialCardView cardAnswerFeedback;
    private TextView tvFeedbackEmoji;
    private TextView tvFeedbackTitle;
    private TextView tvFeedbackHint;
    private @Nullable Runnable dismissFeedbackRunnable;

    /** true عندما يكون الطالب داخل الاختبار أو صفحة الملخص (وليس في قائمة المستويات) */
    private boolean inQuiz = false;

    private OnBackPressedCallback backCallback;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_practice, container, false);

        groupPickLevel = root.findViewById(R.id.group_pick_level);
        groupSummary = root.findViewById(R.id.group_summary);
        cardQuizWrap = root.findViewById(R.id.card_quiz_wrap);
        cardSummaryWrap = root.findViewById(R.id.card_summary_wrap);
        tvProgress = root.findViewById(R.id.tv_quiz_progress);
        tvInstruction = root.findViewById(R.id.tv_quiz_instruction);
        tvSummary = root.findViewById(R.id.tv_summary);
        btnPlay = root.findViewById(R.id.btn_play_word);
        btnNext = root.findViewById(R.id.btn_next_question);
        btnSummaryAgain = root.findViewById(R.id.btn_summary_again);

        overlayAnswerFeedback = root.findViewById(R.id.overlay_answer_feedback);
        cardAnswerFeedback = root.findViewById(R.id.card_answer_feedback);
        tvFeedbackEmoji = root.findViewById(R.id.tv_feedback_emoji);
        tvFeedbackTitle = root.findViewById(R.id.tv_feedback_title);
        tvFeedbackHint = root.findViewById(R.id.tv_feedback_hint);
        overlayAnswerFeedback.setVisibility(View.GONE);

        optionButtons = new MaterialButton[]{
                root.findViewById(R.id.btn_option_a),
                root.findViewById(R.id.btn_option_b),
                root.findViewById(R.id.btn_option_c),
                root.findViewById(R.id.btn_option_d)
        };

        root.findViewById(R.id.btn_level_1).setOnClickListener(v -> startLevel(1));
        root.findViewById(R.id.btn_level_2).setOnClickListener(v -> startLevel(2));
        root.findViewById(R.id.btn_level_3).setOnClickListener(v -> startLevel(3));

        btnPlay.setOnClickListener(v -> speakWord(currentWord));
        btnNext.setOnClickListener(v -> onNextClicked());
        btnSummaryAgain.setOnClickListener(v -> backToLevelPicker());

        for (MaterialButton b : optionButtons) {
            b.setOnClickListener(this::onOptionClicked);
        }

        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                if (overlayAnswerFeedback != null &&
                        overlayAnswerFeedback.getVisibility() == View.VISIBLE) {
                    if (dismissFeedbackRunnable != null) {
                        handler.removeCallbacks(dismissFeedbackRunnable);
                    }
                    hideAnswerFeedbackOverlay();
                } else {
                    backToLevelPicker();
                }
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backCallback);

        initTts();
        return root;
    }

    private void initTts() {
        Activity activity = getActivity();
        if (activity == null) return;
        tts = new TextToSpeech(activity, status -> {
            if (status != TextToSpeech.SUCCESS || tts == null) return;
            Locale he = new Locale("he");
            int r = tts.setLanguage(he);
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.getDefault());
            }
            ttsReady = true;
            if (pendingSpeak != null) {
                speakWord(pendingSpeak);
                pendingSpeak = null;
            }
        });
    }

    private void speakWord(@Nullable String text) {
        if (text == null || text.isEmpty()) return;
        if (tts != null && ttsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
        } else {
            pendingSpeak = text;
        }
    }

    private void startLevel(int chosenLevel) {
        level = chosenLevel;
        questionIndex = 0;
        score = 0;
        groupPickLevel.setVisibility(View.GONE);
        cardSummaryWrap.setVisibility(View.GONE);
        cardQuizWrap.setVisibility(View.VISIBLE);
        setInQuiz(true);
        showCurrentQuestion();
    }

    private void backToLevelPicker() {
        cardSummaryWrap.setVisibility(View.GONE);
        cardQuizWrap.setVisibility(View.GONE);
        groupPickLevel.setVisibility(View.VISIBLE);
        answered = false;
        setInQuiz(false);
    }

    private void setInQuiz(boolean active) {
        inQuiz = active;
        if (backCallback != null) {
            backCallback.setEnabled(active);
        }
    }

    private void showCurrentQuestion() {
        answered = false;
        btnNext.setVisibility(View.GONE);

        PracticeWordBank.NikudQuestion nikudQuestion = PracticeWordBank.randomQuestion(level, random);
        currentWord = nikudQuestion.target;
        currentOptions = nikudQuestion.shuffledFour;

        tvProgress.setText(getString(R.string.practice_question_progress,
                questionIndex + 1, QUESTIONS_PER_LEVEL, level));

        tvInstruction.setText(R.string.practice_mode_listen);
        btnPlay.setVisibility(View.VISIBLE);

        for (int i = 0; i < optionButtons.length; i++) {
            MaterialButton b = optionButtons[i];
            b.setVisibility(View.VISIBLE);
            b.setText(currentOptions.get(i));
            b.setEnabled(true);
        }

        handler.postDelayed(() -> speakWord(currentWord), 350);
    }

    private void onOptionClicked(View v) {
        if (answered || !(v instanceof MaterialButton)) return;
        MaterialButton b = (MaterialButton) v;
        String picked = b.getText().toString();
        boolean correct = picked.equals(currentWord);
        afterAnswer(correct);
    }

    private void afterAnswer(boolean correct) {
        if (getContext() != null) {
            PracticeAnalytics.report(
                    requireContext(),
                    AppwriteCollections.MODE_PRACTICE,
                    level,
                    currentWord != null ? currentWord : "",
                    correct);
        }
        answered = true;
        if (correct) {
            score++;
        }
        for (MaterialButton b : optionButtons) {
            b.setEnabled(false);
        }

        btnNext.setVisibility(View.GONE);
        showAnswerFeedbackOverlay(correct);
    }

    private void showAnswerFeedbackOverlay(boolean correct) {
        if (overlayAnswerFeedback == null || getContext() == null) return;

        if (dismissFeedbackRunnable != null) {
            handler.removeCallbacks(dismissFeedbackRunnable);
            dismissFeedbackRunnable = null;
        }
        overlayAnswerFeedback.animate().cancel();
        cardAnswerFeedback.animate().cancel();
        cardAnswerFeedback.setTranslationX(0f);

        tvFeedbackEmoji.setText(correct
                ? getString(R.string.practice_feedback_emoji_correct)
                : getString(R.string.practice_feedback_emoji_wrong));
        tvFeedbackTitle.setText(correct
                ? getString(R.string.practice_feedback_correct_title)
                : getString(R.string.practice_feedback_wrong_title));
        tvFeedbackTitle.setTextColor(ContextCompat.getColor(requireContext(),
                correct ? R.color.feedback_correct_title : R.color.feedback_wrong_title));
        tvFeedbackHint.setText(correct
                ? getString(R.string.practice_feedback_correct_hint)
                : getString(R.string.practice_feedback_wrong_hint, currentWord));
        cardAnswerFeedback.setCardBackgroundColor(ContextCompat.getColor(requireContext(),
                correct ? R.color.feedback_correct_card : R.color.feedback_wrong_card));

        overlayAnswerFeedback.setAlpha(0f);
        overlayAnswerFeedback.setVisibility(View.VISIBLE);
        overlayAnswerFeedback.animate().alpha(1f).setDuration(160).start();

        cardAnswerFeedback.setScaleX(0.2f);
        cardAnswerFeedback.setScaleY(0.2f);
        cardAnswerFeedback.setAlpha(0f);
        cardAnswerFeedback.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(450)
                .setInterpolator(new OvershootInterpolator(0.88f))
                .withEndAction(() -> {
                    if (correct) {
                        pulseFeedbackCard();
                        handler.postDelayed(() -> speakWord(getString(R.string.practice_tts_bravo)), 100);
                    } else {
                        shakeFeedbackCard();
                        handler.postDelayed(() -> speakWord(currentWord), 350);
                    }
                })
                .start();

        long dismissDelay = correct ? 2400L : 3400L;
        dismissFeedbackRunnable = this::hideAnswerFeedbackOverlay;
        handler.postDelayed(dismissFeedbackRunnable, dismissDelay);
    }

    private void pulseFeedbackCard() {
        cardAnswerFeedback.animate()
                .scaleX(1.08f)
                .scaleY(1.08f)
                .setDuration(140)
                .withEndAction(() -> cardAnswerFeedback.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(160)
                        .start())
                .start();
    }

    private void shakeFeedbackCard() {
        ObjectAnimator shake = ObjectAnimator.ofFloat(cardAnswerFeedback, View.TRANSLATION_X,
                0f, 26f, -26f, 20f, -20f, 12f, -12f, 0f);
        shake.setDuration(520);
        shake.start();
    }

    private void hideAnswerFeedbackOverlay() {
        dismissFeedbackRunnable = null;
        if (overlayAnswerFeedback == null || overlayAnswerFeedback.getVisibility() != View.VISIBLE) {
            return;
        }
        overlayAnswerFeedback.animate().cancel();
        cardAnswerFeedback.animate().cancel();

        overlayAnswerFeedback.animate().alpha(0f).setDuration(220).start();
        cardAnswerFeedback.animate()
                .alpha(0f)
                .scaleX(0.88f)
                .scaleY(0.88f)
                .setDuration(220)
                .withEndAction(() -> {
                    if (!isAdded()) return;
                    overlayAnswerFeedback.setVisibility(View.GONE);
                    overlayAnswerFeedback.setAlpha(1f);
                    cardAnswerFeedback.setAlpha(1f);
                    cardAnswerFeedback.setScaleX(1f);
                    cardAnswerFeedback.setScaleY(1f);
                    cardAnswerFeedback.setTranslationX(0f);

                    boolean last = (questionIndex + 1) >= QUESTIONS_PER_LEVEL;
                    btnNext.setText(last ? getString(R.string.practice_finish) : getString(R.string.practice_next));
                    btnNext.setVisibility(View.VISIBLE);
                })
                .start();
    }

    private void onNextClicked() {
        questionIndex++;
        if (questionIndex >= QUESTIONS_PER_LEVEL) {
            showSummary();
        } else {
            showCurrentQuestion();
        }
    }

    private void showSummary() {
        cardQuizWrap.setVisibility(View.GONE);
        groupSummary.setVisibility(View.VISIBLE);
        cardSummaryWrap.setVisibility(View.VISIBLE);
        tvSummary.setText(getString(R.string.practice_summary, level, score, QUESTIONS_PER_LEVEL));
        setInQuiz(true);

        // حفظ نتيجة الدرس في Appwrite
        saveLessonResultToAppwrite();
    }

    /** يحفظ نتيجة جلسة التدريب الحالية في جدول lesson_results */
    private void saveLessonResultToAppwrite() {
        if (getContext() == null) return;

        String studentName = StudentSession.getStudentDisplayName(requireContext());
        String classCodeId = StudentSession.getClassCode(requireContext());
        String teacherId   = StudentSession.getTeacherUid(requireContext());

        if (studentName == null || classCodeId == null || teacherId == null) return;

        LessonResult result = new LessonResult(
                null,
                studentName,
                classCodeId,
                teacherId,
                AppwriteCollections.MODE_PRACTICE,
                level,
                score,
                QUESTIONS_PER_LEVEL,
                Instant.now().toString()
        );

        new AppwriteRepository().saveLessonResult(result, null);
    }

    @Override
    public void onDestroyView() {
        if (dismissFeedbackRunnable != null) {
            handler.removeCallbacks(dismissFeedbackRunnable);
            dismissFeedbackRunnable = null;
        }
        if (overlayAnswerFeedback != null) {
            overlayAnswerFeedback.animate().cancel();
        }
        if (cardAnswerFeedback != null) {
            cardAnswerFeedback.animate().cancel();
        }
        if (overlayAnswerFeedback != null) {
            overlayAnswerFeedback.setVisibility(View.GONE);
        }
        handler.removeCallbacksAndMessages(null);
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        ttsReady = false;
        pendingSpeak = null;
        super.onDestroyView();
    }
}

package com.eashebrew.app;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * תרגול לכיתה ג׳ — אות + ניקוד.
 * רמה 1: אותיות שונות, אותו ניקוד (מבחין בין עיצורים).
 * רמה 2: שתי אפשרויות עם האות הנכונה וניקוד שונה (אחת היא המטרה), ושתי אפשרויות עם אותיות אחרות אבל עם הניקוד של המטרה.
 * רמה 3: אותה אות בארבעת הכפתורים, ניקוד שונה — מאגר קשה.
 */
public final class PracticeWordBank {

    private PracticeWordBank() {
    }

    public static final class NikudQuestion {
        public final String target;
        public final List<String> shuffledFour;

        NikudQuestion(String target, List<String> shuffledFour) {
            this.target = target;
            this.shuffledFour = Collections.unmodifiableList(new ArrayList<>(shuffledFour));
        }
    }

    /** רמה 1: פתח, קמץ, סגול, צירי — אותו סימן על ארבע אותיות שונות */
    private static final String[] EASY_MARKS = {"\u05B7", "\u05B8", "\u05B6", "\u05B5"};

    /** רמה 2+: גם חיריק, חולם, קובוץ, שווא */
    private static final String[][] MARK_QUARTETS_FULL = {
            {"\u05B7", "\u05B8", "\u05B6", "\u05B5"},
            {"\u05B4", "\u05B9", "\u05BB", "\u05B0"},
    };

    private static final String[] DAGESH_LETTERS_BGDKFT = {
            "\u05D1", "\u05D2", "\u05D3", "\u05DB", "\u05E4", "\u05EA"
    };

    private static final String[] LETTERS_LEVEL_2 = {
            "\u05D6", "\u05D7", "\u05D8", "\u05D9", "\u05DB", "\u05DC", "\u05DE", "\u05E0"
    };

    private static final String[] LETTERS_LEVEL_3 = {
            "\u05E1", "\u05E2", "\u05E6", "\u05E7", "\u05E8", "\u05E9", "\u05EA", "\u05E4"
    };

    /** רביעיות אותיות שונות (רמה 1) — כל שורה ארבע אותיות שונות מהמאגר */
    private static final String[][] LETTER_QUARTETS_LEVEL_1 = {
            {"\u05D0", "\u05D1", "\u05D2", "\u05D3"},
            {"\u05D0", "\u05D4", "\u05D5", "\u05D2"},
            {"\u05D1", "\u05D4", "\u05D5", "\u05D3"},
            {"\u05D0", "\u05D1", "\u05D4", "\u05D5"}
    };

    private static final String[][] SPECIAL_HEY_HATAF = {
            {"\u05D4\u05B2", "\u05D4\u05B1", "\u05D4\u05B3", "\u05D4\u05B7"}
    };

    private static final String[][] SUBTLE_QUARTET_SAMEKH = {
            {"\u05E1\u05B8", "\u05E1\u05B7", "\u05E1\u05B5", "\u05E1\u05B6"}
    };

    private static final String[][] SUBTLE_QUARTET_AYIN = {
            {"\u05E2\u05B8", "\u05E2\u05B7", "\u05E2\u05B5", "\u05E2\u05B6"}
    };

    /** כל סימני הניקוד לרמה 2 (שתי רביעיות) */
    private static final String[] ALL_MARKS_LEVEL_2 = flattenMarks(MARK_QUARTETS_FULL);

    private static final String[][] LEVEL_1_GROUPS = buildLevel1DifferentLettersSameNikkud();

    private static final String[][] LEVEL_3_GROUPS = concat(
            buildSameLetterDifferentNikkud(LETTERS_LEVEL_3, MARK_QUARTETS_FULL),
            concat(SPECIAL_HEY_HATAF, buildDageshLetterGroups(DAGESH_LETTERS_BGDKFT, EASY_MARKS)),
            concat(SUBTLE_QUARTET_SAMEKH, SUBTLE_QUARTET_AYIN)
    );

    static {
        validateLevel1Groups(LEVEL_1_GROUPS);
        validateSameLetterGroups(LEVEL_3_GROUPS, 3);
    }

    /** רמה 1: לכל סימן ניקוד — ארבע אותיות שונות עם אותו סימן */
    private static String[][] buildLevel1DifferentLettersSameNikkud() {
        List<String[]> rows = new ArrayList<>();
        for (String mark : EASY_MARKS) {
            for (String[] quartet : LETTER_QUARTETS_LEVEL_1) {
                String[] group = new String[4];
                for (int i = 0; i < 4; i++) {
                    group[i] = Normalizer.normalize(quartet[i] + mark, Normalizer.Form.NFC);
                }
                rows.add(group);
            }
        }
        return rows.toArray(new String[0][]);
    }

    private static String[] flattenMarks(String[][] markQuartets) {
        List<String> list = new ArrayList<>();
        for (String[] row : markQuartets) {
            Collections.addAll(list, row);
        }
        return list.toArray(new String[0]);
    }

    /** רמה 3: אותה אות, ארבעה ניקודים שונים */
    private static String[][] buildSameLetterDifferentNikkud(String[] letters, String[][] markQuartets) {
        List<String[]> rows = new ArrayList<>();
        for (String letter : letters) {
            for (String[] marks : markQuartets) {
                String[] group = new String[4];
                for (int i = 0; i < 4; i++) {
                    group[i] = Normalizer.normalize(letter + marks[i], Normalizer.Form.NFC);
                }
                rows.add(group);
            }
        }
        return rows.toArray(new String[0][]);
    }

    private static String[][] buildDageshLetterGroups(String[] letters, String[] fourMarks) {
        List<String[]> rows = new ArrayList<>();
        for (String letter : letters) {
            String[] group = new String[4];
            for (int i = 0; i < 4; i++) {
                group[i] = Normalizer.normalize(letter + "\u05BC" + fourMarks[i], Normalizer.Form.NFC);
            }
            rows.add(group);
        }
        return rows.toArray(new String[0][]);
    }

    private static String[][] concat(String[][] first, String[][] second) {
        String[][] out = new String[first.length + second.length][];
        System.arraycopy(first, 0, out, 0, first.length);
        System.arraycopy(second, 0, out, first.length, second.length);
        return out;
    }

    private static String[][] concat(String[][] a, String[][] b, String[][] c) {
        return concat(concat(a, b), c);
    }

    /** רמה 1: ארבע אותיות שונות, אותו שרשרת ניקוד */
    private static void validateLevel1Groups(String[][] groups) {
        for (int i = 0; i < groups.length; i++) {
            String[] g = groups[i];
            if (g.length != 4) {
                throw new IllegalStateException("Level 1 group " + i + " must have 4 variants");
            }
            String marks = marksOnlyNikkud(g[0]);
            Set<String> skeletons = new HashSet<>();
            for (String w : g) {
                if (!marks.equals(marksOnlyNikkud(w))) {
                    throw new IllegalStateException("Level 1 group " + i + ": nikkud mismatch \"" + g[0] + "\" vs \"" + w + "\"");
                }
                String sk = letterSkeleton(w);
                if (!skeletons.add(sk)) {
                    throw new IllegalStateException("Level 1 group " + i + ": duplicate letter in \"" + w + "\"");
                }
            }
        }
    }

    /** רמות 2–3: אותה אות (שלד זהה), ניקוד שונה */
    private static void validateSameLetterGroups(String[][] groups, int levelTag) {
        for (int i = 0; i < groups.length; i++) {
            String[] g = groups[i];
            if (g.length != 4) {
                throw new IllegalStateException("Level " + levelTag + " group " + i + " must have 4 variants");
            }
            String sk = letterSkeleton(g[0]);
            for (String w : g) {
                if (!sk.equals(letterSkeleton(w))) {
                    throw new IllegalStateException(
                            "Level " + levelTag + " group " + i + ": skeleton mismatch \"" + g[0] + "\" vs \"" + w + "\"");
                }
            }
        }
    }

    /** כל סימוני הניקוד והדגוש (בלי עמודי האות) — להשוואה ברמה 1 */
    private static String marksOnlyNikkud(String s) {
        String n = Normalizer.normalize(s.trim(), Normalizer.Form.NFC);
        return n.replaceAll("[\\u05D0-\\u05EA]", "");
    }

    public static String letterSkeleton(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s.trim(), Normalizer.Form.NFC);
        t = t.replaceAll("[\\u0591-\\u05C7\\u05BC]", "");
        return t;
    }

    private static String[][] groupsForLevel(int level) {
        switch (level) {
            case 3:
                return LEVEL_3_GROUPS;
            case 1:
            default:
                return LEVEL_1_GROUPS;
        }
    }

    private static String nf(String letter, String mark) {
        return Normalizer.normalize(letter + mark, Normalizer.Form.NFC);
    }

    /**
     * רמה 2: שתי אפשרויות עם אותה אות כמו המטרה וניקוד שונה (רק אחת נכונה),
     * ושתי אפשרויות עם אותיות אחרות ועם הניקוד של המטרה (מסיחות).
     */
    private static NikudQuestion randomQuestionLevel2(Random rng) {
        for (int attempt = 0; attempt < 120; attempt++) {
            String base = LETTERS_LEVEL_2[rng.nextInt(LETTERS_LEVEL_2.length)];
            int iGood = rng.nextInt(ALL_MARKS_LEVEL_2.length);
            int iDistractor = rng.nextInt(ALL_MARKS_LEVEL_2.length);
            if (iDistractor == iGood) {
                iDistractor = (iDistractor + 1) % ALL_MARKS_LEVEL_2.length;
            }
            String markGood = ALL_MARKS_LEVEL_2[iGood];
            String markOtherOnSameLetter = ALL_MARKS_LEVEL_2[iDistractor];

            String onSameLetterCorrect = nf(base, markGood);
            String onSameLetterWrongNikkud = nf(base, markOtherOnSameLetter);
            if (onSameLetterCorrect.equals(onSameLetterWrongNikkud)) {
                continue;
            }

            List<String> others = new ArrayList<>();
            for (String c : LETTERS_LEVEL_2) {
                if (!c.equals(base)) {
                    others.add(c);
                }
            }
            Collections.shuffle(others, rng);
            if (others.size() < 2) {
                continue;
            }
            String wrongLetter1 = others.get(0);
            String wrongLetter2 = others.get(1);
            String decoy1 = nf(wrongLetter1, markGood);
            String decoy2 = nf(wrongLetter2, markGood);

            Set<String> uniq = new HashSet<>();
            Collections.addAll(uniq, onSameLetterCorrect, onSameLetterWrongNikkud, decoy1, decoy2);
            if (uniq.size() != 4) {
                continue;
            }

            List<String> opts = new ArrayList<>();
            opts.add(onSameLetterCorrect);
            opts.add(onSameLetterWrongNikkud);
            opts.add(decoy1);
            opts.add(decoy2);
            Collections.shuffle(opts, rng);
            return new NikudQuestion(onSameLetterCorrect, opts);
        }
        throw new IllegalStateException("Could not assemble level-2 question");
    }

    public static NikudQuestion randomQuestion(int level, Random rng) {
        if (level == 2) {
            return randomQuestionLevel2(rng);
        }
        String[][] pool = groupsForLevel(level);
        String[] group = pool[rng.nextInt(pool.length)];
        String target = group[rng.nextInt(group.length)];
        List<String> opts = new ArrayList<>();
        Collections.addAll(opts, group);
        Collections.shuffle(opts, rng);
        return new NikudQuestion(target, opts);
    }
}

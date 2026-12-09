package dev.jason.gboardpatches.extension.japaneseqwertyglide;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Mixes Gboard's English glide words into the Japanese romaji readings of one kana-layout glide.
 *
 * <p>The two decoders' scores are not comparable, so the order follows the spelling: an English
 * word that cannot be read as romaji ("glide", "keyboard") cannot be a Japanese intent and leads;
 * one that can ("make", "home") follows the Japanese readings as an alternative.</p>
 */
final class GboardRomajiEnglishMerge {
    static final int MAX_ENGLISH = 2;
    private static final double STEP = 1;

    private GboardRomajiEnglishMerge() {
    }

    static List<GboardRomajiReading> merge(List<GboardRomajiReading> japanese, List<String> english) {
        List<String> words = englishWords(english, japanese);
        List<GboardRomajiReading> merged = new ArrayList<GboardRomajiReading>();
        if (japanese.isEmpty()) {
            double score = 0;
            for (String word : words) {
                merged.add(new GboardRomajiReading(word, score));
                score -= STEP;
            }
            return merged;
        }
        double best = japanese.get(0).score;
        double worst = japanese.get(japanese.size() - 1).score;
        int index = 0;
        if (!words.isEmpty() && !isRomaji(words.get(0))) {
            merged.add(new GboardRomajiReading(words.get(0), best + STEP));
            index = 1;
        }
        merged.addAll(japanese);
        double score = worst - STEP;
        for (; index < words.size(); index++) {
            merged.add(new GboardRomajiReading(words.get(index), score));
            score -= STEP;
        }
        return merged;
    }

    /** True when every letter of the word converts to kana, e.g. "make" (まけ) but not "glide". */
    static boolean isRomaji(String word) {
        String kana = GboardRomajiKana.toHiragana(word);
        for (int i = 0; i < kana.length(); i++) {
            if (kana.charAt(i) < 0x80) {
                return false;
            }
        }
        return true;
    }

    private static List<String> englishWords(List<String> english, List<GboardRomajiReading> japanese) {
        Set<String> taken = new LinkedHashSet<String>();
        for (GboardRomajiReading reading : japanese) {
            taken.add(reading.text);
        }
        List<String> words = new ArrayList<String>();
        if (english == null) {
            return words;
        }
        for (String word : english) {
            if (word == null || word.length() < 2 || !taken.add(word.toLowerCase(Locale.ROOT))) {
                continue;
            }
            words.add(word);
            if (words.size() == MAX_ENGLISH) {
                break;
            }
        }
        return words;
    }
}

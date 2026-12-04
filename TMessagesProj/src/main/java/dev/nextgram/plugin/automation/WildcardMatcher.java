package dev.nextgram.plugin.automation;

public final class WildcardMatcher {

    public static final int MAX_PATTERN_LENGTH = 256;
    public static final int MAX_STEPS = 4096;

    private boolean exceededBudget;

    public boolean matches(String pattern, String text) {
        exceededBudget = false;
        String safePattern = pattern != null ? pattern : "";
        String safeText = text != null ? text : "";
        if (safePattern.length() > MAX_PATTERN_LENGTH) {
            return false;
        }
        int patternIndex = 0;
        int textIndex = 0;
        int starIndex = -1;
        int starTextIndex = 0;
        int steps = 0;
        while (textIndex < safeText.length()) {
            if (++steps > MAX_STEPS) {
                exceededBudget = true;
                return false;
            }
            if (patternIndex < safePattern.length()
                    && (safePattern.charAt(patternIndex) == '?'
                    || safePattern.charAt(patternIndex) == safeText.charAt(textIndex))) {
                patternIndex++;
                textIndex++;
            } else if (patternIndex < safePattern.length() && safePattern.charAt(patternIndex) == '*') {
                if (safePattern.indexOf('*', patternIndex + 1) < 0) {
                    int suffixLength = safePattern.length() - patternIndex - 1;
                    if (safeText.length() - suffixLength < textIndex) {
                        return false;
                    }
                    int suffixStart = safeText.length() - suffixLength;
                    for (int i = 0; i < suffixLength; i++) {
                        if (++steps > MAX_STEPS) {
                            exceededBudget = true;
                            return false;
                        }
                        char patternChar = safePattern.charAt(patternIndex + 1 + i);
                        char textChar = safeText.charAt(suffixStart + i);
                        if (patternChar != '?' && patternChar != textChar) {
                            return false;
                        }
                    }
                    return true;
                }
                starIndex = patternIndex;
                starTextIndex = textIndex;
                patternIndex++;
            } else if (starIndex >= 0) {
                starTextIndex++;
                textIndex = starTextIndex;
                patternIndex = starIndex + 1;
            } else {
                return false;
            }
        }
        while (patternIndex < safePattern.length()) {
            if (++steps > MAX_STEPS) {
                exceededBudget = true;
                return false;
            }
            if (safePattern.charAt(patternIndex) != '*') {
                return false;
            }
            patternIndex++;
        }
        return true;
    }

    public boolean exceededBudget() {
        return exceededBudget;
    }
}

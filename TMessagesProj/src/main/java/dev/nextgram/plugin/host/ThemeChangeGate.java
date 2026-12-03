package dev.nextgram.plugin.host;

final class ThemeChangeGate {

    private String themeId;
    private boolean dark;
    private boolean applied;

    synchronized boolean enter(String nextThemeId, boolean nextDark) {
        if (nextThemeId == null) {
            return false;
        }
        if (applied && nextDark == dark && nextThemeId.equals(themeId)) {
            return false;
        }
        themeId = nextThemeId;
        dark = nextDark;
        applied = true;
        return true;
    }
}

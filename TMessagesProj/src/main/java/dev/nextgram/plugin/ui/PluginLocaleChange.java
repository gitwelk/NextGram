package dev.nextgram.plugin.ui;

/**
 * Detects a locale tag or layout-direction change once per configuration update.
 */
public final class PluginLocaleChange {

    private String localeTag;
    private int layoutDirection = -1;

    public boolean changed(String localeTag, int layoutDirection) {
        if (this.localeTag != null
                && this.localeTag.equals(localeTag)
                && this.layoutDirection == layoutDirection) {
            return false;
        }
        this.localeTag = localeTag;
        this.layoutDirection = layoutDirection;
        return true;
    }
}

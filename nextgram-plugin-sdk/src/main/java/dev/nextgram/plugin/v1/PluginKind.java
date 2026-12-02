package dev.nextgram.plugin.v1;

public enum PluginKind {
    CODE("code"),
    SCRIPT("script"),
    THEME("theme");

    private final String manifestValue;

    PluginKind(String manifestValue) {
        this.manifestValue = manifestValue;
    }

    public String manifestValue() {
        return manifestValue;
    }

    public static PluginKind fromManifest(String value) {
        if (value != null) {
            for (PluginKind kind : values()) {
                if (kind.manifestValue.equals(value)) {
                    return kind;
                }
            }
        }
        return null;
    }
}

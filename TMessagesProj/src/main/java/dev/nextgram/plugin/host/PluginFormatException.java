package dev.nextgram.plugin.host;

public final class PluginFormatException extends Exception {

    private final String code;

    public PluginFormatException(String code, String message) {
        super(message);
        this.code = code;
    }

    public PluginFormatException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String code() {
        return code;
    }
}

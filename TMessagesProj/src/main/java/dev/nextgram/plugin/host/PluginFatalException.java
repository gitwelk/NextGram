package dev.nextgram.plugin.host;

public final class PluginFatalException extends RuntimeException {

    private final String code;

    private PluginFatalException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public static PluginFatalException onLoad(Throwable cause) {
        String detail = cause != null ? cause.getMessage() : null;
        String message = detail == null || detail.isEmpty()
                ? "Plugin onLoad failed"
                : "Plugin onLoad failed: " + detail;
        return new PluginFatalException("E_LOAD", message, cause);
    }

    public static PluginFatalException sandboxViolation(String detail) {
        return new PluginFatalException("E_SANDBOX", detail, null);
    }

    public static PluginFatalException nativeTimeout(String detail) {
        return new PluginFatalException("E_TIMEOUT", detail, null);
    }

    public String code() {
        return code;
    }
}

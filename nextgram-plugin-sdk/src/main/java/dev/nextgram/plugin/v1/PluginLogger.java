package dev.nextgram.plugin.v1;

public interface PluginLogger {

    void debug(String message, Object... args);

    void info(String message, Object... args);

    void warn(String message, Object... args);

    void error(String message, Throwable error);
}

package dev.nextgram.plugin.host;

import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import dev.nextgram.plugin.v1.PluginLogger;

public final class PluginLoggerImpl implements PluginLogger {

    private static final int MAX_LINES = 300;
    static final int MAX_MESSAGE_LENGTH = 8192;

    private final String pluginId;
    private final String tag;
    private final ArrayDeque<String> lines = new ArrayDeque<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.US);

    public PluginLoggerImpl(String pluginId) {
        this.pluginId = pluginId;
        this.tag = "ngp/" + pluginId;
    }

    @Override
    public void debug(String message, Object... args) {
        log(Log.DEBUG, format(message, args));
    }

    @Override
    public void info(String message, Object... args) {
        log(Log.INFO, format(message, args));
    }

    @Override
    public void warn(String message, Object... args) {
        log(Log.WARN, format(message, args));
    }

    @Override
    public void error(String message, Throwable error) {
        String safe = truncate(message);
        log(Log.ERROR, safe + (error != null ? ": " + error : ""));
        if (error != null) {
            Log.e(tag, safe, error);
        }
    }

    public List<String> lines() {
        synchronized (lines) {
            return new ArrayList<>(lines);
        }
    }

    private void log(int priority, String message) {
        String safe = truncate(message);
        Log.println(priority, tag, safe);
        synchronized (lines) {
            lines.addLast(timeFormat.format(new Date()) + "  " + safe);
            while (lines.size() > MAX_LINES) {
                lines.removeFirst();
            }
        }
    }

    static String truncate(String message) {
        if (message == null) {
            return "";
        }
        if (message.length() <= MAX_MESSAGE_LENGTH) {
            return message;
        }
        return message.substring(0, MAX_MESSAGE_LENGTH) + "...";
    }

    private static String format(String message, Object... args) {
        if (args == null || args.length == 0) {
            return message != null ? message : "";
        }
        try {
            return String.format(Locale.US, message, args);
        } catch (RuntimeException e) {
            return message + " " + java.util.Arrays.toString(args);
        }
    }
}

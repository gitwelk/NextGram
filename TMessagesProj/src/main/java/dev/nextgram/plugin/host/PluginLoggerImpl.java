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
        log(Log.ERROR, message + (error != null ? ": " + error : ""));
        if (error != null) {
            Log.e(tag, message, error);
        }
    }

    public List<String> lines() {
        synchronized (lines) {
            return new ArrayList<>(lines);
        }
    }

    private void log(int priority, String message) {
        Log.println(priority, tag, message);
        String line = timeFormat.format(new Date()) + "  " + message;
        synchronized (lines) {
            lines.addLast(line);
            while (lines.size() > MAX_LINES) {
                lines.removeFirst();
            }
        }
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

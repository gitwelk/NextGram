package dev.nextgram.plugin.host;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

import dev.nextgram.plugin.v1.host.GhostConfig;
import dev.nextgram.plugin.v1.host.GhostIcon;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.host.GhostStats;
import dev.nextgram.plugin.v1.snapshots.MessageKind;

public final class GhostStore {

    private static final String TAG = "ngp/ghost";
    private static final String DATABASE = "ghosts.db";
    private static final String MEDIA_DIRECTORY = "ghosts";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_OPACITY = "opacity";
    private static final String KEY_ICON = "icon";
    private static final String KEY_RETENTION = "retention_days";
    private static final String KEY_MAX_BYTES = "max_bytes";
    private static final int MAX_STORED_MESSAGES = 20000;
    private static final int PAGE_LIMIT = 100;
    private static final int PRUNE_BATCH_SIZE = 100;
    private static final String COLUMNS =
            "account, dialog_id, message_id, date, sender_id, sender_name, outgoing, "
                    + "kind, text, caption, media_path, media_name, media_mime, media_size, deleted_at";

    private final String pluginId;
    private final File databaseFile;
    private final File mediaDirectory;
    private final SharedPreferences prefs;
    private final ExecutorService executor;
    private SQLiteDatabase database;
    private volatile GhostConfig config;

    public GhostStore(Context context, String pluginId) {
        this.pluginId = pluginId;
        File root = new File(new File(context.getNoBackupFilesDir(), "plugins/data"), pluginId);
        this.databaseFile = new File(root, DATABASE);
        this.mediaDirectory = new File(root, MEDIA_DIRECTORY);
        this.prefs = context.getSharedPreferences(
                "nextgram_plugin_" + pluginId.replace('.', '_') + "_ghosts",
                Context.MODE_PRIVATE);
        this.config = readConfig();
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-ghosts-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    public String pluginId() {
        return pluginId;
    }

    public GhostConfig config() {
        return config;
    }

    public boolean enabled() {
        return config.enabled();
    }

    public void setConfig(GhostConfig value) {
        GhostConfig safe = value != null ? value : GhostConfig.builder().build();
        config = safe;
        prefs.edit()
                .putBoolean(KEY_ENABLED, safe.enabled())
                .putInt(KEY_OPACITY, safe.opacityPercent())
                .putString(KEY_ICON, safe.icon().name())
                .putInt(KEY_RETENTION, safe.retentionDays())
                .putLong(KEY_MAX_BYTES, safe.maxBytes())
                .apply();
        if (safe.enabled()) {
            run(this::prune);
        }
    }

    public void capture(
            int account,
            long dialogId,
            int messageId,
            long date,
            long senderId,
            String senderName,
            boolean outgoing,
            MessageKind kind,
            String text,
            String caption,
            File source,
            String mediaName,
            String mediaMime,
            long mediaSize
    ) {
        capture(account, dialogId, messageId, date, senderId, senderName, outgoing,
                kind, text, caption, source, mediaName, mediaMime, mediaSize, null);
    }

    public void capture(
            int account,
            long dialogId,
            int messageId,
            long date,
            long senderId,
            String senderName,
            boolean outgoing,
            MessageKind kind,
            String text,
            String caption,
            File source,
            String mediaName,
            String mediaMime,
            long mediaSize,
            byte[] rawMessage
    ) {
        if (!enabled() || account < 0 || dialogId == 0 || messageId == 0) {
            return;
        }
        run(() -> {
            String storedPath = null;
            long storedSize = 0;
            if (source != null && source.isFile() && source.length() > 0) {
                File target = mediaTarget(account, dialogId, messageId, mediaName);
                if (copy(source, target, copyLimit())) {
                    storedPath = target.getAbsolutePath();
                    storedSize = target.length();
                }
            }
            GhostMessage message = new GhostMessage(
                    account,
                    dialogId,
                    messageId,
                    date,
                    senderId,
                    senderName,
                    outgoing,
                    kind,
                    text,
                    caption,
                    storedPath,
                    mediaName,
                    mediaMime,
                    storedSize,
                    System.currentTimeMillis());
            insert(message, rawMessage);
            GhostRuntime.notifyCaptured(account, dialogId, messageId);
            prune();
        });
    }

    public GhostStats stats() {
        synchronized (this) {
            SQLiteDatabase db = database();
            int count = 0;
            long bytes = 0;
            long oldest = 0;
            long newest = 0;
            Cursor cursor = null;
            try {
                cursor = db.rawQuery(
                        "SELECT COUNT(*), COALESCE(SUM(media_size), 0), "
                                + "COALESCE(MIN(deleted_at), 0), COALESCE(MAX(deleted_at), 0) FROM ghosts",
                        null);
                if (cursor.moveToFirst()) {
                    count = cursor.getInt(0);
                    bytes = cursor.getLong(1);
                    oldest = cursor.getLong(2);
                    newest = cursor.getLong(3);
                }
            } catch (RuntimeException error) {
                Log.w(TAG, "ghost stats failed", error);
            } finally {
                close(cursor);
            }
            return new GhostStats(count, bytes, oldest, newest);
        }
    }

    public List<GhostMessage> list(int account, long dialogId, int offset, int limit) {
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, Math.min(PAGE_LIMIT, limit));
        synchronized (this) {
            if (dialogId != 0) {
                return query(
                        "SELECT " + COLUMNS + " FROM ghosts WHERE account = ? AND dialog_id = ? "
                                + "ORDER BY date DESC, message_id DESC LIMIT ? OFFSET ?",
                        new String[]{String.valueOf(account), String.valueOf(dialogId),
                                String.valueOf(safeLimit), String.valueOf(safeOffset)});
            }
            return query(
                    "SELECT " + COLUMNS + " FROM ghosts WHERE account = ? "
                            + "ORDER BY date DESC, message_id DESC LIMIT ? OFFSET ?",
                    new String[]{String.valueOf(account), String.valueOf(safeLimit),
                            String.valueOf(safeOffset)});
        }
    }

    public List<GhostMessage> search(int account, String term, int offset, int limit) {
        if (term == null || term.trim().isEmpty()) {
            return Collections.emptyList();
        }
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, Math.min(PAGE_LIMIT, limit));
        String pattern = "%" + term.trim().replace("\\", "\\\\")
                .replace("%", "\\%").replace("_", "\\_") + "%";
        synchronized (this) {
            return query(
                    "SELECT " + COLUMNS + " FROM ghosts WHERE account = ? AND (text LIKE ? ESCAPE '\\' "
                            + "OR caption LIKE ? ESCAPE '\\' OR sender_name LIKE ? ESCAPE '\\') "
                            + "ORDER BY date DESC, message_id DESC LIMIT ? OFFSET ?",
                    new String[]{String.valueOf(account), pattern, pattern, pattern,
                            String.valueOf(safeLimit), String.valueOf(safeOffset)});
        }
    }

    public List<GhostMessage> range(int account, long dialogId, long minDate, long maxDate) {
        synchronized (this) {
            return query(
                    "SELECT " + COLUMNS + " FROM ghosts WHERE account = ? AND dialog_id = ? "
                            + "AND date >= ? AND date <= ? ORDER BY date ASC, message_id ASC LIMIT ?",
                    new String[]{String.valueOf(account), String.valueOf(dialogId),
                            String.valueOf(minDate), String.valueOf(maxDate),
                            String.valueOf(PAGE_LIMIT)});
        }
    }

    public byte[] rawMessage(int account, long dialogId, int messageId) {
        synchronized (this) {
            Cursor cursor = null;
            try {
                cursor = database().rawQuery(
                        "SELECT raw_message FROM ghosts WHERE account = ? AND dialog_id = ? AND message_id = ? LIMIT 1",
                        new String[]{String.valueOf(account), String.valueOf(dialogId),
                                String.valueOf(messageId)});
                if (cursor.moveToFirst() && !cursor.isNull(0)) {
                    return cursor.getBlob(0);
                }
            } catch (RuntimeException error) {
                Log.w(TAG, "ghost raw message lookup failed", error);
            } finally {
                close(cursor);
            }
            return null;
        }
    }

    public GhostMessage find(int account, long dialogId, int messageId) {
        synchronized (this) {
            List<GhostMessage> messages = query(
                    "SELECT " + COLUMNS + " FROM ghosts WHERE account = ? AND dialog_id = ? AND message_id = ? LIMIT 1",
                    new String[]{String.valueOf(account), String.valueOf(dialogId),
                            String.valueOf(messageId)});
            return messages.isEmpty() ? null : messages.get(0);
        }
    }

    public boolean contains(int account, long dialogId, int messageId) {
        synchronized (this) {
            Cursor cursor = null;
            try {
                cursor = database().rawQuery(
                        "SELECT 1 FROM ghosts WHERE account = ? AND dialog_id = ? AND message_id = ? LIMIT 1",
                        new String[]{String.valueOf(account), String.valueOf(dialogId),
                                String.valueOf(messageId)});
                return cursor.moveToFirst();
            } catch (RuntimeException error) {
                Log.w(TAG, "ghost contains lookup failed", error);
                return false;
            } finally {
                close(cursor);
            }
        }
    }

    public CompletableFuture<Void> delete(int account, long dialogId, int messageId) {
        return run(() -> {
            String mediaPath = null;
            synchronized (this) {
                SQLiteDatabase db = database();
                String[] args = {String.valueOf(account), String.valueOf(dialogId),
                        String.valueOf(messageId)};
                Cursor cursor = null;
                try {
                    cursor = db.rawQuery(
                            "SELECT media_path FROM ghosts WHERE account = ? AND dialog_id = ? AND message_id = ? LIMIT 1",
                            args);
                    if (cursor.moveToFirst()) {
                        mediaPath = cursor.getString(0);
                    }
                } catch (RuntimeException error) {
                    Log.w(TAG, "ghost media lookup failed", error);
                } finally {
                    close(cursor);
                }
                db.delete("ghosts", "account = ? AND dialog_id = ? AND message_id = ?", args);
            }
            if (mediaPath != null) {
                deleteFile(new File(mediaPath));
            }
        });
    }

    public CompletableFuture<Void> clear() {
        return run(() -> {
            synchronized (this) {
                SQLiteDatabase db = database();
                db.delete("ghosts", null, null);
            }
            deleteDirectory(mediaDirectory);
        });
    }

    public void prune() {
        GhostConfig current = config;
        if (!current.enabled()) {
            return;
        }
        List<String> filesToDelete = new ArrayList<>();
        synchronized (this) {
            SQLiteDatabase db = database();
            if (current.retentionDays() > 0) {
                long cutoff = System.currentTimeMillis()
                        - current.retentionDays() * 86_400_000L;
                collectMediaPaths(db, "deleted_at < ?", new String[]{String.valueOf(cutoff)}, filesToDelete);
                db.delete("ghosts", "deleted_at < ?", new String[]{String.valueOf(cutoff)});
            }
            if (current.maxBytes() > 0) {
                long bytes = sumBytes(db);
                while (bytes > current.maxBytes()) {
                    long removed = deleteOldestBatch(db, PRUNE_BATCH_SIZE, bytes - current.maxBytes(), filesToDelete);
                    if (removed < 0) {
                        break;
                    }
                    bytes -= removed;
                }
            }
            int excess = count(db) - MAX_STORED_MESSAGES;
            while (excess > 0) {
                int batch = Math.min(excess, PRUNE_BATCH_SIZE);
                int deleted = deleteOldestCount(db, batch, filesToDelete);
                if (deleted <= 0) {
                    break;
                }
                excess -= deleted;
            }
        }
        for (int i = 0; i < filesToDelete.size(); i++) {
            deleteFile(new File(filesToDelete.get(i)));
        }
    }

    public void close() {
        synchronized (this) {
            if (database != null) {
                database.close();
                database = null;
            }
        }
        executor.shutdownNow();
    }

    private void insert(GhostMessage message, byte[] rawMessage) {
        synchronized (this) {
            SQLiteDatabase db = database();
            android.content.ContentValues values = new android.content.ContentValues();
            values.put("account", message.account());
            values.put("dialog_id", message.dialogId());
            values.put("message_id", message.messageId());
            values.put("date", message.date());
            values.put("sender_id", message.senderId());
            values.put("sender_name", message.senderName());
            values.put("outgoing", message.outgoing() ? 1 : 0);
            values.put("kind", message.kind().name());
            values.put("text", message.text());
            values.put("caption", message.caption());
            values.put("media_path", message.mediaPath());
            values.put("media_name", message.mediaName());
            values.put("media_mime", message.mediaMime());
            values.put("media_size", message.mediaSize());
            values.put("deleted_at", message.deletedAt());
            if (rawMessage != null && rawMessage.length > 0) {
                values.put("raw_message", rawMessage);
            } else {
                values.putNull("raw_message");
            }
            long result = db.insertWithOnConflict(
                    "ghosts", null, values, SQLiteDatabase.CONFLICT_REPLACE);
            if (result < 0) {
                Log.w(TAG, "ghost insert failed for " + message.messageId());
            }
        }
    }

    private List<GhostMessage> query(String sql, String[] args) {
        List<GhostMessage> result = new ArrayList<>();
        Cursor cursor = null;
        try {
            cursor = database().rawQuery(sql, args);
            while (cursor.moveToNext()) {
                result.add(read(cursor));
            }
        } catch (RuntimeException error) {
            Log.w(TAG, "ghost query failed", error);
        } finally {
            close(cursor);
        }
        return result;
    }

    private static GhostMessage read(Cursor cursor) {
        return new GhostMessage(
                cursor.getInt(cursor.getColumnIndexOrThrow("account")),
                cursor.getLong(cursor.getColumnIndexOrThrow("dialog_id")),
                cursor.getInt(cursor.getColumnIndexOrThrow("message_id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("date")),
                cursor.getLong(cursor.getColumnIndexOrThrow("sender_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("sender_name")),
                cursor.getInt(cursor.getColumnIndexOrThrow("outgoing")) != 0,
                parseKind(cursor.getString(cursor.getColumnIndexOrThrow("kind"))),
                cursor.getString(cursor.getColumnIndexOrThrow("text")),
                cursor.getString(cursor.getColumnIndexOrThrow("caption")),
                cursor.getString(cursor.getColumnIndexOrThrow("media_path")),
                cursor.getString(cursor.getColumnIndexOrThrow("media_name")),
                cursor.getString(cursor.getColumnIndexOrThrow("media_mime")),
                cursor.getLong(cursor.getColumnIndexOrThrow("media_size")),
                cursor.getLong(cursor.getColumnIndexOrThrow("deleted_at")));
    }

    private static MessageKind parseKind(String value) {
        try {
            return value != null ? MessageKind.valueOf(value) : MessageKind.OTHER;
        } catch (IllegalArgumentException ignored) {
            return MessageKind.OTHER;
        }
    }

    private long sumBytes(SQLiteDatabase db) {
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT COALESCE(SUM(media_size), 0) FROM ghosts", null);
            return cursor.moveToFirst() ? cursor.getLong(0) : 0;
        } catch (RuntimeException error) {
            return 0;
        } finally {
            close(cursor);
        }
    }

    private int count(SQLiteDatabase db) {
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT COUNT(*) FROM ghosts", null);
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } catch (RuntimeException error) {
            return 0;
        } finally {
            close(cursor);
        }
    }

    private void collectMediaPaths(SQLiteDatabase db, String where, String[] args, List<String> out) {
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(
                    "SELECT media_path FROM ghosts WHERE media_path IS NOT NULL AND " + where, args);
            while (cursor.moveToNext()) {
                String path = cursor.getString(0);
                if (path != null && !path.isEmpty()) {
                    out.add(path);
                }
            }
        } catch (RuntimeException error) {
            Log.w(TAG, "ghost media cleanup failed", error);
        } finally {
            close(cursor);
        }
    }

    private long deleteOldestBatch(SQLiteDatabase db, int limit, long neededBytes, List<String> filesToDelete) {
        List<String[]> keys = new ArrayList<>();
        long freed = 0;
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(
                    "SELECT account, dialog_id, message_id, media_path, media_size "
                            + "FROM ghosts ORDER BY deleted_at ASC LIMIT ?",
                    new String[]{String.valueOf(limit)});
            while (cursor.moveToNext() && freed < neededBytes) {
                keys.add(new String[]{
                        String.valueOf(cursor.getInt(0)),
                        String.valueOf(cursor.getLong(1)),
                        String.valueOf(cursor.getInt(2))
                });
                String path = cursor.getString(3);
                if (path != null && !path.isEmpty()) {
                    filesToDelete.add(path);
                }
                freed += Math.max(0, cursor.getLong(4));
            }
        } catch (RuntimeException error) {
            Log.w(TAG, "ghost prune query failed", error);
            return -1;
        } finally {
            close(cursor);
        }
        if (keys.isEmpty()) {
            return -1;
        }
        deleteKeys(db, keys);
        return freed;
    }

    private int deleteOldestCount(SQLiteDatabase db, int limit, List<String> filesToDelete) {
        List<String[]> keys = new ArrayList<>();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(
                    "SELECT account, dialog_id, message_id, media_path "
                            + "FROM ghosts ORDER BY deleted_at ASC LIMIT ?",
                    new String[]{String.valueOf(limit)});
            while (cursor.moveToNext()) {
                keys.add(new String[]{
                        String.valueOf(cursor.getInt(0)),
                        String.valueOf(cursor.getLong(1)),
                        String.valueOf(cursor.getInt(2))
                });
                String path = cursor.getString(3);
                if (path != null && !path.isEmpty()) {
                    filesToDelete.add(path);
                }
            }
        } catch (RuntimeException error) {
            Log.w(TAG, "ghost prune count query failed", error);
            return 0;
        } finally {
            close(cursor);
        }
        if (keys.isEmpty()) {
            return 0;
        }
        deleteKeys(db, keys);
        return keys.size();
    }

    private static void deleteKeys(SQLiteDatabase db, List<String[]> keys) {
        db.beginTransaction();
        try {
            for (int i = 0; i < keys.size(); i++) {
                db.delete("ghosts", "account = ? AND dialog_id = ? AND message_id = ?", keys.get(i));
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private static void deleteFile(File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }

    private static void deleteDirectory(File directory) {
        if (directory == null || !directory.exists()) {
            return;
        }
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }

    private File mediaTarget(int account, long dialogId, int messageId, String mediaName) {
        if (!mediaDirectory.exists()) {
            mediaDirectory.mkdirs();
        }
        String extension = extension(mediaName);
        return new File(mediaDirectory, account + "_" + Math.abs(dialogId) + "_" + messageId + extension);
    }

    private static String extension(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        String value = name.substring(dot).toLowerCase(Locale.US);
        return value.length() <= 8 ? value : "";
    }

    private long copyLimit() {
        long configured = config.maxBytes();
        if (configured > 0) {
            return Math.min(configured, 512L * 1024L * 1024L);
        }
        return 512L * 1024L * 1024L;
    }

    private static boolean copy(File source, File target, long maxBytes) {
        if (source.length() > maxBytes) {
            return false;
        }
        try (InputStream input = new FileInputStream(source);
             OutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) > 0) {
                total += read;
                if (total > maxBytes) {
                    output.close();
                    target.delete();
                    return false;
                }
                output.write(buffer, 0, read);
            }
            output.flush();
            return target.length() > 0;
        } catch (IOException error) {
            target.delete();
            Log.w(TAG, "ghost media copy failed", error);
            return false;
        }
    }

    private SQLiteDatabase database() {
        if (database == null) {
            File parent = databaseFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            database = SQLiteDatabase.openOrCreateDatabase(databaseFile, null);
            try {
                database.enableWriteAheadLogging();
            } catch (RuntimeException error) {
                Log.w(TAG, "ghost WAL enable failed", error);
            }
            database.execSQL("CREATE TABLE IF NOT EXISTS ghosts ("
                    + "account INTEGER NOT NULL,"
                    + "dialog_id INTEGER NOT NULL,"
                    + "message_id INTEGER NOT NULL,"
                    + "date INTEGER NOT NULL,"
                    + "sender_id INTEGER NOT NULL,"
                    + "sender_name TEXT,"
                    + "outgoing INTEGER NOT NULL,"
                    + "kind TEXT NOT NULL,"
                    + "text TEXT,"
                    + "caption TEXT,"
                    + "media_path TEXT,"
                    + "media_name TEXT,"
                    + "media_mime TEXT,"
                    + "media_size INTEGER NOT NULL,"
                    + "deleted_at INTEGER NOT NULL,"
                    + "raw_message BLOB,"
                    + "PRIMARY KEY (account, dialog_id, message_id))");
            ensureRawMessageColumn(database);
            database.execSQL("CREATE INDEX IF NOT EXISTS ghosts_dialog "
                    + "ON ghosts (account, dialog_id, date)");
            database.execSQL("CREATE INDEX IF NOT EXISTS ghosts_deleted "
                    + "ON ghosts (deleted_at)");
        }
        return database;
    }

    private static void ensureRawMessageColumn(SQLiteDatabase db) {
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("PRAGMA table_info(ghosts)", null);
            while (cursor.moveToNext()) {
                if ("raw_message".equals(cursor.getString(1))) {
                    return;
                }
            }
            db.execSQL("ALTER TABLE ghosts ADD COLUMN raw_message BLOB");
        } catch (RuntimeException error) {
            Log.w(TAG, "ghost schema migration failed", error);
        } finally {
            close(cursor);
        }
    }

    private CompletableFuture<Void> run(Runnable task) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        try {
            executor.execute(() -> {
                try {
                    task.run();
                    future.complete(null);
                } catch (RuntimeException error) {
                    Log.w(TAG, "ghost task failed", error);
                    future.completeExceptionally(error);
                }
            });
        } catch (RejectedExecutionException error) {
            future.completeExceptionally(error);
        }
        return future;
    }

    private GhostConfig readConfig() {
        GhostIcon icon = GhostIcon.CROSS;
        try {
            icon = GhostIcon.valueOf(prefs.getString(KEY_ICON, GhostIcon.CROSS.name()));
        } catch (IllegalArgumentException ignored) {
        }
        return GhostConfig.builder()
                .enabled(prefs.getBoolean(KEY_ENABLED, false))
                .opacityPercent(prefs.getInt(KEY_OPACITY, 45))
                .icon(icon)
                .retentionDays(prefs.getInt(KEY_RETENTION, 30))
                .maxBytes(prefs.getLong(KEY_MAX_BYTES, 256L * 1024L * 1024L))
                .build();
    }

    private static void close(Cursor cursor) {
        if (cursor != null) {
            cursor.close();
        }
    }
}

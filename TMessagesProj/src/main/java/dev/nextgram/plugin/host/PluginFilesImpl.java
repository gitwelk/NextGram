package dev.nextgram.plugin.host;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Files;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.FileEntry;
import dev.nextgram.plugin.v1.capabilities.FileStat;
import dev.nextgram.plugin.v1.capabilities.FileUsage;

public final class PluginFilesImpl implements Files {

    private static final int MAX_FILES = 512;
    private static final int MAX_DIRECTORIES = 256;
    private static final int MAX_SCANNED_ENTRIES = 2000;
    private static final int DEFAULT_LIST_LIMIT = 100;
    private static final int MAX_OFFSET = 10_000;

    private final File root;
    private final String pluginId;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final long quotaBytes;
    private final long maxFileBytes;
    private final ExecutorService executor;
    private final Set<CompletableFuture<?>> pending = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();

    public PluginFilesImpl(
            Context context,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this(new File(new File(context.getNoBackupFilesDir(), "plugins/data"), pluginId + "/files"),
                pluginId, permissions, audit, MAX_QUOTA_BYTES, MAX_FILE_BYTES);
    }

    PluginFilesImpl(
            File root,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit,
            long quotaBytes,
            long maxFileBytes
    ) {
        this.root = root;
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.audit = audit;
        this.quotaBytes = quotaBytes > 0 ? quotaBytes : MAX_QUOTA_BYTES;
        this.maxFileBytes = maxFileBytes > 0 ? maxFileBytes : MAX_FILE_BYTES;
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-files-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public CompletableFuture<List<FileEntry>> list(String path, int offset, int limit) {
        int effectiveOffset = Math.max(0, Math.min(offset, MAX_OFFSET));
        int effectiveLimit = limit <= 0 ? DEFAULT_LIST_LIMIT : Math.min(limit, MAX_LIST_LIMIT);
        return run(Permissions.FILES_READ,
                () -> listInternal(path, effectiveOffset, effectiveLimit));
    }

    @Override
    public CompletableFuture<byte[]> read(String path) {
        return run(Permissions.FILES_READ, () -> readInternal(path));
    }

    @Override
    public CompletableFuture<FileStat> write(String path, byte[] data) {
        return run(Permissions.FILES_WRITE, () -> writeInternal(path, data));
    }

    @Override
    public CompletableFuture<Void> delete(String path) {
        return run(Permissions.FILES_WRITE, () -> {
            deleteInternal(path);
            audit("files.delete", "ok");
            return null;
        });
    }

    @Override
    public CompletableFuture<FileStat> stat(String path) {
        return run(Permissions.FILES_READ, () -> statInternal(path));
    }

    @Override
    public CompletableFuture<Void> mkdir(String path) {
        return run(Permissions.FILES_WRITE, () -> {
            mkdirInternal(path);
            audit("files.mkdir", "ok");
            return null;
        });
    }

    @Override
    public CompletableFuture<FileUsage> usage() {
        return run(Permissions.FILES_READ, () -> {
            Scan scan = scan();
            return new FileUsage(scan.bytes, quotaBytes, scan.files);
        });
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        for (CompletableFuture<?> future : pending) {
            future.completeExceptionally(shutdownFailure());
        }
        pending.clear();
        executor.shutdownNow();
    }

    private <T> CompletableFuture<T> run(String permission, Operation<T> operation) {
        if (closed.get()) {
            return failed(shutdownFailure());
        }
        if (!permissions.isGranted(permission)) {
            audit("files.access", "E_PERMISSION");
            return failed(new PluginFormatException(
                    "E_PERMISSION", "Permission is required: " + permission));
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        pending.add(future);
        if (closed.get()) {
            pending.remove(future);
            future.completeExceptionally(shutdownFailure());
            return future;
        }
        try {
            executor.execute(() -> {
                try {
                    future.complete(operation.run());
                } catch (PluginFormatException error) {
                    audit("files.access", error.code());
                    future.completeExceptionally(error);
                } catch (Exception error) {
                    audit("files.access", "E_IO");
                    future.completeExceptionally(
                            new PluginFormatException("E_IO", "Sandbox operation failed", error));
                } finally {
                    pending.remove(future);
                }
            });
        } catch (RejectedExecutionException error) {
            pending.remove(future);
            future.completeExceptionally(shutdownFailure());
        }
        return future;
    }

    private List<FileEntry> listInternal(String path, int offset, int limit)
            throws PluginFormatException {
        File directory = resolve(path);
        if (!directory.isDirectory()) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Sandbox path is not a directory");
        }
        File[] children = directory.listFiles();
        if (children == null) {
            throw new PluginFormatException("E_IO", "Sandbox directory cannot be listed");
        }
        List<FileEntry> entries = new ArrayList<>();
        int scanned = 0;
        for (File child : children) {
            if (scanned++ >= MAX_SCANNED_ENTRIES) {
                break;
            }
            if (PluginSandboxPaths.isSymlink(child)) {
                continue;
            }
            String relative = PluginSandboxPaths.relative(root, child);
            entries.add(new FileEntry(
                    child.getName(),
                    relative,
                    child.isDirectory(),
                    child.isDirectory() ? 0L : child.length(),
                    child.lastModified()));
        }
        entries.sort(Comparator.comparing(FileEntry::name));
        if (offset >= entries.size()) {
            return Collections.emptyList();
        }
        int end = Math.min(entries.size(), offset + limit);
        return new ArrayList<>(entries.subList(offset, end));
    }

    private byte[] readInternal(String path) throws PluginFormatException {
        File file = resolve(path);
        if (!file.exists()) {
            throw new PluginFormatException("E_IO", "Sandbox path does not exist");
        }
        if (!file.isFile()) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Sandbox path is not a file");
        }
        long length = file.length();
        if (length > maxFileBytes) {
            throw new PluginFormatException(
                    "E_INVALID_ARGUMENT", "Sandbox file exceeds the read limit");
        }
        try (InputStream input = new FileInputStream(file)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream((int) Math.min(length, 8192));
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > maxFileBytes) {
                    throw new PluginFormatException(
                            "E_INVALID_ARGUMENT", "Sandbox file exceeds the read limit");
                }
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        } catch (PluginFormatException error) {
            throw error;
        } catch (Exception error) {
            throw new PluginFormatException("E_IO", "Sandbox file cannot be read", error);
        }
    }

    private FileStat writeInternal(String path, byte[] data) throws PluginFormatException {
        if (data == null) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Sandbox data is required");
        }
        if (data.length > maxFileBytes) {
            throw new PluginFormatException(
                    "E_INVALID_ARGUMENT", "Sandbox file exceeds the write limit");
        }
        File target = resolve(path);
        if (target.getPath().equals(rootPath())) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Sandbox path is required");
        }
        if (target.isDirectory()) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Sandbox path is a directory");
        }
        File parent = target.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) {
            throw new PluginFormatException("E_IO", "Sandbox directory cannot be created");
        }
        Scan scan = scan();
        long replaced = target.isFile() ? target.length() : 0L;
        long files = scan.files;
        if (!target.isFile()) {
            files++;
        }
        if (files > MAX_FILES) {
            throw new PluginFormatException("E_QUOTA", "Sandbox file count limit exceeded");
        }
        if (scan.bytes - replaced + data.length > quotaBytes) {
            throw new PluginFormatException("E_QUOTA", "Sandbox quota exceeded");
        }
        File temp = new File(parent, "." + target.getName() + ".tmp-" + System.nanoTime());
        try {
            try (FileOutputStream output = new FileOutputStream(temp)) {
                output.write(data);
                output.flush();
                output.getFD().sync();
            }
            if (closed.get()) {
                throw shutdownFailure();
            }
            if (!temp.renameTo(target)) {
                throw new PluginFormatException("E_IO", "Sandbox file cannot be replaced");
            }
        } catch (PluginFormatException error) {
            temp.delete();
            throw error;
        } catch (Exception error) {
            temp.delete();
            throw new PluginFormatException("E_IO", "Sandbox file cannot be written", error);
        }
        audit("files.write", "ok");
        return new FileStat(target.getName(), relative(target), false,
                target.length(), target.lastModified());
    }

    private void deleteInternal(String path) throws PluginFormatException {
        File target = resolve(path);
        if (target.getPath().equals(rootPath())) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Sandbox root cannot be deleted");
        }
        if (!target.exists()) {
            throw new PluginFormatException("E_IO", "Sandbox path does not exist");
        }
        if (!deleteTree(target, 0)) {
            throw new PluginFormatException("E_IO", "Sandbox path cannot be deleted");
        }
    }

    private void mkdirInternal(String path) throws PluginFormatException {
        File target = resolve(path);
        if (target.exists()) {
            if (!target.isDirectory()) {
                throw new PluginFormatException(
                        "E_INVALID_ARGUMENT", "Sandbox path is not a directory");
            }
            return;
        }
        if (!target.mkdirs()) {
            throw new PluginFormatException("E_IO", "Sandbox directory cannot be created");
        }
    }

    private FileStat statInternal(String path) throws PluginFormatException {
        File target = resolve(path);
        if (!target.exists()) {
            throw new PluginFormatException("E_IO", "Sandbox path does not exist");
        }
        boolean directory = target.isDirectory();
        return new FileStat(target.getName(), relative(target), directory,
                directory ? 0L : target.length(), target.lastModified());
    }

    private Scan scan() throws PluginFormatException {
        File directory = resolve("");
        if (!directory.exists()) {
            return new Scan();
        }
        Scan scan = new Scan();
        scanDirectory(directory, 0, scan);
        return scan;
    }

    private void scanDirectory(File directory, int depth, Scan scan) throws PluginFormatException {
        if (depth > MAX_DEPTH) {
            throw new PluginFormatException("E_QUOTA", "Sandbox directory depth exceeded");
        }
        File[] children = directory.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (PluginSandboxPaths.isSymlink(child)) {
                continue;
            }
            if (child.isDirectory()) {
                scan.directories++;
                if (scan.directories > MAX_DIRECTORIES) {
                    throw new PluginFormatException(
                            "E_QUOTA", "Sandbox directory count limit exceeded");
                }
                scanDirectory(child, depth + 1, scan);
            } else {
                scan.files++;
                scan.bytes += child.length();
                if (scan.files > MAX_FILES) {
                    throw new PluginFormatException("E_QUOTA", "Sandbox file count limit exceeded");
                }
            }
        }
    }

    private boolean deleteTree(File target, int depth) {
        if (depth > MAX_DEPTH) {
            return false;
        }
        if (target.isDirectory() && !PluginSandboxPaths.isSymlink(target)) {
            File[] children = target.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!deleteTree(child, depth + 1)) {
                        return false;
                    }
                }
            }
        }
        return target.delete();
    }

    private File resolve(String path) throws PluginFormatException {
        File file = PluginSandboxPaths.resolve(root, path);
        File canonicalRoot;
        try {
            canonicalRoot = root.getCanonicalFile();
        } catch (Exception error) {
            throw new PluginFormatException("E_IO", "Sandbox directory is unavailable");
        }
        if (!canonicalRoot.exists() && !canonicalRoot.mkdirs()) {
            throw new PluginFormatException("E_IO", "Sandbox directory is unavailable");
        }
        return file;
    }

    private String rootPath() throws PluginFormatException {
        try {
            return root.getCanonicalFile().getPath();
        } catch (Exception error) {
            throw new PluginFormatException("E_IO", "Sandbox directory is unavailable");
        }
    }

    private String relative(File file) throws PluginFormatException {
        return PluginSandboxPaths.relative(root, file);
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(pluginId, action, -1, 0, 0, new int[0], result, System.currentTimeMillis());
    }

    private static <T> CompletableFuture<T> failed(PluginFormatException error) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(error);
        return future;
    }

    private static PluginFormatException shutdownFailure() {
        return new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
    }

    private interface Operation<T> {

        T run() throws PluginFormatException;
    }

    private static final class Scan {

        long bytes;
        int files;
        int directories;
    }
}

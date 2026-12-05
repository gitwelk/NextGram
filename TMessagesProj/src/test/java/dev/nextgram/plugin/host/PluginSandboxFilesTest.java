package dev.nextgram.plugin.host;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.FileEntry;
import dev.nextgram.plugin.v1.capabilities.FileStat;
import dev.nextgram.plugin.v1.capabilities.FileUsage;

public class PluginSandboxFilesTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void writesReadsAndReportsUsage() throws Exception {
        PluginFilesImpl files = files("files-basic", 1024, 32);
        FileStat stat = get(files.write("notes/a.txt", bytes("hello")));
        assertEquals("a.txt", stat.name());
        assertEquals("notes/a.txt", stat.path());
        assertFalse(stat.directory());
        assertEquals(5, stat.size());

        assertArrayEquals(bytes("hello"), get(files.read("notes/a.txt")));
        FileUsage usage = get(files.usage());
        assertEquals(5, usage.usedBytes());
        assertEquals(1024, usage.quotaBytes());
        assertEquals(1, usage.fileCount());
    }

    @Test
    public void rejectsTraversalAndAbsolutePaths() throws Exception {
        PluginFilesImpl files = files("files-traversal", 1024, 32);
        for (String path : Arrays.asList(
                "../escape.txt",
                "a/../../escape.txt",
                "/etc/passwd",
                "\\\\server\\share",
                "C:\\Windows\\file.txt",
                "a/./b.txt",
                "a//b.txt",
                "a/\u0000b.txt"
        )) {
            assertEquals("E_INVALID_ARGUMENT", errorCode(files.write(path, bytes("x"))));
        }
    }

    @Test
    public void rejectsSymlinks() throws Exception {
        File root = folder.newFolder("files-symlink");
        File outside = folder.newFolder("outside");
        Files.createSymbolicLink(
                new File(root, "link").toPath(), outside.toPath());
        PluginFilesImpl files = new PluginFilesImpl(
                root, "files-symlink", permissions(), new PluginAuditLog(), 1024, 32);
        assertEquals("E_INVALID_ARGUMENT", errorCode(files.write("link/escape.txt", bytes("x"))));
        assertEquals("E_INVALID_ARGUMENT", errorCode(files.read("link/data.txt")));
        assertEquals("E_INVALID_ARGUMENT", errorCode(files.list("link", 0, 10)));
        assertFalse(new File(outside, "escape.txt").exists());
    }

    @Test
    public void enforcesQuotaAndSingleFileCap() throws Exception {
        PluginFilesImpl files = files("files-quota", 10, 6);
        get(files.write("a.bin", new byte[6]));
        assertEquals("E_QUOTA", errorCode(files.write("b.bin", new byte[6])));
        assertEquals(6, get(files.usage()).usedBytes());
        assertEquals("E_INVALID_ARGUMENT", errorCode(files.write("c.bin", new byte[7])));
        assertFalse(new File(folder.getRoot(), "files-quota/b.bin").exists());
    }

    @Test
    public void boundsListings() throws Exception {
        PluginFilesImpl files = files("files-list", 1024, 32);
        for (int index = 0; index < 5; index++) {
            get(files.write("item-" + index + ".txt", bytes("v" + index)));
        }
        get(files.mkdir("sub"));

        List<FileEntry> first = get(files.list("", 0, 2));
        assertEquals(2, first.size());
        assertEquals("item-0.txt", first.get(0).name());
        assertFalse(first.get(0).directory());

        List<FileEntry> last = get(files.list("", 4, 10));
        assertEquals(2, last.size());
        assertEquals("sub", last.get(1).name());
        assertTrue(last.get(1).directory());
        assertEquals(0, last.get(1).size());

        assertEquals(0, get(files.list("", 10, 10)).size());
        assertEquals(6, get(files.list("", 0, 0)).size());
    }

    @Test
    public void enforcesDepthAndReadOfDirectories() throws Exception {
        PluginFilesImpl files = files("files-depth", 4096, 32);
        String tooDeep = String.join("/",
                "a", "b", "c", "d", "e", "f", "g", "h", "i");
        assertEquals("E_INVALID_ARGUMENT", errorCode(files.write(tooDeep, bytes("x"))));
        get(files.mkdir("sub"));
        assertEquals("E_INVALID_ARGUMENT", errorCode(files.read("sub")));
        assertEquals("E_INVALID_ARGUMENT", errorCode(files.delete("")));
    }

    @Test
    public void writesAtomicallyAndKeepsNoTempFiles() throws Exception {
        PluginFilesImpl files = files("files-atomic", 1024, 32);
        get(files.write("data.txt", bytes("first")));
        get(files.write("data.txt", bytes("second")));
        assertEquals("second", new String(get(files.read("data.txt")), StandardCharsets.UTF_8));
        File[] entries = new File(folder.getRoot(), "files-atomic").listFiles();
        assertTrue(entries != null);
        assertEquals(1, entries.length);
        assertEquals("data.txt", entries[0].getName());
    }

    @Test
    public void permissionGatesAllOperations() throws Exception {
        File root = folder.newFolder("files-permissions");
        PluginFilesImpl files = new PluginFilesImpl(
                root, "files-permissions", denied(), new PluginAuditLog(), 1024, 32);
        assertEquals("E_PERMISSION", errorCode(files.write("a.txt", bytes("x"))));
        assertEquals("E_PERMISSION", errorCode(files.read("a.txt")));
        assertEquals("E_PERMISSION", errorCode(files.list("", 0, 10)));
        assertEquals("E_PERMISSION", errorCode(files.usage()));
    }

    @Test
    public void clampsPathAndOffsets() throws Exception {
        PluginFilesImpl files = files("files-offsets", 4096, 32);
        get(files.write("a.txt", bytes("x")));
        StringBuilder longName = new StringBuilder();
        for (int index = 0; index < 513; index++) {
            longName.append('a');
        }
        assertEquals("E_INVALID_ARGUMENT", errorCode(files.write(longName.toString(), bytes("x"))));
        assertEquals(0, get(files.list("", 10_000, 200)).size());
    }

    @Test
    public void boundsDirectoryCount() throws Exception {
        File root = folder.newFolder("files-directories");
        PluginFilesImpl files = new PluginFilesImpl(
                root, "files-directories", permissions(), new PluginAuditLog(), 4096, 32);
        for (int index = 0; index < 257; index++) {
            assertTrue(new File(root, "dir-" + index).mkdir());
        }
        assertEquals("E_QUOTA", errorCode(files.usage()));
    }

    @Test
    public void rejectsOperationsAfterClose() throws Exception {
        PluginFilesImpl files = files("files-closed", 1024, 32);
        files.close();
        assertEquals("E_UNSUPPORTED", errorCode(files.write("a.txt", bytes("x"))));
        assertEquals("E_UNSUPPORTED", errorCode(files.read("a.txt")));
    }

    private PluginFilesImpl files(String name, long quota, long maxFile) throws Exception {
        File root = folder.newFolder(name);
        return new PluginFilesImpl(
                root, name, permissions(), new PluginAuditLog(), quota, maxFile);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static <T> T get(CompletableFuture<T> future) throws Exception {
        return future.get(5, TimeUnit.SECONDS);
    }

    private static String errorCode(CompletableFuture<?> future) throws Exception {
        try {
            future.get(5, TimeUnit.SECONDS);
            fail("Expected a failed future");
            throw new AssertionError("unreachable");
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (!(cause instanceof PluginFormatException)) {
                throw new AssertionError(cause);
            }
            return ((PluginFormatException) cause).code();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private static PluginPermissions permissions() {
        return new FakePermissions(new LinkedHashSet<>(Arrays.asList(
                Permissions.FILES_READ, Permissions.FILES_WRITE)));
    }

    private static PluginPermissions denied() {
        return new FakePermissions(Collections.emptySet());
    }

    private static final class FakePermissions implements PluginPermissions {

        private final Set<String> granted;

        FakePermissions(Set<String> granted) {
            this.granted = granted;
        }

        @Override
        public boolean isGranted(String permission) {
            return granted.contains(permission);
        }

        @Override
        public void require(String permission) throws PermissionDeniedException {
            if (!granted.contains(permission)) {
                throw new PermissionDeniedException(permission);
            }
        }

        @Override
        public Set<String> granted() {
            return Collections.unmodifiableSet(granted);
        }
    }
}

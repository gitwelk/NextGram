package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.repository.RepositoryIndex;
import dev.nextgram.plugin.repository.RepositoryIndexParser;
import dev.nextgram.plugin.ui.PluginMessageSnapshots;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public class PluginPerformanceTest {

    private static final long GENEROUS_BUDGET_MS = 5000;

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void emptyInterceptorChainHasFastPath() {
        PluginInterceptorChain chain = new PluginInterceptorChain();
        OutgoingMessageContextImpl context = new OutgoingMessageContextImpl(1, 42L, "hello", null);

        long start = System.nanoTime();
        for (int index = 0; index < 100000; index++) {
            chain.run(context);
        }
        long elapsed = elapsedMs(start);

        assertTrue("empty chain took " + elapsed + " ms", elapsed < GENEROUS_BUDGET_MS);
        assertTrue(chain.isEmpty());
        assertFalse(context.isCancelled());
        assertEquals("hello", context.text());
    }

    @Test
    public void messageSnapshotMappingStaysWithinBudget() {
        long start = System.nanoTime();
        MessageSnapshot snapshot = null;
        for (int index = 0; index < 50000; index++) {
            snapshot = PluginMessageSnapshots.create(
                    1, -100L, index, 1700000000L, 42L, "Alice", true,
                    MessageKind.TEXT, "hello", null, null, false);
        }
        long elapsed = elapsedMs(start);

        assertTrue("snapshot mapping took " + elapsed + " ms", elapsed < GENEROUS_BUDGET_MS);
        assertEquals(-100L, snapshot.dialogId());
        assertEquals("hello", snapshot.text());
    }

    @Test
    public void permissionDiffStaysWithinBudget() {
        Set<String> previous = new LinkedHashSet<>(Arrays.asList(
                Permissions.UI_SETTINGS, Permissions.MESSAGES_READ, Permissions.NETWORK));
        List<String> next = Arrays.asList(
                Permissions.UI_SETTINGS, Permissions.MESSAGES_READ,
                Permissions.MESSAGES_SEND, Permissions.UI_CHAT);
        PluginPermissionDiff diff = null;

        long start = System.nanoTime();
        for (int index = 0; index < 20000; index++) {
            diff = PluginPermissionDiff.between(previous, next);
        }
        long elapsed = elapsedMs(start);

        assertTrue("permission diff took " + elapsed + " ms", elapsed < GENEROUS_BUDGET_MS);
        assertEquals(Arrays.asList(Permissions.MESSAGES_SEND, Permissions.UI_CHAT), diff.added());
        assertEquals(Arrays.asList(Permissions.NETWORK), diff.removed());
    }

    @Test
    public void revocationMatchingStaysWithinBudget() {
        List<PluginRevocation> entries = new ArrayList<>();
        for (int index = 0; index < 500; index++) {
            entries.add(new PluginRevocation(
                    "dev.example.plugin" + index,
                    fingerprint(index),
                    10,
                    "malware",
                    PluginRevocation.Severity.CRITICAL));
        }
        PluginRevocationFeed feed = new PluginRevocationFeed("2026-12-02T00:00:00Z", entries);
        String matchingId = "dev.example.plugin499";
        String matchingFingerprint = fingerprint(499);

        long start = System.nanoTime();
        PluginRevocation match = null;
        for (int index = 0; index < 20000; index++) {
            match = feed.match(matchingId, matchingFingerprint, 10);
        }
        long elapsed = elapsedMs(start);

        assertTrue("revocation matching took " + elapsed + " ms", elapsed < GENEROUS_BUDGET_MS);
        assertEquals(matchingId, match.id());
    }

    @Test
    public void indexParsingAtEntryLimitStaysWithinBudget() throws Exception {
        String json = indexAtLimit(RepositoryIndexParser.MAX_ENTRIES);

        long start = System.nanoTime();
        RepositoryIndex index = null;
        for (int iteration = 0; iteration < 10; iteration++) {
            index = RepositoryIndexParser.parse(json);
        }
        long elapsed = elapsedMs(start);

        assertTrue("index parsing took " + elapsed + " ms", elapsed < GENEROUS_BUDGET_MS);
        assertEquals(RepositoryIndexParser.MAX_ENTRIES, index.entries().size());
    }

    @Test
    public void fiftyPluginRegistryFitsStartupBudget() throws Exception {
        File file = new File(temporaryFolder.newFolder("plugins"), "index.json");
        PluginRegistry registry = new PluginRegistry(file);
        for (int index = 0; index < StartupBudget.REFERENCE_PLUGIN_COUNT; index++) {
            registry.put(plugin("dev.example.plugin" + index, index + 1));
        }

        long start = System.nanoTime();
        registry.save();
        PluginRegistry reloaded = new PluginRegistry(file);
        List<InstalledPlugin> plugins = reloaded.list();
        long elapsed = elapsedMs(start);

        assertTrue("50-plugin registry took " + elapsed + " ms", elapsed < GENEROUS_BUDGET_MS);
        assertEquals(StartupBudget.REFERENCE_PLUGIN_COUNT, plugins.size());
        assertTrue(StartupBudget.REFERENCE_PER_PLUGIN_MS > 0);
        assertTrue(StartupBudget.REFERENCE_PER_PLUGIN_MS * StartupBudget.REFERENCE_PLUGIN_COUNT
                <= StartupBudget.TOTAL_LOAD_BUDGET_MS);
        assertFalse(StartupBudget.isExceeded(0, StartupBudget.TOTAL_LOAD_BUDGET_MS));
        assertTrue(StartupBudget.isExceeded(0, StartupBudget.TOTAL_LOAD_BUDGET_MS + 1));
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    private static String fingerprint(int index) {
        String value = Integer.toHexString(index);
        StringBuilder builder = new StringBuilder();
        while (builder.length() < 64) {
            builder.append(value);
        }
        return builder.substring(0, 64);
    }

    private static InstalledPlugin plugin(String id, int versionCode) {
        InstalledPlugin plugin = new InstalledPlugin();
        plugin.id = id;
        plugin.name = "Plugin " + versionCode;
        plugin.version = "1.0." + versionCode;
        plugin.versionCode = versionCode;
        plugin.kind = "code";
        plugin.api = 1;
        plugin.author = "NextGram";
        plugin.description = "Performance fixture";
        plugin.license = "MIT";
        plugin.entryPoint = "dev.example.plugin.Plugin";
        plugin.enabled = true;
        plugin.permissions = new LinkedHashSet<>(Arrays.asList(Permissions.UI_SETTINGS));
        plugin.granted = new LinkedHashSet<>(Arrays.asList(Permissions.UI_SETTINGS));
        plugin.conflicts = new ArrayList<>();
        return plugin;
    }

    private static String indexAtLimit(int count) {
        StringBuilder plugins = new StringBuilder();
        for (int index = 0; index < count; index++) {
            if (index > 0) {
                plugins.append(',');
            }
            plugins.append('{')
                    .append("\"id\":\"dev.example.plugin").append(index).append("\",")
                    .append("\"name\":\"Plugin\",")
                    .append("\"summary\":\"Summary\",")
                    .append("\"category\":\"examples\",")
                    .append("\"license\":\"MIT\",")
                    .append("\"source\":\"https://example.com/source\",")
                    .append("\"authors\":[{\"name\":\"Author\"}],")
                    .append("\"iconUrl\":\"https://example.com/icon.png\",")
                    .append("\"latest\":{")
                    .append("\"version\":\"1.0.0\",")
                    .append("\"versionCode\":").append(index + 1).append(',')
                    .append("\"api\":1,")
                    .append("\"downloadUrl\":\"https://example.com/plugin.ngp\",")
                    .append("\"sha256\":\"0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef\",")
                    .append("\"size\":48213,")
                    .append("\"signatureFingerprint\":\"0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef\",")
                    .append("\"publishedAt\":\"2026-12-02T11:00:00Z\",")
                    .append("\"verified\":true")
                    .append("}}");
        }
        return "{"
                + "\"format\":\"ngp-index\","
                + "\"formatVersion\":1,"
                + "\"repository\":\"https://github.com/gitwelk/nextgram-plugins\","
                + "\"generatedAt\":\"2026-12-03T12:00:00Z\","
                + "\"commit\":\"0123456789abcdef0123456789abcdef01234567\","
                + "\"plugins\":[" + plugins + "]"
                + "}";
    }
}

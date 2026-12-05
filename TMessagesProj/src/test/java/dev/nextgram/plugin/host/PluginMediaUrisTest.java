package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginMediaUrisTest {

    private static final String AUTHORITY = "app.nextgram.dev.beta.provider";

    @Test
    public void acceptsPluginCacheContentUris() {
        assertTrue(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "content://app.nextgram.dev.beta.provider/plugin_media/dev.nextgram.example/voice-1.m4a"));
        assertTrue(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "content://app.nextgram.dev.beta.provider/plugin_media/dev.nextgram.example/pick-1.bin"));
    }

    @Test
    public void rejectsStorageAndForeignProviders() {
        assertFalse(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "content://app.nextgram.dev.beta.provider/external_files/Download/secret.pdf"));
        assertFalse(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "content://app.nextgram.dev.beta.provider/cache/plugins/secret.bin"));
        assertFalse(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "content://com.example.other.provider/plugin_media/voice-1.m4a"));
        assertFalse(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "file:///storage/emulated/0/Download/secret.pdf"));
        assertFalse(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "content://app.nextgram.dev.beta.provider"));
    }

    @Test
    public void rejectsPathTraversal() {
        assertFalse(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "content://app.nextgram.dev.beta.provider/plugin_media/../logs/secret.txt"));
        assertFalse(PluginMediaUris.isPluginMediaUri(
                AUTHORITY,
                "content://app.nextgram.dev.beta.provider/plugin_media/%2e%2e/logs/secret.txt"));
    }

    @Test
    public void identifiesOwnProviderUris() {
        assertTrue(PluginMediaUris.isOwnProviderUri(
                AUTHORITY, "content://app.nextgram.dev.beta.provider/external_files/Download/x"));
        assertFalse(PluginMediaUris.isOwnProviderUri(
                AUTHORITY, "content://other.provider/plugin_media/x"));
    }
}

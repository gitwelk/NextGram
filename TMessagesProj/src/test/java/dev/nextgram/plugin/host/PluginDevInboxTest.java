package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

public class PluginDevInboxTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void resolveBuildsPackageInsideInbox() throws Exception {
        File inbox = temporaryFolder.newFolder("plugin-inbox");

        File resolved = PluginDevInbox.resolve(inbox, "dev.example.tools");

        assertNotNull(resolved);
        assertEquals(new File(inbox, "dev.example.tools.ngp"), resolved);
    }

    @Test
    public void resolveRejectsUnsafePluginIds() {
        File inbox = temporaryFolder.getRoot();

        assertNull(PluginDevInbox.resolve(inbox, null));
        assertNull(PluginDevInbox.resolve(inbox, ""));
        assertNull(PluginDevInbox.resolve(inbox, "../escape"));
        assertNull(PluginDevInbox.resolve(inbox, "dev/example"));
        assertNull(PluginDevInbox.resolve(inbox, ".hidden"));
        assertNull(PluginDevInbox.resolve(inbox, "dev example"));
        assertNull(PluginDevInbox.resolve(null, "dev.example"));
    }

    @Test
    public void acceptsOnlyNgpFilesDirectlyInsideInbox() throws Exception {
        File inbox = temporaryFolder.newFolder("plugin-inbox");
        File valid = temporaryFolder.newFile("plugin-inbox/dev.example.ngp");
        File wrongExtension = temporaryFolder.newFile("plugin-inbox/dev.example.zip");
        File nested = new File(inbox, "nested");
        assertTrue(nested.mkdirs());
        File nestedFile = new File(nested, "dev.example.ngp");
        assertTrue(nestedFile.createNewFile());
        File outside = temporaryFolder.newFile("dev.example.ngp");

        assertTrue(PluginDevInbox.isValidInboxFile(inbox, valid));
        assertFalse(PluginDevInbox.isValidInboxFile(inbox, wrongExtension));
        assertFalse(PluginDevInbox.isValidInboxFile(inbox, nestedFile));
        assertFalse(PluginDevInbox.isValidInboxFile(inbox, outside));
        assertFalse(PluginDevInbox.isValidInboxFile(inbox, inbox));
        assertFalse(PluginDevInbox.isValidInboxFile(null, valid));
        assertFalse(PluginDevInbox.isValidInboxFile(inbox, null));
    }

    @Test
    public void missingFileIsRejected() throws Exception {
        File inbox = temporaryFolder.newFolder("plugin-inbox");

        assertFalse(PluginDevInbox.isValidInboxFile(
                inbox,
                new File(inbox, "missing.ngp")
        ));
    }

    @Test
    public void gatingRequiresDebugBuildAndDeveloperMode() {
        assertTrue(PluginDevInbox.isEnabled(true, true));
        assertFalse(PluginDevInbox.isEnabled(true, false));
        assertFalse(PluginDevInbox.isEnabled(false, true));
        assertFalse(PluginDevInbox.isEnabled(false, false));
    }

    @Test
    public void onlyRootAndShellSendersAreAllowed() {
        assertTrue(PluginDevInbox.isAllowedSender(0, "root"));
        assertTrue(PluginDevInbox.isAllowedSender(2000, "com.android.shell"));
        assertTrue(PluginDevInbox.isAllowedSender(-1, null));
        assertFalse(PluginDevInbox.isAllowedSender(1000, "android"));
        assertFalse(PluginDevInbox.isAllowedSender(10123, "com.example.app"));
        assertFalse(PluginDevInbox.isAllowedSender(-1, "com.example.app"));
    }

    @Test
    public void pluginIdsAreAsciiOnly() {
        assertTrue(PluginDevInbox.isValidPluginId("dev.example-tools_2"));
        assertFalse(PluginDevInbox.isValidPluginId("dev.пример"));
        assertFalse(PluginDevInbox.isValidPluginId("dév.example"));
        assertFalse(PluginDevInbox.isValidPluginId("dev.exa mple"));
        assertFalse(PluginDevInbox.isValidPluginId("Dev.example"));
        assertFalse(PluginDevInbox.isValidPluginId("9dev.example"));
        assertFalse(PluginDevInbox.isValidPluginId("dev"));
    }
}

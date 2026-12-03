package dev.nextgram.plugin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import dev.nextgram.plugin.host.NgpVerifier;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.theme.MappedTheme;
import dev.nextgram.plugin.theme.PluginTheme;
import dev.nextgram.plugin.theme.PluginThemeReader;
import dev.nextgram.plugin.theme.ThemeMapper;
import dev.nextgram.plugin.v1.PluginKind;

@RunWith(AndroidJUnit4.class)
public class PluginPackageDeviceTest {

    private static final String HOST_VERSION = "13.4.0";

    @Test
    public void verifiesSignedCodePackage() throws Exception {
        VerifiedPackage verified = verify("hello.ngp");
        assertEquals("dev.example.hello", verified.manifest().id());
        assertEquals(PluginKind.CODE, verified.manifest().kind());
        assertFalse(verified.unsigned());
        assertTrue(verified.sha256().length() == 64);
        assertTrue(verified.fingerprint().length() == 64);
    }

    @Test
    public void verifiesSignedThemePackage() throws Exception {
        VerifiedPackage verified = verify("midnight.ngp");
        assertEquals("dev.example.midnight", verified.manifest().id());
        assertEquals(PluginKind.THEME, verified.manifest().kind());
        assertFalse(verified.unsigned());

        PluginTheme theme = PluginThemeReader.fromPackage(
                verified.file(), verified.manifest().id(), verified.manifest().name());
        MappedTheme mapped = ThemeMapper.map(theme);
        assertEquals(25, theme.colors().size());
        assertTrue(mapped.colors().size() > theme.colors().size());
        assertTrue(mapped.warnings().isEmpty());
        assertEquals("#FF2B5CFF", mapped.color("chat_outBubble"));
    }

    private static VerifiedPackage verify(String asset) throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File dir = new File(context.getCacheDir(), "ngp-device-test");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Cannot create the package directory");
        }
        File file = new File(dir, asset);
        try (InputStream input = InstrumentationRegistry.getInstrumentation()
                .getContext().getAssets().open(asset);
             OutputStream output = new FileOutputStream(file)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
        }
        return new NgpVerifier().verify(
                file, new NgpVerifier.VerifyOptions(false, HOST_VERSION));
    }
}

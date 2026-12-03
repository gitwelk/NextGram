package dev.nextgram.plugin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

import dev.nextgram.plugin.host.NgpVerifier;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.v1.PluginKind;

@RunWith(AndroidJUnit4.class)
public class PluginDemoPackageDeviceTest {

    private static final String HOST_VERSION = "13.4.0";

    @Test
    public void verifiesAppearanceDemoPackage() throws Exception {
        VerifiedPackage verified = verify("appearance-demo.ngp");
        assertEquals("dev.example.appearance", verified.manifest().id());
        assertEquals(PluginKind.CODE, verified.manifest().kind());
        assertEquals(Arrays.asList("ui.appearance"), verified.manifest().permissions());
        assertFalse(verified.unsigned());
        assertEquals(64, verified.sha256().length());
        assertEquals(64, verified.fingerprint().length());
    }

    @Test
    public void verifiesScreenDemoPackage() throws Exception {
        VerifiedPackage verified = verify("screen-demo.ngp");
        assertEquals("dev.example.screens", verified.manifest().id());
        assertEquals(PluginKind.CODE, verified.manifest().kind());
        assertEquals(
                Arrays.asList("ui.screens", "ui.appearance"),
                verified.manifest().permissions());
        assertFalse(verified.unsigned());
        assertEquals(64, verified.sha256().length());
        assertEquals(64, verified.fingerprint().length());
    }

    private static VerifiedPackage verify(String asset) throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File dir = new File(context.getCacheDir(), "ngp-demo-device-test");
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

package dev.nextgram.plugin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.SystemClock;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.PluginScreenRuntime;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.host.AppearancePalette;
import dev.nextgram.plugin.v1.host.AppearanceTheme;

@RunWith(AndroidJUnit4.class)
public class PluginAppearanceDeviceTest {

    private static final String PLUGIN_ID = "dev.example.appearance";
    private static final String RUNTIME_PREFS = "nextgram_plugin_runtime";
    private static final String KEY_SCREEN_OVERRIDES = "screen_overrides_enabled";
    private static final long BOOT_TIMEOUT_MS = 15000;
    private static final long RESET_TIMEOUT_MS = 5000;

    @Test
    public void appearanceApplyResetAndKillSwitch() throws Exception {
        PluginRuntime runtime = awaitRuntime();
        Assume.assumeFalse("Appearance cannot be applied in safe mode", runtime.isSafeMode());
        PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File file = copyAsset(context, "appearance-demo.ngp");
        VerifiedPackage verified = runtime.preview(file);
        assertEquals(PLUGIN_ID, verified.manifest().id());

        boolean overridesEnabled = screenRuntime.overridesEnabled();
        try {
            uninstallQuietly(runtime);
            runtime.install(
                    verified,
                    Collections.singleton(Permissions.UI_APPEARANCE),
                    "device-test");

            AppearanceTheme theme = AppearanceTheme.builder(AppearanceTheme.Base.DARK)
                    .color(AppearancePalette.WINDOW_BACKGROUND, 0xFF0B1017)
                    .customColor("device.test", 0xFF123456)
                    .build();
            runtime.appearanceRuntime().apply(PLUGIN_ID, theme)
                    .get(10, TimeUnit.SECONDS);

            assertTrue(runtime.appearanceRuntime().isActive(PLUGIN_ID));
            assertEquals(0xFF123456, runtime.appearanceRuntime()
                    .customColor(PLUGIN_ID, "device.test", 0));

            screenRuntime.setOverridesEnabled(false);
            assertFalse(screenRuntime.overridesEnabled());
            assertFalse(context.getSharedPreferences(RUNTIME_PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_SCREEN_OVERRIDES, true));

            runtime.appearanceRuntime().reset();
            awaitInactive(runtime);
            assertEquals(0, runtime.appearanceRuntime()
                    .customColor(PLUGIN_ID, "device.test", 0));
        } finally {
            screenRuntime.setOverridesEnabled(overridesEnabled);
            uninstallQuietly(runtime);
        }
    }

    private static PluginRuntime awaitRuntime() {
        long deadline = SystemClock.elapsedRealtime() + BOOT_TIMEOUT_MS;
        while (SystemClock.elapsedRealtime() < deadline) {
            PluginRuntime runtime = PluginRuntime.peek();
            if (runtime != null && runtime.isBootFinished()) {
                return runtime;
            }
            SystemClock.sleep(50);
        }
        throw new AssertionError("Plugin runtime did not finish booting");
    }

    private static void awaitInactive(PluginRuntime runtime) {
        long deadline = SystemClock.elapsedRealtime() + RESET_TIMEOUT_MS;
        while (SystemClock.elapsedRealtime() < deadline) {
            if (!runtime.appearanceRuntime().isActive(PLUGIN_ID)) {
                return;
            }
            SystemClock.sleep(50);
        }
        throw new AssertionError("Appearance was not reset");
    }

    private static void uninstallQuietly(PluginRuntime runtime) {
        if (runtime.installedPlugin(PLUGIN_ID) == null) {
            return;
        }
        try {
            runtime.uninstall(PLUGIN_ID, false);
        } catch (Exception ignored) {
        }
    }

    private static File copyAsset(Context context, String asset) throws Exception {
        File dir = new File(context.getCacheDir(), "ngp-appearance-device-test");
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
        return file;
    }
}

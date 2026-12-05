package dev.nextgram.plugin.host;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.telegram.messenger.UserConfig;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.OverlayContext;
import dev.nextgram.plugin.v1.android.OverlaySpec;
import dev.nextgram.plugin.v1.android.ScreenInsets;
import dev.nextgram.plugin.v1.host.AppearanceHost;

final class PluginOverlayContextImpl implements OverlayContext {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final Context context;
    private final String pluginId;
    private final OverlaySpec spec;
    private final ScreenInsets insets;
    private final float density;
    private final float fontScale;
    private final boolean dark;
    private final int widthPx;
    private final int heightPx;
    private final Runnable requestLayout;
    private final Runnable requestClose;

    PluginOverlayContextImpl(
            Context context,
            String pluginId,
            OverlaySpec spec,
            ScreenInsets insets,
            float density,
            float fontScale,
            boolean dark,
            int widthPx,
            int heightPx,
            Runnable requestLayout,
            Runnable requestClose
    ) {
        this.context = context;
        this.pluginId = pluginId;
        this.spec = spec;
        this.insets = insets;
        this.density = density;
        this.fontScale = fontScale;
        this.dark = dark;
        this.widthPx = widthPx;
        this.heightPx = heightPx;
        this.requestLayout = requestLayout;
        this.requestClose = requestClose;
    }

    @Override
    public Context context() {
        return context;
    }

    @Override
    public PluginContext plugin() {
        return PluginScreenContextImpl.pluginFor(pluginId);
    }

    @Override
    public AppearanceHost appearance() {
        return plugin().require(AppearanceHost.class);
    }

    @Override
    public int account() {
        return UserConfig.selectedAccount;
    }

    @Override
    public OverlaySpec spec() {
        return spec;
    }

    @Override
    public ScreenInsets insets() {
        return insets;
    }

    @Override
    public float density() {
        return density;
    }

    @Override
    public float fontScale() {
        return fontScale;
    }

    @Override
    public boolean isDark() {
        return dark;
    }

    @Override
    public int widthPx() {
        return widthPx;
    }

    @Override
    public int heightPx() {
        return heightPx;
    }

    @Override
    public void requestLayout() {
        post(requestLayout);
    }

    @Override
    public void requestClose() {
        post(requestClose);
    }

    private static void post(Runnable action) {
        if (action == null) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            MAIN.post(action);
        }
    }
}

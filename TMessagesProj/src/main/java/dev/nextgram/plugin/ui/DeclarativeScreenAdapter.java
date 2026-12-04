package dev.nextgram.plugin.ui;

import android.graphics.drawable.Drawable;
import android.util.Base64;
import android.view.View;

import org.telegram.messenger.LocaleController;

import dev.nextgram.plugin.v1.ui.declarative.UiNode;
import dev.nextgram.plugin.v1.android.DeclarativeScreen;
import dev.nextgram.plugin.v1.android.PluginScreen;
import dev.nextgram.plugin.v1.android.ScreenContext;
import dev.nextgram.plugin.v1.android.ScreenInsets;

public final class DeclarativeScreenAdapter implements PluginScreen {

    private final DeclarativeScreen screen;
    private View root;

    public DeclarativeScreenAdapter(DeclarativeScreen screen) {
        this.screen = screen;
    }

    @Override
    public View onCreateView(ScreenContext context) {
        UiNode tree = screen.createTree(context);
        PluginDeclarativeRenderer renderer = new PluginDeclarativeRenderer(
                context.context(),
                (action, nodeKey, value) -> screen.onAction(action, nodeKey, value),
                new HostTokens(context));
        root = renderer.render(tree);
        ScreenInsets insets = context.insets();
        if (insets != null) {
            root.setPadding(
                    root.getPaddingLeft() + insets.left(),
                    root.getPaddingTop() + insets.top(),
                    root.getPaddingRight() + insets.right(),
                    root.getPaddingBottom() + insets.bottom());
        }
        return root;
    }

    @Override
    public void onResume() {
        screen.onResume();
    }

    @Override
    public void onPause() {
        screen.onPause();
    }

    @Override
    public void onDestroyView() {
        screen.onDestroy();
        root = null;
    }

    @Override
    public boolean onBackPressed() {
        return screen.onBackPressed();
    }

    @Override
    public void onThemeChanged() {
        screen.onThemeChanged();
    }

    private static final class HostTokens implements PluginDeclarativeRenderer.Host {
        private final ScreenContext context;

        private HostTokens(ScreenContext context) {
            this.context = context;
        }

        @Override
        public int resolveColor(String token, int fallback) {
            if (context.appearance() == null) {
                return fallback;
            }
            if (token.startsWith("custom.")) {
                return context.appearance().customColor(token.substring(7), fallback);
            }
            return context.appearance().themeColor(token, fallback);
        }

        @Override
        public Drawable resolveImage(String src) {
            if (src == null || !src.startsWith("data:image/")) {
                return null;
            }
            int separator = src.indexOf(";base64,");
            if (separator < 0) {
                return null;
            }
            try {
                byte[] bytes = Base64.decode(src.substring(separator + 8), Base64.DEFAULT);
                return new android.graphics.drawable.BitmapDrawable(
                        context.context().getResources(),
                        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
            } catch (IllegalArgumentException error) {
                return null;
            }
        }

        @Override
        public boolean isRtl() {
            return LocaleController.isRTL;
        }
    }
}

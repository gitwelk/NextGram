package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.Base64;
import android.util.Log;
import android.view.View;

import org.telegram.messenger.LocaleController;

import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;

import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.DeclarativeScreen;
import dev.nextgram.plugin.v1.android.PluginScreen;
import dev.nextgram.plugin.v1.android.ScreenContext;
import dev.nextgram.plugin.v1.android.ScreenInsets;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

public final class DeclarativeScreenAdapter implements PluginScreen {

    private final DeclarativeScreen screen;
    private View root;
    private PluginRenderContainer pendingContainer;
    private int generation;
    private boolean destroyed;

    public DeclarativeScreenAdapter(DeclarativeScreen screen) {
        this.screen = screen;
    }

    @Override
    public View onCreateView(ScreenContext context) {
        destroyed = false;
        generation++;
        cancelPending();
        if (!offloads(screen)) {
            View view = build(screen.createTree(context), context);
            root = view;
            return view;
        }
        return createAsyncView(context);
    }

    private View createAsyncView(ScreenContext context) {
        PluginRenderContainer container = new PluginRenderContainer(context.context());
        root = container;
        pendingContainer = container;
        int current = generation;
        ScreenContext snapshot = new ScreenContextSnapshot(context);
        try {
            Future<?> task = PluginRenderThreads.submit(
                    () -> acquireTree(snapshot, container, current));
            container.track(task);
        } catch (RejectedExecutionException error) {
            Log.e("ngp/render", "Plugin screen render queue is full", error);
            container.clear();
            pendingContainer = null;
        }
        return container;
    }

    private void acquireTree(ScreenContext context, PluginRenderContainer container, int current) {
        String pluginId = pluginId(context);
        UiNode tree = createTree(context, container, pluginId);
        if (tree == null) {
            PluginRenderThreads.postMain(() -> discard(container, current));
            return;
        }
        PluginRenderThreads.postMain(() -> attach(container, current, tree, context));
    }

    private UiNode createTree(
            ScreenContext context,
            PluginRenderContainer container,
            String pluginId
    ) {
        try {
            return screen.createTree(context);
        } catch (Throwable error) {
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            if (container.isCancelled() || Thread.currentThread().isInterrupted()) {
                return null;
            }
            report(pluginId, "screen tree", error);
            return null;
        }
    }

    private static void report(String pluginId, String operation, Throwable error) {
        PluginGuard.call(pluginId, operation, () -> {
            if (error instanceof RuntimeException) {
                throw (RuntimeException) error;
            }
            if (error instanceof Error) {
                throw (Error) error;
            }
            throw new IllegalStateException(error);
        });
    }

    private void attach(
            PluginRenderContainer container,
            int current,
            UiNode tree,
            ScreenContext context
    ) {
        if (destroyed || generation != current || pendingContainer != container) {
            return;
        }
        if (container.isCancelled() || container.getParent() == null) {
            pendingContainer = null;
            return;
        }
        String pluginId = pluginId(context);
        View content = PluginGuard.callValue(
                pluginId, "screen view", () -> build(tree, context), null);
        if (content == null || !container.showContent(content)) {
            container.clear();
            pendingContainer = null;
            return;
        }
        pendingContainer = null;
    }

    private void discard(PluginRenderContainer container, int current) {
        if (pendingContainer == container && generation == current) {
            pendingContainer = null;
        }
        container.clear();
    }

    private View build(UiNode tree, ScreenContext context) {
        PluginDeclarativeRenderer renderer = new PluginDeclarativeRenderer(
                context.context(),
                (action, nodeKey, value) -> screen.onAction(action, nodeKey, value),
                new HostTokens(context));
        View view = renderer.render(tree);
        ScreenInsets insets = context.insets();
        if (insets != null) {
            view.setPadding(
                    view.getPaddingLeft() + insets.left(),
                    view.getPaddingTop() + insets.top(),
                    view.getPaddingRight() + insets.right(),
                    view.getPaddingBottom() + insets.bottom());
        }
        return view;
    }

    private void cancelPending() {
        PluginRenderContainer container = pendingContainer;
        pendingContainer = null;
        if (container != null) {
            container.cancel();
        }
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
        destroyed = true;
        generation++;
        cancelPending();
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

    private static boolean offloads(DeclarativeScreen screen) {
        return screen instanceof dev.nextgram.plugin.v1.android.DeclarativeScreenAdapter
                && ((dev.nextgram.plugin.v1.android.DeclarativeScreenAdapter) screen)
                .offloadTreeCreation();
    }

    private static String pluginId(ScreenContext context) {
        try {
            return context.plugin().info().id();
        } catch (RuntimeException error) {
            return "render";
        }
    }

    private static final class ScreenContextSnapshot implements ScreenContext {

        private final ScreenContext source;
        private final Context context;
        private final PluginContext plugin;
        private final AppearanceHost appearance;
        private final int account;
        private final ScreenKey screenKey;
        private final ScreenInsets insets;
        private final float density;
        private final float fontScale;
        private final boolean dark;

        private ScreenContextSnapshot(ScreenContext source) {
            this.source = source;
            this.context = source.context();
            this.plugin = source.plugin();
            this.appearance = source.appearance();
            this.account = source.account();
            this.screenKey = source.screenKey();
            this.insets = source.insets();
            this.density = source.density();
            this.fontScale = source.fontScale();
            this.dark = source.isDark();
        }

        @Override
        public Context context() {
            return context;
        }

        @Override
        public PluginContext plugin() {
            return plugin;
        }

        @Override
        public AppearanceHost appearance() {
            return appearance;
        }

        @Override
        public int account() {
            return account;
        }

        @Override
        public ScreenKey screenKey() {
            return screenKey;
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
        public void requestLayout() {
            source.requestLayout();
        }

        @Override
        public void requestClose() {
            source.requestClose();
        }

        @Override
        public dev.nextgram.plugin.v1.android.Navigation navigation() {
            return source.navigation();
        }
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

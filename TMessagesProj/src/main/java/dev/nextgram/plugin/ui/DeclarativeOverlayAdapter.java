package dev.nextgram.plugin.ui;

import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.Base64;
import android.util.Log;
import android.view.View;

import org.telegram.messenger.LocaleController;

import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;

import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.v1.android.DeclarativeOverlay;
import dev.nextgram.plugin.v1.android.OverlayContext;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

public final class DeclarativeOverlayAdapter {

    private final DeclarativeOverlay overlay;
    private final Runnable invalidator = this::invalidate;
    private PluginRenderContainer pendingContainer;
    private PluginRenderContainer currentContainer;
    private OverlayContext currentContext;
    private String currentPluginId;
    private int generation;
    private boolean destroyed;

    public DeclarativeOverlayAdapter(DeclarativeOverlay overlay) {
        this.overlay = overlay;
    }

    public View createView(OverlayContext context) {
        destroyed = false;
        generation++;
        cancelPending();
        if (currentContainer != null) {
            currentContainer.cancel();
        }
        PluginRenderContainer container = new PluginRenderContainer(context.context());
        currentContainer = container;
        currentContext = context;
        currentPluginId = pluginId(context);
        PluginUiInvalidator.register(currentPluginId, invalidator);
        render(context, container, generation, offloads(overlay));
        return container;
    }

    public void invalidate() {
        if (destroyed) {
            return;
        }
        OverlayContext context = currentContext;
        PluginRenderContainer container = currentContainer;
        if (context == null || container == null || container.isCancelled()) {
            return;
        }
        generation++;
        render(context, container, generation, offloads(overlay));
    }

    private void render(
            OverlayContext context,
            PluginRenderContainer container,
            int current,
            boolean async
    ) {
        pendingContainer = container;
        if (!async) {
            UiNode tree = createTree(context, container, pluginId(context));
            if (tree == null) {
                pendingContainer = null;
                container.clear();
                return;
            }
            attach(container, current, tree, context);
            return;
        }
        try {
            Future<?> task = PluginRenderThreads.submit(
                    () -> acquireTree(context, container, current));
            container.track(task);
        } catch (RejectedExecutionException error) {
            Log.e("ngp/render", "Plugin overlay render queue is full", error);
            pendingContainer = null;
            container.clear();
        }
    }

    public void destroy() {
        destroyed = true;
        generation++;
        cancelPending();
        PluginRenderContainer container = currentContainer;
        if (container != null) {
            container.cancel();
        }
        PluginUiInvalidator.unregister(currentPluginId, invalidator);
        currentContext = null;
        currentContainer = null;
    }

    private void acquireTree(
            OverlayContext context,
            PluginRenderContainer container,
            int current
    ) {
        String pluginId = pluginId(context);
        UiNode tree = createTree(context, container, pluginId);
        if (tree == null) {
            PluginRenderThreads.postMain(() -> discard(container, current));
            return;
        }
        PluginRenderThreads.postMain(() -> attach(container, current, tree, context));
    }

    private UiNode createTree(
            OverlayContext context,
            PluginRenderContainer container,
            String pluginId
    ) {
        try {
            return overlay.createTree(context);
        } catch (Throwable error) {
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            if (container.isCancelled() || Thread.currentThread().isInterrupted()) {
                return null;
            }
            report(pluginId, "overlay tree", error);
            return null;
        }
    }

    private void attach(
            PluginRenderContainer container,
            int current,
            UiNode tree,
            OverlayContext context
    ) {
        if (destroyed || generation != current || pendingContainer != container) {
            return;
        }
        if (container.isCancelled()) {
            pendingContainer = null;
            return;
        }
        String pluginId = pluginId(context);
        View content = PluginGuard.callValue(
                pluginId, "overlay view", () -> build(tree, context), null);
        if (content == null || !container.showContent(content)) {
            if (generation == current) {
                container.clear();
            }
        }
        pendingContainer = null;
    }

    private void discard(PluginRenderContainer container, int current) {
        if (generation != current) {
            return;
        }
        if (pendingContainer == container) {
            pendingContainer = null;
        }
        container.clear();
    }

    private View build(UiNode tree, OverlayContext context) {
        String pluginId = pluginId(context);
        PluginI18n i18n = PluginI18n.forPlugin(pluginId, context.context());
        PluginDeclarativeRenderer renderer = new PluginDeclarativeRenderer(
                context.context(),
                (action, nodeKey, value) -> overlay.onAction(action, nodeKey, value),
                new HostTokens(context),
                i18n::resolve);
        return renderer.render(tree);
    }

    private void cancelPending() {
        PluginRenderContainer container = pendingContainer;
        pendingContainer = null;
        if (container != null) {
            container.cancel();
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

    private static boolean offloads(DeclarativeOverlay overlay) {
        return overlay instanceof dev.nextgram.plugin.v1.android.DeclarativeOverlayAdapter
                && ((dev.nextgram.plugin.v1.android.DeclarativeOverlayAdapter) overlay)
                .offloadTreeCreation();
    }

    private static String pluginId(OverlayContext context) {
        try {
            return context.plugin().info().id();
        } catch (RuntimeException error) {
            return "overlay";
        }
    }

    private static final class HostTokens implements PluginDeclarativeRenderer.Host {
        private final OverlayContext context;

        private HostTokens(OverlayContext context) {
            this.context = context;
        }

        @Override
        public int resolveColor(String token, int fallback) {
            AppearanceHost appearance = context.appearance();
            if (appearance == null) {
                return fallback;
            }
            if (token.startsWith("custom.")) {
                return appearance.customColor(token.substring(7), fallback);
            }
            return appearance.themeColor(token, fallback);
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
                return new BitmapDrawable(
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

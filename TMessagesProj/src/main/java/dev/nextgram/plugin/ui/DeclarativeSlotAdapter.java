package dev.nextgram.plugin.ui;

import android.content.Context;
import android.util.Log;
import android.view.View;

import org.telegram.messenger.LocaleController;

import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;

import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.DeclarativeSlot;
import dev.nextgram.plugin.v1.android.SlotContext;
import dev.nextgram.plugin.v1.android.SlotContribution;
import dev.nextgram.plugin.v1.android.SlotKey;
import dev.nextgram.plugin.v1.android.SlotSpec;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

public final class DeclarativeSlotAdapter implements SlotContribution {

    private final DeclarativeSlot slot;
    private final Runnable invalidator = this::invalidate;
    private PluginRenderContainer currentContainer;
    private SlotContext currentContext;
    private String currentPluginId;
    private int generation;

    public DeclarativeSlotAdapter(DeclarativeSlot slot) {
        this.slot = slot;
    }

    @Override
    public String id() {
        return slot.id();
    }

    @Override
    public View createView(SlotContext context) {
        generation++;
        if (currentContainer != null) {
            currentContainer.cancel();
        }
        SlotContext snapshot = new SlotContextSnapshot(context);
        PluginRenderContainer container = new PluginRenderContainer(context.context());
        currentContainer = container;
        currentContext = context;
        currentPluginId = pluginId(snapshot);
        PluginUiInvalidator.register(currentPluginId, invalidator);
        render(snapshot, container, generation, offloads(slot));
        return container;
    }

    public void invalidate() {
        PluginRenderContainer container = currentContainer;
        SlotContext context = currentContext;
        if (container == null || context == null || container.isCancelled()
                || container.getParent() == null) {
            return;
        }
        generation++;
        render(new SlotContextSnapshot(context), container, generation, offloads(slot));
    }

    public void dispose() {
        PluginUiInvalidator.unregister(currentPluginId, invalidator);
        PluginRenderContainer container = currentContainer;
        if (container != null) {
            container.cancel();
        }
        currentContainer = null;
        currentContext = null;
    }

    private void render(
            SlotContext context,
            PluginRenderContainer container,
            int current,
            boolean async
    ) {
        String pluginId = pluginId(context);
        if (!async) {
            UiNode tree = createTree(context, container, pluginId);
            if (tree == null) {
                container.clear();
                return;
            }
            attach(container, current, tree, context, pluginId);
            return;
        }
        try {
            Future<?> task = PluginRenderThreads.submit(
                    () -> acquireTree(context, container, pluginId, current));
            container.track(task);
        } catch (RejectedExecutionException error) {
            Log.e("ngp/" + pluginId, "Plugin slot render queue is full", error);
            container.clear();
        }
    }

    private void acquireTree(
            SlotContext context,
            PluginRenderContainer container,
            String pluginId,
            int current
    ) {
        UiNode tree = createTree(context, container, pluginId);
        if (tree == null) {
            PluginRenderThreads.postMain(() -> discard(container, current));
            return;
        }
        PluginRenderThreads.postMain(
                () -> attach(container, current, tree, context, pluginId));
    }

    private void discard(PluginRenderContainer container, int current) {
        if (generation != current || container != currentContainer) {
            return;
        }
        container.clear();
    }

    private UiNode createTree(
            SlotContext context,
            PluginRenderContainer container,
            String pluginId
    ) {
        try {
            return slot.createTree(context);
        } catch (Throwable error) {
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            if (container.isCancelled() || Thread.currentThread().isInterrupted()) {
                return null;
            }
            report(pluginId, "slot tree", error);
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
            SlotContext context,
            String pluginId
    ) {
        if (generation != current || container != currentContainer || container.isCancelled()) {
            return;
        }
        View content = PluginGuard.callValue(
                pluginId, "slot view", () -> build(tree, context), null);
        if (content == null) {
            if (generation == current) {
                container.clear();
            }
            return;
        }
        if (!container.showContent(content) && generation == current) {
            container.clear();
        }
    }

    private View build(UiNode tree, SlotContext context) {
        String pluginId = pluginId(context);
        PluginI18n i18n = PluginI18n.forPlugin(pluginId, context.context());
        PluginDeclarativeRenderer renderer = new PluginDeclarativeRenderer(
                context.context(),
                (action, nodeKey, value) -> slot.onAction(action, nodeKey, value),
                new SlotTokens(context),
                i18n::resolve);
        return renderer.render(tree);
    }

    @Override
    public SlotSpec spec() {
        return slot.spec();
    }

    private static boolean offloads(DeclarativeSlot slot) {
        return slot instanceof dev.nextgram.plugin.v1.android.DeclarativeSlotAdapter
                && ((dev.nextgram.plugin.v1.android.DeclarativeSlotAdapter) slot)
                .offloadTreeCreation();
    }

    private static String pluginId(SlotContext context) {
        try {
            return context.plugin().info().id();
        } catch (RuntimeException error) {
            return "slot";
        }
    }

    private static final class SlotContextSnapshot implements SlotContext {

        private final Context context;
        private final PluginContext plugin;
        private final AppearanceHost appearance;
        private final int account;
        private final SlotKey slotKey;

        private SlotContextSnapshot(SlotContext source) {
            this.context = source.context();
            this.plugin = source.plugin();
            this.appearance = source.appearance();
            this.account = source.account();
            this.slotKey = source.slotKey();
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
        public SlotKey slotKey() {
            return slotKey;
        }
    }

    private static final class SlotTokens implements PluginDeclarativeRenderer.Host {
        private final SlotContext context;

        private SlotTokens(SlotContext context) {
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
        public android.graphics.drawable.Drawable resolveImage(String src) {
            return null;
        }

        @Override
        public boolean isRtl() {
            return LocaleController.isRTL;
        }
    }
}

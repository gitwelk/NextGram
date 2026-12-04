package dev.nextgram.plugin.ui;

import android.view.View;

import org.telegram.messenger.LocaleController;

import dev.nextgram.plugin.v1.android.DeclarativeSlot;
import dev.nextgram.plugin.v1.android.SlotContext;
import dev.nextgram.plugin.v1.android.SlotContribution;
import dev.nextgram.plugin.v1.android.SlotSpec;

public final class DeclarativeSlotAdapter implements SlotContribution {

    private final DeclarativeSlot slot;

    public DeclarativeSlotAdapter(DeclarativeSlot slot) {
        this.slot = slot;
    }

    @Override
    public String id() {
        return slot.id();
    }

    @Override
    public View createView(SlotContext context) {
        PluginDeclarativeRenderer renderer = new PluginDeclarativeRenderer(
                context.context(),
                (action, nodeKey, value) -> slot.onAction(action, nodeKey, value),
                new SlotTokens(context));
        return renderer.render(slot.createTree(context));
    }

    @Override
    public SlotSpec spec() {
        return slot.spec();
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

package dev.nextgram.plugin.v1.android;

/**
 * No-op declarative slot callbacks for plugins that only supply a tree.
 */
public abstract class DeclarativeSlotAdapter implements DeclarativeSlot {

    @Override
    public void onAction(String action, String nodeKey, Object value) {
    }
}

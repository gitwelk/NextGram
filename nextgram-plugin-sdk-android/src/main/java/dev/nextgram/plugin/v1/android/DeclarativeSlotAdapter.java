/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * No-op declarative slot callbacks for plugins that only supply a tree.
 */
public abstract class DeclarativeSlotAdapter implements DeclarativeSlot {

    /**
     * When true the host acquires the tree on a worker thread and attaches the built
     * view when it is ready. The main thread is never blocked by {@link #createTree}.
     */
    public boolean offloadTreeCreation() {
        return false;
    }

    @Override
    public void onAction(String action, String nodeKey, Object value) {
    }
}

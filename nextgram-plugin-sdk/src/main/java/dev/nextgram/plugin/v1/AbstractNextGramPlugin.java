/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

/**
 * Base class with no-op lifecycle callbacks for plugins that do not need all of them.
 * Extending this class avoids interface default methods, which are unavailable to
 * classes loaded from a separate DEX on API 23.
 */
public abstract class AbstractNextGramPlugin implements NextGramPlugin {

    @Override
    public void onStart() {
    }

    @Override
    public void onStop() {
    }

    @Override
    public void onUnload() {
    }

    @Override
    public void onAccountStart(int account) {
    }

    @Override
    public void onAccountStop(int account) {
    }

    @Override
    public void onAppEvent(AppEvent event) {
    }

    @Override
    public void onPermissionRevoked(String permission) {
    }
}

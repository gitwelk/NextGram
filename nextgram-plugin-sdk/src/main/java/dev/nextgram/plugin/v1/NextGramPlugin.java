/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

/**
 * Entry point of a NextGram plugin. Implementations must be public, have a public
 * no-argument constructor and must not declare Android components.
 *
 * Plugins run from a separate DEX and cannot inherit interface default methods on
 * API 23, so optional lifecycle callbacks live in {@link AbstractNextGramPlugin}.
 */
public interface NextGramPlugin {

    void onLoad(PluginContext context);

    void onStart();

    void onStop();

    void onUnload();

    void onAccountStart(int account);

    void onAccountStop(int account);

    void onAppEvent(AppEvent event);

    void onPermissionRevoked(String permission);
}

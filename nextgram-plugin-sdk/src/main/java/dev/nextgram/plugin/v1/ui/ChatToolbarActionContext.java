/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.PluginStorage;
import dev.nextgram.plugin.v1.PluginUi;

public interface ChatToolbarActionContext {

    PluginContext plugin();

    PluginUi ui();

    PluginStorage storage();

    PluginPermissions permissions();
}

/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;


public interface PluginContext {

    PluginInfo info();

    HostInfo host();

    PluginStorage storage();

    PluginScheduler scheduler();

    PluginLogger logger();

    PluginUi ui();

    PluginPermissions permissions();

    Accounts accounts();

    Users users();

    Chats chats();

    Messages messages();

    ChatAdmin chatAdmin();

    Automation automation();

    Http http();

    Media media();

    Notifications notifications();

    Files files();

    Integrations integrations();

    Contributions contributions();

    Events events();

    Interceptors interceptors();

    Services services();

    <T extends PlatformHost> T require(Class<T> type);
}

package dev.nextgram.plugin.host;

import dev.nextgram.plugin.v1.NextGramPlugin;

final class LoadedPlugin {

    final InstalledPlugin descriptor;
    final NextGramPlugin plugin;
    final PluginClassLoader classLoader;
    final PluginContextImpl context;
    final PluginLoggerImpl logger;

    LoadedPlugin(
            InstalledPlugin descriptor,
            NextGramPlugin plugin,
            PluginClassLoader classLoader,
            PluginContextImpl context,
            PluginLoggerImpl logger
    ) {
        this.descriptor = descriptor;
        this.plugin = plugin;
        this.classLoader = classLoader;
        this.context = context;
        this.logger = logger;
    }
}

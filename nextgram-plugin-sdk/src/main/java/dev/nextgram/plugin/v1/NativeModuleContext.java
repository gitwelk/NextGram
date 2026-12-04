package dev.nextgram.plugin.v1;

public interface NativeModuleContext {

    PluginContext plugin();

    PluginLogger logger();

    PluginStorage storage();

    PluginPermissions permissions();

    String[] declaredMethods();
}

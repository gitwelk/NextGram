package dev.nextgram.example.internal;

import java.util.Map;

import dev.nextgram.plugin.internal.InternalHost;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.NativeMethod;
import dev.nextgram.plugin.v1.NativeModuleContext;
import dev.nextgram.plugin.v1.NextGramNativeModule;

public final class InternalModule implements NextGramNativeModule {

    private PluginContext context;

    @Override
    public void onLoad(NativeModuleContext moduleContext) {
        this.context = moduleContext.plugin();
    }

    @Override
    public void onUnload() {
        this.context = null;
    }

    @Override
    public Map<String, NativeMethod> methods() {
        return Map.of(
                "getVersion", arguments -> context.host().versionName(),
                "openInternalScreen", arguments -> {
                    InternalHost internal = context.require(InternalHost.class);
                    internal.runOnUiThread(() -> internal.navigation().openSettings());
                    return Map.of("opened", true);
                }
        );
    }
}

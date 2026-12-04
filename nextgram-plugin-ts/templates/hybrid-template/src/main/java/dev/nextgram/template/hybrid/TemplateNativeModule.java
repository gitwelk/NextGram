package dev.nextgram.template.hybrid;

import java.util.Map;

import dev.nextgram.plugin.v1.NativeMethod;
import dev.nextgram.plugin.v1.NativeModuleContext;
import dev.nextgram.plugin.v1.NextGramNativeModule;

public final class TemplateNativeModule implements NextGramNativeModule {

    private NativeModuleContext context;

    @Override
    public void onLoad(NativeModuleContext context) {
        this.context = context;
    }

    @Override
    public void onUnload() {
        this.context = null;
    }

    @Override
    public Map<String, NativeMethod> methods() {
        return Map.of("buildInfo", arguments -> Map.of(
                "id", context.plugin().id(),
                "native", true
        ));
    }
}

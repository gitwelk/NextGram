package dev.nextgram.plugin.v1;

import java.util.Map;

/**
 * Java module of a hybrid package. It is loaded from the package DEX and exposes
 * explicitly registered methods to the TypeScript entry point.
 */
public interface NextGramNativeModule {

    void onLoad(NativeModuleContext context);

    void onUnload();

    Map<String, NativeMethod> methods();
}

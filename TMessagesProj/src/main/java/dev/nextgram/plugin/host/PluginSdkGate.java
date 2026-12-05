package dev.nextgram.plugin.host;

import dev.nextgram.plugin.v1.PluginKind;

final class PluginSdkGate {

    static final int MIN_SCRIPT_API = 26;

    private PluginSdkGate() {
    }

    static void check(int sdkInt, PluginKind kind) throws PluginFormatException {
        if (kind != null && kind.hasScriptPayload() && sdkInt < MIN_SCRIPT_API) {
            throw new PluginFormatException(
                    "E_UNSUPPORTED_API",
                    "TypeScript plugins require Android 8.0 (API 26) or newer"
            );
        }
    }
}

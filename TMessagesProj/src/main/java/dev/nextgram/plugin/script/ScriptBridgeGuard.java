package dev.nextgram.plugin.script;

final class ScriptBridgeGuard {

    static final int MAX_REQUEST_NESTING = 64;
    static final int MAX_METHOD_LENGTH = 128;

    static final class Problem {
        private final String code;
        private final String message;
        private final boolean fatal;

        private Problem(String code, String message, boolean fatal) {
            this.code = code;
            this.message = message;
            this.fatal = fatal;
        }

        String code() {
            return code;
        }

        String message() {
            return message;
        }

        boolean fatal() {
            return fatal;
        }
    }

    private ScriptBridgeGuard() {
    }

    static Problem check(String method, String payload) {
        if (ScriptBridgeLimits.requestTooLarge(payload)) {
            return new Problem("E_INVALID_ARGUMENT", "Bridge request exceeds 1 MB", false);
        }
        if (method == null || method.isEmpty()
                || method.length() > MAX_METHOD_LENGTH
                || ScriptBridgeJson.hasNullByte(method)) {
            return new Problem("E_UNSUPPORTED_API", "Bridge method is not available", false);
        }
        if (!ScriptBridgeMethods.isKnown(method)) {
            return new Problem("E_UNSUPPORTED_API", "Bridge method is not available: " + method, false);
        }
        if (payload == null || payload.isEmpty() || "null".equals(payload)) {
            return null;
        }
        if (ScriptBridgeJson.hasNullByte(payload)) {
            return new Problem("E_INVALID_ARGUMENT", "Bridge request contains a null byte", false);
        }
        if (!ScriptBridgeJson.isObjectRoot(payload)) {
            return new Problem("E_INVALID_ARGUMENT", "Bridge request must be a JSON object", false);
        }
        if (ScriptBridgeJson.nestingDepth(payload) > MAX_REQUEST_NESTING) {
            return new Problem("E_INVALID_ARGUMENT", "Bridge request nesting is too deep", false);
        }
        String forbidden = ScriptBridgeJson.forbiddenKey(payload);
        if (forbidden != null) {
            return new Problem("E_SANDBOX", "Bridge request contains a forbidden key: " + forbidden, true);
        }
        return null;
    }
}

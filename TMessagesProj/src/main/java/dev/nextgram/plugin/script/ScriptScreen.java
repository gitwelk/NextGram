package dev.nextgram.plugin.script;

import org.json.JSONException;
import org.json.JSONObject;

import dev.nextgram.plugin.v1.android.DeclarativeScreenAdapter;
import dev.nextgram.plugin.v1.android.ScreenContext;
import dev.nextgram.plugin.v1.ui.declarative.TouchEvent;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;
import dev.nextgram.plugin.v1.ui.declarative.UiTreeValidator;

final class ScriptScreen extends DeclarativeScreenAdapter {

    private final ScriptPluginAdapter adapter;
    private final String key;

    ScriptScreen(ScriptPluginAdapter adapter, String key) {
        this.adapter = adapter;
        this.key = key;
    }

    @Override
    public boolean offloadTreeCreation() {
        return true;
    }

    @Override
    public UiNode createTree(ScreenContext context) {
        adapter.rememberScreenContext(context);
        return parse(adapter.renderScreen(key, context(context)));
    }

    @Override
    public void onAction(String action, String nodeKey, Object value) {
        adapter.dispatchAction("screen", key, action, nodeKey, json(value));
    }

    static String context(ScreenContext context) {
        JSONObject json = new JSONObject();
        try {
            json.put("key", context.screenKey() != null ? context.screenKey().id() : "");
            json.put("account", context.account());
            json.put("density", context.density());
            json.put("fontScale", context.fontScale());
            json.put("isDark", context.isDark());
            json.put("layoutDirection", context.context().getResources().getConfiguration()
                    .getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL ? "rtl" : "ltr");
            JSONObject insets = new JSONObject();
            if (context.insets() != null) {
                insets.put("statusBar", context.insets().statusBar());
                insets.put("navigationBar", context.insets().navigationBar());
                insets.put("ime", context.insets().ime());
                insets.put("left", context.insets().left());
                insets.put("right", context.insets().right());
                insets.put("top", context.insets().top());
                insets.put("bottom", context.insets().bottom());
            }
            json.put("insets", insets);
        } catch (JSONException ignored) {
        }
        return json.toString();
    }

    static String json(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof TouchEvent) {
            return ((TouchEvent) value).toJson();
        }
        return org.json.JSONObject.quote(String.valueOf(value));
    }

    static UiNode parse(String json) {
        try {
            UiNode root = ScriptUiTreeParser.parse(json);
            UiTreeValidator.Result result = UiTreeValidator.validate(root);
            if (!result.valid()) {
                throw new IllegalStateException("E_INVALID_ARGUMENT: " + result.error());
            }
            return root;
        } catch (JSONException error) {
            String detail = error.getMessage();
            throw new IllegalStateException(
                    detail != null ? "E_INVALID_ARGUMENT: invalid UI tree: " + detail
                            : "E_INVALID_ARGUMENT: invalid UI tree",
                    error);
        }
    }
}

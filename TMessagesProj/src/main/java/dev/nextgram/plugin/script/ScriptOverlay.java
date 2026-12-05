package dev.nextgram.plugin.script;

import org.json.JSONException;
import org.json.JSONObject;

import dev.nextgram.plugin.v1.android.DeclarativeOverlayAdapter;
import dev.nextgram.plugin.v1.android.OverlayContext;
import dev.nextgram.plugin.v1.android.OverlayGesture;
import dev.nextgram.plugin.v1.android.ScreenInsets;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

final class ScriptOverlay extends DeclarativeOverlayAdapter {

    private final ScriptPluginAdapter adapter;
    private final String id;

    ScriptOverlay(ScriptPluginAdapter adapter, String id) {
        this.adapter = adapter;
        this.id = id;
    }

    @Override
    public boolean offloadTreeCreation() {
        return true;
    }

    @Override
    public UiNode createTree(OverlayContext context) {
        return ScriptScreen.parse(adapter.renderOverlay(id, contextJson(context)));
    }

    @Override
    public void onAction(String action, String nodeKey, Object value) {
        adapter.dispatchOverlayAction(id, action, nodeKey, ScriptScreen.json(value));
    }

    @Override
    public void onGesture(OverlayGesture gesture, float x, float y) {
        JSONObject value = new JSONObject();
        try {
            value.put("gesture", gesture.name().toLowerCase(java.util.Locale.ROOT));
            value.put("x", x);
            value.put("y", y);
        } catch (JSONException ignored) {
        }
        adapter.dispatchOverlayAction(id, "__gesture", "", value.toString());
    }

    private static String contextJson(OverlayContext context) {
        JSONObject json = new JSONObject();
        try {
            json.put("id", context.spec().id());
            json.put("width", context.widthPx());
            json.put("height", context.heightPx());
            json.put("account", context.account());
            json.put("density", context.density());
            json.put("fontScale", context.fontScale());
            json.put("isDark", context.isDark());
            json.put("layoutDirection", context.context().getResources().getConfiguration()
                    .getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL ? "rtl" : "ltr");
            JSONObject insets = new JSONObject();
            ScreenInsets source = context.insets();
            if (source != null) {
                insets.put("statusBar", source.statusBar());
                insets.put("navigationBar", source.navigationBar());
                insets.put("ime", source.ime());
                insets.put("left", source.left());
                insets.put("right", source.right());
                insets.put("top", source.top());
                insets.put("bottom", source.bottom());
            }
            json.put("insets", insets);
        } catch (JSONException ignored) {
        }
        return json.toString();
    }
}

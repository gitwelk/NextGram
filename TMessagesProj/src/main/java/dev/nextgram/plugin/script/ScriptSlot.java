package dev.nextgram.plugin.script;

import org.json.JSONException;
import org.json.JSONObject;

import dev.nextgram.plugin.v1.android.DeclarativeSlotAdapter;
import dev.nextgram.plugin.v1.android.SlotContext;
import dev.nextgram.plugin.v1.android.SlotSpec;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

final class ScriptSlot extends DeclarativeSlotAdapter {

    private final ScriptPluginAdapter adapter;
    private final String key;
    private final String id;
    private final SlotSpec spec;

    ScriptSlot(ScriptPluginAdapter adapter, String key, String id, int order, String height) {
        this.adapter = adapter;
        this.key = key;
        this.id = id;
        SlotSpec base = "wrap".equals(height) || height == null || height.isEmpty()
                ? SlotSpec.wrapContent()
                : SlotSpec.fixedHeightDp(parseHeight(height));
        this.spec = base.order(order);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean offloadTreeCreation() {
        return true;
    }

    @Override
    public UiNode createTree(SlotContext context) {
        JSONObject json = new JSONObject();
        try {
            json.put("key", context.slotKey() != null ? context.slotKey().id() : key);
            json.put("slot", context.slotKey() != null ? context.slotKey().id() : key);
            json.put("account", context.account());
            json.put("density", context.context().getResources().getDisplayMetrics().density);
            json.put("fontScale", context.context().getResources().getConfiguration().fontScale);
            json.put("isDark", org.telegram.ui.ActionBar.Theme.getActiveTheme() != null
                    && org.telegram.ui.ActionBar.Theme.getActiveTheme().isDark());
            json.put("layoutDirection", context.context().getResources().getConfiguration()
                    .getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL ? "rtl" : "ltr");
        } catch (JSONException ignored) {
        }
        return ScriptScreen.parse(adapter.renderSlot(key + ":" + id, json.toString()));
    }

    @Override
    public SlotSpec spec() {
        return spec;
    }

    @Override
    public void onAction(String action, String nodeKey, Object value) {
        adapter.dispatchAction("slot", key + ":" + id, action, nodeKey, ScriptScreen.json(value));
    }

    private static int parseHeight(String height) {
        try {
            return Math.max(1, Integer.parseInt(height));
        } catch (NumberFormatException error) {
            return 1;
        }
    }
}

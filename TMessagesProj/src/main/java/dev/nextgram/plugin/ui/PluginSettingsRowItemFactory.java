package dev.nextgram.plugin.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

public final class PluginSettingsRowItemFactory extends UItem.UItemFactory<PluginSettingsRowCell> {

    private static final PluginSettingsRowItemFactory INSTANCE = new PluginSettingsRowItemFactory();

    static {
        UItem.UItemFactory.setup(INSTANCE);
    }

    private PluginSettingsRowItemFactory() {
    }

    public static UItem item(int id, CharSequence title, CharSequence subtitle, CharSequence value, boolean arrow) {
        UItem item = UItem.ofFactory(PluginSettingsRowItemFactory.class);
        item.id = id;
        item.text = title;
        item.subtext = subtitle;
        item.textValue = value;
        item.locked = arrow;
        return item;
    }

    @Override
    public PluginSettingsRowCell createView(
            Context context,
            RecyclerListView listView,
            int currentAccount,
            int classGuid,
            Theme.ResourcesProvider resourcesProvider
    ) {
        return new PluginSettingsRowCell(context);
    }

    @Override
    public void bindView(
            View view,
            UItem item,
            boolean divider,
            UniversalAdapter adapter,
            UniversalRecyclerView listView
    ) {
        PluginSettingsRowCell cell = (PluginSettingsRowCell) view;
        cell.id = item.id;
        cell.bind(item.text, item.subtext, item.textValue, item.drawable, item.locked, item.accent, divider);
    }

    @Override
    public boolean equals(UItem a, UItem b) {
        return a.viewType == b.viewType && a.id == b.id;
    }

    @Override
    public boolean contentsEquals(UItem a, UItem b) {
        return a.viewType == b.viewType
                && a.id == b.id
                && a.locked == b.locked
                && a.accent == b.accent
                && a.drawable == b.drawable
                && TextUtils.equals(a.text, b.text)
                && TextUtils.equals(a.subtext, b.subtext)
                && TextUtils.equals(a.textValue, b.textValue);
    }
}

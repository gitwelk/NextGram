package dev.nextgram.plugin.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

public final class NextGramSwitchItemFactory extends UItem.UItemFactory<NextGramSwitchCell> {

    private static final NextGramSwitchItemFactory INSTANCE = new NextGramSwitchItemFactory();

    static {
        UItem.UItemFactory.setup(INSTANCE);
    }

    private NextGramSwitchItemFactory() {
    }

    public static UItem item(int id, CharSequence text) {
        return item(id, text, null);
    }

    public static UItem item(int id, CharSequence text, CharSequence subtext) {
        UItem item = UItem.ofFactory(NextGramSwitchItemFactory.class);
        item.id = id;
        item.text = text;
        item.subtext = subtext;
        return item;
    }

    @Override
    public NextGramSwitchCell createView(Context context, RecyclerListView listView, int currentAccount, int classGuid, Theme.ResourcesProvider resourcesProvider) {
        return new NextGramSwitchCell(context);
    }

    @Override
    public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView listView) {
        NextGramSwitchCell cell = (NextGramSwitchCell) view;
        boolean sameItem = cell.id == item.id;
        cell.setTextAndCheck(
                item.text == null ? "" : item.text,
                item.subtext,
                item.drawable,
                item.checked,
                divider,
                sameItem
        );
        cell.setEnabled(item.enabled, sameItem);
        cell.getCheckBox().setDrawIconType(item.intValue);
        cell.getCheckBox().setColors(
                item.intValue == 0 ? Theme.key_switchTrack : Theme.key_fill_RedNormal,
                Theme.key_switchTrackChecked,
                Theme.key_windowBackgroundWhite,
                Theme.key_windowBackgroundWhite
        );
        cell.id = item.id;
    }

    @Override
    public boolean equals(UItem a, UItem b) {
        return a.viewType == b.viewType && a.id == b.id;
    }

    @Override
    public boolean contentsEquals(UItem a, UItem b) {
        return a.viewType == b.viewType
                && a.id == b.id
                && a.checked == b.checked
                && a.enabled == b.enabled
                && a.intValue == b.intValue
                && a.drawable == b.drawable
                && TextUtils.equals(a.text, b.text)
                && TextUtils.equals(a.subtext, b.subtext);
    }
}

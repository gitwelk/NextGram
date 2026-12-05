package dev.nextgram.plugin.ui;

import android.content.Context;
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
        UItem item = UItem.ofFactory(NextGramSwitchItemFactory.class);
        item.id = id;
        item.text = text;
        return item;
    }

    @Override
    public NextGramSwitchCell createView(Context context, RecyclerListView listView, int currentAccount, int classGuid, Theme.ResourcesProvider resourcesProvider) {
        return new NextGramSwitchCell(context);
    }

    @Override
    public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView listView) {
        NextGramSwitchCell cell = (NextGramSwitchCell) view;
        cell.setTextAndCheck(item.text == null ? "" : item.text, item.checked, divider, cell.id == item.id);
        cell.getCheckBox().setDrawIconType(item.intValue);
        cell.getCheckBox().setColors(
                item.intValue == 0 ? Theme.key_switchTrack : Theme.key_fill_RedNormal,
                Theme.key_switchTrackChecked,
                Theme.key_windowBackgroundWhite,
                Theme.key_windowBackgroundWhite
        );
        cell.id = item.id;
    }
}

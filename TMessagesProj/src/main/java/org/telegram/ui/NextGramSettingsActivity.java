package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class NextGramSettingsActivity extends UniversalFragment {
    private static final int ID_CHANNEL = 1;
    private static final int ID_SOURCE = 2;

    private static final String CHANNEL = "enextgram";
    private static final String SOURCE_URL = "https://github.com/gitwelk/NextGram";

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return fragmentView;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.NextGramTitle);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.NextGramCommunity)));
        items.add(UItem.asButton(ID_CHANNEL, getString(R.string.NextGramChannel), "@" + CHANNEL));
        items.add(UItem.asButton(ID_SOURCE, getString(R.string.NextGramSourceCode), "GitHub"));
        items.add(UItem.asShadow(getString(R.string.NextGramAbout)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_CHANNEL) {
            getMessagesController().openByUserName(CHANNEL, this, 1);
        } else if (item.id == ID_SOURCE) {
            Browser.openUrl(getContext(), SOURCE_URL);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

package dev.nextgram.plugin.ui;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.PluginRuntime;

public class NextGramPluginLogsActivity extends UniversalFragment {

    private final String pluginId;

    public NextGramPluginLogsActivity(String pluginId) {
        this.pluginId = pluginId;
    }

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
        return LocaleController.getString(R.string.NextGramPluginsLogs);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        PluginRuntime runtime = PluginRuntime.peek();
        List<String> lines = runtime != null ? runtime.logs(pluginId) : java.util.Collections.emptyList();
        if (lines.isEmpty()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsNoLogs)));
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (String line : lines) {
            builder.append(line).append('\n');
        }
        TextView text = new TextView(getContext());
        text.setText(builder.toString());
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setGravity(Gravity.START);
        text.setPadding(AndroidUtilities.dp(18), AndroidUtilities.dp(16), AndroidUtilities.dp(18), AndroidUtilities.dp(16));
        text.setTextIsSelectable(true);
        ThemeBind.textColor(text, Theme.key_windowBackgroundWhiteBlackText);
        FrameLayout card = new FrameLayout(getContext());
        ThemeBind.fillBackground(card,
                Theme.createRoundRectDrawable(AndroidUtilities.dp(16), Theme.getColor(Theme.key_windowBackgroundWhite)),
                ThemeBind.of(Theme.key_windowBackgroundWhite));
        card.addView(text, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        items.add(UItem.asCustomShadow(card, LayoutHelper.WRAP_CONTENT));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

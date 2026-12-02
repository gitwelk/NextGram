package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.util.Pair;
import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.ContributionRegistry;
import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.ui.NextGramPluginSettingsActivity;
import dev.nextgram.plugin.ui.PluginIcons;
import dev.nextgram.plugin.ui.NextGramPluginsActivity;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public class NextGramSettingsActivity extends UniversalFragment {
    private static final int ID_CHANNEL = 1;
    private static final int ID_SOURCE = 2;
    private static final int ID_PLUGINS = 3;
    private static final int ID_PLUGIN_BASE = 1000;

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
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.NextGramTitle);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.NextGramPluginsInstalled)));
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            List<InstalledPlugin> plugins = runtime.installedPlugins();
            int enabled = 0;
            for (InstalledPlugin plugin : plugins) {
                if (plugin.enabled()) {
                    enabled++;
                }
            }
            items.add(UItem.asButton(
                    ID_PLUGINS,
                    R.drawable.settings_nextgram,
                    getString(R.string.NextGramPluginsTitle),
                    plugins.size() + " / " + enabled
            ));
            List<ContributionRegistry.SettingsContribution> entries = runtime.settingsContributions();
            for (int i = 0; i < entries.size(); i++) {
                SettingsEntry entry = entries.get(i).entry();
                UItem item = UItem.asButton(
                        ID_PLUGIN_BASE + i,
                        PluginIcons.resolve(entry.icon()),
                        entry.title().fallback(),
                        entry.subtitle() != null ? entry.subtitle().fallback() : null
                );
                item.object = new Pair<>(entries.get(i).pluginId(), entry);
                items.add(item);
            }
        } else {
            items.add(UItem.asButton(ID_PLUGINS, R.drawable.settings_nextgram, getString(R.string.NextGramPluginsTitle)));
        }
        items.add(UItem.asShadow(getString(R.string.NextGramPluginsInfo)));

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
        } else if (item.id == ID_PLUGINS) {
            presentFragment(new NextGramPluginsActivity());
        } else if (item.id >= ID_PLUGIN_BASE && item.object instanceof Pair) {
            Pair<?, ?> target = (Pair<?, ?>) item.object;
            if (target.first instanceof String && target.second instanceof SettingsEntry) {
                presentFragment(new NextGramPluginSettingsActivity(
                        (String) target.first,
                        (SettingsEntry) target.second
                ));
            }
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

}

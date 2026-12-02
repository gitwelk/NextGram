package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.util.Pair;
import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.ContributionRegistry;
import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.ui.NextGramPluginSettingsActivity;
import dev.nextgram.plugin.ui.PluginIcons;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public class NextGramSettingsActivity extends UniversalFragment {
    private static final int ID_PLUGIN_BASE = 1000;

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
        }
        items.add(UItem.asShadow(getString(R.string.NextGramPluginsInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id >= ID_PLUGIN_BASE && item.object instanceof Pair) {
            Pair<?, ?> target = (Pair<?, ?>) item.object;
            if (target.first instanceof String && target.second instanceof SettingsEntry) {
                String pluginId = (String) target.first;
                SettingsEntry entry = (SettingsEntry) target.second;
                PluginRuntime runtime = PluginRuntime.peek();
                PluginContext pluginContext = runtime != null ? runtime.pluginContext(pluginId) : null;
                if (pluginContext == null) {
                    return;
                }
                if (entry.action() != null) {
                    SettingsContext settingsContext = settingsContext(pluginContext);
                    PluginGuard.call(pluginId, "settings action", () -> entry.action().onClick(settingsContext));
                } else {
                    presentFragment(new NextGramPluginSettingsActivity(pluginId, entry));
                }
            }
        }
    }

    private SettingsContext settingsContext(PluginContext pluginContext) {
        PluginPreferences preferences = pluginContext.storage().global();
        PluginUi ui = pluginContext.ui();
        return new SettingsContext() {
            @Override
            public PluginContext plugin() {
                return pluginContext;
            }

            @Override
            public PluginPreferences preferences() {
                return preferences;
            }

            @Override
            public PluginUi ui() {
                return ui;
            }
        };
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

}

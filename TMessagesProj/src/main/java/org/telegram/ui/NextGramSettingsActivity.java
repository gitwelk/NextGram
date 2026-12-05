package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.ContributionRegistry;
import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.resources.HostResourceResolver;
import dev.nextgram.plugin.ui.NextGramPluginSettingsActivity;
import dev.nextgram.plugin.ui.PluginSettingsCell;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public class NextGramSettingsActivity extends UniversalFragment {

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
            listView.adapter.update(false);
        }
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.NextGramTitle);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        PluginRuntime runtime = PluginRuntime.peek();
        List<ContributionRegistry.SettingsContribution> builtIn = new ArrayList<>();
        List<ContributionRegistry.SettingsContribution> installed = new ArrayList<>();
        if (runtime != null) {
            for (ContributionRegistry.SettingsContribution contribution : runtime.settingsContributions()) {
                PluginContext context = runtime.pluginContext(contribution.pluginId());
                if (context != null && context.info().builtIn()) {
                    builtIn.add(contribution);
                } else {
                    installed.add(contribution);
                }
            }
        }
        if (!builtIn.isEmpty()) {
            items.add(UItem.asHeader(getString(R.string.NextGramTitle)));
            addEntries(items, runtime, builtIn);
        }
        if (!installed.isEmpty()) {
            if (!builtIn.isEmpty()) {
                items.add(UItem.asShadow(null));
            }
            items.add(UItem.asHeader(getString(R.string.NextGramPluginSettingsSection)));
            addEntries(items, runtime, installed);
        }
        items.add(UItem.asShadow(getString(R.string.NextGramPluginsInfo)));
    }

    private void addEntries(
            ArrayList<UItem> items,
            PluginRuntime runtime,
            List<ContributionRegistry.SettingsContribution> entries
    ) {
        for (int i = 0; i < entries.size(); i++) {
            ContributionRegistry.SettingsContribution contribution = entries.get(i);
            SettingsEntry entry = contribution.entry();
            InstalledPlugin plugin = runtime != null
                    ? runtime.installedPlugin(contribution.pluginId())
                    : null;
            PluginSettingsCell cell = new PluginSettingsCell(getContext());
            cell.setEntry(
                    plugin,
                    entry.icon(),
                    HostResourceResolver.localized(entry.title().fallback()),
                    entry.subtitle() != null
                            ? HostResourceResolver.localized(entry.subtitle().fallback())
                            : null,
                    i < entries.size() - 1
            );
            cell.setOnClickListener(view -> openEntry(contribution.pluginId(), entry));
            items.add(UItem.asCustom(cell));
        }
    }

    private void openEntry(String pluginId, SettingsEntry entry) {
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

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
    }
}

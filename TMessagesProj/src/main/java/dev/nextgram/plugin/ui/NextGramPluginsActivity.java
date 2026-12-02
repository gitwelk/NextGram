package dev.nextgram.plugin.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRuntime;

public class NextGramPluginsActivity extends UniversalFragment {

    private static final int ID_INSTALL = 1;
    private static final int ID_DEVELOPER = 2;
    private static final int ID_EXTERNAL = 3;
    private static final int ID_SAFE_MODE = 4;
    private static final int REQUEST_INSTALL = 0x4e47;

    private View headerRow;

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
        headerRow = buildHeader(context);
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
        return LocaleController.getString(R.string.NextGramPluginsTitle);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            headerRow = buildHeader(getContext());
            listView.adapter.update(false);
        }
    }

    private View buildHeader(Context context) {
        PluginRuntime runtime = PluginRuntime.peek();
        int installed = 0;
        int enabled = 0;
        if (runtime != null) {
            List<InstalledPlugin> plugins = runtime.installedPlugins();
            installed = plugins.size();
            for (InstalledPlugin plugin : plugins) {
                if (plugin.enabled()) {
                    enabled++;
                }
            }
        }

        FrameLayout row = new FrameLayout(context);
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));

        FrameLayout card = new FrameLayout(context);
        ThemeBind.fillBackground(
                card,
                Theme.createRoundRectDrawable(AndroidUtilities.dp(18), Theme.getColor(Theme.key_windowBackgroundWhite)),
                ThemeBind.of(Theme.key_windowBackgroundWhite)
        );
        row.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        PluginHeaderView header = new PluginHeaderView(context, true);
        header.setStatic(
                LocaleController.getString(R.string.NextGramPluginsTitle),
                LocaleController.formatString(R.string.NextGramPluginsSummary, installed, enabled),
                R.drawable.settings_nextgram
        );
        card.addView(header, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return row;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsEmptyInfo)));
            return;
        }

        if (headerRow != null) {
            items.add(UItem.asCustomShadow(headerRow, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsInstalled)));
        List<InstalledPlugin> plugins = runtime.installedPlugins();
        if (plugins.isEmpty()) {
            TextView empty = new TextView(getContext());
            empty.setText(LocaleController.getString(R.string.NextGramPluginsEmpty) + "\n\n" + LocaleController.getString(R.string.NextGramPluginsEmptyInfo));
            empty.setTextSize(14);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(26), AndroidUtilities.dp(24), AndroidUtilities.dp(26));
            ThemeBind.textColor(empty, Theme.key_windowBackgroundWhiteGrayText2);
            items.add(UItem.asCustom(empty));
        } else {
            for (int i = 0; i < plugins.size(); i++) {
                InstalledPlugin plugin = plugins.get(i);
                PluginCell cell = new PluginCell(getContext());
                cell.setPlugin(plugin, i < plugins.size() - 1, () -> {
                    if (listView != null && listView.adapter != null) {
                        headerRow = buildHeader(getContext());
                        listView.adapter.update(true);
                    }
                });
                cell.setOnClickListener(v -> presentFragment(new NextGramPluginDetailsActivity(plugin.id())));
                items.add(UItem.asCustom(cell, LayoutHelper.WRAP_CONTENT));
            }
        }

        items.add(UItem.asButton(
                ID_INSTALL,
                R.drawable.msg_add,
                LocaleController.getString(R.string.NextGramPluginsInstallFromFile),
                LocaleController.getString(R.string.NextGramPluginsInstallFromFileInfo)
        ));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsRestartNeeded)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsSecurity)));
        items.add(UItem.asSwitchNoIcon(ID_DEVELOPER, LocaleController.getString(R.string.NextGramPluginsDeveloperMode))
                .setChecked(runtime.isDeveloperMode()));
        items.add(UItem.asSwitchNoIcon(ID_EXTERNAL, LocaleController.getString(R.string.NextGramPluginsExternalCode))
                .setChecked(runtime.isExternalCodeEnabled()));
        items.add(UItem.asSwitchNoIcon(ID_SAFE_MODE, LocaleController.getString(R.string.NextGramPluginsSafeMode))
                .setChecked(runtime.isSafeMode()));
        items.add(UItem.asShadow(runtime.isSafeMode()
                ? LocaleController.getString(R.string.NextGramPluginsSafeModeOn)
                : LocaleController.getString(R.string.NextGramPluginsSafeModeOff)));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsTrust)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        if (item.id == ID_INSTALL) {
            openFilePicker();
            return;
        }
        if (item.id == ID_DEVELOPER) {
            runtime.setDeveloperMode(!item.checked);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_EXTERNAL) {
            runtime.setExternalCodeEnabled(!item.checked);
            if (!item.checked) {
                AndroidUtilities.runOnUIThread(() -> showRestartDialog());
            }
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_SAFE_MODE) {
            runtime.setSafeMode(!item.checked);
            if (!item.checked) {
                AndroidUtilities.runOnUIThread(this::showRestartDialog);
            }
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQUEST_INSTALL);
        } catch (Exception error) {
            presentFragment(new NextGramPluginInstallActivity(null));
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode != REQUEST_INSTALL || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        File target = new File(getContext().getCacheDir(), "nextgram-incoming-" + System.currentTimeMillis() + ".ngp");
        try (InputStream input = getContext().getContentResolver().openInputStream(uri);
             FileOutputStream output = new FileOutputStream(target)) {
            if (input == null) {
                throw new java.io.IOException("Cannot open the selected file");
            }
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > 64L * 1024 * 1024) {
                    throw new java.io.IOException("Package is larger than 64 MB");
                }
                output.write(buffer, 0, read);
            }
            presentFragment(new NextGramPluginInstallActivity(target));
        } catch (Exception error) {
            if (target.exists()) {
                target.delete();
            }
            showError(error.getMessage());
        }
    }

    private void showError(String message) {
        org.telegram.ui.ActionBar.AlertDialog.Builder builder =
                new org.telegram.ui.ActionBar.AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginInstallFailed));
        builder.setMessage(message != null ? message : LocaleController.getString(R.string.NextGramPluginInstallFailed));
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }

    private void showRestartDialog() {
        org.telegram.ui.ActionBar.AlertDialog.Builder builder =
                new org.telegram.ui.ActionBar.AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginsRestartTitle));
        builder.setMessage(LocaleController.getString(R.string.NextGramPluginsRestartMessage));
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }
}

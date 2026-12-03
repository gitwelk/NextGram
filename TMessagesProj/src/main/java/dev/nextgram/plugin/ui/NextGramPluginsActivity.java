package dev.nextgram.plugin.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.EditTextBoldCursor;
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
import dev.nextgram.plugin.host.PluginRevocationStatus;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.repository.RepositoryEntry;
import dev.nextgram.plugin.repository.RepositoryException;
import dev.nextgram.plugin.theme.PluginTheme;
import dev.nextgram.plugin.theme.PluginThemeRuntime;
import dev.nextgram.plugin.v1.PluginKind;

public class NextGramPluginsActivity extends UniversalFragment {

    private static final int ID_INSTALL = 1;
    private static final int ID_DEVELOPER = 2;
    private static final int ID_EXTERNAL = 3;
    private static final int ID_SAFE_MODE = 4;
    private static final int ID_REPOSITORY = 5;
    private static final int ID_CHECK_UPDATES = 6;
    private static final int ID_AUTO_UPDATE = 7;
    private static final int ID_REPOSITORY_URL = 8;
    private static final int ID_UPDATE_BASE = 1000;
    private static final int ID_THEME_BASE = 20000;
    private static final int ID_THEME_PREVIEW_BASE = 30000;
    private static final int ID_THEME_APPLY_BASE = 40000;
    private static final int REQUEST_INSTALL = 0x4e47;

    private final List<RepositoryEntry> updateTargets = new ArrayList<>();
    private final List<InstalledPlugin> themeTargets = new ArrayList<>();
    private View headerRow;
    private PluginUpdates updatesManager;
    private boolean downloadingUpdate;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        updatesManager = PluginUpdates.get(context);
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
        if (updatesManager != null) {
            updatesManager.maybeAutoCheck(this::refreshUpdater);
        }
    }

    @Override
    public void onFragmentDestroy() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            runtime.themeRuntime().stopPreview();
        }
        super.onFragmentDestroy();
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

    private void fillUpdates(ArrayList<UItem> items) {
        updateTargets.clear();
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsUpdates)));
        items.add(UItem.asButton(
                ID_CHECK_UPDATES,
                R.drawable.msg_search,
                LocaleController.getString(R.string.NextGramPluginCheckUpdates)
        ));
        items.add(UItem.asSwitchNoIcon(
                ID_AUTO_UPDATE,
                LocaleController.getString(R.string.NextGramPluginAutoUpdates)
        ).setChecked(updatesManager.isAutoCheckEnabled()));

        if (updatesManager.isChecking()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginCheckingUpdates)));
            return;
        }
        if (downloadingUpdate) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryDownloading)));
        }
        RepositoryException error = updatesManager.error();
        if (error != null) {
            items.add(UItem.asShadow(updateErrorMessage(error)));
        } else if (updatesManager.revocationError() != null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryRevocationsFailed)));
        }

        List<PluginUpdates.AvailableUpdate> updates = updatesManager.updates();
        for (int i = 0; i < updates.size(); i++) {
            PluginUpdates.AvailableUpdate update = updates.get(i);
            updateTargets.add(update.entry());
            items.add(UItem.asButton(
                    ID_UPDATE_BASE + i,
                    R.drawable.msg_download,
                    update.name(),
                    LocaleController.formatString(
                            R.string.NextGramPluginUpdateRow,
                            update.installedVersion(),
                            update.availableVersion()
                    )
            ));
        }
        if (updates.isEmpty() && error == null && updatesManager.index() != null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginNoUpdates)));
        }
    }

    private String updateErrorMessage(RepositoryException exception) {
        if (RepositoryException.E_NOT_CONFIGURED.equals(exception.code())) {
            return LocaleController.getString(R.string.NextGramRepositoryNotConfigured);
        }
        String message = exception.getMessage();
        return exception.code() + ": "
                + (message != null ? message : exception.getClass().getSimpleName());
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

        int criticalRevocations = 0;
        int warningRevocations = 0;
        for (InstalledPlugin installedPlugin : runtime.installedPlugins()) {
            PluginRevocationStatus status = runtime.revocationStatus(installedPlugin.id());
            if (status == null) {
                continue;
            }
            if (status.critical()) {
                criticalRevocations++;
            } else if (!status.overridden()) {
                warningRevocations++;
            }
        }
        if (criticalRevocations > 0) {
            items.add(UItem.asShadow(LocaleController.formatString(
                    R.string.NextGramPluginsRevokedCriticalCount,
                    criticalRevocations
            )));
        } else if (warningRevocations > 0) {
            items.add(UItem.asShadow(LocaleController.formatString(
                    R.string.NextGramPluginsRevokedWarningCount,
                    warningRevocations
            )));
        }

        if (updatesManager != null) {
            fillUpdates(items);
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

        fillThemes(items, runtime);

        items.add(UItem.asButton(
                ID_REPOSITORY,
                R.drawable.msg_search,
                LocaleController.getString(R.string.NextGramPluginsRepository)
        ));
        items.add(UItem.asButton(
                ID_INSTALL,
                R.drawable.msg_add,
                LocaleController.getString(R.string.NextGramPluginsInstallFromFile)
        ));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsRestartNeeded)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsSecurity)));
        if (BuildVars.DEBUG_VERSION) {
            items.add(UItem.asSwitchNoIcon(ID_DEVELOPER, LocaleController.getString(R.string.NextGramPluginsDeveloperMode))
                    .setChecked(runtime.isDeveloperMode()));
            if (runtime.isDeveloperMode()) {
                items.add(UItem.asButton(
                        ID_REPOSITORY_URL,
                        R.drawable.msg_link2,
                        LocaleController.getString(R.string.NextGramPluginRepositoryUrl)
                ));
                items.add(UItem.asShadow(runtime.repositoryBaseUrl()));
            }
        }
        items.add(UItem.asSwitchNoIcon(ID_EXTERNAL, LocaleController.getString(R.string.NextGramPluginsExternalCode))
                .setChecked(runtime.isExternalCodeEnabled()));
        items.add(UItem.asSwitchNoIcon(ID_SAFE_MODE, LocaleController.getString(R.string.NextGramPluginsSafeMode))
                .setChecked(runtime.isSafeMode()));
        items.add(UItem.asShadow(runtime.isSafeMode()
                ? LocaleController.getString(R.string.NextGramPluginsSafeModeOn)
                : LocaleController.getString(R.string.NextGramPluginsSafeModeOff)));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsTrust)));
    }

    private void fillThemes(ArrayList<UItem> items, PluginRuntime runtime) {
        themeTargets.clear();
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramThemesTitle)));
        for (InstalledPlugin plugin : runtime.installedPlugins()) {
            if (plugin.kind() == PluginKind.THEME) {
                themeTargets.add(plugin);
            }
        }
        if (themeTargets.isEmpty()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramThemesEmpty)));
            return;
        }
        PluginThemeRuntime themeRuntime = runtime.themeRuntime();
        boolean safeMode = runtime.isSafeMode();
        for (int i = 0; i < themeTargets.size(); i++) {
            InstalledPlugin plugin = themeTargets.get(i);
            PluginTheme theme = themeRuntime.installedTheme(plugin.id());
            boolean active = themeRuntime.isActive(plugin.id());
            boolean previewing = plugin.id().equals(themeRuntime.previewPluginId());
            String value = active
                    ? LocaleController.getString(R.string.NextGramThemeActive)
                    : theme != null ? theme.base().value() : LocaleController.getString(R.string.NextGramThemeInactive);
            items.add(UItem.asSettingsCell(ID_THEME_BASE + i, plugin.name(), value));
            if (!active) {
                UItem preview = UItem.asButton(
                        ID_THEME_PREVIEW_BASE + i,
                        R.drawable.msg_theme,
                        LocaleController.getString(previewing
                                ? R.string.NextGramThemeStopPreview
                                : R.string.NextGramThemePreview)
                );
                preview.setEnabled(!safeMode);
                items.add(preview);
            }
            UItem apply = UItem.asButton(
                    ID_THEME_APPLY_BASE + i,
                    active ? R.drawable.msg_reset : R.drawable.msg_palette,
                    LocaleController.getString(active
                            ? R.string.NextGramThemeRevert
                            : R.string.NextGramThemeApply)
            );
            apply.setEnabled(active || !safeMode);
            items.add(apply);
        }
        if (safeMode) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramThemeSafeMode)));
        }
    }

    private void toggleThemePreview(PluginRuntime runtime, int index) {
        if (index < 0 || index >= themeTargets.size()) {
            return;
        }
        InstalledPlugin plugin = themeTargets.get(index);
        PluginThemeRuntime themeRuntime = runtime.themeRuntime();
        if (plugin.id().equals(themeRuntime.previewPluginId())) {
            themeRuntime.stopPreview();
            refreshUpdater();
            return;
        }
        PluginTheme theme = themeRuntime.installedTheme(plugin.id());
        if (theme == null) {
            Toast.makeText(getContext(), R.string.NextGramThemeApplyFailed, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            themeRuntime.startPreview(theme);
            refreshUpdater();
        } catch (Exception error) {
            Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void applyTheme(PluginRuntime runtime, int index) {
        if (index < 0 || index >= themeTargets.size()) {
            return;
        }
        String pluginId = themeTargets.get(index).id();
        if (runtime.themeRuntime().isActive(pluginId)) {
            runtime.themeRuntime().revert();
            AndroidUtilities.runOnUIThread(this::refreshUpdater);
            return;
        }
        runtime.themeRuntime().apply(pluginId, (success, error) -> {
            if (getContext() == null) {
                return;
            }
            if (!success) {
                Toast.makeText(getContext(),
                        error != null ? error : LocaleController.getString(R.string.NextGramThemeApplyFailed),
                        Toast.LENGTH_LONG).show();
            }
            refreshUpdater();
        });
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
        if (item.id == ID_REPOSITORY) {
            presentFragment(new NextGramPluginRepositoryActivity());
            return;
        }
        if (item.id == ID_CHECK_UPDATES) {
            checkUpdates();
            return;
        }
        if (item.id == ID_AUTO_UPDATE) {
            updatesManager.setAutoCheckEnabled(!item.checked);
            if (!item.checked) {
                updatesManager.check(false, this::refreshUpdater);
            }
            listView.adapter.update(true);
            return;
        }
        if (item.id >= ID_THEME_BASE && item.id < ID_THEME_BASE + themeTargets.size()) {
            int index = item.id - ID_THEME_BASE;
            presentFragment(new NextGramPluginDetailsActivity(themeTargets.get(index).id()));
            return;
        }
        if (item.id >= ID_THEME_PREVIEW_BASE && item.id < ID_THEME_PREVIEW_BASE + themeTargets.size()) {
            toggleThemePreview(runtime, item.id - ID_THEME_PREVIEW_BASE);
            return;
        }
        if (item.id >= ID_THEME_APPLY_BASE && item.id < ID_THEME_APPLY_BASE + themeTargets.size()) {
            applyTheme(runtime, item.id - ID_THEME_APPLY_BASE);
            return;
        }
        if (item.id >= ID_UPDATE_BASE && item.id < ID_THEME_BASE) {
            int index = item.id - ID_UPDATE_BASE;
            if (index >= 0 && index < updateTargets.size()) {
                startUpdate(updateTargets.get(index));
            }
            return;
        }
        if (item.id == ID_DEVELOPER) {
            runtime.setDeveloperMode(!item.checked);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_REPOSITORY_URL) {
            showRepositoryUrlDialog(runtime);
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

    private void checkUpdates() {
        if (updatesManager == null) {
            return;
        }
        updatesManager.check(true, this::refreshUpdater);
        listView.adapter.update(true);
    }

    private void refreshUpdater() {
        if (getContext() != null && listView != null && listView.adapter != null) {
            headerRow = buildHeader(getContext());
            listView.adapter.update(true);
        }
    }

    private void startUpdate(RepositoryEntry entry) {
        if (updatesManager == null || downloadingUpdate) {
            return;
        }
        downloadingUpdate = true;
        listView.adapter.update(false);
        updatesManager.download(entry, (file, error) -> {
            downloadingUpdate = false;
            if (getContext() == null) {
                if (file != null) {
                    file.delete();
                }
                return;
            }
            if (error != null) {
                refreshUpdater();
                Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            presentFragment(new NextGramPluginInstallActivity(file));
        });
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

    private void showRepositoryUrlDialog(PluginRuntime runtime) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        EditTextBoldCursor input = new EditTextBoldCursor(context);
        input.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        input.setBackground(null);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(runtime.repositoryBaseUrl());
        input.setSelection(input.getText().length());
        FrameLayout frame = new FrameLayout(context);
        int padding = AndroidUtilities.dp(24);
        frame.setPadding(padding, AndroidUtilities.dp(8), padding, 0);
        frame.addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48));
        org.telegram.ui.ActionBar.AlertDialog.Builder builder =
                new org.telegram.ui.ActionBar.AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginRepositoryUrl));
        builder.setMessage(LocaleController.getString(R.string.NextGramPluginRepositoryUrlInfo));
        builder.setView(frame);
        builder.setPositiveButton(LocaleController.getString(R.string.Save), (dialog, which) -> {
            runtime.setRepositoryBaseUrl(input.getText().toString());
            refreshUpdater();
        });
        builder.setNeutralButton(LocaleController.getString(R.string.Reset), (dialog, which) -> {
            runtime.setRepositoryBaseUrl(null);
            refreshUpdater();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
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

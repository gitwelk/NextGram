package dev.nextgram.plugin.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.R;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.host.ContributionRegistry;
import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRevocationStatus;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.theme.MappedTheme;
import dev.nextgram.plugin.theme.PluginTheme;
import dev.nextgram.plugin.theme.PluginThemeRuntime;
import dev.nextgram.plugin.theme.ThemeMapper;
import dev.nextgram.plugin.v1.PluginKind;

public class NextGramPluginDetailsActivity extends UniversalFragment {

    private static final int ID_ENABLED = 1;
    private static final int ID_FINGERPRINT = 2;
    private static final int ID_LOGS = 3;
    private static final int ID_UNINSTALL = 4;
    private static final int ID_KEEP_DATA = 5;
    private static final int ID_UPDATE = 6;
    private static final int ID_OVERRIDE_REVOCATION = 7;
    private static final int ID_THEME_PREVIEW = 8;
    private static final int ID_THEME_APPLY = 9;

    private final String pluginId;
    private InstalledPlugin plugin;
    private boolean keepData;
    private boolean downloadingUpdate;

    public NextGramPluginDetailsActivity(String pluginId) {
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
        PluginRuntime runtime = PluginRuntime.peek();
        InstalledPlugin current = runtime != null ? runtime.registry().get(pluginId) : null;
        return current != null ? current.name() : LocaleController.getString(R.string.NextGramPluginsTitle);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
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

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsEmptyInfo)));
            return;
        }
        plugin = runtime.registry().get(pluginId);
        if (plugin == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsEmptyInfo)));
            return;
        }

        FrameLayout headerRow = buildHeader(plugin);
        items.add(UItem.asCustomShadow(headerRow, LayoutHelper.WRAP_CONTENT));

        PluginRevocationStatus revocation = runtime.revocationStatus(plugin.id());
        if (revocation != null) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginRevokedTitle)));
            if (revocation.critical()) {
                items.add(UItem.asShadow(LocaleController.formatString(
                        R.string.NextGramPluginRevokedCritical,
                        revocation.revocation().reason()
                )));
            } else {
                items.add(UItem.asShadow(LocaleController.formatString(
                        R.string.NextGramPluginRevokedWarning,
                        revocation.revocation().reason()
                )));
                if (revocation.canOverride()) {
                    items.add(UItem.asButton(
                            ID_OVERRIDE_REVOCATION,
                            R.drawable.msg_warning,
                            LocaleController.getString(R.string.NextGramPluginRevokedOverride)
                    ));
                } else if (revocation.overridden()) {
                    items.add(UItem.asShadow(LocaleController.getString(
                            R.string.NextGramPluginRevokedOverridden
                    )));
                }
            }
        }

        PluginUpdates.AvailableUpdate update = PluginUpdates.get(getContext()).updateFor(plugin.id());
        if (update != null) {
            if (downloadingUpdate) {
                items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryDownloading)));
            } else {
                items.add(UItem.asButton(
                        ID_UPDATE,
                        R.drawable.msg_download,
                        LocaleController.formatString(
                                R.string.NextGramPluginUpdateTo,
                                update.availableVersion()
                        )
                ).accent());
            }
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsStatus)));
        if (plugin.core()) {
            items.add(UItem.asSettingsCell(ID_ENABLED, LocaleController.getString(R.string.NextGramPluginsEnabled),
                    LocaleController.getString(R.string.NextGramPluginsCore)));
        } else {
            UItem enabled = UItem.asSwitchNoIcon(
                    ID_ENABLED,
                    LocaleController.getString(R.string.NextGramPluginsEnabled)
            ).setChecked(plugin.enabled() && (revocation == null || !revocation.critical()));
            if ((revocation != null && revocation.critical()) || plugin.kind() == PluginKind.SCRIPT) {
                enabled.setEnabled(false);
            }
            items.add(enabled);
        }
        if (plugin.kind() == PluginKind.SCRIPT) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallUnsupported)));
        }
        if (plugin.pendingRestart()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsPendingRestart)));
        }
        items.add(UItem.asSettingsCell(ID_ENABLED + 10, LocaleController.getString(R.string.NextGramPluginsLoadTime),
                plugin.loadTimeMs() > 0 ? plugin.loadTimeMs() + " ms" : "—"));
        if (plugin.crashCount() > 0) {
            items.add(UItem.asSettingsCell(ID_ENABLED + 11, LocaleController.getString(R.string.NextGramPluginsCrashCount),
                    String.valueOf(plugin.crashCount())));
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsAbout)));
        if (!plugin.description().isEmpty()) {
            items.add(UItem.asShadow(plugin.description()));
        }
        if (!plugin.builtIn()) {
            items.add(UItem.asSettingsCell(ID_ENABLED + 20, LocaleController.getString(R.string.NextGramPluginsSize), PluginFormat.size(plugin.size())));
        }
        items.add(UItem.asSettingsCell(ID_ENABLED + 21, LocaleController.getString(R.string.NextGramPluginsInstalledOn),
                PluginFormat.date(plugin.installedAt())));
        items.add(UItem.asSettingsCell(ID_ENABLED + 22, LocaleController.getString(R.string.NextGramPluginsKind),
                kindName(plugin)));
        items.add(UItem.asSettingsCell(ID_ENABLED + 23, "License", plugin.license()));

        if (plugin.kind() == PluginKind.THEME) {
            fillTheme(items, runtime, plugin);
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsSecurity)));
        if (plugin.builtIn()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsBuiltInInfo)));
        } else {
            items.add(UItem.asSettingsCell(ID_FINGERPRINT, LocaleController.getString(R.string.NextGramPluginsFingerprint),
                    plugin.unsigned() ? LocaleController.getString(R.string.NextGramPluginsUnsigned) : PluginFormat.shortHash(plugin.fingerprint())));
            if (plugin.signerSubject() != null && !plugin.signerSubject().isEmpty()) {
                items.add(UItem.asShadow(plugin.signerSubject()));
            }
            if (plugin.unsigned()) {
                items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallUnsigned)));
            } else {
                items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallTrust)));
            }
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsPermissions)));
        Set<String> granted = new LinkedHashSet<>(plugin.granted());
        if (plugin.permissions().isEmpty()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsNoPermissions)));
        } else {
            for (String permission : plugin.permissions()) {
                PluginPermissionCell cell = new PluginPermissionCell(getContext());
                cell.set(permission, granted.contains(permission), false, (view, checked) -> {
                    if (checked) {
                        granted.add(permission);
                    } else {
                        granted.remove(permission);
                        runtime.onPermissionRevoked(plugin.id(), permission);
                    }
                    try {
                        runtime.updateGrants(plugin.id(), granted);
                    } catch (Exception error) {
                        Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
                if (plugin.builtIn()) {
                    cell.getSwitch().setEnabled(false);
                    cell.setClickable(false);
                }
                items.add(UItem.asCustom(cell, LayoutHelper.WRAP_CONTENT));
            }
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsContributions)));
        items.add(UItem.asSettingsCell(ID_ENABLED + 30, LocaleController.getString(R.string.NextGramPluginsSettingsScreens),
                String.valueOf(countSettings(runtime, plugin.id()))));
        items.add(UItem.asSettingsCell(ID_ENABLED + 31, LocaleController.getString(R.string.NextGramPluginsMessageActions),
                String.valueOf(countMessageActions(runtime, plugin.id()))));
        items.add(UItem.asSettingsCell(ID_ENABLED + 32, LocaleController.getString(R.string.NextGramPluginsToolbarActions),
                String.valueOf(countToolbarActions(runtime, plugin.id()))));

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsAdvanced)));
        items.add(UItem.asButton(ID_LOGS, R.drawable.msg_info, LocaleController.getString(R.string.NextGramPluginsLogs)));
        if (!plugin.core() && !plugin.builtIn()) {
            items.add(UItem.asSwitchNoIcon(ID_KEEP_DATA, LocaleController.getString(R.string.NextGramPluginsKeepData))
                    .setChecked(keepData));
            items.add(UItem.asButton(ID_UNINSTALL, R.drawable.msg_delete, LocaleController.getString(R.string.NextGramPluginsUninstall)).red());
        }
    }

    private FrameLayout buildHeader(InstalledPlugin plugin) {
        FrameLayout row = new FrameLayout(getContext());
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        FrameLayout card = new FrameLayout(getContext());
        ThemeBind.fillBackground(
                card,
                Theme.createRoundRectDrawable(AndroidUtilities.dp(18), Theme.getColor(Theme.key_windowBackgroundWhite)),
                ThemeBind.of(Theme.key_windowBackgroundWhite)
        );
        row.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        PluginHeaderView header = new PluginHeaderView(getContext(), true);
        String subtitle = LocaleController.formatString(R.string.NextGramPluginsVersion, plugin.version());
        if (!plugin.author().isEmpty()) {
            subtitle += " · " + plugin.author();
        }
        header.setPlugin(plugin, subtitle);
        card.addView(header, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return row;
    }

    private void fillTheme(ArrayList<UItem> items, PluginRuntime runtime, InstalledPlugin plugin) {
        PluginThemeRuntime themeRuntime = runtime.themeRuntime();
        PluginTheme theme = themeRuntime.installedTheme(plugin.id());
        boolean active = themeRuntime.isActive(plugin.id());
        boolean previewing = plugin.id().equals(themeRuntime.previewPluginId());
        boolean safeMode = runtime.isSafeMode();

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramThemeMetadata)));
        if (theme == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramThemeApplyFailed)));
            return;
        }
        items.add(UItem.asSettingsCell(ID_THEME_PREVIEW + 10, LocaleController.getString(R.string.NextGramThemeBase),
                theme.base().value()));
        items.add(UItem.asSettingsCell(ID_THEME_PREVIEW + 11, LocaleController.getString(R.string.NextGramThemeColors),
                LocaleController.formatString(R.string.NextGramThemeColorsCount, theme.colors().size())));
        items.add(UItem.asSettingsCell(ID_THEME_PREVIEW + 12, LocaleController.getString(R.string.NextGramThemeActive),
                LocaleController.getString(active ? R.string.NextGramThemeActive : R.string.NextGramThemeInactive)));
        if (plugin.source() != null && !plugin.source().isEmpty()) {
            items.add(UItem.asSettingsCell(ID_THEME_PREVIEW + 13,
                    LocaleController.getString(R.string.NextGramPluginsSource), plugin.source()));
        }

        MappedTheme mapped = ThemeMapper.map(theme);
        items.add(UItem.asCustom(new ThemePreviewView(getContext(), mapped), LayoutHelper.WRAP_CONTENT));
        if (!mapped.warnings().isEmpty()) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramThemeWarnings)));
            int count = Math.min(mapped.warnings().size(), 6);
            for (int i = 0; i < count; i++) {
                items.add(UItem.asShadow(mapped.warnings().get(i)));
            }
        }
        if (safeMode) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramThemeSafeMode)));
        }
        if (!active) {
            UItem preview = UItem.asButton(
                    ID_THEME_PREVIEW,
                    R.drawable.msg_theme,
                    LocaleController.getString(previewing
                            ? R.string.NextGramThemeStopPreview
                            : R.string.NextGramThemePreview)
            );
            preview.setEnabled(!safeMode);
            items.add(preview);
        }
        UItem apply = UItem.asButton(
                ID_THEME_APPLY,
                active ? R.drawable.msg_reset : R.drawable.msg_palette,
                LocaleController.getString(active ? R.string.NextGramThemeRevert : R.string.NextGramThemeApply)
        );
        apply.setEnabled(active || !safeMode);
        items.add(apply);
    }

    private void toggleThemePreview() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || plugin == null) {
            return;
        }
        PluginThemeRuntime themeRuntime = runtime.themeRuntime();
        if (plugin.id().equals(themeRuntime.previewPluginId())) {
            themeRuntime.stopPreview();
            listView.adapter.update(true);
            return;
        }
        PluginTheme theme = themeRuntime.installedTheme(plugin.id());
        if (theme == null) {
            Toast.makeText(getContext(), R.string.NextGramThemeApplyFailed, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            themeRuntime.startPreview(theme);
            listView.adapter.update(true);
        } catch (Exception error) {
            Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void applyTheme() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || plugin == null) {
            return;
        }
        PluginThemeRuntime themeRuntime = runtime.themeRuntime();
        if (themeRuntime.isActive(plugin.id())) {
            themeRuntime.revert();
            listView.adapter.update(true);
            return;
        }
        themeRuntime.apply(plugin.id(), (success, error) -> {
            if (getContext() == null) {
                return;
            }
            if (!success) {
                Toast.makeText(getContext(),
                        error != null ? error : LocaleController.getString(R.string.NextGramThemeApplyFailed),
                        Toast.LENGTH_LONG).show();
            }
            listView.adapter.update(true);
        });
    }

    private static int countSettings(PluginRuntime runtime, String pluginId) {
        int count = 0;
        for (ContributionRegistry.SettingsContribution contribution : runtime.settingsContributions()) {
            if (contribution.pluginId().equals(pluginId)) {
                count++;
            }
        }
        return count;
    }

    private static int countMessageActions(PluginRuntime runtime, String pluginId) {
        int count = 0;
        for (ContributionRegistry.MessageActionContribution contribution : runtime.messageActions()) {
            if (contribution.pluginId().equals(pluginId)) {
                count++;
            }
        }
        return count;
    }

    private static int countToolbarActions(PluginRuntime runtime, String pluginId) {
        int count = 0;
        for (ContributionRegistry.ChatToolbarContribution contribution : runtime.chatToolbarActions()) {
            if (contribution.pluginId().equals(pluginId)) {
                count++;
            }
        }
        return count;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || plugin == null) {
            return;
        }
        if (item.id == ID_THEME_PREVIEW) {
            toggleThemePreview();
            return;
        }
        if (item.id == ID_THEME_APPLY) {
            applyTheme();
            return;
        }
        if (item.id == ID_ENABLED) {
            if (plugin.core()) {
                return;
            }            PluginRevocationStatus revocation = runtime.revocationStatus(plugin.id());
            if (revocation != null && revocation.critical()) {
                Toast.makeText(
                        getContext(),
                        LocaleController.getString(R.string.NextGramPluginRevokedNoEnable),
                        Toast.LENGTH_LONG
                ).show();
                listView.adapter.update(true);
                return;
            }
            try {
                runtime.setEnabled(plugin.id(), !item.checked);
                listView.adapter.update(true);
                if (!plugin.builtIn()) {
                    showRestartDialog();
                }
            } catch (Exception error) {
                Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (item.id == ID_FINGERPRINT) {
            ClipboardManager clipboard = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null && plugin.fingerprint() != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("NextGram", plugin.fingerprint()));
                Toast.makeText(getContext(), LocaleController.getString(R.string.NextGramPluginsFingerprintCopied), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (item.id == ID_LOGS) {
            presentFragment(new NextGramPluginLogsActivity(plugin.id()));
            return;
        }
        if (item.id == ID_KEEP_DATA) {
            keepData = !keepData;
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_UNINSTALL) {
            confirmUninstall();
        }
        if (item.id == ID_UPDATE) {
            startUpdate();
            return;
        }
        if (item.id == ID_OVERRIDE_REVOCATION) {
            confirmRevocationOverride();
        }
    }

    private void startUpdate() {
        PluginUpdates.AvailableUpdate update = PluginUpdates.get(getContext()).updateFor(pluginId);
        if (update == null || downloadingUpdate) {
            return;
        }
        downloadingUpdate = true;
        listView.adapter.update(false);
        PluginUpdates.get(getContext()).download(update.entry(), (file, error) -> {
            downloadingUpdate = false;
            if (getContext() == null) {
                if (file != null) {
                    file.delete();
                }
                return;
            }
            if (error != null) {
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(false);
                }
                Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            presentFragment(new NextGramPluginInstallActivity(file));
        });
    }

    private void confirmRevocationOverride() {
        PluginRevocationStatus status = PluginRuntime.peek() != null
                ? PluginRuntime.peek().revocationStatus(pluginId)
                : null;
        if (status == null || !status.canOverride()) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginRevokedConfirmTitle));
        builder.setMessage(LocaleController.formatString(
                R.string.NextGramPluginRevokedConfirmMessage,
                status.revocation().reason()
        ));
        builder.setPositiveButton(
                LocaleController.getString(R.string.NextGramPluginRevokedConfirm),
                (dialog, which) -> overrideRevocation()
        );
        builder.setNegativeButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }

    private void overrideRevocation() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || !runtime.overrideRevocation(pluginId)) {
            return;
        }
        Toast.makeText(
                getContext(),
                LocaleController.getString(R.string.NextGramPluginRevokedOverriddenToast),
                Toast.LENGTH_LONG
        ).show();
        listView.adapter.update(true);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void showRestartDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginsRestartTitle));
        builder.setMessage(LocaleController.getString(R.string.NextGramPluginsRestartMessage));
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }

    private void confirmUninstall() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginsUninstallTitle));
        builder.setMessage(LocaleController.getString(R.string.NextGramPluginsUninstallMessage));
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramPluginsUninstallConfirm), (dialog, which) -> uninstall());
        builder.setNegativeButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }

    private void uninstall() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || plugin == null) {
            return;
        }
        try {
            runtime.uninstall(plugin.id(), keepData);
            finishFragment();
        } catch (Exception error) {
            Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String kindName(InstalledPlugin plugin) {
        if (plugin.kind() == dev.nextgram.plugin.v1.PluginKind.SCRIPT) {
            return LocaleController.getString(R.string.NextGramPluginsKindScript);
        }
        if (plugin.kind() == dev.nextgram.plugin.v1.PluginKind.THEME) {
            return LocaleController.getString(R.string.NextGramPluginsKindTheme);
        }
        return LocaleController.getString(R.string.NextGramPluginsKindCode);
    }
}

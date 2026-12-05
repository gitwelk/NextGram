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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import dev.nextgram.plugin.debug.BridgeTrace;
import dev.nextgram.plugin.host.ContributionRegistry;
import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginAuditPresentation;
import dev.nextgram.plugin.host.PluginReloadResult;
import dev.nextgram.plugin.host.PluginRevocationStatus;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.PluginScreenRuntime;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginKind;
import dev.nextgram.plugin.v1.android.ScreenKey;

public class NextGramPluginDetailsActivity extends UniversalFragment {

    private static final int ID_ENABLED = 1;
    private static final int ID_FINGERPRINT = 2;
    private static final int ID_LOGS = 3;
    private static final int ID_UNINSTALL = 4;
    private static final int ID_KEEP_DATA = 5;
    private static final int ID_UPDATE = 6;
    private static final int ID_OVERRIDE_REVOCATION = 7;
    private static final int ID_APPEARANCE_PROVIDER = 8;
    private static final int ID_APPEARANCE_RESET = 9;
    private static final int ID_AUTOMATION = 10;
    private static final int ID_INTERNAL_ACCESS = 11;
    private static final int ID_RESOURCES_RESET = 12;
    private static final int ID_STATUS_AUTOMATION = 13;
    private static final int ID_STATUS_RESOURCES = 14;
    private static final int ID_TRACE_ENABLED = 15;
    private static final int ID_TRACE_CLEAR = 16;
    private static final int ID_RELOAD = 17;
    private static final int ID_SCREEN_BASE = 100;
    private static final int ID_AUDIT_BASE = 2000;
    private static final int ID_NATIVE_BASE = 3000;
    private static final int ID_TRACE_BASE = 4000;
    private static final ScreenKey[] SCREEN_KEYS = {
            ScreenKey.CHAT_LIST,
            ScreenKey.CHAT,
            ScreenKey.SETTINGS,
            ScreenKey.PROFILE,
            ScreenKey.MAIN_NAVIGATION
    };
    private static final Set<String> RELOADING = ConcurrentHashMap.newKeySet();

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
        items.add(UItem.asSettingsCell(
                ID_STATUS_AUTOMATION,
                LocaleController.getString(R.string.NextGramPluginsProviderAutomation),
                automationStatus(runtime, plugin)
        ));
        if (plugin.granted().contains(Permissions.MESSAGES_AUTOMATION)) {
            UItem automation = NextGramSwitchItemFactory.item(
                    ID_AUTOMATION,
                    LocaleController.getString(R.string.NextGramPluginAutomationToggle)
            ).setChecked(runtime.isAutomationEnabled() && runtime.isPluginAutomationEnabled(plugin.id()));
            automation.setEnabled(runtime.isAutomationEnabled());
            items.add(automation);
        }
        if (plugin.granted().contains(Permissions.INTERNAL_ACCESS)) {
            items.add(NextGramSwitchItemFactory.item(
                    ID_INTERNAL_ACCESS,
                    LocaleController.getString(R.string.NextGramPluginInternalAccessToggle)
            ).setChecked(runtime.isInternalAccessEnabled()));
        }
        items.add(UItem.asSettingsCell(
                ID_STATUS_RESOURCES,
                LocaleController.getString(R.string.NextGramPluginsProviderResources),
                plugin.id().equals(runtime.activeResourceProvider())
                        ? LocaleController.getString(R.string.NextGramPluginsProviderActive)
                        : LocaleController.getString(R.string.NextGramPluginsProviderInactive)
        ));
        if (plugin.id().equals(runtime.activeResourceProvider())) {
            items.add(UItem.asButton(
                    ID_RESOURCES_RESET,
                    R.drawable.msg_reset,
                    LocaleController.getString(R.string.NextGramPluginResetResources)
            ));
        }
        if (plugin.core()) {
            items.add(UItem.asSettingsCell(ID_ENABLED, LocaleController.getString(R.string.NextGramPluginsEnabled),
                    LocaleController.getString(R.string.NextGramPluginsCore)));
        } else {
            UItem enabled = NextGramSwitchItemFactory.item(
                    ID_ENABLED,
                    LocaleController.getString(R.string.NextGramPluginsEnabled)
            ).setChecked(plugin.enabled() && (revocation == null || !revocation.critical()));
            if (revocation != null && revocation.critical()) {
                enabled.setEnabled(false);
            }
            items.add(enabled);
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

        fillProviders(items, runtime, plugin);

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
            items.add(UItem.asSettingsCell(
                    ID_ENABLED + 24,
                    LocaleController.getString(R.string.NextGramPluginsPermissions),
                    LocaleController.formatString(
                            R.string.NextGramPluginsGrantedCount,
                            granted.size(),
                            plugin.permissions().size()
                    )
            ));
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

        fillNativeMethods(items, plugin);
        fillAudit(items, runtime, plugin);
        if (runtime.isDeveloperMode()) {
            fillDeveloper(items, plugin);
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsAdvanced)));
        items.add(UItem.asButton(ID_LOGS, R.drawable.msg_info, LocaleController.getString(R.string.NextGramPluginsLogs)));
        if (!plugin.core() && !plugin.builtIn()) {
            items.add(NextGramSwitchItemFactory.item(ID_KEEP_DATA, LocaleController.getString(R.string.NextGramPluginsKeepData))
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

    private void fillProviders(ArrayList<UItem> items, PluginRuntime runtime, InstalledPlugin plugin) {
        ArrayList<ScreenKey> owned = ownedScreens();
        boolean appearance = plugin.id().equals(runtime.appearanceRuntime().activePluginId());
        if (!appearance && owned.isEmpty()) {
            return;
        }
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsProviders)));
        if (appearance) {
            items.add(UItem.asSettingsCell(
                    ID_APPEARANCE_PROVIDER,
                    LocaleController.getString(R.string.NextGramPluginsProviderAppearance),
                    LocaleController.getString(R.string.NextGramPluginsProviderActive)
            ));
        }
        for (ScreenKey key : owned) {
            items.add(UItem.asSettingsCell(
                    ID_SCREEN_BASE + owned.indexOf(key),
                    screenName(key),
                    LocaleController.getString(R.string.NextGramScreensActive)
            ));
        }
        if (appearance) {
            items.add(UItem.asButton(
                    ID_APPEARANCE_RESET,
                    R.drawable.msg_reset,
                    LocaleController.getString(R.string.NextGramAppearanceReset)
            ));
        }
    }

    private ArrayList<ScreenKey> ownedScreens() {
        PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
        ArrayList<ScreenKey> owned = new ArrayList<>();
        if (screenRuntime == null) {
            return owned;
        }
        for (ScreenKey key : SCREEN_KEYS) {
            if (pluginId.equals(screenRuntime.ownerOf(key))) {
                owned.add(key);
            }
        }
        return owned;
    }

    private String automationStatus(PluginRuntime runtime, InstalledPlugin plugin) {
        if (!plugin.granted().contains(Permissions.MESSAGES_AUTOMATION)) {
            return LocaleController.getString(R.string.NextGramPluginsProviderAutomationNotGranted);
        }
        if (!runtime.isAutomationEnabled()) {
            return LocaleController.getString(R.string.NextGramPluginsProviderAutomationGlobalOff);
        }
        return LocaleController.getString(runtime.isPluginAutomationEnabled(plugin.id())
                ? R.string.NextGramPluginsProviderAutomationOn
                : R.string.NextGramPluginsProviderAutomationOff);
    }

    private void fillNativeMethods(ArrayList<UItem> items, InstalledPlugin plugin) {
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsNativeMethods)));
        List<String> methods = plugin.nativeMethods();
        if (methods.isEmpty()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsNativeMethodsNone)));
            return;
        }
        for (int index = 0; index < methods.size(); index++) {
            items.add(UItem.asSettingsCell(
                    ID_NATIVE_BASE + index,
                    methods.get(index),
                    LocaleController.getString(R.string.NextGramPluginsProviderActive)
            ));
        }
    }

    private void fillAudit(ArrayList<UItem> items, PluginRuntime runtime, InstalledPlugin plugin) {
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsAudit)));
        List<PluginAuditPresentation.Row> rows = PluginAuditPresentation.recent(runtime.auditEntries(plugin.id()));
        if (rows.isEmpty()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsAuditEmpty)));
            return;
        }
        SimpleDateFormat time = new SimpleDateFormat("HH:mm", Locale.getDefault());
        for (int index = 0; index < rows.size(); index++) {
            PluginAuditPresentation.Row row = rows.get(index);
            items.add(UItem.asSettingsCell(
                    ID_AUDIT_BASE + index,
                    LocaleController.formatString(
                            R.string.NextGramPluginsAuditEntry,
                            row.action(),
                            row.account() + 1,
                            time.format(new Date(row.timestamp()))
                    ),
                    row.result()
            ));
        }
    }

    private void fillDeveloper(ArrayList<UItem> items, InstalledPlugin plugin) {
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginDeveloper)));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginDeveloperInfo)));
        items.add(NextGramSwitchItemFactory.item(
                ID_TRACE_ENABLED,
                LocaleController.getString(R.string.NextGramPluginTraceEnabled)
        ).setChecked(BridgeTrace.isEnabled()));
        items.add(UItem.asButton(
                ID_TRACE_CLEAR,
                R.drawable.msg_delete,
                LocaleController.getString(R.string.NextGramPluginTraceClear)
        ));
        items.add(UItem.asButton(
                ID_RELOAD,
                R.drawable.msg_reset,
                LocaleController.getString(R.string.NextGramPluginReload)
        ));
        List<BridgeTrace.Entry> entries = BridgeTrace.snapshot(plugin.id(), 20);
        if (entries.isEmpty()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginTraceEmpty)));
            return;
        }
        SimpleDateFormat time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        for (int index = 0; index < entries.size(); index++) {
            BridgeTrace.Entry entry = entries.get(index);
            items.add(UItem.asSettingsCell(
                    ID_TRACE_BASE + index,
                    LocaleController.formatString(
                            R.string.NextGramPluginTraceEntry,
                            entry.method(),
                            time.format(new Date(entry.at())),
                            entry.durationMs()
                    ),
                    traceResult(entry)
            ));
        }
    }

    private static String traceResult(BridgeTrace.Entry entry) {
        String bytes = LocaleController.formatString(
                R.string.NextGramPluginTraceBytes,
                entry.requestBytes(),
                entry.responseBytes()
        );
        if (entry.errorCode() == null) {
            return LocaleController.formatString(
                    R.string.NextGramPluginTraceOk,
                    bytes,
                    entry.outcome()
            );
        }
        return LocaleController.formatString(
                R.string.NextGramPluginTraceError,
                bytes,
                entry.outcome(),
                entry.errorCode()
        );
    }

    private void reloadPlugin() {
        if (plugin == null) {
            return;
        }
        String pluginId = plugin.id();
        if (!RELOADING.add(pluginId)) {
            return;
        }
        String pluginName = plugin.name();
        Thread worker = new Thread(() -> {
            PluginRuntime runtime = PluginRuntime.peek();
            PluginReloadResult result = runtime != null ? runtime.reload(pluginId) : null;
            AndroidUtilities.runOnUIThread(() -> {
                RELOADING.remove(pluginId);
                if (isFinished || getParentActivity() == null) {
                    return;
                }
                showReloadResult(result, pluginName);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            });
        }, "ngp-reload");
        try {
            worker.start();
        } catch (Throwable error) {
            RELOADING.remove(pluginId);
        }
    }

    private void showReloadResult(PluginReloadResult result, String pluginName) {
        if (result == null) {
            Toast.makeText(
                    getContext(),
                    LocaleController.getString(R.string.NextGramPluginReloadFailedGeneric),
                    Toast.LENGTH_LONG
            ).show();
            return;
        }
        if (result.isReloaded()) {
            Toast.makeText(
                    getContext(),
                    LocaleController.formatString(R.string.NextGramPluginReloadDone, pluginName),
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }
        if (result.status() == PluginReloadResult.Status.FAILED) {
            String detail = result.detail();
            String message = detail != null
                    ? LocaleController.formatString(R.string.NextGramPluginReloadFailed, detail)
                    : LocaleController.getString(R.string.NextGramPluginReloadFailedGeneric);
            Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(
                getContext(),
                LocaleController.getString(reloadRejection(result.status())),
                Toast.LENGTH_LONG
        ).show();
    }

    private static int reloadRejection(PluginReloadResult.Status status) {
        switch (status) {
            case UNKNOWN:
                return R.string.NextGramPluginReloadUnknown;
            case BUILT_IN:
                return R.string.NextGramPluginReloadBuiltIn;
            case DISABLED:
                return R.string.NextGramPluginReloadDisabled;
            case SAFE_MODE:
                return R.string.NextGramPluginReloadSafeMode;
            case EXTERNAL_CODE_DISABLED:
                return R.string.NextGramPluginReloadExternalOff;
            case REVOKED:
                return R.string.NextGramPluginReloadRevoked;
            default:
                return R.string.NextGramPluginReloadFailedGeneric;
        }
    }

    private static String screenName(ScreenKey key) {
        if (ScreenKey.CHAT_LIST.equals(key)) {
            return LocaleController.getString(R.string.NextGramScreenChatList);
        }
        if (ScreenKey.CHAT.equals(key)) {
            return LocaleController.getString(R.string.NextGramScreenChat);
        }
        if (ScreenKey.SETTINGS.equals(key)) {
            return LocaleController.getString(R.string.NextGramScreenSettings);
        }
        if (ScreenKey.PROFILE.equals(key)) {
            return LocaleController.getString(R.string.NextGramScreenProfile);
        }
        return LocaleController.getString(R.string.NextGramScreenMainNavigation);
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
        if (item.id == ID_APPEARANCE_RESET) {
            runtime.appearanceRuntime().resetIfActive(plugin.id());
            Toast.makeText(getContext(), LocaleController.getString(R.string.NextGramAppearanceResetDone), Toast.LENGTH_SHORT).show();
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_ENABLED) {
            if (plugin.core()) {
                return;
            }
            PluginRevocationStatus revocation = runtime.revocationStatus(plugin.id());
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
                InstalledPlugin updated = runtime.installedPlugin(plugin.id());
                if (updated != null && updated.pendingRestart()) {
                    showRestartDialog();
                }
            } catch (Exception error) {
                Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (item.id == ID_AUTOMATION) {
            runtime.setPluginAutomationEnabled(plugin.id(), item.checked);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_INTERNAL_ACCESS) {
            runtime.setInternalAccessEnabled(item.checked);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_RESOURCES_RESET) {
            runtime.resetResources(plugin.id());
            Toast.makeText(getContext(), LocaleController.getString(R.string.NextGramPluginResetResources), Toast.LENGTH_SHORT).show();
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_TRACE_ENABLED) {
            BridgeTrace.setEnabled(!item.checked);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_TRACE_CLEAR) {
            BridgeTrace.clear();
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_RELOAD) {
            reloadPlugin();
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
        PluginKind kind = plugin.kind();
        if (kind == PluginKind.SCRIPT) {
            return LocaleController.getString(R.string.NextGramPluginsKindScript);
        }
        if (kind == PluginKind.HYBRID) {
            return LocaleController.getString(R.string.NextGramPluginsKindHybrid);
        }
        return LocaleController.getString(R.string.NextGramPluginsKindCode);
    }
}

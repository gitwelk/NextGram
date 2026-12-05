package dev.nextgram.plugin.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginManifest;
import dev.nextgram.plugin.host.PluginPermissionMode;
import dev.nextgram.plugin.host.PluginRevocationStatus;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.PluginScreenRuntime;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.repository.RepositoryEntry;
import dev.nextgram.plugin.repository.RepositoryException;
import dev.nextgram.plugin.v1.android.ScreenKey;

public class NextGramPluginsActivity extends UniversalFragment {

    private static final int ID_INSTALL = 1;
    private static final int ID_SAFE_MODE = 4;
    private static final int ID_REPOSITORY = 5;
    private static final int ID_CHECK_UPDATES = 6;
    private static final int ID_AUTO_UPDATE = 7;
    private static final int ID_DOWNLOAD_ALL = 8;
    private static final int ID_APPEARANCE_RESET = 10;
    private static final int ID_SCREEN_BASE = 20;
    private static final int ID_GLOBAL_EXTERNAL = 30;
    private static final int ID_GLOBAL_AUTOMATION = 31;
    private static final int ID_GLOBAL_INTERNAL = 32;
    private static final int ID_GLOBAL_SCREEN = 33;
    private static final int ID_UPDATE_BASE = 1000;
    private static final ScreenKey[] SCREEN_KEYS = {
            ScreenKey.CHAT_LIST,
            ScreenKey.CHAT,
            ScreenKey.SETTINGS,
            ScreenKey.PROFILE,
            ScreenKey.MAIN_NAVIGATION
    };
    private static final int REQUEST_INSTALL = 0x4e47;

    private final List<RepositoryEntry> updateTargets = new ArrayList<>();
    private View headerRow;
    private PluginUpdates updatesManager;
    private PluginUpdatesProgressCell progressCell;
    private long progressDownloaded;
    private long progressTotal;
    private boolean downloadingUpdates;
    private boolean autoUpdating;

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
        if (updatesManager != null
                && !updatesManager.isChecking()
                && updatesManager.isAutoCheckEnabled()
                && updatesManager.isCheckDue()) {
            updatesManager.check(false, this::onAutoUpdatesReady);
        }
    }

    private void onUpdatesReady() {
        refreshUpdater();
    }

    private void onAutoUpdatesReady() {
        refreshUpdater();
        maybeAutoUpdate();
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
                LocaleController.getString(R.string.NextGramTitle),
                LocaleController.formatString(R.string.NextGramPluginsSummary, installed, enabled),
                R.drawable.settings_nextgram
        );
        card.addView(header, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return row;
    }

    private void fillUpdates(ArrayList<UItem> items) {
        updateTargets.clear();
        boolean checking = updatesManager.isChecking();
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsUpdates)));
        UItem checkItem = UItem.asButton(
                ID_CHECK_UPDATES,
                R.drawable.msg_retry,
                LocaleController.getString(checking
                        ? R.string.NextGramPluginCheckingUpdates
                        : R.string.NextGramPluginCheckUpdates)
        );
        checkItem.setEnabled(!checking);
        items.add(checkItem);
        items.add(NextGramSwitchItemFactory.item(
                ID_AUTO_UPDATE,
                LocaleController.getString(R.string.NextGramPluginAutoUpdates)
        ).setChecked(updatesManager.isAutoCheckEnabled()));

        RepositoryException error = updatesManager.error();
        if (error != null) {
            items.add(UItem.asShadow(updateErrorMessage(error)));
        } else if (updatesManager.revocationError() != null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryRevocationsFailed)));
        }

        List<PluginUpdates.AvailableUpdate> updates = updatesManager.updates();
        long pendingBytes = 0;
        int pendingCount = 0;
        for (int i = 0; i < updates.size(); i++) {
            PluginUpdates.AvailableUpdate update = updates.get(i);
            updateTargets.add(update.entry());
            File downloaded = updatesManager.downloadedFile(update.entry());
            if (downloaded == null) {
                pendingCount++;
                pendingBytes += Math.max(0, update.entry().latest().size());
            }
            items.add(UItem.asButton(
                    ID_UPDATE_BASE + i,
                    downloaded != null ? R.drawable.msg_check_s : R.drawable.msg_download,
                    update.name(),
                    LocaleController.formatString(
                            downloaded != null
                                    ? R.string.NextGramPluginUpdateRowDownloaded
                                    : R.string.NextGramPluginUpdateRow,
                            update.installedVersion(),
                            update.availableVersion()
                    )
            ));
        }

        if (pendingCount > 0 && !downloadingUpdates && !autoUpdating) {
            items.add(UItem.asButton(
                    ID_DOWNLOAD_ALL,
                    R.drawable.msg_download,
                    LocaleController.formatString(
                            R.string.NextGramPluginUpdatesDownloadAll,
                            PluginFormat.size(pendingBytes)
                    )
            ));
        }
        if (downloadingUpdates || autoUpdating) {
            progressCell = new PluginUpdatesProgressCell(getContext());
            progressCell.setProgress(progressDownloaded, progressTotal);
            items.add(UItem.asCustom(progressCell, LayoutHelper.WRAP_CONTENT));
        } else if (!updates.isEmpty() && pendingCount == 0) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginUpdatesDownloadedInfo)));
        }
        if (updates.isEmpty() && error == null && !checking && updatesManager.index() != null) {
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
        boolean needsRestart = false;
        for (InstalledPlugin installedPlugin : runtime.installedPlugins()) {
            if (installedPlugin.pendingRestart()) {
                needsRestart = true;
            }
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
        ensureSectionGap(items);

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
        ensureSectionGap(items);

        fillAppearance(items, runtime);
        ensureSectionGap(items);

        if (fillScreens(items, runtime)) {
            ensureSectionGap(items);
        }

        fillGlobalControls(items, runtime);
        ensureSectionGap(items);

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
        if (needsRestart) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsRestartNeeded)));
        } else {
            ensureSectionGap(items);
        }

        PluginSummaryCell securityCell = new PluginSummaryCell(getContext());
        securityCell.setContent(
                R.drawable.outline_shield_plain_24,
                LocaleController.getString(R.string.NextGramPluginsSecurity),
                securitySummary(runtime)
        );
        securityCell.setChevronVisible(true);
        securityCell.setOnClickListener(v -> presentFragment(new NextGramPluginsSecurityActivity()));
        items.add(UItem.asCustom(securityCell, LayoutHelper.WRAP_CONTENT));
        items.add(NextGramSwitchItemFactory.item(ID_SAFE_MODE, LocaleController.getString(R.string.NextGramPluginsSafeMode))
                .setChecked(runtime.isSafeMode()));
        items.add(UItem.asShadow(runtime.isSafeMode()
                ? LocaleController.getString(R.string.NextGramPluginsSafeModeOn)
                : LocaleController.getString(R.string.NextGramPluginsSafeModeOff)));
    }

    private static void ensureSectionGap(ArrayList<UItem> items) {
        if (!items.isEmpty() && !UniversalAdapter.isShadow(items.get(items.size() - 1).viewType)) {
            items.add(UItem.asShadow(null));
        }
    }

    private String securitySummary(PluginRuntime runtime) {
        String external = LocaleController.getString(runtime.isExternalCodeEnabled()
                ? R.string.NextGramPluginsSecurityExternalOn
                : R.string.NextGramPluginsSecurityExternalOff);
        PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
        boolean screenOverrides = screenRuntime == null || screenRuntime.overridesEnabled();
        String screens = LocaleController.getString(screenOverrides
                ? R.string.NextGramPluginsSecurityScreensOn
                : R.string.NextGramPluginsSecurityScreensOff);
        return external + "\n" + screens;
    }

    private void fillAppearance(ArrayList<UItem> items, PluginRuntime runtime) {
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramAppearanceTitle)));
        String activeId = runtime.appearanceRuntime().activePluginId();
        InstalledPlugin provider = activeId != null ? runtime.registry().get(activeId) : null;
        String providerName = provider != null
                ? provider.name()
                : activeId != null
                ? activeId
                : LocaleController.getString(R.string.NextGramAppearanceStock);
        PluginSummaryCell providerCell = new PluginSummaryCell(getContext());
        providerCell.setContent(
                R.drawable.msg_palette,
                LocaleController.getString(R.string.NextGramAppearanceProvider),
                providerName
        );
        providerCell.setChevronVisible(activeId != null);
        if (activeId != null) {
            providerCell.setOnClickListener(v -> presentFragment(new NextGramPluginDetailsActivity(activeId)));
        }
        items.add(UItem.asCustom(providerCell, LayoutHelper.WRAP_CONTENT));
        UItem reset = UItem.asButton(
                ID_APPEARANCE_RESET,
                R.drawable.msg_reset,
                LocaleController.getString(R.string.NextGramAppearanceReset)
        );
        reset.setEnabled(runtime.appearanceRuntime().activePluginId() != null
                || runtime.appearanceRuntime().hasTheme());
        items.add(reset);
    }

    private boolean fillScreens(ArrayList<UItem> items, PluginRuntime runtime) {
        PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
        ArrayList<UItem> rows = new ArrayList<>();
        for (int index = 0; index < SCREEN_KEYS.length; index++) {
            String ownerId = screenRuntime != null
                    ? screenRuntime.ownerOf(SCREEN_KEYS[index])
                    : null;
            if (ownerId == null) {
                continue;
            }
            InstalledPlugin owner = runtime.registry().get(ownerId);
            String name = owner != null ? owner.name() : ownerId;
            rows.add(UItem.asSettingsCell(
                    ID_SCREEN_BASE + index,
                    screenName(SCREEN_KEYS[index]),
                    name
            ));
        }
        if (rows.isEmpty()) {
            return false;
        }
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramScreensTitle)));
        items.addAll(rows);
        return true;
    }

    private void fillGlobalControls(ArrayList<UItem> items, PluginRuntime runtime) {
        PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
        boolean screenOverrides = screenRuntime == null || screenRuntime.overridesEnabled();
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsGlobalControls)));
        items.add(NextGramSwitchItemFactory.item(
                ID_GLOBAL_EXTERNAL,
                LocaleController.getString(R.string.NextGramPluginsExternalCode)
        ).setChecked(runtime.isExternalCodeEnabled()));
        items.add(NextGramSwitchItemFactory.item(
                ID_GLOBAL_AUTOMATION,
                LocaleController.getString(R.string.NextGramPluginAutomationToggle)
        ).setChecked(runtime.isAutomationEnabled()));
        items.add(NextGramSwitchItemFactory.item(
                ID_GLOBAL_INTERNAL,
                LocaleController.getString(R.string.NextGramPluginInternalAccessToggle)
        ).setChecked(runtime.isInternalAccessEnabled()));
        items.add(NextGramSwitchItemFactory.item(
                ID_GLOBAL_SCREEN,
                LocaleController.getString(R.string.NextGramScreenOverridesTitle)
        ).setChecked(screenOverrides));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsGlobalControlsInfo)));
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

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        if (item.id == ID_GLOBAL_EXTERNAL) {
            runtime.setExternalCodeEnabled(!item.checked);
            if (!item.checked) {
                AndroidUtilities.runOnUIThread(this::showRestartDialog);
            }
            refreshUpdater();
            return;
        }
        if (item.id == ID_GLOBAL_AUTOMATION) {
            runtime.setAutomationEnabled(!item.checked);
            refreshUpdater();
            return;
        }
        if (item.id == ID_GLOBAL_INTERNAL) {
            runtime.setInternalAccessEnabled(!item.checked);
            refreshUpdater();
            return;
        }
        if (item.id == ID_GLOBAL_SCREEN) {
            PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
            if (screenRuntime != null) {
                screenRuntime.setOverridesEnabled(!item.checked);
            }
            refreshUpdater();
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
        if (item.id == ID_DOWNLOAD_ALL) {
            startDownloadAll();
            return;
        }
        if (item.id == ID_AUTO_UPDATE) {
            updatesManager.setAutoCheckEnabled(!item.checked);
            if (!item.checked) {
                updatesManager.check(false, this::onAutoUpdatesReady);
            }
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_APPEARANCE_RESET) {
            runtime.appearanceRuntime().reset();
            Toast.makeText(getContext(), LocaleController.getString(R.string.NextGramAppearanceResetDone), Toast.LENGTH_SHORT).show();
            refreshUpdater();
            return;
        }
        if (item.id >= ID_SCREEN_BASE && item.id < ID_SCREEN_BASE + SCREEN_KEYS.length) {
            PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
            String ownerId = screenRuntime != null
                    ? screenRuntime.ownerOf(SCREEN_KEYS[item.id - ID_SCREEN_BASE])
                    : null;
            if (ownerId != null) {
                presentFragment(new NextGramPluginDetailsActivity(ownerId));
            }
            return;
        }
        if (item.id >= ID_UPDATE_BASE && item.id < ID_UPDATE_BASE + updateTargets.size()) {
            startUpdate(updateTargets.get(item.id - ID_UPDATE_BASE));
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
        updatesManager.check(true, this::onUpdatesReady);
        listView.adapter.update(true);
    }

    private void refreshUpdater() {
        if (getContext() != null && listView != null && listView.adapter != null) {
            headerRow = buildHeader(getContext());
            listView.adapter.update(true);
        }
    }

    private void startUpdate(RepositoryEntry entry) {
        if (updatesManager == null || downloadingUpdates || autoUpdating) {
            return;
        }
        File downloaded = updatesManager.downloadedFile(entry);
        if (downloaded != null) {
            presentFragment(new NextGramPluginInstallActivity(downloaded));
            return;
        }
        downloadingUpdates = true;
        progressDownloaded = 0;
        progressTotal = Math.max(0, entry.latest().size());
        listView.adapter.update(false);
        updatesManager.download(entry, this::updateProgress, (file, error) -> {
            downloadingUpdates = false;
            progressCell = null;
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

    private void startDownloadAll() {
        if (updatesManager == null || downloadingUpdates || autoUpdating) {
            return;
        }
        List<RepositoryEntry> entries = new ArrayList<>();
        long total = 0;
        for (RepositoryEntry entry : updateTargets) {
            if (updatesManager.downloadedFile(entry) != null) {
                continue;
            }
            entries.add(entry);
            total += Math.max(0, entry.latest().size());
        }
        if (entries.isEmpty()) {
            refreshUpdater();
            return;
        }
        downloadingUpdates = true;
        progressDownloaded = 0;
        progressTotal = total;
        listView.adapter.update(false);
        updatesManager.downloadAll(entries, this::updateProgress, (files, error) -> {
            downloadingUpdates = false;
            progressCell = null;
            if (getContext() == null) {
                for (File file : files) {
                    file.delete();
                }
                return;
            }
            if (error != null) {
                Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
            }
            refreshUpdater();
        });
    }

    private void updateProgress(long downloaded, long total) {
        progressDownloaded = downloaded;
        progressTotal = total;
        if (progressCell != null) {
            progressCell.setProgress(downloaded, total);
        }
    }

    private void maybeAutoUpdate() {
        if (updatesManager == null
                || downloadingUpdates
                || autoUpdating
                || getContext() == null
                || listView == null
                || listView.adapter == null) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        PluginPermissionMode mode = runtime.permissionMode();
        if (mode == PluginPermissionMode.ASK) {
            return;
        }
        List<PluginUpdates.AvailableUpdate> updates = updatesManager.updates();
        if (updates.isEmpty()) {
            return;
        }
        List<RepositoryEntry> pending = new ArrayList<>();
        long total = 0;
        for (PluginUpdates.AvailableUpdate update : updates) {
            if (updatesManager.downloadedFile(update.entry()) != null) {
                continue;
            }
            pending.add(update.entry());
            total += Math.max(0, update.entry().latest().size());
        }
        if (pending.isEmpty()) {
            installEligibleUpdates(mode, updates);
            return;
        }
        autoUpdating = true;
        progressDownloaded = 0;
        progressTotal = total;
        listView.adapter.update(false);
        updatesManager.downloadAll(pending, this::updateProgress, (files, ignoredError) -> {
            autoUpdating = false;
            progressCell = null;
            installEligibleUpdates(mode, updates);
        });
    }

    private void installEligibleUpdates(
            PluginPermissionMode mode,
            List<PluginUpdates.AvailableUpdate> updates
    ) {
        new Thread(() -> {
            PluginRuntime runtime = PluginRuntime.peek();
            if (runtime != null) {
                for (PluginUpdates.AvailableUpdate update : updates) {
                    File file = updatesManager.downloadedFile(update.entry());
                    if (file == null) {
                        continue;
                    }
                    try {
                        VerifiedPackage verified = runtime.preview(file);
                        PluginManifest manifest = verified.manifest();
                        InstalledPlugin existing = runtime.registry().get(manifest.id());
                        Set<String> grants = new LinkedHashSet<>();
                        if (existing != null) {
                            grants.addAll(existing.granted());
                        }
                        if (!mode.allowsAutomaticInstall(manifest.permissions(), grants)) {
                            continue;
                        }
                        for (String permission : manifest.permissions()) {
                            if (mode.autoGrants(permission)) {
                                grants.add(permission);
                            }
                        }
                        runtime.install(verified, grants, "auto-update");
                        file.delete();
                    } catch (Exception error) {
                        Log.w("ngp-auto-update", "Automatic update failed for " + update.entry().id(), error);
                    }
                }
            }
            AndroidUtilities.runOnUIThread(this::refreshUpdater);
        }, "ngp-auto-update").start();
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
            PluginInstallSheet.show(getParentActivity(), getResourceProvider(), target);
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

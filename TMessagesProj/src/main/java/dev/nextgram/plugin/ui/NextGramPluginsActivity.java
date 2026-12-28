package dev.nextgram.plugin.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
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
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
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
    private static final int ID_UPDATES_ERROR = 9;
    private static final int ID_APPEARANCE_RESET = 10;
    private static final int ID_UPDATES_STATUS = 11;
    private static final int ID_UPDATES_PROGRESS = 12;
    private static final int ID_SCREEN_BASE = 20;
    private static final int ID_APPEARANCE_PROVIDER = 40;
    private static final int ID_SECURITY = 41;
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
    private PluginHeaderView headerView;
    private TextView emptyView;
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
        headerRow = buildHeader(context);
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
        return LocaleController.getString(R.string.NextGramPluginsTitle);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            updateHeader();
            listView.adapter.update(true);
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
        FrameLayout row = new FrameLayout(context);
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));

        FrameLayout card = new FrameLayout(context);
        ThemeBind.fillBackground(
                card,
                Theme.createRoundRectDrawable(AndroidUtilities.dp(18), Theme.getColor(Theme.key_windowBackgroundWhite)),
                ThemeBind.of(Theme.key_windowBackgroundWhite)
        );
        row.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        headerView = new PluginHeaderView(context, true);
        card.addView(headerView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        updateHeader();
        return row;
    }

    private void updateHeader() {
        if (headerView == null) {
            return;
        }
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
        headerView.setStatic(
                LocaleController.getString(R.string.NextGramTitle),
                LocaleController.formatString(R.string.NextGramPluginsSummary, installed, enabled),
                R.drawable.settings_nextgram
        );
    }

    private void fillUpdates(ArrayList<UItem> items) {
        updateTargets.clear();
        boolean checking = updatesManager.isChecking();
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsUpdates)));
        UItem checkItem = UpdateButtonItemFactory.item(
                ID_CHECK_UPDATES,
                R.drawable.msg_retry,
                LocaleController.getString(checking
                        ? R.string.NextGramPluginCheckingUpdates
                        : R.string.NextGramPluginCheckUpdates),
                null
        );
        checkItem.setEnabled(!checking);
        items.add(checkItem);
        items.add(NextGramSwitchItemFactory.item(
                ID_AUTO_UPDATE,
                LocaleController.getString(R.string.NextGramPluginAutoUpdates)
        ).setChecked(updatesManager.isAutoCheckEnabled()));

        RepositoryException error = updatesManager.error();
        String errorText = error != null
                ? updateErrorMessage(error)
                : updatesManager.revocationError() != null
                ? LocaleController.getString(R.string.NextGramRepositoryRevocationsFailed)
                : null;

        List<PluginUpdates.AvailableUpdate> updates = updatesManager.updates();
        if (!updates.isEmpty() && errorText != null) {
            items.add(StatusShadowItemFactory.item(ID_UPDATES_ERROR, errorText));
        }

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
            items.add(UpdateButtonItemFactory.item(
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
            items.add(UpdateButtonItemFactory.item(
                    ID_DOWNLOAD_ALL,
                    R.drawable.msg_download,
                    LocaleController.formatString(
                            R.string.NextGramPluginUpdatesDownloadAll,
                            PluginFormat.size(pendingBytes)
                    ),
                    null
            ));
        }

        CharSequence statusText = null;
        if (downloadingUpdates || autoUpdating) {
            if (progressCell == null) {
                progressCell = new PluginUpdatesProgressCell(getContext());
            }
            progressCell.setProgress(progressDownloaded, progressTotal);
            items.add(UItem.asCustom(progressCell, LayoutHelper.WRAP_CONTENT).setId(ID_UPDATES_PROGRESS));
        } else if (!updates.isEmpty() && pendingCount == 0) {
            statusText = LocaleController.getString(R.string.NextGramPluginUpdatesDownloadedInfo);
        } else if (updates.isEmpty()) {
            if (errorText != null) {
                statusText = errorText;
            } else if (updatesManager.index() != null) {
                statusText = LocaleController.getString(R.string.NextGramPluginNoUpdates);
            }
        }
        items.add(StatusShadowItemFactory.item(ID_UPDATES_STATUS, statusText));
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
            if (emptyView == null) {
                emptyView = new TextView(getContext());
                emptyView.setText(LocaleController.getString(R.string.NextGramPluginsEmpty) + "\n\n" + LocaleController.getString(R.string.NextGramPluginsEmptyInfo));
                emptyView.setTextSize(14);
                emptyView.setGravity(Gravity.CENTER);
                emptyView.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(26), AndroidUtilities.dp(24), AndroidUtilities.dp(26));
                ThemeBind.textColor(emptyView, Theme.key_windowBackgroundWhiteGrayText2);
            }
            items.add(UItem.asCustom(emptyView));
        } else {
            for (int i = 0; i < plugins.size(); i++) {
                InstalledPlugin plugin = plugins.get(i);
                PluginRevocationStatus revocation = runtime.revocationStatus(plugin.id());
                boolean criticalRevocation = revocation != null && revocation.critical();
                items.add(PluginItemFactory.item(
                        plugin,
                        criticalRevocation,
                        i < plugins.size() - 1,
                        this::refreshUpdater
                ));
            }
        }
        ensureSectionGap(items);

        fillAppearance(items, runtime);
        ensureSectionGap(items);

        if (fillScreens(items, runtime)) {
            ensureSectionGap(items);
        }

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

        items.add(PluginSummaryItemFactory.item(
                ID_SECURITY,
                R.drawable.outline_shield_plain_24,
                LocaleController.getString(R.string.NextGramPluginsSecurity),
                securitySummary(runtime),
                true,
                null
        ));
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
        UItem providerItem = PluginSummaryItemFactory.item(
                ID_APPEARANCE_PROVIDER,
                R.drawable.msg_palette,
                LocaleController.getString(R.string.NextGramAppearanceProvider),
                providerName,
                activeId != null,
                activeId
        );
        providerItem.setEnabled(activeId != null);
        items.add(providerItem);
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
        if (item.instanceOf(PluginItemFactory.class)) {
            PluginItemData data = (PluginItemData) item.object;
            if (data != null) {
                presentFragment(new NextGramPluginDetailsActivity(data.plugin.id()));
            }
            return;
        }
        if (item.id == ID_SECURITY) {
            presentFragment(new NextGramPluginsSecurityActivity());
            return;
        }
        if (item.id == ID_APPEARANCE_PROVIDER) {
            if (item.object instanceof String) {
                presentFragment(new NextGramPluginDetailsActivity((String) item.object));
            }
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
            updateHeader();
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
        listView.adapter.update(true);
        updatesManager.download(entry, this::updateProgress, (file, error) -> {
            downloadingUpdates = false;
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
        listView.adapter.update(true);
        updatesManager.downloadAll(entries, this::updateProgress, (files, error) -> {
            downloadingUpdates = false;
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
        listView.adapter.update(true);
        updatesManager.downloadAll(pending, this::updateProgress, (files, ignoredError) -> {
            autoUpdating = false;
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

    private static final class PluginItemData {
        final InstalledPlugin plugin;
        final boolean criticalRevocation;
        final boolean divider;
        final Runnable onChanged;

        PluginItemData(InstalledPlugin plugin, boolean criticalRevocation, boolean divider, Runnable onChanged) {
            this.plugin = plugin;
            this.criticalRevocation = criticalRevocation;
            this.divider = divider;
            this.onChanged = onChanged;
        }
    }

    public static final class PluginItemFactory extends UItem.UItemFactory<PluginCell> {

        private static final PluginItemFactory INSTANCE = new PluginItemFactory();

        static {
            UItem.UItemFactory.setup(INSTANCE);
        }

        private PluginItemFactory() {
        }

        public static UItem item(
                InstalledPlugin plugin,
                boolean criticalRevocation,
                boolean divider,
                Runnable onChanged
        ) {
            UItem item = UItem.ofFactory(PluginItemFactory.class);
            item.object = new PluginItemData(plugin, criticalRevocation, divider, onChanged);
            return item;
        }

        @Override
        public PluginCell createView(
                Context context,
                RecyclerListView listView,
                int currentAccount,
                int classGuid,
                Theme.ResourcesProvider resourcesProvider
        ) {
            return new PluginCell(context);
        }

        @Override
        public void bindView(
                View view,
                UItem item,
                boolean divider,
                UniversalAdapter adapter,
                UniversalRecyclerView listView
        ) {
            PluginItemData data = (PluginItemData) item.object;
            if (data != null) {
                ((PluginCell) view).setPlugin(data.plugin, data.divider, data.onChanged);
            }
        }

        @Override
        public boolean equals(UItem a, UItem b) {
            if (a.viewType != b.viewType) {
                return false;
            }
            PluginItemData left = a.object instanceof PluginItemData ? (PluginItemData) a.object : null;
            PluginItemData right = b.object instanceof PluginItemData ? (PluginItemData) b.object : null;
            return left != null && right != null && left.plugin.id().equals(right.plugin.id());
        }

        @Override
        public boolean contentsEquals(UItem a, UItem b) {
            if (a.viewType != b.viewType) {
                return false;
            }
            PluginItemData left = a.object instanceof PluginItemData ? (PluginItemData) a.object : null;
            PluginItemData right = b.object instanceof PluginItemData ? (PluginItemData) b.object : null;
            if (left == null || right == null) {
                return false;
            }
            InstalledPlugin lp = left.plugin;
            InstalledPlugin rp = right.plugin;
            return left.divider == right.divider
                    && left.criticalRevocation == right.criticalRevocation
                    && lp.enabled() == rp.enabled()
                    && lp.builtIn() == rp.builtIn()
                    && lp.core() == rp.core()
                    && lp.pendingRestart() == rp.pendingRestart()
                    && TextUtils.equals(lp.name(), rp.name())
                    && TextUtils.equals(lp.version(), rp.version())
                    && TextUtils.equals(lp.author(), rp.author())
                    && TextUtils.equals(lp.iconPath(), rp.iconPath());
        }
    }

    private static final class UpdateButtonCell extends TextCell {
        int itemId;

        UpdateButtonCell(Context context, Theme.ResourcesProvider resourcesProvider) {
            super(context, resourcesProvider);
        }
    }

    public static final class UpdateButtonItemFactory extends UItem.UItemFactory<UpdateButtonCell> {

        private static final UpdateButtonItemFactory INSTANCE = new UpdateButtonItemFactory();

        static {
            UItem.UItemFactory.setup(INSTANCE);
        }

        private UpdateButtonItemFactory() {
        }

        public static UItem item(int id, int iconRes, CharSequence text, CharSequence value) {
            UItem item = UItem.ofFactory(UpdateButtonItemFactory.class);
            item.id = id;
            item.iconResId = iconRes;
            item.text = text;
            item.textValue = value;
            return item;
        }

        @Override
        public UpdateButtonCell createView(
                Context context,
                RecyclerListView listView,
                int currentAccount,
                int classGuid,
                Theme.ResourcesProvider resourcesProvider
        ) {
            return new UpdateButtonCell(context, resourcesProvider);
        }

        @Override
        public void bindView(
                View view,
                UItem item,
                boolean divider,
                UniversalAdapter adapter,
                UniversalRecyclerView listView
        ) {
            UpdateButtonCell cell = (UpdateButtonCell) view;
            boolean sameItem = cell.itemId == item.id;
            if (TextUtils.isEmpty(item.textValue)) {
                cell.setTextAndIcon(item.text, item.iconResId, divider);
            } else {
                cell.setTextAndValueAndIcon(item.text, item.textValue, item.iconResId, divider);
            }
            cell.setColors(Theme.key_windowBackgroundWhiteGrayIcon, Theme.key_windowBackgroundWhiteBlackText);
            cell.setEnabled(item.enabled, sameItem);
            cell.itemId = item.id;
        }

        @Override
        public boolean equals(UItem a, UItem b) {
            return a.viewType == b.viewType && a.id == b.id;
        }

        @Override
        public boolean contentsEquals(UItem a, UItem b) {
            return a.viewType == b.viewType
                    && a.id == b.id
                    && a.enabled == b.enabled
                    && a.iconResId == b.iconResId
                    && TextUtils.equals(a.text, b.text)
                    && TextUtils.equals(a.textValue, b.textValue);
        }
    }

    public static final class StatusShadowItemFactory extends UItem.UItemFactory<TextInfoPrivacyCell> {

        private static final StatusShadowItemFactory INSTANCE = new StatusShadowItemFactory();

        static {
            UItem.UItemFactory.setup(INSTANCE);
        }

        private StatusShadowItemFactory() {
        }

        public static UItem item(int id, CharSequence text) {
            UItem item = UItem.ofFactory(StatusShadowItemFactory.class);
            item.id = id;
            item.text = text;
            return item;
        }

        @Override
        public TextInfoPrivacyCell createView(
                Context context,
                RecyclerListView listView,
                int currentAccount,
                int classGuid,
                Theme.ResourcesProvider resourcesProvider
        ) {
            return new TextInfoPrivacyCell(context, resourcesProvider);
        }

        @Override
        public void bindView(
                View view,
                UItem item,
                boolean divider,
                UniversalAdapter adapter,
                UniversalRecyclerView listView
        ) {
            TextInfoPrivacyCell cell = (TextInfoPrivacyCell) view;
            if (TextUtils.isEmpty(item.text)) {
                cell.setFixedSize(12);
                cell.setText("");
            } else {
                cell.setFixedSize(0);
                cell.setText(item.text);
            }
            cell.setTextGravity(Gravity.START);
            cell.getTextView().setMinWidth(0);
            cell.getTextView().setMaxWidth(AndroidUtilities.displaySize.x);
            cell.getTextView().setPadding(0, AndroidUtilities.dp(10), 0, AndroidUtilities.dp(17));
            cell.setBackground(null);
        }

        @Override
        public boolean isShadow() {
            return true;
        }

        @Override
        public boolean isClickable() {
            return false;
        }

        @Override
        public boolean equals(UItem a, UItem b) {
            return a.viewType == b.viewType && a.id == b.id;
        }

        @Override
        public boolean contentsEquals(UItem a, UItem b) {
            return a.viewType == b.viewType
                    && a.id == b.id
                    && TextUtils.equals(a.text, b.text);
        }
    }

    public static final class PluginSummaryItemFactory extends UItem.UItemFactory<PluginSummaryCell> {

        private static final PluginSummaryItemFactory INSTANCE = new PluginSummaryItemFactory();

        static {
            UItem.UItemFactory.setup(INSTANCE);
        }

        private PluginSummaryItemFactory() {
        }

        public static UItem item(
                int id,
                int iconRes,
                CharSequence title,
                CharSequence summary,
                boolean chevron,
                Object target
        ) {
            UItem item = UItem.ofFactory(PluginSummaryItemFactory.class);
            item.id = id;
            item.iconResId = iconRes;
            item.text = title;
            item.subtext = summary;
            item.accent = chevron;
            item.object = target;
            return item;
        }

        @Override
        public PluginSummaryCell createView(
                Context context,
                RecyclerListView listView,
                int currentAccount,
                int classGuid,
                Theme.ResourcesProvider resourcesProvider
        ) {
            return new PluginSummaryCell(context);
        }

        @Override
        public void bindView(
                View view,
                UItem item,
                boolean divider,
                UniversalAdapter adapter,
                UniversalRecyclerView listView
        ) {
            PluginSummaryCell cell = (PluginSummaryCell) view;
            cell.setContent(item.iconResId, item.text, item.subtext);
            cell.setChevronVisible(item.accent);
        }

        @Override
        public boolean equals(UItem a, UItem b) {
            return a.viewType == b.viewType && a.id == b.id;
        }

        @Override
        public boolean contentsEquals(UItem a, UItem b) {
            return a.viewType == b.viewType
                    && a.id == b.id
                    && a.enabled == b.enabled
                    && a.iconResId == b.iconResId
                    && a.accent == b.accent
                    && TextUtils.equals(a.text, b.text)
                    && TextUtils.equals(a.subtext, b.subtext)
                    && Objects.equals(a.object, b.object);
        }
    }
}

package dev.nextgram.plugin.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.Switch;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginConsentPolicy;
import dev.nextgram.plugin.host.PluginManifest;
import dev.nextgram.plugin.host.PluginPermissionDiff;
import dev.nextgram.plugin.host.PluginPermissionMode;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.v1.PluginKind;

public class NextGramPluginInstallActivity extends UniversalFragment {

    private static final int ID_INSTALL = 1;
    private static final int ID_RETRY = 2;
    private static final int ID_CONFIRM_CRITICAL = 3;
    private static final int ID_META_BASE = 1000;

    private final File file;
    private final Set<String> grants = new LinkedHashSet<>();
    private VerifiedPackage verified;
    private InstalledPlugin existing;
    private PluginPermissionDiff permissionDiff;
    private List<String> criticalRequired = Collections.emptyList();
    private boolean criticalConfirmed;
    private Exception error;
    private boolean loading = true;
    private boolean installing;
    private View headerRow;

    public NextGramPluginInstallActivity(File file) {
        this.file = file;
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
        loadPreview();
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
        return LocaleController.getString(existing != null
                ? R.string.NextGramPluginUpdateTitle
                : R.string.NextGramPluginInstallTitle);
    }

    private void loadPreview() {
        if (file == null) {
            error = new IllegalArgumentException("No package selected");
            loading = false;
            refresh();
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            error = new IllegalStateException("Plugin runtime is not available");
            loading = false;
            refresh();
            return;
        }
        new Thread(() -> {
            VerifiedPackage preview = null;
            Exception failure = null;
            try {
                preview = runtime.preview(file);
            } catch (Exception e) {
                failure = e;
            }
            final VerifiedPackage result = preview;
            final Exception failureResult = failure;
            AndroidUtilities.runOnUIThread(() -> {
                verified = result;
                error = failureResult;
                loading = false;
                if (verified != null) {
                    PluginManifest manifest = verified.manifest();
                    existing = runtime.registry().get(manifest.id());
                    permissionDiff = existing != null
                            ? PluginPermissionDiff.between(existing, manifest)
                            : null;
                    applyDefaultGrants(manifest);
                    refreshCriticalRequired();
                    headerRow = buildHeader();
                }
                if (simpleActionBar != null) {
                    simpleActionBar.setTitle(getTitle());
                }
                refresh();
            });
        }, "ngp-preview").start();
    }

    private void applyDefaultGrants(PluginManifest manifest) {
        grants.clear();
        PluginPermissionMode mode = permissionMode();
        for (String permission : manifest.permissions()) {
            if (existing != null && existing.granted().contains(permission)) {
                grants.add(permission);
            } else if (mode.autoGrants(permission)) {
                grants.add(permission);
            }
        }
    }

    private void refreshCriticalRequired() {
        if (verified == null) {
            criticalRequired = Collections.emptyList();
            return;
        }
        Set<String> alreadyGranted = existing != null
                ? existing.granted()
                : Collections.emptySet();
        criticalRequired = PluginConsentPolicy.sortedForDisplay(PluginConsentPolicy.explicitConfirmationRequired(
                verified.manifest().permissions(),
                alreadyGranted,
                permissionMode()
        ));
        if (criticalRequired.isEmpty()) {
            criticalConfirmed = false;
        }
    }

    private PluginPermissionMode permissionMode() {
        PluginRuntime runtime = PluginRuntime.peek();
        return runtime != null ? runtime.permissionMode() : PluginPermissionMode.AUTO;
    }

    private boolean criticalGateSatisfied() {
        return criticalRequired.isEmpty() || criticalConfirmed;
    }

    private View buildHeader() {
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
        PluginManifest manifest = verified.manifest();
        String subtitle = LocaleController.formatString(R.string.NextGramPluginsVersion, manifest.version());
        if (!manifest.authorName().isEmpty()) {
            subtitle += " · " + manifest.authorName();
        }
        header.setPreview(manifest.id(), manifest.name(), subtitle, verified.icon());
        card.addView(header, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return row;
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (loading) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallLoading)));
            return;
        }
        if (error != null) {
            items.add(UItem.asShadow(errorMessage(error)));
            items.add(UItem.asButton(ID_RETRY, LocaleController.getString(R.string.NextGramPluginsInstallFromFile)));
            return;
        }
        if (verified == null) {
            return;
        }
        PluginManifest manifest = verified.manifest();
        if (headerRow != null) {
            items.add(UItem.asCustomShadow(headerRow, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginInstallPackage)));
        items.add(UItem.asSettingsCell(ID_META_BASE + 1, LocaleController.getString(R.string.NextGramPluginInstallVersion), manifest.version()));
        items.add(UItem.asSettingsCell(ID_META_BASE + 2, LocaleController.getString(R.string.NextGramPluginInstallAuthor), manifest.authorName()));
        items.add(UItem.asSettingsCell(ID_META_BASE + 3, LocaleController.getString(R.string.NextGramPluginsKind),
                kindName(manifest.kind())));
        items.add(UItem.asSettingsCell(ID_META_BASE + 4, LocaleController.getString(R.string.NextGramPluginInstallApi), String.valueOf(manifest.api())));
        items.add(UItem.asSettingsCell(ID_META_BASE + 5, LocaleController.getString(R.string.NextGramPluginInstallSize), formatSize(verified.size())));
        items.add(UItem.asSettingsCell(ID_META_BASE + 6, LocaleController.getString(R.string.NextGramPluginInstallHash), shortHash(verified.sha256())));
        items.add(UItem.asSettingsCell(ID_META_BASE + 7, LocaleController.getString(R.string.NextGramPluginsFingerprint),
                verified.unsigned()
                        ? LocaleController.getString(R.string.NextGramPluginsUnsigned)
                        : shortHash(verified.fingerprint())));
        if (existing != null) {
            items.add(UItem.asSettingsCell(ID_META_BASE + 8, LocaleController.getString(R.string.NextGramPluginInstallInstalledVersion),
                    existing.version() + " (" + existing.versionCode() + ")"));
        }
        items.add(UItem.asShadow(manifest.description()));

        String changelog = changelog();
        if (existing != null && !changelog.isEmpty()) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginUpdateChangelog)));
            items.add(UItem.asShadow(changelog));
        }

        List<String> permissions = manifest.permissions();
        boolean permissionsMissing = false;
        if (existing != null && permissionDiff != null) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginUpdatePermissions)));
            if (!permissionDiff.hasChanges()) {
                items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginUpdatePermissionsNone)));
            }
            if (!permissionDiff.added().isEmpty()) {
                items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginUpdatePermissionsAdded)));
                addPermissionCells(items, permissionDiff.added());
            }
            if (!permissionDiff.removed().isEmpty()) {
                items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginUpdatePermissionsRemoved)));
                items.add(UItem.asShadow(permissionNames(permissionDiff.removed())));
            }
            if (!permissionDiff.unchanged().isEmpty()) {
                items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginUpdatePermissionsUnchanged)));
                addPermissionCells(items, permissionDiff.unchanged());
            }
            permissionsMissing = hasMissingGrants(permissions);
        } else if (!permissions.isEmpty()) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginInstallPermissions)));
            addPermissionCells(items, permissions);
            permissionsMissing = hasMissingGrants(permissions);
        }

        if (!criticalRequired.isEmpty()) {
            addCriticalConsent(items, !permissionsMissing);
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginInstallTrustTitle)));
        if (manifest.kind().isTrustedCode()) {
            items.add(UItem.asShadow(LocaleController.getString(
                    manifest.kind() == PluginKind.HYBRID
                            ? R.string.NextGramPluginInstallHybridTrust
                            : R.string.NextGramPluginInstallTrust)));
        } else {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallSandbox)));
        }
        if (verified.unsigned()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallUnsigned)));
        }

        if (installing) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallLoading)));
            return;
        }
        if (permissionsMissing) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallPermissionsRequired)));
        } else if (!criticalGateSatisfied()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginConsentCriticalRequired)));
        }
        UItem installItem = UItem.asButton(
                ID_INSTALL,
                existing != null ? R.drawable.msg_check_s : R.drawable.msg_add,
                LocaleController.getString(existing != null ? R.string.NextGramPluginUpdateButton : R.string.NextGramPluginInstallButton)
        );
        boolean enabled = !permissionsMissing && criticalGateSatisfied();
        installItem.setEnabled(enabled);
        if (enabled) {
            installItem.accent();
        }
        items.add(installItem);
    }

    private void addCriticalConsent(ArrayList<UItem> items, boolean permissionsReady) {
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginConsentCriticalTitle)));
        items.add(UItem.asShadow(LocaleController.formatString(
                existing != null
                        ? R.string.NextGramPluginConsentCriticalUpdateInfo
                        : R.string.NextGramPluginConsentCriticalInfo,
                permissionNames(criticalRequired)
        )));
        UItem confirmItem = NextGramSwitchItemFactory.item(
                ID_CONFIRM_CRITICAL,
                LocaleController.getString(R.string.NextGramPluginConsentCriticalCheck)
        ).setChecked(criticalConfirmed && permissionsReady);
        confirmItem.setEnabled(permissionsReady && !installing);
        items.add(confirmItem);
    }

    private void addPermissionCells(ArrayList<UItem> items, List<String> permissions) {
        for (String permission : permissions) {
            items.add(PluginPermissionItemFactory.item(
                    permission,
                    grants.contains(permission),
                    !installing,
                    (view, checked) -> {
                        if (checked) {
                            grants.add(permission);
                        } else {
                            grants.remove(permission);
                        }
                        if (verified != null && hasMissingGrants(verified.manifest().permissions())) {
                            criticalConfirmed = false;
                        }
                        refresh();
                    }
            ));
        }
    }

    private boolean hasMissingGrants(List<String> permissions) {
        for (String permission : permissions) {
            if (!grants.contains(permission)) {
                return true;
            }
        }
        return false;
    }

    private static String permissionNames(List<String> permissions) {
        StringBuilder builder = new StringBuilder();
        for (String permission : permissions) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(LocaleController.getString(PluginPermissionUi.titleRes(permission)));
        }
        return builder.toString();
    }

    private String changelog() {
        byte[] bytes = verified != null ? verified.changelog() : null;
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8).trim();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (file != null && file.getName().startsWith("nextgram-")) {
            file.delete();
        }
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_RETRY) {
            finishFragment();
            return;
        }
        if (item.id == ID_CONFIRM_CRITICAL) {
            if (verified == null || installing || hasMissingGrants(verified.manifest().permissions())) {
                return;
            }
            criticalConfirmed = !criticalConfirmed;
            refresh();
            return;
        }
        if (item.id == ID_INSTALL && verified != null && !installing) {
            if (!criticalGateSatisfied()) {
                return;
            }
            if (!criticalRequired.isEmpty()) {
                showCriticalConfirmation();
            } else {
                install();
            }
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void showCriticalConfirmation() {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginConsentCriticalAlertTitle));
        builder.setMessage(LocaleController.formatString(
                R.string.NextGramPluginConsentCriticalAlertMessage,
                permissionNames(criticalRequired)
        ));
        builder.setPositiveButton(
                LocaleController.getString(existing != null
                        ? R.string.NextGramPluginConsentCriticalAlertUpdate
                        : R.string.NextGramPluginConsentCriticalAlertInstall),
                (dialog, which) -> install()
        );
        builder.setNegativeButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }

    private void install() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || !criticalGateSatisfied()) {
            return;
        }
        installing = true;
        refresh();
        final VerifiedPackage packageToInstall = verified;
        final Set<String> granted = new LinkedHashSet<>(grants);
        final boolean update = existing != null;
        new Thread(() -> {
            Exception failure = null;
            try {
                runtime.install(packageToInstall, granted, "file");
            } catch (Exception e) {
                failure = e;
            }
            final Exception result = failure;
            AndroidUtilities.runOnUIThread(() -> {
                if (result != null) {
                    installing = false;
                    refresh();
                    showError(result);
                    return;
                }
                installing = false;
                Toast.makeText(getContext(),
                        LocaleController.getString(update ? R.string.NextGramPluginInstallDoneUpdate : R.string.NextGramPluginInstallDone),
                        Toast.LENGTH_LONG).show();
                if (file != null) {
                    file.delete();
                }
                finishFragment();
            });
        }, "ngp-install").start();
    }

    private void showError(Exception exception) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginInstallFailed));
        builder.setMessage(errorMessage(exception));
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }

    private static String errorMessage(Exception exception) {
        if (exception instanceof dev.nextgram.plugin.host.PluginFormatException) {
            dev.nextgram.plugin.host.PluginFormatException formatException =
                    (dev.nextgram.plugin.host.PluginFormatException) exception;
            return formatException.code() + ": " + exception.getMessage();
        }
        return exception.getMessage() != null ? exception.getMessage() : exception.getClass().getSimpleName();
    }

    private String kindName(PluginKind kind) {
        if (kind == PluginKind.SCRIPT) {
            return LocaleController.getString(R.string.NextGramPluginsKindScript);
        }
        if (kind == PluginKind.HYBRID) {
            return LocaleController.getString(R.string.NextGramPluginsKindHybrid);
        }
        return LocaleController.getString(R.string.NextGramPluginsKindCode);
    }

    private static String formatSize(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f));
        }
        if (bytes >= 1024L) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024f);
        }
        return bytes + " B";
    }

    private static String shortHash(String hash) {
        if (hash == null || hash.length() <= 16) {
            return hash != null ? hash : "";
        }
        return hash.substring(0, 16) + "…";
    }

    private static final class PermissionItemData {
        final String permission;
        final boolean checked;
        final boolean enabled;
        final Switch.OnCheckedChangeListener listener;

        PermissionItemData(String permission, boolean checked, boolean enabled, Switch.OnCheckedChangeListener listener) {
            this.permission = permission;
            this.checked = checked;
            this.enabled = enabled;
            this.listener = listener;
        }
    }

    public static final class PluginPermissionItemFactory extends UItem.UItemFactory<PluginPermissionCell> {

        private static final PluginPermissionItemFactory INSTANCE = new PluginPermissionItemFactory();

        static {
            UItem.UItemFactory.setup(INSTANCE);
        }

        private PluginPermissionItemFactory() {
        }

        static UItem item(String permission, boolean checked, boolean enabled, Switch.OnCheckedChangeListener listener) {
            UItem item = UItem.ofFactory(PluginPermissionItemFactory.class);
            item.text = permission;
            item.checked = checked;
            item.enabled = enabled;
            item.object = new PermissionItemData(permission, checked, enabled, listener);
            return item;
        }

        @Override
        public PluginPermissionCell createView(
                Context context,
                RecyclerListView listView,
                int currentAccount,
                int classGuid,
                Theme.ResourcesProvider resourcesProvider
        ) {
            return new PluginPermissionCell(context);
        }

        @Override
        public void bindView(
                View view,
                UItem item,
                boolean divider,
                UniversalAdapter adapter,
                UniversalRecyclerView listView
        ) {
            PermissionItemData data = (PermissionItemData) item.object;
            if (data == null) {
                return;
            }
            PluginPermissionCell cell = (PluginPermissionCell) view;
            boolean samePermission = cell.isSamePermission(data.permission);
            cell.set(data.permission, data.checked, samePermission, data.listener);
            cell.setClickable(data.enabled);
            cell.getSwitch().setEnabled(data.enabled);
        }

        @Override
        public boolean isClickable() {
            return false;
        }

        @Override
        public boolean equals(UItem a, UItem b) {
            return a.viewType == b.viewType && TextUtils.equals(a.text, b.text);
        }

        @Override
        public boolean contentsEquals(UItem a, UItem b) {
            return a.viewType == b.viewType
                    && TextUtils.equals(a.text, b.text)
                    && a.checked == b.checked
                    && a.enabled == b.enabled;
        }
    }
}

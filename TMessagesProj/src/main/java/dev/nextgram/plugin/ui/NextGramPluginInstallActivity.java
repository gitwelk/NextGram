package dev.nextgram.plugin.ui;

import android.content.Context;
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
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginManifest;
import dev.nextgram.plugin.host.PluginPermissionDiff;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.theme.MappedTheme;
import dev.nextgram.plugin.theme.PluginTheme;
import dev.nextgram.plugin.theme.PluginThemeRuntime;
import dev.nextgram.plugin.theme.ThemeMapper;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginKind;

public class NextGramPluginInstallActivity extends UniversalFragment {

    private static final int ID_INSTALL = 1;
    private static final int ID_RETRY = 2;
    private static final int ID_THEME_PREVIEW = 3;
    private static final int ID_META_BASE = 1000;

    private final File file;
    private final Set<String> grants = new LinkedHashSet<>();
    private VerifiedPackage verified;
    private InstalledPlugin existing;
    private PluginPermissionDiff permissionDiff;
    private PluginTheme theme;
    private MappedTheme themePreview;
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
            PluginTheme loadedTheme = null;
            MappedTheme mapped = null;
            try {
                preview = runtime.preview(file);
                if (preview != null && preview.manifest().kind() == PluginKind.THEME) {
                    loadedTheme = runtime.themeRuntime().readPackageTheme(preview);
                    mapped = ThemeMapper.map(loadedTheme);
                }
            } catch (Exception e) {
                failure = e;
            }
            final VerifiedPackage result = preview;
            final Exception failureResult = failure;
            final PluginTheme themeResult = loadedTheme;
            final MappedTheme mappedResult = mapped;
            AndroidUtilities.runOnUIThread(() -> {
                verified = result;
                error = failureResult;
                theme = themeResult;
                themePreview = mappedResult;
                loading = false;
                if (verified != null) {
                    PluginManifest manifest = verified.manifest();
                    existing = runtime.registry().get(manifest.id());
                    permissionDiff = existing != null
                            ? PluginPermissionDiff.between(existing, manifest)
                            : null;
                    applyDefaultGrants(manifest);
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
        for (String permission : manifest.permissions()) {
            if (existing != null) {
                if (existing.granted().contains(permission)) {
                    grants.add(permission);
                }
            } else if (Permissions.isDefaultGranted(permission)) {
                grants.add(permission);
            }
        }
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
            listView.adapter.update(false);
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

        if (manifest.kind() == PluginKind.SCRIPT) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginInstallReview)));
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallUnsupported)));
            return;
        }
        if (manifest.kind() == PluginKind.THEME) {
            fillThemeItems(items, manifest);
            return;
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginInstallTrustTitle)));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallTrust)));
        if (verified.unsigned()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallUnsigned)));
        }

        if (installing) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallLoading)));
            return;
        }
        if (permissionsMissing) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallPermissionsRequired)));
        }
        UItem installItem = UItem.asButton(
                ID_INSTALL,
                existing != null ? R.drawable.msg_check_s : R.drawable.msg_add,
                LocaleController.getString(existing != null ? R.string.NextGramPluginUpdateButton : R.string.NextGramPluginInstallButton)
        );
        installItem.setEnabled(!permissionsMissing);
        if (!permissionsMissing) {
            installItem.accent();
        }
        items.add(installItem);
    }

    private void fillThemeItems(ArrayList<UItem> items, PluginManifest manifest) {
        PluginRuntime runtime = PluginRuntime.peek();
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramThemeMetadata)));
        if (theme == null || themePreview == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramThemeApplyFailed)));
            return;
        }
        items.add(UItem.asSettingsCell(ID_META_BASE + 20, LocaleController.getString(R.string.NextGramThemeBase),
                theme.base().value()));
        items.add(UItem.asSettingsCell(ID_META_BASE + 21, LocaleController.getString(R.string.NextGramThemeColors),
                LocaleController.formatString(R.string.NextGramThemeColorsCount, theme.colors().size())));
        items.add(UItem.asCustom(new ThemePreviewView(getContext(), themePreview), LayoutHelper.WRAP_CONTENT));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramThemePreviewInfo)));

        if (!themePreview.warnings().isEmpty()) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramThemeWarnings)));
            int count = Math.min(themePreview.warnings().size(), 6);
            for (int i = 0; i < count; i++) {
                items.add(UItem.asShadow(themePreview.warnings().get(i)));
            }
        }
        boolean safeMode = runtime != null && runtime.isSafeMode();
        if (safeMode) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramThemeSafeMode)));
        }
        if (installing) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginInstallLoading)));
            return;
        }
        boolean previewing = runtime != null
                && manifest.id().equals(runtime.themeRuntime().previewPluginId());
        UItem preview = UItem.asButton(
                ID_THEME_PREVIEW,
                R.drawable.msg_theme,
                LocaleController.getString(previewing
                        ? R.string.NextGramThemeStopPreview
                        : R.string.NextGramThemePreview)
        );
        preview.setEnabled(!safeMode);
        items.add(preview);

        UItem install = UItem.asButton(
                ID_INSTALL,
                existing != null ? R.drawable.msg_check_s : R.drawable.msg_palette,
                LocaleController.getString(existing != null
                        ? R.string.NextGramPluginUpdateButton
                        : R.string.NextGramThemeInstallButton)
        );
        install.setEnabled(!safeMode);
        if (!safeMode) {
            install.accent();
        }
        items.add(install);
    }

    private void toggleThemePreview() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || theme == null) {
            return;
        }
        PluginThemeRuntime themeRuntime = runtime.themeRuntime();
        if (themeRuntime.previewPluginId() != null) {
            themeRuntime.stopPreview();
            refresh();
            return;
        }
        if (runtime.isSafeMode()) {
            Toast.makeText(getContext(), R.string.NextGramThemeSafeMode, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            themeRuntime.startPreview(theme);
            refresh();
        } catch (Exception exception) {
            showError(exception);
        }
    }

    private void addPermissionCells(ArrayList<UItem> items, List<String> permissions) {
        for (String permission : permissions) {
            PluginPermissionCell cell = new PluginPermissionCell(getContext());
            cell.set(permission, grants.contains(permission), false, (view, checked) -> {
                if (checked) {
                    grants.add(permission);
                } else {
                    grants.remove(permission);
                }
                refresh();
            });
            items.add(UItem.asCustom(cell, LayoutHelper.WRAP_CONTENT));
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
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            runtime.themeRuntime().stopPreview();
        }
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
        if (item.id == ID_THEME_PREVIEW) {
            toggleThemePreview();
            return;
        }
        if (item.id == ID_INSTALL && verified != null && !installing) {
            install();
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void install() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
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
                PluginManifest manifest = packageToInstall.manifest();
                if (manifest.kind() == PluginKind.THEME) {
                    runtime.themeRuntime().apply(manifest.id(), (success, error) -> {
                        installing = false;
                        if (file != null) {
                            file.delete();
                        }
                        if (!success) {
                            refresh();
                            showThemeApplyError(error);
                            return;
                        }
                        Toast.makeText(getContext(),
                                LocaleController.getString(R.string.NextGramThemeApplied),
                                Toast.LENGTH_LONG).show();
                        finishFragment();
                    });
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

    private void showThemeApplyError(String message) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramThemeApplyFailed));
        builder.setMessage(message != null ? message : LocaleController.getString(R.string.NextGramThemeApplyFailed));
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramPluginsCancel), (dialog, which) -> finishFragment());
        showDialog(builder.create());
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
        if (kind == PluginKind.THEME) {
            return LocaleController.getString(R.string.NextGramPluginsKindTheme);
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
}

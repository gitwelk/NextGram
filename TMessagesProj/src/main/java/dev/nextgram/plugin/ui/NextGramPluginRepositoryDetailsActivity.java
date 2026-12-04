package dev.nextgram.plugin.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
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

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.repository.PluginUpdateChecker;
import dev.nextgram.plugin.repository.RepositoryArtifactDownloader;
import dev.nextgram.plugin.repository.RepositoryEntry;
import dev.nextgram.plugin.repository.RepositoryIconLoader;
import dev.nextgram.plugin.repository.RepositoryRelease;

public class NextGramPluginRepositoryDetailsActivity extends UniversalFragment {

    private static final int ID_VERIFIED = 1;
    private static final int ID_VERSION = 2;
    private static final int ID_AUTHOR = 3;
    private static final int ID_SIZE = 4;
    private static final int ID_LICENSE = 5;
    private static final int ID_SOURCE = 6;
    private static final int ID_FINGERPRINT = 7;
    private static final int ID_INSTALL = 8;

    private final RepositoryEntry entry;
    private final boolean verifiedIndex;
    private RepositoryIconLoader iconLoader;
    private boolean downloading;
    private boolean destroyed;
    private RepositoryDownloadCell downloadCell;

    public NextGramPluginRepositoryDetailsActivity(RepositoryEntry entry, boolean verifiedIndex) {
        this.entry = entry;
        this.verifiedIndex = verifiedIndex;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        iconLoader = new RepositoryIconLoader(context.getCacheDir());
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
        return entry.name();
    }

    @Override
    public void onFragmentDestroy() {
        destroyed = true;
        super.onFragmentDestroy();
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        RepositoryRelease release = entry.latest();
        PluginRuntime runtime = PluginRuntime.peek();
        InstalledPlugin installed = runtime != null ? runtime.registry().get(entry.id()) : null;
        boolean update = installed != null && runtime != null
                && PluginUpdateChecker.check(entry, installed, runtime.hostVersion()).available();
        items.add(UItem.asCustomShadow(buildHeader(release), LayoutHelper.WRAP_CONTENT));
        items.add(UItem.asShadow(entry.summary()));

        if (!verifiedIndex) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryUnsigned)));
        } else if (release.verified()) {
            items.add(UItem.asSettingsCell(
                    ID_VERIFIED,
                    R.drawable.msg_check_s,
                    LocaleController.getString(R.string.NextGramRepositoryVerified)
            ));
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginInstallPackage)));
        items.add(UItem.asSettingsCell(ID_VERSION, LocaleController.getString(R.string.NextGramPluginInstallVersion), release.version()));
        if (installed != null) {
            items.add(UItem.asSettingsCell(ID_VERSION + 100,
                    LocaleController.getString(R.string.NextGramPluginInstallInstalledVersion),
                    installed.version() + " (" + installed.versionCode() + ")"));
        }
        items.add(UItem.asSettingsCell(ID_AUTHOR, LocaleController.getString(R.string.NextGramPluginInstallAuthor), authors()));
        items.add(UItem.asSettingsCell(ID_SIZE, LocaleController.getString(R.string.NextGramPluginInstallSize), PluginFormat.size(release.size())));
        items.add(UItem.asSettingsCell(ID_LICENSE, LocaleController.getString(R.string.NextGramRepositoryLicense), entry.license()));

        RepositoryInfoCell sourceCell = new RepositoryInfoCell(getContext());
        sourceCell.setInfo(
                LocaleController.getString(R.string.NextGramRepositorySource),
                entry.source(),
                false,
                2,
                true
        );
        items.add(UItem.asCustom(sourceCell, LayoutHelper.WRAP_CONTENT).setId(ID_SOURCE));

        RepositoryInfoCell fingerprintCell = new RepositoryInfoCell(getContext());
        fingerprintCell.setInfo(
                LocaleController.getString(R.string.NextGramRepositoryFingerprint),
                fingerprint(release.signatureFingerprint()),
                true,
                4,
                false
        );
        items.add(UItem.asCustom(fingerprintCell, LayoutHelper.WRAP_CONTENT).setId(ID_FINGERPRINT));

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginInstallPermissions)));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryPermissionsNote)));

        if (downloading) {
            if (downloadCell == null) {
                downloadCell = new RepositoryDownloadCell(getContext());
            }
            items.add(UItem.asCustom(downloadCell, LayoutHelper.WRAP_CONTENT));
            return;
        }
        items.add(UItem.asButton(
                ID_INSTALL,
                R.drawable.msg_download,
                LocaleController.getString(update
                        ? R.string.NextGramPluginUpdateButton
                        : R.string.NextGramRepositoryInstall)
        ).accent());
    }

    private FrameLayout buildHeader(RepositoryRelease release) {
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
        String subtitleValue = release.version();
        if (!entry.authors().isEmpty()) {
            subtitleValue += " · " + entry.authors().get(0).name();
        }
        final String subtitle = subtitleValue;
        header.setInitial(entry.id(), entry.name(), subtitle, RepositoryColors.accent(entry.accent()));
        String requestedUrl = entry.iconUrl();
        if (iconLoader != null && requestedUrl != null && !requestedUrl.isEmpty()) {
            iconLoader.load(requestedUrl, bytes -> {
                if (!destroyed && bytes != null) {
                    header.setPreview(entry.id(), entry.name(), subtitle, bytes);
                }
            });
        }
        card.addView(header, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return row;
    }

    private String authors() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < entry.authors().size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(entry.authors().get(i).name());
        }
        return builder.toString();
    }

    private static String fingerprint(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < value.length(); i += 16) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(value, i, Math.min(value.length(), i + 16));
        }
        return builder.toString();
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_SOURCE) {
            Browser.openUrl(getParentActivity(), entry.source());
            return;
        }
        if (item.id == ID_FINGERPRINT) {
            AndroidUtilities.addToClipboard(entry.latest().signatureFingerprint());
            Toast.makeText(getContext(),
                    LocaleController.getString(R.string.NextGramPluginsFingerprintCopied),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (item.id == ID_INSTALL && !downloading) {
            downloadAndInstall();
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void downloadAndInstall() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        downloading = true;
        downloadCell = new RepositoryDownloadCell(getContext());
        refresh();
        final RepositoryRelease release = entry.latest();
        new Thread(() -> {
            File file = null;
            Exception failure = null;
            final int[] lastPercent = { -1 };
            try {
                File directory = new File(runtime.appContext().getCacheDir(), "nextgram-repository");
                File target = new File(directory,
                        "nextgram-repository-" + entry.id() + "-" + release.versionCode() + ".ngp");
                file = new RepositoryArtifactDownloader().download(
                        release.downloadUrl(),
                        target,
                        release.size(),
                        release.sha256(),
                        (downloaded, total) -> {
                            if (total <= 0) {
                                return;
                            }
                            int percent = (int) Math.min(100, downloaded * 100 / total);
                            if (percent == lastPercent[0]) {
                                return;
                            }
                            lastPercent[0] = percent;
                            AndroidUtilities.runOnUIThread(() -> {
                                if (!destroyed && downloadCell != null) {
                                    downloadCell.setProgress(percent / 100f);
                                }
                            });
                        }
                );
            } catch (Exception error) {
                failure = error;
            }
            final File result = file;
            final Exception failureResult = failure;
            AndroidUtilities.runOnUIThread(() -> {
                downloading = false;
                if (destroyed) {
                    if (result != null) {
                        result.delete();
                    }
                    return;
                }
                if (failureResult != null) {
                    downloadCell = null;
                    refresh();
                    showError(failureResult);
                    return;
                }
                downloadCell = null;
                presentFragment(new NextGramPluginInstallActivity(result));
            });
        }, "ngp-repository-download").start();
    }

    private void showError(Exception exception) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramRepositoryDownloadFailed));
        builder.setMessage(exception.getMessage() != null
                ? exception.getMessage()
                : exception.getClass().getSimpleName());
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }
}

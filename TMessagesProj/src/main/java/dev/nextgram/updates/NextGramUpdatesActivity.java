package dev.nextgram.updates;

import android.content.Context;
import android.view.View;
import android.widget.Toast;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.io.File;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;

public class NextGramUpdatesActivity extends UniversalFragment {

    private static final int ID_CHECK = 1;
    private static final int ID_AVAILABLE = 2;
    private static final int ID_AUTO_CHECK = 3;
    private static final int ID_AUTO_DOWNLOAD = 4;

    private NextGramUpdates manager;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        manager = NextGramUpdates.get(context);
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
        return LocaleController.getString(R.string.NextGramUpdatesTitle);
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (manager == null) {
            return;
        }
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramUpdatesTitle)));

        boolean checking = manager.isChecking();
        UItem checkItem = UItem.asButton(
                ID_CHECK,
                R.drawable.next_updates,
                LocaleController.getString(checking
                        ? R.string.NextGramUpdatesChecking
                        : R.string.NextGramUpdatesCheck),
                checking ? "" : "v" + manager.currentVersion()
        );
        checkItem.setEnabled(!checking);
        items.add(checkItem);

        NextGramUpdateInfo available = manager.availableUpdate();
        if (available != null) {
            File ready = manager.downloadedApk(available);
            boolean isReady = ready != null;
            items.add(UItem.asButton(
                    ID_AVAILABLE,
                    isReady ? R.drawable.msg_check_s : R.drawable.msg_download,
                    LocaleController.formatString(
                            isReady ? R.string.NextGramUpdatesReadyRow : R.string.NextGramUpdatesAvailableRow,
                            available.version()
                    )
            ));
        }

        items.add(UItem.asShadow(statusSummary()));

        items.add(IconSwitchItemFactory.item(
                ID_AUTO_CHECK,
                R.drawable.next_auto_check,
                LocaleController.getString(R.string.NextGramUpdatesAutoCheck),
                manager.isAutoCheckEnabled()
        ));
        items.add(IconSwitchItemFactory.item(
                ID_AUTO_DOWNLOAD,
                R.drawable.next_auto_download,
                LocaleController.getString(R.string.NextGramUpdatesAutoDownload),
                manager.isAutoDownloadEnabled()
        ));
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramUpdatesAutoInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (manager == null) {
            return;
        }
        if (item.id == ID_CHECK) {
            startCheck();
            return;
        }
        if (item.id == ID_AVAILABLE) {
            NextGramUpdateInfo available = manager.availableUpdate();
            if (available != null && getParentActivity() != null) {
                NextGramUpdateDialog.show(getParentActivity(), available, getResourceProvider(), this::refresh);
            }
            return;
        }
        if (item.id == ID_AUTO_CHECK) {
            boolean enabled = !manager.isAutoCheckEnabled();
            manager.setAutoCheckEnabled(enabled);
            if (view instanceof TextCell) {
                ((TextCell) view).setChecked(enabled);
            }
            item.checked = enabled;
            return;
        }
        if (item.id == ID_AUTO_DOWNLOAD) {
            boolean enabled = !manager.isAutoDownloadEnabled();
            manager.setAutoDownloadEnabled(enabled);
            if (view instanceof TextCell) {
                ((TextCell) view).setChecked(enabled);
            }
            item.checked = enabled;
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void startCheck() {
        manager.check(true, (status, info, error) -> {
            if (getContext() == null) {
                return;
            }
            refresh();
            if (status == NextGramUpdates.CheckStatus.UPDATE_AVAILABLE && info != null) {
                if (getParentActivity() != null) {
                    NextGramUpdateDialog.show(getParentActivity(), info, getResourceProvider(), this::refresh);
                }
            } else if (status == NextGramUpdates.CheckStatus.UP_TO_DATE) {
                Toast.makeText(
                        getContext(),
                        LocaleController.formatString(R.string.NextGramUpdatesUpToDate, manager.currentVersion()),
                        Toast.LENGTH_SHORT
                ).show();
            } else if (status == NextGramUpdates.CheckStatus.NO_RELEASES) {
                Toast.makeText(
                        getContext(),
                        LocaleController.getString(R.string.NextGramUpdatesNoReleases),
                        Toast.LENGTH_SHORT
                ).show();
            } else if (status == NextGramUpdates.CheckStatus.ERROR && error != null) {
                String text = error.httpCode > 0
                        ? LocaleController.formatString(R.string.NextGramUpdatesErrorHttp, error.httpCode)
                        : LocaleController.formatString(R.string.NextGramUpdatesErrorNetwork,
                        error.getMessage() != null ? error.getMessage() : "");
                Toast.makeText(getContext(), text, Toast.LENGTH_LONG).show();
            }
        });
        refresh();
    }

    private String statusSummary() {
        String current = LocaleController.formatString(
                R.string.NextGramUpdatesCurrentVersion,
                manager.currentVersion()
        );
        long last = manager.lastCheckTime();
        String checked = last > 0L
                ? LocaleController.formatString(
                R.string.NextGramUpdatesLastChecked,
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(last)))
                : LocaleController.getString(R.string.NextGramUpdatesNeverChecked);
        return current + "\n" + checked;
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    public static final class IconSwitchItemFactory extends UItem.UItemFactory<TextCell> {

        private static final IconSwitchItemFactory INSTANCE = new IconSwitchItemFactory();

        static {
            UItem.UItemFactory.setup(INSTANCE);
        }

        private IconSwitchItemFactory() {
        }

        public static UItem item(int id, int iconResId, CharSequence text, boolean checked) {
            UItem item = UItem.ofFactory(IconSwitchItemFactory.class);
            item.id = id;
            item.iconResId = iconResId;
            item.text = text;
            item.checked = checked;
            return item;
        }

        @Override
        public TextCell createView(
                Context context,
                RecyclerListView listView,
                int currentAccount,
                int classGuid,
                Theme.ResourcesProvider resourcesProvider
        ) {
            TextCell cell = new TextCell(context, 20, false, true, resourcesProvider);
            cell.setColors(Theme.key_windowBackgroundWhiteGrayIcon, Theme.key_windowBackgroundWhiteBlackText);
            return cell;
        }

        @Override
        public void bindView(
                View view,
                UItem item,
                boolean divider,
                UniversalAdapter adapter,
                org.telegram.ui.Components.UniversalRecyclerView listView
        ) {
            TextCell cell = (TextCell) view;
            cell.setTextAndCheckAndIcon(item.text, item.checked, item.iconResId, divider);
            cell.setColors(Theme.key_windowBackgroundWhiteGrayIcon, Theme.key_windowBackgroundWhiteBlackText);
        }
    }
}

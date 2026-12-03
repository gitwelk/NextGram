package dev.nextgram.plugin.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.repository.PluginUpdateChecker;
import dev.nextgram.plugin.repository.RepositoryEntry;
import dev.nextgram.plugin.repository.RepositoryException;
import dev.nextgram.plugin.repository.RepositoryIconLoader;
import dev.nextgram.plugin.repository.RepositoryIndex;
import dev.nextgram.plugin.repository.RepositoryIndexClient;
import dev.nextgram.plugin.repository.RepositoryRevocationClient;
import dev.nextgram.plugin.repository.RepositoryTrust;

public class NextGramPluginRepositoryActivity extends UniversalFragment {

    private static final int ID_REFRESH = 1;
    private static final int ID_CATEGORY = 2;

    private final List<RepositoryEntry> visible = new ArrayList<>();
    private RepositoryIndexClient client;
    private RepositoryRevocationClient revocationClient;
    private RepositoryIconLoader iconLoader;
    private RepositoryIndex index;
    private RepositoryException error;
    private RepositoryException revocationError;
    private boolean loading = true;
    private boolean stale;
    private boolean unsigned;
    private boolean verifiedIndex;
    private boolean destroyed;
    private String query = "";
    private String category;
    private EditTextBoldCursor searchField;
    private View searchRow;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        searchField = buildSearchField(context);
        searchRow = buildSearchRow(context);
        PluginRuntime runtime = PluginRuntime.peek();
        File cacheDir = runtime != null ? runtime.appContext().getCacheDir() : context.getCacheDir();
        iconLoader = new RepositoryIconLoader(cacheDir);
        client = new RepositoryIndexClient(cacheDir, RepositoryTrust.pinned());
        revocationClient = new RepositoryRevocationClient(cacheDir, RepositoryTrust.pinned());
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        load();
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
        return LocaleController.getString(R.string.NextGramRepositoryTitle);
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public void onFragmentDestroy() {
        destroyed = true;
        if (client != null) {
            client.shutdown();
        }
        if (revocationClient != null) {
            revocationClient.shutdown();
        }
        super.onFragmentDestroy();
    }

    private EditTextBoldCursor buildSearchField(Context context) {
        EditTextBoldCursor field = new EditTextBoldCursor(context);
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        field.setSingleLine(true);
        field.setHintText(LocaleController.getString(R.string.NextGramRepositorySearch));
        field.setHintColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        field.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        field.setBackground(Theme.createEditTextDrawable(context, false));
        field.setPadding(AndroidUtilities.dp(14), 0, AndroidUtilities.dp(14), 0);
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable value) {
                String next = value.toString();
                if (!query.equals(next)) {
                    query = next;
                    refresh();
                }
            }
        });
        return field;
    }

    private View buildSearchRow(Context context) {
        FrameLayout row = new FrameLayout(context);
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(16));
        FrameLayout card = new FrameLayout(context);
        ThemeBind.fillBackground(
                card,
                Theme.createRoundRectDrawable(AndroidUtilities.dp(14), Theme.getColor(Theme.key_windowBackgroundWhite)),
                ThemeBind.of(Theme.key_windowBackgroundWhite)
        );
        row.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        card.addView(searchField, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                48,
                0,
                AndroidUtilities.dp(8),
                0,
                AndroidUtilities.dp(8),
                0
        ));
        return row;
    }

    private void load() {
        if (client == null) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        loading = true;
        error = null;
        refresh();
        client.load(runtime != null && runtime.isDeveloperMode(), result -> AndroidUtilities.runOnUIThread(() -> {
            if (destroyed) {
                return;
            }
            loading = false;
            index = result.index();
            error = result.error();
            stale = result.stale();
            unsigned = result.unsigned();
            verifiedIndex = result.hasIndex() && !result.unsigned();
            refresh();
            loadRevocations();
        }));
    }

    private void loadRevocations() {
        if (revocationClient == null) {
            return;
        }
        revocationClient.load(result -> AndroidUtilities.runOnUIThread(() -> {
            if (destroyed) {
                return;
            }
            revocationError = result.error();
            PluginRuntime runtime = PluginRuntime.peek();
            if (result.feed() != null && runtime != null) {
                runtime.applyRevocations(result.feed());
            }
            refresh();
            PluginUpdates.get(getContext()).maybeAutoCheck(null);
        }));
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (loading) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryLoading)));
            return;
        }
        if (index == null) {
            items.add(UItem.asShadow(errorMessage(error)));
            items.add(UItem.asButton(ID_REFRESH, LocaleController.getString(R.string.NextGramRepositoryRefresh)));
            return;
        }

        if (unsigned) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryUnsigned)));
        }
        if (stale) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryStale)));
            if (error != null) {
                items.add(UItem.asShadow(errorMessage(error)));
            }
        }
        if (revocationError != null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryRevocationsFailed)));
        }

        if (searchRow != null) {
            items.add(UItem.asCustomShadow(searchRow, LayoutHelper.WRAP_CONTENT));
        }
        items.add(UItem.asSettingsCell(
                ID_CATEGORY,
                LocaleController.getString(R.string.NextGramRepositoryCategory),
                category != null
                        ? category
                        : LocaleController.getString(R.string.NextGramRepositoryAllCategories)
        ));
        items.add(UItem.asButton(ID_REFRESH, LocaleController.getString(R.string.NextGramRepositoryRefresh)));

        visible.clear();
        collectVisible();
        if (index.entries().isEmpty()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryEmpty)));
            return;
        }
        if (visible.isEmpty()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramRepositoryNoResults)));
            return;
        }

        items.add(UItem.asHeader(LocaleController.formatString(
                R.string.NextGramRepositoryPluginsCount,
                visible.size()
        )));
        PluginRuntime runtime = PluginRuntime.peek();
        for (int i = 0; i < visible.size(); i++) {
            RepositoryEntry entry = visible.get(i);
            RepositoryCardCell cell = new RepositoryCardCell(getContext(), iconLoader);
            InstalledPlugin installed = runtime != null ? runtime.registry().get(entry.id()) : null;
            boolean update = installed != null && runtime != null
                    && PluginUpdateChecker.check(entry, installed, runtime.hostVersion()).available();
            cell.setEntry(entry, verifiedIndex, installed, update, i < visible.size() - 1);
            cell.setOnClickListener(view -> presentFragment(
                    new NextGramPluginRepositoryDetailsActivity(entry, verifiedIndex)
            ));
            items.add(UItem.asCustom(cell, LayoutHelper.WRAP_CONTENT));
        }
    }

    private void collectVisible() {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        for (RepositoryEntry entry : index.entries()) {
            if (category != null && !category.equals(entry.category())) {
                continue;
            }
            if (!needle.isEmpty() && !matches(entry, needle)) {
                continue;
            }
            visible.add(entry);
        }
    }

    private static boolean matches(RepositoryEntry entry, String needle) {
        if (entry.name().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        if (entry.summary().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        for (String tag : entry.tags()) {
            if (tag.toLowerCase(Locale.ROOT).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_REFRESH) {
            load();
            return;
        }
        if (item.id == ID_CATEGORY) {
            showCategoryDialog();
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void showCategoryDialog() {
        if (index == null) {
            return;
        }
        TreeSet<String> categories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (RepositoryEntry entry : index.entries()) {
            categories.add(entry.category());
        }
        List<String> values = new ArrayList<>(categories);
        CharSequence[] options = new CharSequence[values.size() + 1];
        options[0] = LocaleController.getString(R.string.NextGramRepositoryAllCategories);
        for (int i = 0; i < values.size(); i++) {
            options[i + 1] = values.get(i);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramRepositoryCategory));
        builder.setItems(options, (dialog, which) -> {
            category = which == 0 ? null : values.get(which - 1);
            refresh();
        });
        showDialog(builder.create());
    }

    private String errorMessage(RepositoryException exception) {
        if (exception == null) {
            return LocaleController.getString(R.string.NextGramRepositoryError);
        }
        if (RepositoryException.E_NOT_CONFIGURED.equals(exception.code())) {
            return LocaleController.getString(R.string.NextGramRepositoryNotConfigured);
        }
        String message = exception.getMessage();
        return exception.code() + ": " + (message != null ? message : exception.getClass().getSimpleName());
    }
}

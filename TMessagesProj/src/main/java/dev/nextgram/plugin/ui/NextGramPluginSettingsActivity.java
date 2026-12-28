package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.SlideIntChooseView;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.appearance.AppearanceRuntime;
import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.SettingsRow;
import dev.nextgram.plugin.v1.ui.SettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsScreenFactory;
import dev.nextgram.plugin.v1.ui.SettingsSpec;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

public class NextGramPluginSettingsActivity extends UniversalFragment {

    private final String pluginId;
    private final CharSequence fallbackTitle;
    private final SettingsScreenFactory screenFactory;
    private final Map<SettingsRow, Drawable> icons = new HashMap<>();
    private final List<PreviewHolder> previewHolders = new ArrayList<>();
    private final Runnable invalidator = this::invalidateAndRefresh;
    private SettingsScreen screen;
    private SettingsSpec spec;
    private PluginI18n i18n;
    private boolean refreshingPreviews;

    public NextGramPluginSettingsActivity(String pluginId, SettingsEntry entry) {
        this(pluginId, entry.title().fallback(), entry.screenFactory());
    }

    private NextGramPluginSettingsActivity(String pluginId, CharSequence fallbackTitle, SettingsScreenFactory screenFactory) {
        this.pluginId = pluginId;
        this.fallbackTitle = fallbackTitle;
        this.screenFactory = screenFactory;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        i18n = PluginI18n.forPlugin(pluginId, context);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        simpleActionBar.setTitle(getTitle());
        PluginUiInvalidator.register(pluginId, invalidator);
        return fragmentView;
    }

    @Override
    public void onFragmentDestroy() {
        PluginUiInvalidator.unregister(pluginId, invalidator);
        previewHolders.clear();
        icons.clear();
        super.onFragmentDestroy();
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
        if (screen != null) {
            CharSequence title = resolveText(screen.title());
            if (!TextUtils.isEmpty(title)) {
                return title;
            }
        }
        return resolveText(fallbackTitle);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getContext() != null) {
            i18n = PluginI18n.forPlugin(pluginId, getContext());
        }
        if (listView != null && listView.adapter != null) {
            screen = null;
            spec = null;
            icons.clear();
            previewHolders.clear();
            listView.adapter.update(false);
            simpleActionBar.setTitle(getTitle());
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        previewHolders.clear();
        PluginRuntime runtime = PluginRuntime.peek();
        PluginContext pluginContext = runtime != null ? runtime.pluginContext(pluginId) : null;
        if (pluginContext == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsNotLoaded)));
            return;
        }
        if (screen == null) {
            screen = screenFactory != null ? screenFactory.create() : null;
        }
        if (screen == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsNotLoaded)));
            return;
        }
        SettingsContext settingsContext = settingsContext(pluginContext);
        if (spec == null) {
            spec = screen.build(settingsContext);
        }
        if (spec == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsNoLogs)));
            return;
        }

        PluginPreferences preferences = pluginContext.storage().global();
        InstalledPlugin plugin = runtime.installedPlugin(pluginId);
        int index = 0;
        for (SettingsRow row : spec.rows()) {
            int id = ++index;
            CharSequence title = resolveText(row.title());
            CharSequence subtitle = resolveText(row.subtitle());
            Drawable icon = resolveRowIcon(plugin, row);
            UItem item;
            switch (row.type()) {
                case SECTION:
                    items.add(UItem.asHeader(title));
                    continue;
                case SWITCH: {
                    boolean value = preferences.getBoolean(row.key(), row.defaultValue());
                    item = NextGramSwitchItemFactory.item(id, title, subtitle).setChecked(value);
                    break;
                }
                case TEXT: {
                    String value = preferences.getString(row.key(), row.defaultText());
                    item = PluginSettingsRowItemFactory.item(id, title, subtitle, value, false);
                    break;
                }
                case NUMBER: {
                    int value = preferences.getInt(row.key(), row.defaultNumber());
                    item = PluginSettingsRowItemFactory.item(id, title, subtitle, String.valueOf(value), false);
                    break;
                }
                case SELECTOR: {
                    String value = preferences.getString(row.key(), row.defaultText());
                    item = PluginSettingsRowItemFactory.item(id, title, subtitle, value, false);
                    break;
                }
                case SLIDER: {
                    item = buildSliderItem(id, row, title, subtitle, icon, preferences);
                    items.add(item);
                    continue;
                }
                case BUTTON:
                    item = PluginSettingsRowItemFactory.item(id, title, subtitle, null, false);
                    break;
                case SCREEN:
                    item = PluginSettingsRowItemFactory.item(id, title, subtitle, null, true);
                    break;
                case PREVIEW: {
                    FrameLayout previewContainer = buildPreviewContainer(runtime, plugin, row);
                    item = UItem.asCustom(previewContainer, LayoutHelper.WRAP_CONTENT).setId(id);
                    item.object = row;
                    items.add(item);
                    continue;
                }
                case INFO:
                    items.add(UItem.asShadow(title));
                    continue;
                case DIVIDER:
                    if (!items.isEmpty() && !UniversalAdapter.isShadow(items.get(items.size() - 1).viewType)) {
                        items.add(UItem.asShadow(null));
                    }
                    continue;
                default:
                    continue;
            }
            item.object = row;
            item.drawable = icon;
            items.add(item);
        }
    }

    private UItem buildSliderItem(
            int id,
            SettingsRow row,
            CharSequence title,
            CharSequence subtitle,
            Drawable icon,
            PluginPreferences preferences
    ) {
        int min = row.minNumber();
        int max = Math.max(min, row.maxNumber());
        int value = Math.max(min, Math.min(max, preferences.getInt(row.key(), row.defaultNumber())));
        if (TextUtils.isEmpty(title) && TextUtils.isEmpty(subtitle)) {
            UItem item = UItem.asIntSlideView(0, min, value, max,
                    String::valueOf,
                    number -> onSliderChanged(preferences, row, number));
            item.id = id;
            item.drawable = icon;
            return item;
        }
        LinearLayout container = new LinearLayout(getContext());
        container.setOrientation(LinearLayout.VERTICAL);

        if (!TextUtils.isEmpty(title)) {
            TextView titleView = new TextView(getContext());
            ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            titleView.setText(title);
            titleView.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
            int top = AndroidUtilities.dp(12);
            int side = AndroidUtilities.dp(21);
            titleView.setPadding(side, top, side, 0);
            container.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
        if (!TextUtils.isEmpty(subtitle)) {
            TextView subtitleView = new TextView(getContext());
            ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteGrayText2);
            subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            subtitleView.setText(subtitle);
            subtitleView.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
            int side = AndroidUtilities.dp(21);
            subtitleView.setPadding(side, AndroidUtilities.dp(2), side, 0);
            container.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        SlideIntChooseView slider = new SlideIntChooseView(getContext(), getResourceProvider());
        slider.set(
                value,
                SlideIntChooseView.Options.make(0, min, max, String::valueOf),
                number -> onSliderChanged(preferences, row, number)
        );
        slider.setLeadingIcon(icon);
        container.addView(slider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        UItem item = UItem.asCustom(container, LayoutHelper.WRAP_CONTENT).setId(id);
        item.object = row;
        return item;
    }

    private void onSliderChanged(PluginPreferences preferences, SettingsRow row, int number) {
        preferences.put(row.key(), number);
        if (screen != null) {
            screen.onChanged(row.key());
        }
        refreshPreviewsOnly();
    }

    private FrameLayout buildPreviewContainer(PluginRuntime runtime, InstalledPlugin plugin, SettingsRow row) {
        FrameLayout container = new FrameLayout(getContext());
        int horizontal = AndroidUtilities.dp(16);
        int vertical = AndroidUtilities.dp(12);
        container.setPadding(horizontal, vertical, horizontal, vertical);
        PreviewHolder holder = new PreviewHolder(row.key(), container);
        previewHolders.add(holder);
        renderPreviewInto(container, runtime, plugin, row.preview());
        return container;
    }

    private void renderPreviewInto(FrameLayout container, PluginRuntime runtime, InstalledPlugin plugin, UiNode node) {
        container.removeAllViews();
        if (node == null || getContext() == null) {
            return;
        }
        PluginDeclarativeRenderer renderer = new PluginDeclarativeRenderer(
                getContext(),
                (action, nodeKey, value) -> {
                    if (screen != null && action != null && !action.isEmpty()) {
                        PluginGuard.call(pluginId, "settings preview action", () -> {
                            screen.onAction(action, nodeKey, value);
                            invalidateAndRefresh();
                        });
                    }
                },
                new PreviewHost(getContext(), runtime.appearanceRuntime(), pluginId, plugin),
                text -> i18n != null ? i18n.resolve(text) : text
        );
        View rendered = PluginGuard.callValue(pluginId, "settings preview render", () -> renderer.render(node), null);
        if (rendered != null) {
            container.addView(rendered, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
    }

    private void refreshPreviewsOnly() {
        if (refreshingPreviews || previewHolders.isEmpty() || getContext() == null || screen == null) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        PluginContext pluginContext = runtime != null ? runtime.pluginContext(pluginId) : null;
        if (pluginContext == null) {
            return;
        }
        refreshingPreviews = true;
        try {
            SettingsSpec rebuilt = screen.build(settingsContext(pluginContext));
            if (rebuilt == null) {
                return;
            }
            spec = rebuilt;
            InstalledPlugin plugin = runtime.installedPlugin(pluginId);
            List<SettingsRow> previews = new ArrayList<>();
            for (SettingsRow row : rebuilt.rows()) {
                if (row.type() == SettingsRow.Type.PREVIEW) {
                    previews.add(row);
                }
            }
            if (previews.size() != previewHolders.size()) {
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                return;
            }
            for (int i = 0; i < previewHolders.size(); i++) {
                PreviewHolder holder = previewHolders.get(i);
                SettingsRow updated = previews.get(i);
                if (holder.container.getParent() instanceof ViewGroup) {
                    renderPreviewInto(holder.container, runtime, plugin, updated.preview());
                }
            }
        } finally {
            refreshingPreviews = false;
        }
    }

    private Drawable resolveRowIcon(InstalledPlugin plugin, SettingsRow row) {
        if (row.icon() == null) {
            return null;
        }
        if (!icons.containsKey(row)) {
            icons.put(row, PluginIcons.settingsIcon(getContext(), plugin, row.icon()));
        }
        return icons.get(row);
    }

    private CharSequence resolveText(CharSequence text) {
        if (text == null) {
            return null;
        }
        if (i18n == null) {
            return text;
        }
        return i18n.resolve(text.toString());
    }

    private SettingsContext settingsContext(PluginContext pluginContext) {
        PluginPreferences preferences = pluginContext.storage().global();
        PluginUi ui = pluginContext.ui();
        return new SettingsContext() {
            @Override
            public PluginContext plugin() {
                return pluginContext;
            }

            @Override
            public PluginPreferences preferences() {
                return preferences;
            }

            @Override
            public PluginUi ui() {
                return ui;
            }

            @Override
            public void refresh() {
                AndroidUtilities.runOnUIThread(NextGramPluginSettingsActivity.this::invalidateAndRefresh);
            }

            @Override
            public void close() {
                AndroidUtilities.runOnUIThread(NextGramPluginSettingsActivity.this::finishFragment);
            }

            @Override
            public void openChat(long dialogId) {
                if (dialogId == 0
                        || DialogObject.isEncryptedDialog(dialogId)
                        || DialogObject.isFolderDialogId(dialogId)
                        || SharedConfig.appLocked
                        || !UserConfig.isValidAccount(currentAccount)
                        || !UserConfig.getInstance(currentAccount).isClientActivated()) {
                    return;
                }
                AndroidUtilities.runOnUIThread(() -> {
                    if (getParentLayout() != null && !SharedConfig.appLocked) {
                        presentFragment(ChatActivity.of(dialogId));
                    }
                });
            }
        };
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        PluginRuntime runtime = PluginRuntime.peek();
        PluginContext pluginContext = runtime != null ? runtime.pluginContext(pluginId) : null;
        if (pluginContext == null || !(item.object instanceof SettingsRow)) {
            return;
        }
        SettingsRow row = (SettingsRow) item.object;
        PluginPreferences preferences = pluginContext.storage().global();
        switch (row.type()) {
            case SWITCH: {
                boolean value = !item.checked;
                preferences.put(row.key(), value);
                notifyChanged(row);
                listView.adapter.update(true);
                break;
            }
            case TEXT: {
                showTextDialog(preferences, row, false);
                break;
            }
            case NUMBER: {
                showTextDialog(preferences, row, true);
                break;
            }
            case SELECTOR: {
                showSelectorDialog(preferences, row);
                break;
            }
            case BUTTON: {
                try {
                    if (row.action() != null) {
                        row.action().onClick(settingsContext(pluginContext));
                        invalidateSpec();
                        listView.adapter.update(true);
                    }
                } catch (Exception error) {
                    Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
                }
                break;
            }
            case SCREEN:
                presentFragment(new NextGramPluginSettingsActivity(pluginId, resolveText(row.title()), row.screenFactory()));
                break;
            default:
                break;
        }
    }

    private void showTextDialog(PluginPreferences preferences, SettingsRow row, boolean number) {
        CharSequence title = resolveText(row.title());
        EditText editText = new EditText(getContext());
        editText.setText(number
                ? String.valueOf(preferences.getInt(row.key(), row.defaultNumber()))
                : preferences.getString(row.key(), row.defaultText()));
        editText.setTextSize(17);
        editText.setSingleLine(!row.multiline());
        if (number) {
            editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        }
        editText.setHint(title);
        ThemeBind.textColor(editText, Theme.key_windowBackgroundWhiteBlackText);
        ThemeBind.hintTextColor(editText, Theme.key_windowBackgroundWhiteHintText);
        FrameLayout container = new FrameLayout(getContext());
        container.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(8), AndroidUtilities.dp(24), 0);
        container.addView(editText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(title);
        builder.setView(container);
        builder.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> {
            String value = editText.getText().toString();
            if (number) {
                try {
                    preferences.put(row.key(), Integer.parseInt(value.trim()));
                } catch (NumberFormatException ignored) {
                    return;
                }
            } else {
                preferences.put(row.key(), value);
            }
            notifyChanged(row);
            listView.adapter.update(true);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showSelectorDialog(PluginPreferences preferences, SettingsRow row) {
        List<String> options = row.options();
        CharSequence[] values = new CharSequence[options.size()];
        for (int i = 0; i < options.size(); i++) {
            values[i] = resolveText(options.get(i));
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(resolveText(row.title()));
        builder.setItems(values, (dialog, which) -> {
            preferences.put(row.key(), options.get(which));
            notifyChanged(row);
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }

    private void invalidateAndRefresh() {
        if (getContext() == null || listView == null || listView.adapter == null) {
            return;
        }
        invalidateSpec();
        listView.adapter.update(true);
        simpleActionBar.setTitle(getTitle());
    }

    private void notifyChanged(SettingsRow row) {
        if (screen != null) {
            screen.onChanged(row.key());
        }
        invalidateSpec();
    }

    private void invalidateSpec() {
        spec = null;
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private static final class PreviewHolder {
        final String key;
        final FrameLayout container;

        PreviewHolder(String key, FrameLayout container) {
            this.key = key;
            this.container = container;
        }
    }

    private static final class PreviewHost implements PluginDeclarativeRenderer.Host {
        private final Context context;
        private final AppearanceRuntime appearance;
        private final String pluginId;
        private final InstalledPlugin plugin;

        PreviewHost(Context context, AppearanceRuntime appearance, String pluginId, InstalledPlugin plugin) {
            this.context = context;
            this.appearance = appearance;
            this.pluginId = pluginId;
            this.plugin = plugin;
        }

        @Override
        public int resolveColor(String token, int fallback) {
            if (token == null) {
                return fallback;
            }
            if (appearance != null) {
                if (token.startsWith("custom.")) {
                    return appearance.customColor(pluginId, token.substring(7), fallback);
                }
                int resolved = appearance.themeColor(token, 0);
                if (resolved != 0) {
                    return resolved;
                }
            }
            switch (token) {
                case "surface":
                case "window.background":
                    return Theme.getColor(Theme.key_windowBackgroundWhite);
                case "surface.secondary":
                case "window.background.gray":
                    return Theme.getColor(Theme.key_windowBackgroundGray);
                case "text.primary":
                    return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
                case "text.secondary":
                    return Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2);
                case "text.muted":
                    return Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
                case "divider":
                    return Theme.getColor(Theme.key_divider);
                case "accent":
                    return Theme.getColor(Theme.key_featuredStickers_addButton);
                case "danger":
                    return Theme.getColor(Theme.key_text_RedRegular);
                default:
                    return fallback;
            }
        }

        @Override
        public Drawable resolveImage(String src) {
            if (src == null || src.isEmpty()) {
                return null;
            }
            if (src.startsWith("icon://")) {
                return PluginIcons.settingsIcon(context, plugin, IconRef.host(src.substring(7)));
            }
            if (src.startsWith("assets/")) {
                return PluginIcons.resolveAsset(context, plugin, src, 0);
            }
            if (!src.startsWith("data:image/")) {
                return null;
            }
            int separator = src.indexOf(";base64,");
            if (separator < 0) {
                return null;
            }
            try {
                byte[] bytes = Base64.decode(src.substring(separator + 8), Base64.DEFAULT);
                return new BitmapDrawable(
                        context.getResources(),
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
            } catch (IllegalArgumentException error) {
                return null;
            }
        }

        @Override
        public boolean isRtl() {
            return LocaleController.isRTL;
        }
    }
}

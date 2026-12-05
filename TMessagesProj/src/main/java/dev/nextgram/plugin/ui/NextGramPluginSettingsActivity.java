package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.SettingsRow;
import dev.nextgram.plugin.v1.ui.SettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsScreenFactory;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public class NextGramPluginSettingsActivity extends UniversalFragment {

    private final String pluginId;
    private final CharSequence fallbackTitle;
    private final SettingsScreenFactory screenFactory;
    private final Map<SettingsRow, Drawable> icons = new HashMap<>();
    private SettingsScreen screen;
    private SettingsSpec spec;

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
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        simpleActionBar.setTitle(getTitle());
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
        if (screen != null) {
            CharSequence title = screen.title();
            if (title != null && title.length() > 0) {
                return title;
            }
        }
        return fallbackTitle;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            screen = null;
            spec = null;
            icons.clear();
            listView.adapter.update(false);
            simpleActionBar.setTitle(getTitle());
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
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
            UItem item;
            switch (row.type()) {
                case SECTION:
                    items.add(UItem.asHeader(row.title()));
                    continue;
                case SWITCH: {
                    boolean value = preferences.getBoolean(row.key(), row.defaultValue());
                    item = NextGramSwitchItemFactory.item(id, row.title()).setChecked(value);
                    break;
                }
                case TEXT: {
                    String value = preferences.getString(row.key(), row.defaultText());
                    item = UItem.asSettingsCell(id, row.title(), value);
                    break;
                }
                case NUMBER: {
                    int value = preferences.getInt(row.key(), row.defaultNumber());
                    item = UItem.asSettingsCell(id, row.title(), String.valueOf(value));
                    break;
                }
                case SELECTOR: {
                    String value = preferences.getString(row.key(), row.defaultText());
                    item = UItem.asSettingsCell(id, row.title(), value);
                    break;
                }
                case SLIDER: {
                    int min = row.minNumber();
                    int max = Math.max(min, row.maxNumber());
                    int value = Math.max(min, Math.min(max,
                            preferences.getInt(row.key(), row.defaultNumber())));
                    item = UItem.asIntSlideView(0, min, value, max,
                            number -> number + "%",
                            number -> {
                                preferences.put(row.key(), number);
                                if (screen != null) {
                                    screen.onChanged(row.key());
                                }
                            });
                    item.id = id;
                    break;
                }
                case BUTTON:
                case SCREEN:
                    item = UItem.asButton(id, row.title());
                    break;
                case INFO:
                    items.add(UItem.asShadow(row.title()));
                    continue;
                case DIVIDER:
                default:
                    continue;
            }
            if (row.type() != SettingsRow.Type.SLIDER) {
                item.object = row;
            }
            if (row.icon() != null) {
                if (!icons.containsKey(row)) {
                    icons.put(row, PluginIcons.settingsIcon(getContext(), plugin, row.icon()));
                }
                item.drawable = icons.get(row);
            }
            items.add(item);
        }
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
                presentFragment(new NextGramPluginSettingsActivity(pluginId, row.title(), row.screenFactory()));
                break;
            default:
                break;
        }
    }

    private void showTextDialog(PluginPreferences preferences, SettingsRow row, boolean number) {
        EditText editText = new EditText(getContext());
        editText.setText(number
                ? String.valueOf(preferences.getInt(row.key(), row.defaultNumber()))
                : preferences.getString(row.key(), row.defaultText()));
        editText.setTextSize(17);
        editText.setSingleLine(!row.multiline());
        if (number) {
            editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        }
        editText.setHint(row.title());
        ThemeBind.textColor(editText, Theme.key_windowBackgroundWhiteBlackText);
        ThemeBind.hintTextColor(editText, Theme.key_windowBackgroundWhiteHintText);
        FrameLayout container = new FrameLayout(getContext());
        container.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(8), AndroidUtilities.dp(24), 0);
        container.addView(editText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(row.title());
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
            values[i] = options.get(i);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(row.title());
        builder.setItems(values, (dialog, which) -> {
            preferences.put(row.key(), options.get(which));
            notifyChanged(row);
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }

    private void notifyChanged(SettingsRow row) {
        if (screen != null) {
            screen.onChanged(row.key());
        }
        invalidateSpec();
    }

    private void invalidateSpec() {
        spec = null;
        icons.clear();
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

package dev.nextgram.plugin.ui;

import android.content.Context;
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
import java.util.List;

import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.SettingsRow;
import dev.nextgram.plugin.v1.ui.SettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public class NextGramPluginSettingsActivity extends UniversalFragment {

    private final String pluginId;
    private final SettingsEntry entry;
    private SettingsScreen screen;
    private SettingsSpec spec;

    public NextGramPluginSettingsActivity(String pluginId, SettingsEntry entry) {
        this.pluginId = pluginId;
        this.entry = entry;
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
        if (screen != null) {
            CharSequence title = screen.title();
            if (title != null && title.length() > 0) {
                return title;
            }
        }
        return entry.title().fallback();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            screen = null;
            spec = null;
            listView.adapter.update(false);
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
            screen = entry.screenFactory() != null ? entry.screenFactory().create() : null;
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
        int index = 0;
        for (SettingsRow row : spec.rows()) {
            int id = index + 1;
            switch (row.type()) {
                case SECTION:
                    items.add(UItem.asHeader(row.title()));
                    break;
                case SWITCH: {
                    boolean value = preferences.getBoolean(row.key(), row.defaultValue());
                    UItem item = UItem.asSwitchNoIcon(id, row.title()).setChecked(value);
                    item.object = row;
                    items.add(item);
                    break;
                }
                case TEXT: {
                    String value = preferences.getString(row.key(), row.defaultText());
                    UItem item = UItem.asSettingsCell(id, row.title(), value);
                    item.object = row;
                    items.add(item);
                    break;
                }
                case NUMBER: {
                    int value = preferences.getInt(row.key(), row.defaultNumber());
                    UItem item = UItem.asSettingsCell(id, row.title(), String.valueOf(value));
                    item.object = row;
                    items.add(item);
                    break;
                }
                case SELECTOR: {
                    String value = preferences.getString(row.key(), row.defaultText());
                    UItem item = UItem.asSettingsCell(id, row.title(), value);
                    item.object = row;
                    items.add(item);
                    break;
                }
                case SLIDER: {
                    int min = row.minNumber();
                    int max = Math.max(min, row.maxNumber());
                    int value = Math.max(min, Math.min(max,
                            preferences.getInt(row.key(), row.defaultNumber())));
                    UItem item = UItem.asIntSlideView(0, min, value, max,
                            number -> number + "%",
                            number -> {
                                preferences.put(row.key(), number);
                                if (screen != null) {
                                    screen.onChanged(row.key());
                                }
                            });
                    item.id = id;
                    items.add(item);
                    break;
                }
                case BUTTON: {
                    UItem item = UItem.asButton(id, row.title());
                    item.object = row;
                    items.add(item);
                    break;
                }
                case INFO:
                    items.add(UItem.asShadow(row.title()));
                    break;
                case DIVIDER:
                default:
                    break;
            }
            index++;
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
                if (screen != null) {
                    screen.onChanged(row.key());
                }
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
                        listView.adapter.update(true);
                    }
                } catch (Exception error) {
                    Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
                }
                break;
            }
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
            if (screen != null) {
                screen.onChanged(row.key());
            }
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
            if (screen != null) {
                screen.onChanged(row.key());
            }
            listView.adapter.update(true);
        });
        showDialog(builder.create());
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

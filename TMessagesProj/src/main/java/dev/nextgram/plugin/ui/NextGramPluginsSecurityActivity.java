package dev.nextgram.plugin.ui;

import android.content.Context;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

import dev.nextgram.plugin.host.PluginPermissionMode;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.PluginScreenRuntime;

public class NextGramPluginsSecurityActivity extends UniversalFragment {

    private static final int ID_EXTERNAL = 1;
    private static final int ID_AUTOMATION = 2;
    private static final int ID_INTERNAL_ACCESS = 3;
    private static final int ID_RESOURCES_RESET = 4;
    private static final int ID_SCREEN_OVERRIDES = 5;
    private static final int ID_DEVELOPER = 6;
    private static final int ID_REPOSITORY_URL = 7;
    private static final int ID_MODE_AUTO = 8;
    private static final int ID_MODE_ASK = 9;
    private static final int ID_MODE_TURBO = 10;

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
        return LocaleController.getString(R.string.NextGramPluginsSecurity);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsEmptyInfo)));
            return;
        }

        PluginPermissionMode mode = runtime.permissionMode();
        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginPermissionMode)));
        items.add(UItem.asRadio(
                ID_MODE_AUTO,
                LocaleController.getString(R.string.NextGramPluginPermissionModeAuto)
        ).setChecked(mode == PluginPermissionMode.AUTO));
        items.add(UItem.asRadio(
                ID_MODE_ASK,
                LocaleController.getString(R.string.NextGramPluginPermissionModeAsk)
        ).setChecked(mode == PluginPermissionMode.ASK));
        items.add(UItem.asRadio(
                ID_MODE_TURBO,
                LocaleController.getString(R.string.NextGramPluginPermissionModeTurbo)
        ).setChecked(mode == PluginPermissionMode.TURBO));
        items.add(UItem.asShadow(permissionModeDescription(mode)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.NextGramPluginsGlobalControls)));
        items.add(NextGramSwitchItemFactory.item(
                ID_EXTERNAL,
                LocaleController.getString(R.string.NextGramPluginsExternalCode)
        ).setChecked(runtime.isExternalCodeEnabled()));
        items.add(NextGramSwitchItemFactory.item(
                ID_AUTOMATION,
                LocaleController.getString(R.string.NextGramPluginAutomationToggle)
        ).setChecked(runtime.isAutomationEnabled()));
        items.add(NextGramSwitchItemFactory.item(
                ID_INTERNAL_ACCESS,
                LocaleController.getString(R.string.NextGramPluginInternalAccessToggle)
        ).setChecked(runtime.isInternalAccessEnabled()));
        PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
        boolean screenOverrides = screenRuntime == null || screenRuntime.overridesEnabled();
        items.add(NextGramSwitchItemFactory.item(
                ID_SCREEN_OVERRIDES,
                LocaleController.getString(R.string.NextGramScreenOverridesTitle)
        ).setChecked(screenOverrides));
        items.add(UItem.asShadow(
                LocaleController.getString(R.string.NextGramPluginsGlobalControlsInfo)
                        + "\n\n"
                        + LocaleController.getString(R.string.NextGramScreenOverridesDescription)
        ));
        items.add(UItem.asButton(
                ID_RESOURCES_RESET,
                R.drawable.msg_reset,
                LocaleController.getString(R.string.NextGramPluginResetResources)
        ));
        if (BuildVars.DEBUG_VERSION) {
            items.add(NextGramSwitchItemFactory.item(
                    ID_DEVELOPER,
                    LocaleController.getString(R.string.NextGramPluginsDeveloperMode)
            ).setChecked(runtime.isDeveloperMode()));
            if (runtime.isDeveloperMode()) {
                items.add(UItem.asButton(
                        ID_REPOSITORY_URL,
                        R.drawable.msg_link2,
                        LocaleController.getString(R.string.NextGramPluginRepositoryUrl)
                ));
                items.add(UItem.asShadow(runtime.repositoryBaseUrl()));
            }
        }
        items.add(UItem.asShadow(LocaleController.getString(R.string.NextGramPluginsTrust)));
    }

    private static String permissionModeDescription(PluginPermissionMode mode) {
        if (mode == PluginPermissionMode.ASK) {
            return LocaleController.getString(R.string.NextGramPluginPermissionModeAskInfo);
        }
        if (mode == PluginPermissionMode.TURBO) {
            return LocaleController.getString(R.string.NextGramPluginPermissionModeTurboInfo);
        }
        return LocaleController.getString(R.string.NextGramPluginPermissionModeAutoInfo);
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        if (item.id == ID_MODE_AUTO || item.id == ID_MODE_ASK || item.id == ID_MODE_TURBO) {
            runtime.setPermissionMode(item.id == ID_MODE_ASK
                    ? PluginPermissionMode.ASK
                    : item.id == ID_MODE_TURBO
                    ? PluginPermissionMode.TURBO
                    : PluginPermissionMode.AUTO);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_DEVELOPER) {
            runtime.setDeveloperMode(!item.checked);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_REPOSITORY_URL) {
            showRepositoryUrlDialog(runtime);
            return;
        }
        if (item.id == ID_EXTERNAL) {
            runtime.setExternalCodeEnabled(!item.checked);
            if (!item.checked) {
                AndroidUtilities.runOnUIThread(this::showRestartDialog);
            }
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_AUTOMATION) {
            runtime.setAutomationEnabled(!item.checked);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_INTERNAL_ACCESS) {
            runtime.setInternalAccessEnabled(!item.checked);
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_RESOURCES_RESET) {
            runtime.resetAllResources();
            Toast.makeText(getContext(), LocaleController.getString(R.string.NextGramPluginResetResources), Toast.LENGTH_SHORT).show();
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_SCREEN_OVERRIDES) {
            PluginScreenRuntime screenRuntime = PluginScreenRuntime.peek();
            if (screenRuntime != null) {
                screenRuntime.setOverridesEnabled(!item.checked);
            }
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private void showRepositoryUrlDialog(PluginRuntime runtime) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        EditTextBoldCursor input = new EditTextBoldCursor(context);
        input.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        input.setBackground(null);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(runtime.repositoryBaseUrl());
        input.setSelection(input.getText().length());
        FrameLayout frame = new FrameLayout(context);
        int padding = AndroidUtilities.dp(24);
        frame.setPadding(padding, AndroidUtilities.dp(8), padding, 0);
        frame.addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48));
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginRepositoryUrl));
        builder.setMessage(LocaleController.getString(R.string.NextGramPluginRepositoryUrlInfo));
        builder.setView(frame);
        builder.setPositiveButton(LocaleController.getString(R.string.Save), (dialog, which) -> {
            runtime.setRepositoryBaseUrl(input.getText().toString());
            refresh();
        });
        builder.setNeutralButton(LocaleController.getString(R.string.Reset), (dialog, which) -> {
            runtime.setRepositoryBaseUrl(null);
            refresh();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void refresh() {
        if (getContext() != null && listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void showRestartDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.NextGramPluginsRestartTitle));
        builder.setMessage(LocaleController.getString(R.string.NextGramPluginsRestartMessage));
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramPluginsCancel), null);
        showDialog(builder.create());
    }
}

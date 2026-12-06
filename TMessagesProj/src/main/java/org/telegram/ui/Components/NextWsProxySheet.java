package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProxyListActivity;
import org.telegram.utils.proxy.NextWsProxy;

public class NextWsProxySheet extends BottomSheet {

    private final TextView statusView;
    private final boolean available;

    public NextWsProxySheet(Context context, Runnable onDismiss) {
        super(context, false);

        available = NextWsProxy.isAvailable();
        setBackgroundColorKey(Theme.key_windowBackgroundWhite);
        setApplyTopPadding(true);
        setApplyBottomPadding(true);
        if (onDismiss != null) {
            setOnDismissListener(onDismiss);
        }

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        ThemeBind.backgroundColor(content, Theme.key_windowBackgroundWhite);

        TextView titleView = new TextView(context);
        titleView.setText(getString(R.string.NextWsProxySheetTitle));
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        content.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 21, 20, 21, 6));

        TextView infoView = new TextView(context);
        infoView.setText(getString(R.string.NextWsProxySheetInfo));
        infoView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        infoView.setLineSpacing(dp(2), 1f);
        ThemeBind.textColor(infoView, Theme.key_windowBackgroundWhiteGrayText2);
        content.addView(infoView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 21, 0, 21, 12));

        LinearLayout toggleRow = new LinearLayout(context);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setGravity(Gravity.CENTER_VERTICAL);
        toggleRow.setBackground(Theme.createSelectorDrawable(getThemedColor(Theme.key_listSelector), Theme.RIPPLE_MASK_ALL));

        TextView toggleTitleView = new TextView(context);
        toggleTitleView.setText(getString(R.string.NextWsProxyEnabled));
        toggleTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        ThemeBind.textColor(toggleTitleView, Theme.key_windowBackgroundWhiteBlackText);
        toggleRow.addView(toggleTitleView, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

        Switch toggleView = new Switch(context, resourcesProvider);
        toggleView.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
        toggleView.setChecked(NextWsProxy.isEnabled() && available, false);
        toggleRow.addView(toggleView, LayoutHelper.createLinear(37, 20, Gravity.CENTER_VERTICAL, 12, 0, 0, 0));

        toggleView.setOnCheckedChangeListener((view, isChecked) -> {
            NextWsProxy.setEnabled(isChecked);
            updateStatus();
        });
        toggleRow.setOnClickListener(view -> {
            if (available) {
                toggleView.setChecked(!toggleView.isChecked(), true);
            }
        });
        content.addView(toggleRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, Gravity.LEFT, 21, 0, 21, 0));

        statusView = new TextView(context);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        content.addView(statusView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 21, 0, 21, 4));
        updateStatus();

        if (!available) {
            TextView unavailableView = new TextView(context);
            unavailableView.setText(getString(R.string.NextWsProxyUnavailable));
            unavailableView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            ThemeBind.textColor(unavailableView, Theme.key_text_RedRegular);
            content.addView(unavailableView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 21, 4, 21, 0));

            toggleRow.setClickable(false);
            toggleTitleView.setAlpha(0.5f);
            toggleView.setAlpha(0.5f);
        }

        TextView proxySettingsView = new TextView(context);
        proxySettingsView.setText(getString(R.string.NextWsProxyOpenProxySettings));
        proxySettingsView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        proxySettingsView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        ThemeBind.textColor(proxySettingsView, Theme.key_windowBackgroundWhiteBlueText4);
        proxySettingsView.setBackground(Theme.createSelectorDrawable(getThemedColor(Theme.key_listSelector), Theme.RIPPLE_MASK_ALL));
        proxySettingsView.setOnClickListener(view -> {
            dismiss();
            if (LaunchActivity.instance != null) {
                LaunchActivity.instance.getActionBarLayout().presentFragment(new ProxyListActivity());
            }
        });
        content.addView(proxySettingsView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, Gravity.LEFT, 21, 0, 21, 8));

        setCustomView(content);
    }

    private void updateStatus() {
        final boolean on = NextWsProxy.isEnabled() && available;
        statusView.setText(getString(on ? R.string.NextWsProxyStatusOn : R.string.NextWsProxyStatusOff));
        statusView.setTextColor(getThemedColor(on ? Theme.key_windowBackgroundWhiteBlueText4 : Theme.key_windowBackgroundWhiteGrayText2));
    }
}

package dev.nextgram.plugin.ui;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Switch;

public class PluginPermissionCell extends FrameLayout {

    private final TextView titleView;
    private final TextView subtitleView;
    private final Switch switchView;
    private String boundPermission;

    public PluginPermissionCell(Context context) {
        super(context);
        setPadding(0, 0, 0, 0);

        titleView = new TextView(context);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        addView(titleView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 16 : 21, 10, LocaleController.isRTL ? 68 : 55, 0));

        subtitleView = new TextView(context);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subtitleView.setMaxLines(2);
        subtitleView.setEllipsize(TextUtils.TruncateAt.END);
        subtitleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteGrayText2);
        addView(subtitleView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 16 : 21, 29, LocaleController.isRTL ? 68 : 55, 0));

        switchView = new Switch(context);
        switchView.setColors(
                Theme.key_switchTrack,
                Theme.key_switchTrackChecked,
                Theme.key_windowBackgroundWhite,
                Theme.key_windowBackgroundWhite
        );
        switchView.setFocusable(false);
        switchView.setClickable(true);
        switchView.setOnClickListener(view -> switchView.setChecked(!switchView.isChecked(), true));
        setClickable(true);
        setOnClickListener(view -> switchView.setChecked(!switchView.isChecked(), true));
        addView(switchView, LayoutHelper.createFrame(37, 22,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL,
                16, 0, 16, 0));
    }

    public void set(String permission, boolean checked, boolean animated, Switch.OnCheckedChangeListener listener) {
        boundPermission = permission;
        int titleRes = PluginPermissionUi.titleRes(permission);
        int descriptionRes = PluginPermissionUi.descriptionRes(permission);
        String title = LocaleController.getString(titleRes);
        String risk = LocaleController.getString(PluginPermissionUi.riskRes(permission));
        titleView.setText(title + "  ·  " + risk);
        subtitleView.setText(descriptionRes != 0 ? LocaleController.getString(descriptionRes) : permission);
        switchView.setOnCheckedChangeListener(null);
        switchView.setChecked(checked, animated);
        switchView.setOnCheckedChangeListener(listener);
    }

    public boolean isSamePermission(String permission) {
        return boundPermission != null && boundPermission.equals(permission);
    }

    public Switch getSwitch() {
        return switchView;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(66), MeasureSpec.EXACTLY)
        );
    }
}

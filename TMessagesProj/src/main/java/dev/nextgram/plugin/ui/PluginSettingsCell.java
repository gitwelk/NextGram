package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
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

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.resources.HostResourceResolver;
import dev.nextgram.plugin.v1.ui.IconRef;

public class PluginSettingsCell extends FrameLayout {

    private final PluginAvatarView avatar;
    private final TextView titleView;
    private final TextView subtitleView;
    private final Paint dividerPaint;
    private boolean divider;

    public PluginSettingsCell(Context context) {
        super(context);
        setWillNotDraw(false);
        setBackground(Theme.getSelectorDrawable(false));

        avatar = new PluginAvatarView(context, 30);
        addView(avatar, LayoutHelper.createFrame(30, 30,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL,
                LocaleController.isRTL ? 0 : 21, 0, LocaleController.isRTL ? 21 : 0, 0));

        titleView = new TextView(context);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        addView(titleView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL,
                LocaleController.isRTL ? 67 : 64, 0, LocaleController.isRTL ? 64 : 67, 0));

        subtitleView = new TextView(context);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subtitleView.setSingleLine(true);
        subtitleView.setEllipsize(TextUtils.TruncateAt.END);
        subtitleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteValueText);
        subtitleView.setVisibility(GONE);
        addView(subtitleView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL,
                17, 0, 17, 0));

        dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Theme.getColor(Theme.key_divider));
        dividerPaint.setStrokeWidth(Math.max(1, AndroidUtilities.dp(0.5f)));
    }

    public void setEntry(
            InstalledPlugin plugin,
            IconRef icon,
            CharSequence title,
            CharSequence subtitle,
            boolean divider
    ) {
        title = HostResourceResolver.localized(title);
        subtitle = HostResourceResolver.localized(subtitle);
        if (icon != null && icon.isAsset() && plugin != null) {
            String path = plugin.assetPath(icon.assetPath());
            if (path != null) {
                avatar.setPlugin(plugin.id(), plugin.name(), path);
            } else {
                applyDefaultIcon(plugin, title);
            }
        } else if (icon != null && !icon.isAsset()) {
            String settingsIcon = "settings".equals(icon.hostName()) || "msg_settings".equals(icon.hostName())
                    ? HostResourceResolver.iconPath("settings.icon")
                    : null;
            if (settingsIcon != null) {
                avatar.setPlugin("host-settings", "S", settingsIcon);
            } else {
                avatar.setStaticIcon(PluginIcons.resolve(icon));
            }
        } else {
            applyDefaultIcon(plugin, title);
        }
        titleView.setText(title);
        subtitleView.setText(subtitle);
        subtitleView.setVisibility(TextUtils.isEmpty(subtitle) ? GONE : VISIBLE);
        this.divider = divider;
        invalidate();
    }

    private void applyDefaultIcon(InstalledPlugin plugin, CharSequence title) {
        if (plugin == null) {
            avatar.setInitial("", title.toString(), null);
            return;
        }
        int builtInIcon = BuiltInIcons.resolve(plugin.id());
        if (builtInIcon != 0) {
            avatar.setStaticIcon(builtInIcon);
        } else {
            avatar.setPlugin(plugin.id(), plugin.name(), plugin.iconPath());
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int titleSpace = Math.max(0, width - AndroidUtilities.dp(64) - AndroidUtilities.dp(67));
        int subtitleWidth = 0;
        if (subtitleView.getVisibility() == VISIBLE) {
            int measured = (int) Math.ceil(subtitleView.getPaint().measureText(
                    subtitleView.getText().toString())) + AndroidUtilities.dp(8);
            int titleWidth = (int) Math.ceil(titleView.getPaint().measureText(
                    titleView.getText().toString())) + AndroidUtilities.dp(12);
            int available = titleSpace - titleWidth - AndroidUtilities.dp(12);
            if (available > 0 && measured <= available) {
                subtitleWidth = measured;
                subtitleView.setMaxWidth(Math.max(0, measured - AndroidUtilities.dp(8)));
            } else {
                subtitleView.setMaxWidth(0);
            }
        }
        titleView.setMaxWidth(Math.max(0, titleSpace - subtitleWidth));
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(56), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (divider) {
            int start = LocaleController.isRTL ? 0 : AndroidUtilities.dp(67);
            int end = getMeasuredWidth() - (LocaleController.isRTL ? AndroidUtilities.dp(67) : 0);
            canvas.drawLine(start, getMeasuredHeight() - 1, end, getMeasuredHeight() - 1, dividerPaint);
        }
    }
}

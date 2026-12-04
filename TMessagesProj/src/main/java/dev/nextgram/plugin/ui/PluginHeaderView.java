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

import dev.nextgram.plugin.host.InstalledPlugin;

public class PluginHeaderView extends FrameLayout {

    private final PluginAvatarView avatar;
    private final TextView titleView;
    private final TextView subtitleView;

    public PluginHeaderView(Context context, boolean large) {
        super(context);
        setPadding(AndroidUtilities.dp(18), AndroidUtilities.dp(18), AndroidUtilities.dp(18), AndroidUtilities.dp(18));

        int avatarSize = large ? 64 : 56;
        avatar = new PluginAvatarView(context, avatarSize);
        addView(avatar, LayoutHelper.createFrame(avatarSize, avatarSize,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL,
                0, 0, 0, 0));

        int textStart = avatarSize + 16;
        titleView = new TextView(context);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, large ? 21 : 18);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        addView(titleView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 0 : textStart, 2,
                LocaleController.isRTL ? textStart : 0, 0));

        subtitleView = new TextView(context);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        subtitleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        subtitleView.setLineSpacing(AndroidUtilities.dp(2), 1f);
        ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteGrayText2);
        addView(subtitleView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 0 : textStart, large ? 32 : 30,
                LocaleController.isRTL ? textStart : 0, 0));
    }

    public void setPlugin(InstalledPlugin plugin, CharSequence subtitle) {
        int builtInIcon = BuiltInIcons.resolve(plugin.id());
        if (builtInIcon != 0) {
            avatar.setStaticIcon(builtInIcon);
        } else {
            avatar.setPlugin(plugin.id(), plugin.name(), plugin.iconPath());
        }
        titleView.setText(plugin.name());
        subtitleView.setText(subtitle);
    }

    public void setPreview(String pluginId, String name, CharSequence subtitle, byte[] icon) {
        avatar.setIconBytes(pluginId, name, icon);
        titleView.setText(name);
        subtitleView.setText(subtitle);
    }

    public void setInitial(String pluginId, String name, CharSequence subtitle, Integer accentColor) {
        avatar.setInitial(pluginId, name, accentColor);
        titleView.setText(name);
        subtitleView.setText(subtitle);
    }

    public void setStatic(String title, CharSequence subtitle, int iconResId) {
        avatar.setStaticIcon(iconResId, Theme.key_windowBackgroundWhiteBlackText);
        titleView.setText(title);
        subtitleView.setText(subtitle);
    }
}

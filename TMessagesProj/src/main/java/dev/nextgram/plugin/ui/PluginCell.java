package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Switch;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRevocationStatus;
import dev.nextgram.plugin.host.PluginRuntime;

public class PluginCell extends FrameLayout {

    private final PluginAvatarView avatar;
    private final TextView titleView;
    private final TextView subtitleView;
    private final Switch switchView;
    private final Paint dividerPaint;
    private boolean divider;
    private InstalledPlugin plugin;
    private Runnable onChanged;

    public PluginCell(Context context) {
        super(context);
        setWillNotDraw(false);

        avatar = new PluginAvatarView(context, 46);
        addView(avatar, LayoutHelper.createFrame(46, 46,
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
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 72 : 79, 11, LocaleController.isRTL ? 79 : 72, 0));

        subtitleView = new TextView(context);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subtitleView.setSingleLine(true);
        subtitleView.setEllipsize(TextUtils.TruncateAt.END);
        subtitleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteGrayText2);
        addView(subtitleView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 64 : 79, 34, LocaleController.isRTL ? 79 : 64, 0));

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
        addView(switchView, LayoutHelper.createFrame(37, 22,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL,
                21, 0, 21, 0));

        dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Theme.getColor(Theme.key_divider));
        dividerPaint.setStrokeWidth(Math.max(1, AndroidUtilities.dp(0.5f)));
    }

    public void setPlugin(InstalledPlugin plugin, boolean divider, Runnable onChanged) {
        boolean samePlugin = this.plugin != null && this.plugin.id().equals(plugin.id());
        this.plugin = plugin;
        this.divider = divider;
        this.onChanged = onChanged;
        int builtInIcon = BuiltInIcons.resolve(plugin.id());
        if (builtInIcon != 0) {
            avatar.setStaticIcon(builtInIcon);
        } else {
            avatar.setPlugin(plugin.id(), plugin.name(), plugin.iconPath());
        }
        titleView.setText(plugin.name());
        PluginRuntime runtime = PluginRuntime.peek();
        PluginRevocationStatus revocation = runtime != null
                ? runtime.revocationStatus(plugin.id())
                : null;
        boolean criticalRevocation = revocation != null && revocation.critical();
        String compactVersion = LocaleController.formatString(R.string.NextGramPluginsVersionCompact, plugin.version());
        String subtitle = compactVersion;
        if (!TextUtils.isEmpty(plugin.author())) {
            subtitle += " · " + plugin.author();
        }
        if (plugin.builtIn()) {
            subtitle = LocaleController.getString(R.string.NextGramPluginsBuiltIn);
            ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteGrayText2);
        } else if (criticalRevocation) {
            subtitle = compactVersion + " · " + LocaleController.getString(R.string.NextGramPluginRevokedShort);
            ThemeBind.textColor(subtitleView, Theme.key_text_RedRegular);
        } else if (plugin.pendingRestart()) {
            subtitle = compactVersion + " · " + LocaleController.getString(R.string.NextGramPluginsPendingRestartShort);
            ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteBlueText4);
        } else {
            ThemeBind.textColor(subtitleView, Theme.key_windowBackgroundWhiteGrayText2);
        }
        subtitleView.setText(subtitle);
        switchView.setOnCheckedChangeListener(null);
        switchView.setChecked(plugin.enabled(), samePlugin);
        switchView.setEnabled(!plugin.core() && !criticalRevocation);
        switchView.setOnCheckedChangeListener((view, isChecked) -> toggle(isChecked));
        invalidate();
    }

    private void toggle(boolean enabled) {
        if (plugin == null) {
            return;
        }
        try {
            PluginRuntime.get().setEnabled(plugin.id(), enabled);
            InstalledPlugin updated = PluginRuntime.get().installedPlugin(plugin.id());
            if (updated != null && updated.pendingRestart()) {
                Toast.makeText(getContext(), LocaleController.getString(R.string.NextGramPluginsRestartMessage),
                        Toast.LENGTH_SHORT).show();
            }
        } catch (Exception error) {
            Toast.makeText(getContext(), error.getMessage(), Toast.LENGTH_LONG).show();
            switchView.setOnCheckedChangeListener(null);
            switchView.setChecked(!enabled, true);
            switchView.setOnCheckedChangeListener((view, isChecked) -> toggle(isChecked));
            return;
        }
        if (onChanged != null) {
            onChanged.run();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(68), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (divider) {
            dividerPaint.setColor(Theme.getColor(Theme.key_divider));
            int start = LocaleController.isRTL ? 0 : AndroidUtilities.dp(79);
            int end = getMeasuredWidth() - (LocaleController.isRTL ? AndroidUtilities.dp(79) : 0);
            canvas.drawLine(start, getMeasuredHeight() - 1, end, getMeasuredHeight() - 1, dividerPaint);
        }
    }
}

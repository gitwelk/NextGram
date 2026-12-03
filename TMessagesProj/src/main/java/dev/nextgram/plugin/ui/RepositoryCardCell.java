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
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.repository.RepositoryEntry;
import dev.nextgram.plugin.repository.RepositoryIconLoader;

public class RepositoryCardCell extends FrameLayout {

    private final PluginAvatarView avatar;
    private final TextView titleView;
    private final TextView summaryView;
    private final TextView metaView;
    private final Paint dividerPaint;
    private final RepositoryIconLoader iconLoader;
    private boolean divider;
    private String iconUrl;

    public RepositoryCardCell(Context context, RepositoryIconLoader iconLoader) {
        super(context);
        this.iconLoader = iconLoader;
        setWillNotDraw(false);

        avatar = new PluginAvatarView(context, 48);
        addView(avatar, LayoutHelper.createFrame(48, 48,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL,
                LocaleController.isRTL ? 0 : 21, 0, LocaleController.isRTL ? 21 : 0, 0));

        titleView = new TextView(context);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        addView(titleView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 79 : 81, 10, LocaleController.isRTL ? 81 : 79, 0));

        summaryView = new TextView(context);
        summaryView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        summaryView.setSingleLine(true);
        summaryView.setEllipsize(TextUtils.TruncateAt.END);
        summaryView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(summaryView, Theme.key_windowBackgroundWhiteGrayText2);
        addView(summaryView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 79 : 81, 33, LocaleController.isRTL ? 81 : 79, 0));

        metaView = new TextView(context);
        metaView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        metaView.setSingleLine(true);
        metaView.setEllipsize(TextUtils.TruncateAt.END);
        metaView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(metaView, Theme.key_windowBackgroundWhiteGrayText2);
        addView(metaView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP,
                LocaleController.isRTL ? 79 : 81, 54, LocaleController.isRTL ? 81 : 79, 0));

        dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Theme.getColor(Theme.key_divider));
        dividerPaint.setStrokeWidth(Math.max(1, AndroidUtilities.dp(0.5f)));
    }

    public void setEntry(RepositoryEntry entry, boolean verifiedIndex, InstalledPlugin installed,
                         boolean update, boolean divider) {
        this.divider = divider;
        avatar.setInitial(entry.id(), entry.name(), RepositoryColors.accent(entry.accent()));
        String requestedUrl = entry.iconUrl();
        iconUrl = requestedUrl;
        if (iconLoader != null && requestedUrl != null && !requestedUrl.isEmpty()) {
            iconLoader.load(requestedUrl, bytes -> {
                if (bytes != null && TextUtils.equals(iconUrl, requestedUrl)) {
                    avatar.setIconBytes(entry.id(), entry.name(), bytes);
                }
            });
        }
        titleView.setText(entry.name());
        summaryView.setText(entry.summary());

        StringBuilder meta = new StringBuilder();
        meta.append(entry.latest().version());
        if (!entry.authors().isEmpty()) {
            meta.append(" · ").append(entry.authors().get(0).name());
        }
        if (verifiedIndex && entry.latest().verified()) {
            meta.append(" · ").append(LocaleController.getString(R.string.NextGramRepositoryVerified));
        }
        if (update) {
            meta.append(" · ").append(LocaleController.getString(R.string.NextGramRepositoryUpdateAvailable));
        } else if (installed != null) {
            meta.append(" · ").append(LocaleController.getString(R.string.NextGramRepositoryInstalled));
        }
        metaView.setText(meta.toString());
        ThemeBind.textColor(metaView, update
                ? Theme.key_windowBackgroundWhiteBlueText4
                : Theme.key_windowBackgroundWhiteGrayText2);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(82), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (divider) {
            int start = LocaleController.isRTL ? 0 : AndroidUtilities.dp(81);
            int end = getMeasuredWidth() - (LocaleController.isRTL ? AndroidUtilities.dp(81) : 0);
            canvas.drawLine(start, getMeasuredHeight() - 1, end, getMeasuredHeight() - 1, dividerPaint);
        }
    }
}

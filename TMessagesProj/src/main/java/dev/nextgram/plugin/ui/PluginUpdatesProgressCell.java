package dev.nextgram.plugin.ui;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.LineProgressView;

public class PluginUpdatesProgressCell extends LinearLayout {

    private final TextView titleView;
    private final LineProgressView progressView;

    public PluginUpdatesProgressCell(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(12),
                AndroidUtilities.dp(21), AndroidUtilities.dp(14));

        titleView = new TextView(context);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        titleView.setSingleLine(true);
        titleView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        ThemeBind.textColor(titleView, Theme.key_windowBackgroundWhiteBlackText);
        addView(titleView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT
        ));

        progressView = new LineProgressView(context);
        progressView.setProgressColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        progressView.setBackColor(Theme.getColor(Theme.key_listSelector));
        addView(progressView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, 4, 0, 10, 0, 0
        ));

        setProgress(0, 0);
    }

    public void setProgress(long downloaded, long total) {
        long safeTotal = Math.max(0, total);
        long safeDownloaded = Math.max(0, Math.min(downloaded, safeTotal));
        titleView.setText(LocaleController.formatString(
                R.string.NextGramPluginUpdatesDownloading,
                PluginFormat.size(safeDownloaded),
                PluginFormat.size(safeTotal)
        ));
        float progress = safeTotal > 0 ? safeDownloaded / (float) safeTotal : 0f;
        progressView.setProgress(progress, true);
    }
}

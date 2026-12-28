package dev.nextgram.updates;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.LineProgressView;

import java.io.File;

import dev.nextgram.plugin.ui.PluginFormat;

public final class NextGramUpdateDialog {

    private NextGramUpdateDialog() {
    }

    public static AlertDialog show(
            Activity activity,
            NextGramUpdateInfo info,
            Theme.ResourcesProvider resourcesProvider
    ) {
        return show(activity, info, resourcesProvider, null);
    }

    public static AlertDialog show(
            Activity activity,
            NextGramUpdateInfo info,
            Theme.ResourcesProvider resourcesProvider,
            Runnable onDismiss
    ) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed() || info == null) {
            return null;
        }
        Context context = activity;
        NextGramUpdates manager = NextGramUpdates.get(context);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(
                AndroidUtilities.dp(24),
                AndroidUtilities.dp(20),
                AndroidUtilities.dp(24),
                AndroidUtilities.dp(8)
        );

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout badge = new FrameLayout(context);
        GradientDrawable badgeBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF9D6BFF, 0xFF6D28D9}
        );
        badgeBg.setShape(GradientDrawable.OVAL);
        badge.setBackground(badgeBg);

        ImageView iconView = new ImageView(context);
        iconView.setImageResource(R.drawable.next_updates);
        iconView.setColorFilter(Color.WHITE);
        iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        badge.addView(iconView, LayoutHelper.createFrame(24, 24, Gravity.CENTER));
        header.addView(badge, LayoutHelper.createLinear(44, 44, Gravity.CENTER_VERTICAL, 0, 0, 14, 0));

        LinearLayout headerText = new LinearLayout(context);
        headerText.setOrientation(LinearLayout.VERTICAL);

        TextView titleView = new TextView(context);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider));
        titleView.setText(LocaleController.formatString(R.string.NextGramUpdatesAvailableTitle, info.version()));
        headerText.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView subtitleView = new TextView(context);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subtitleView.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, resourcesProvider));
        String transition = LocaleController.formatString(
                R.string.NextGramUpdatesVersionTransition,
                manager.currentVersion(),
                info.version()
        );
        if (info.sizeBytes() > 0L) {
            subtitleView.setText(LocaleController.formatString(
                    R.string.NextGramUpdatesAssetInfo,
                    transition,
                    PluginFormat.size(info.sizeBytes())
            ));
        } else {
            subtitleView.setText(transition);
        }
        headerText.addView(subtitleView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        header.addView(headerText, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        root.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView changelogLabel = new TextView(context);
        changelogLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        changelogLabel.setTypeface(AndroidUtilities.bold());
        changelogLabel.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader, resourcesProvider));
        changelogLabel.setText(LocaleController.getString(R.string.NextGramUpdatesChangelog));
        root.addView(changelogLabel, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 16, 0, 6));

        int maxChangelogHeight = Math.min(
                AndroidUtilities.dp(240),
                Math.max(AndroidUtilities.dp(120), (int) (AndroidUtilities.displaySize.y * 0.38f))
        );
        MaxHeightScrollView scrollView = new MaxHeightScrollView(context, maxChangelogHeight);
        GradientDrawable changelogBg = new GradientDrawable();
        changelogBg.setCornerRadius(AndroidUtilities.dp(12));
        changelogBg.setColor(Theme.getColor(Theme.key_dialogBackgroundGray, resourcesProvider));
        scrollView.setBackground(changelogBg);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setPadding(
                AndroidUtilities.dp(12),
                AndroidUtilities.dp(10),
                AndroidUtilities.dp(12),
                AndroidUtilities.dp(10)
        );
        scrollView.setClipToPadding(false);

        TextView changelogView = new TextView(context);
        changelogView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        changelogView.setLineSpacing(AndroidUtilities.dp(2), 1f);
        changelogView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider));
        changelogView.setTextIsSelectable(true);
        String rawChangelog = info.changelog() != null ? info.changelog().trim() : "";
        changelogView.setText(rawChangelog.isEmpty()
                ? LocaleController.getString(R.string.NextGramUpdatesNoChangelog)
                : formatChangelog(rawChangelog));
        scrollView.addView(changelogView, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        root.addView(scrollView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        LinearLayout progressContainer = new LinearLayout(context);
        progressContainer.setOrientation(LinearLayout.VERTICAL);
        progressContainer.setVisibility(View.GONE);

        LinearLayout progressTextRow = new LinearLayout(context);
        progressTextRow.setOrientation(LinearLayout.HORIZONTAL);
        progressTextRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView percentView = new TextView(context);
        percentView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        percentView.setTypeface(AndroidUtilities.bold());
        percentView.setFontFeatureSettings("tnum");
        percentView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider));
        percentView.setText("0.00%");
        progressTextRow.addView(percentView, LayoutHelper.createLinear(
                LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        TextView bytesView = new TextView(context);
        bytesView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        bytesView.setGravity(Gravity.END);
        bytesView.setFontFeatureSettings("tnum");
        bytesView.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, resourcesProvider));
        progressTextRow.addView(bytesView, LayoutHelper.createLinear(
                0, LayoutHelper.WRAP_CONTENT, 1f, 8, 0, 0, 0));

        progressContainer.addView(progressTextRow, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        LineProgressView progressBar = new LineProgressView(context);
        progressBar.setProgressColor(Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider));
        progressBar.setBackColor(Theme.getColor(Theme.key_listSelector, resourcesProvider));
        progressContainer.addView(progressBar, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, 6, 0, 8, 0, 0));

        TextView statusView = new TextView(context);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        statusView.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, resourcesProvider));
        progressContainer.addView(statusView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));

        root.addView(progressContainer, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 14, 0, 2));

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, resourcesProvider);
        builder.setView(root);
        builder.setPositiveButton(LocaleController.getString(R.string.NextGramUpdatesDownload), null);
        builder.setNegativeButton(LocaleController.getString(R.string.NextGramUpdatesCancel), null);

        AlertDialog dialog = builder.create();
        dialog.setDismissDialogByButtons(false);

        final File[] readyFile = {manager.downloadedApk(info)};
        final boolean[] downloadingState = {manager.isDownloading()};

        Runnable[] updateButtons = new Runnable[1];
        updateButtons[0] = () -> {
            View positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            View negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (!(positive instanceof TextView) || !(negative instanceof TextView)) {
                return;
            }
            TextView posBtn = (TextView) positive;
            TextView negBtn = (TextView) negative;
            if (downloadingState[0]) {
                posBtn.setVisibility(View.GONE);
                negBtn.setText(LocaleController.getString(R.string.NextGramUpdatesCancel));
                dialog.setCanceledOnTouchOutside(false);
            } else if (readyFile[0] != null && readyFile[0].exists()) {
                posBtn.setVisibility(View.VISIBLE);
                posBtn.setEnabled(true);
                posBtn.setText(LocaleController.getString(R.string.NextGramUpdatesInstall));
                negBtn.setText(LocaleController.getString(R.string.NextGramUpdatesClose));
                dialog.setCanceledOnTouchOutside(true);
            } else {
                posBtn.setVisibility(View.VISIBLE);
                posBtn.setEnabled(info.hasApk());
                posBtn.setText(LocaleController.getString(R.string.NextGramUpdatesDownload));
                negBtn.setText(LocaleController.getString(R.string.NextGramUpdatesCancel));
                dialog.setCanceledOnTouchOutside(true);
            }
        };

        NextGramUpdates.DownloadListener listener = new NextGramUpdates.DownloadListener() {
            @Override
            public void onProgress(long downloaded, long total) {
                downloadingState[0] = true;
                progressContainer.setVisibility(View.VISIBLE);
                long effectiveTotal = total > 0L ? total : info.sizeBytes();
                percentView.setText(NextGramUpdateChecker.formatPercent(downloaded, effectiveTotal));
                if (effectiveTotal > 0L) {
                    bytesView.setText(PluginFormat.size(downloaded) + " / " + PluginFormat.size(effectiveTotal));
                    progressBar.setProgress(Math.min(1f, Math.max(0f, downloaded / (float) effectiveTotal)), false);
                } else {
                    bytesView.setText(PluginFormat.size(downloaded));
                    progressBar.setProgress(0f, false);
                }
                statusView.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, resourcesProvider));
                statusView.setText(LocaleController.getString(R.string.NextGramUpdatesDownloading));
                updateButtons[0].run();
            }

            @Override
            public void onCompleted(File file) {
                downloadingState[0] = false;
                readyFile[0] = file;
                progressContainer.setVisibility(View.VISIBLE);
                long size = file != null ? file.length() : info.sizeBytes();
                percentView.setText("100.00%");
                if (size > 0L) {
                    bytesView.setText(PluginFormat.size(size) + " / " + PluginFormat.size(size));
                }
                progressBar.setProgress(1f, false);
                statusView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGreenText2, resourcesProvider));
                statusView.setText(LocaleController.getString(R.string.NextGramUpdatesDownloaded));
                updateButtons[0].run();
            }

            @Override
            public void onCancelled() {
                downloadingState[0] = false;
                readyFile[0] = null;
                progressContainer.setVisibility(View.VISIBLE);
                progressBar.setProgress(0f, false);
                percentView.setText("0.00%");
                bytesView.setText("");
                statusView.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, resourcesProvider));
                statusView.setText(LocaleController.getString(R.string.NextGramUpdatesCancelled));
                updateButtons[0].run();
            }

            @Override
            public void onError(NextGramUpdateChecker.CheckException error) {
                downloadingState[0] = false;
                readyFile[0] = null;
                progressContainer.setVisibility(View.VISIBLE);
                statusView.setTextColor(Theme.getColor(Theme.key_text_RedRegular, resourcesProvider));
                String message = error != null && error.getMessage() != null ? error.getMessage() : "";
                statusView.setText(LocaleController.formatString(R.string.NextGramUpdatesErrorDownload, message));
                updateButtons[0].run();
                View positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                if (positive instanceof TextView) {
                    ((TextView) positive).setText(LocaleController.getString(R.string.NextGramUpdatesRetry));
                }
            }
        };

        dialog.setOnShowListener(d -> {
            if (!info.hasApk()) {
                progressContainer.setVisibility(View.VISIBLE);
                percentView.setText("");
                bytesView.setText("");
                progressBar.setVisibility(View.GONE);
                statusView.setTextColor(Theme.getColor(Theme.key_text_RedRegular, resourcesProvider));
                statusView.setText(LocaleController.getString(R.string.NextGramUpdatesNoApk));
            } else if (manager.isDownloading()) {
                manager.setDownloadListener(listener);
                listener.onProgress(manager.downloadBytes(), manager.downloadTotal());
            } else if (readyFile[0] != null) {
                listener.onCompleted(readyFile[0]);
            }
            updateButtons[0].run();

            View positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positive != null) {
                positive.setOnClickListener(v -> {
                    if (readyFile[0] != null && readyFile[0].exists()) {
                        manager.installApk(activity, readyFile[0], resourcesProvider);
                        return;
                    }
                    if (!manager.isDownloading()) {
                        downloadingState[0] = true;
                        listener.onProgress(0L, info.sizeBytes());
                        manager.startDownload(info, listener);
                    }
                });
            }

            View negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (negative != null) {
                negative.setOnClickListener(v -> {
                    if (manager.isDownloading()) {
                        manager.cancelDownload();
                    }
                    dialog.dismiss();
                });
            }
        });

        dialog.setOnCancelListener(d -> {
            if (manager.isDownloading()) {
                manager.cancelDownload();
            }
        });
        dialog.setOnDismissListener(d -> {
            manager.setDownloadListener(null);
            if (onDismiss != null) {
                onDismiss.run();
            }
        });

        dialog.show();
        return dialog;
    }

    private static CharSequence formatChangelog(String raw) {
        SpannableStringBuilder result = new SpannableStringBuilder();
        String[] lines = raw.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                result.append('\n');
            }
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.startsWith("#")) {
                int hashes = 0;
                while (hashes < trimmed.length() && trimmed.charAt(hashes) == '#') {
                    hashes++;
                }
                String heading = trimmed.substring(hashes).trim();
                int start = result.length();
                appendInlineMarkdown(result, heading);
                if (result.length() > start) {
                    result.setSpan(new StyleSpan(Typeface.BOLD), start, result.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            } else if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                result.append("• ");
                appendInlineMarkdown(result, trimmed.substring(2));
            } else {
                appendInlineMarkdown(result, line);
            }
        }
        return result;
    }

    private static void appendInlineMarkdown(SpannableStringBuilder out, String text) {
        int i = 0;
        while (i < text.length()) {
            if (text.startsWith("**", i)) {
                int end = text.indexOf("**", i + 2);
                if (end > i + 2) {
                    int start = out.length();
                    out.append(text, i + 2, end);
                    out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = end + 2;
                    continue;
                }
            }
            if (text.charAt(i) == '`') {
                int end = text.indexOf('`', i + 1);
                if (end > i + 1) {
                    int start = out.length();
                    out.append(text, i + 1, end);
                    out.setSpan(new TypefaceSpan("monospace"), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = end + 1;
                    continue;
                }
            }
            out.append(text.charAt(i));
            i++;
        }
    }

    private static final class MaxHeightScrollView extends ScrollView {

        private final int maxHeight;

        MaxHeightScrollView(Context context, int maxHeight) {
            super(context);
            this.maxHeight = maxHeight;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int cappedSpec = MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST);
            super.onMeasure(widthMeasureSpec, cappedSpec);
        }
    }
}

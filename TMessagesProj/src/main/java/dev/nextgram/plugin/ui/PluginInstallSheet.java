package dev.nextgram.plugin.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadialProgressView;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;
import org.telegram.utils.glass.GlassCaptureSourceCanvas;
import org.telegram.utils.glass.GlassEngine;
import org.telegram.utils.glass.positions.GlassPositionsArray;
import org.telegram.utils.glass.source.GlassSourceColor;
import org.telegram.utils.glass.source.GlassSourceRenderNode;

import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginConsentPolicy;
import dev.nextgram.plugin.host.PluginManifest;
import dev.nextgram.plugin.host.PluginPermissionDiff;
import dev.nextgram.plugin.host.PluginPermissionMode;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.v1.PluginKind;

public final class PluginInstallSheet {

    private final Activity activity;
    private final Context context;
    private final Theme.ResourcesProvider resourcesProvider;
    private final File file;
    private final boolean temporary;

    private BottomSheet sheet;
    private FrameLayout root;
    private VerifiedPackage verified;
    private InstalledPlugin existing;
    private boolean installing;
    private boolean handedOff;

    private PluginInstallSheet(Activity activity, Theme.ResourcesProvider resourcesProvider, File file) {
        this.activity = activity;
        this.context = activity;
        this.resourcesProvider = resourcesProvider;
        this.file = file;
        this.temporary = file.getName().startsWith("nextgram-");
    }

    public static void show(Activity activity, Theme.ResourcesProvider resourcesProvider, File file) {
        if (activity == null || file == null || !file.exists()) {
            return;
        }
        new PluginInstallSheet(activity, resourcesProvider, file).open();
    }

    private void open() {
        root = new FrameLayout(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            sheet = new GlassInstallSheet();
        } else {
            sheet = new BottomSheet.Builder(context, false, resourcesProvider).create();
        }
        sheet.setCustomView(root);
        sheet.setOnDismissListener(() -> {
            if (!handedOff && temporary) {
                file.delete();
            }
        });
        renderLoading();
        sheet.show();
        load();
    }

    private void load() {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            renderError(new IllegalStateException("Plugin runtime is not available"));
            return;
        }
        new Thread(() -> {
            VerifiedPackage preview = null;
            Exception failure = null;
            try {
                preview = runtime.preview(file);
            } catch (Exception error) {
                failure = error;
            }
            final VerifiedPackage result = preview;
            final Exception failureResult = failure;
            AndroidUtilities.runOnUIThread(() -> {
                if (sheet == null) {
                    return;
                }
                if (failureResult != null || result == null) {
                    renderError(failureResult);
                    return;
                }
                verified = result;
                existing = runtime.registry().get(result.manifest().id());
                renderContent();
            });
        }, "ngp-sheet-preview").start();
    }

    private void install() {
        if (verified == null || installing) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        PluginManifest manifest = verified.manifest();
        PluginPermissionMode mode = runtime.permissionMode();
        if (needsReview(manifest, mode)) {
            handOff();
            return;
        }
        Set<String> grants = new LinkedHashSet<>();
        if (existing != null) {
            grants.addAll(existing.granted());
        }
        for (String permission : manifest.permissions()) {
            if (mode.autoGrants(permission)) {
                grants.add(permission);
            }
        }
        installing = true;
        renderContent();
        final Set<String> granted = grants;
        final boolean update = existing != null;
        new Thread(() -> {
            Exception failure = null;
            try {
                runtime.install(verified, granted, "file");
            } catch (Exception error) {
                failure = error;
            }
            final Exception result = failure;
            AndroidUtilities.runOnUIThread(() -> {
                installing = false;
                if (result != null) {
                    renderContent();
                    Toast.makeText(context, errorMessage(result), Toast.LENGTH_LONG).show();
                    return;
                }
                Toast.makeText(
                        context,
                        LocaleController.getString(update
                                ? R.string.NextGramPluginInstallDoneUpdate
                                : R.string.NextGramPluginInstallDone),
                        Toast.LENGTH_LONG
                ).show();
                if (sheet != null) {
                    sheet.dismiss();
                }
            });
        }, "ngp-sheet-install").start();
    }

    private boolean needsReview(PluginManifest manifest, PluginPermissionMode mode) {
        if (existing != null
                && !PluginConsentPolicy.newlyAddedCritical(
                        PluginPermissionDiff.between(existing, manifest),
                        mode
                ).isEmpty()) {
            return true;
        }
        for (String permission : manifest.permissions()) {
            if (existing != null && existing.granted().contains(permission)) {
                continue;
            }
            if (!mode.autoGrants(permission)) {
                return true;
            }
        }
        return false;
    }

    private void handOff() {
        handedOff = true;
        if (sheet != null) {
            sheet.dismiss();
        }
        BaseFragment host = LaunchActivity.getSafeLastFragment();
        if (host != null) {
            host.presentFragment(new NextGramPluginInstallActivity(file));
        } else if (activity instanceof LaunchActivity) {
            ((LaunchActivity) activity).presentFragment(new NextGramPluginInstallActivity(file));
        }
    }

    private void renderLoading() {
        LinearLayout content = createColumn();
        content.addView(createHandle(), LayoutHelper.createLinear(36, 4, Gravity.CENTER_HORIZONTAL));
        RadialProgressView progress = new RadialProgressView(context, resourcesProvider);
        progress.setSize(AndroidUtilities.dp(32));
        content.addView(progress, LayoutHelper.createLinear(32, 32, Gravity.CENTER_HORIZONTAL, 0, 36, 0, 0));
        TextView label = createText(15, Theme.key_windowBackgroundWhiteGrayText2, false);
        label.setText(LocaleController.getString(R.string.NextGramPluginInstallLoading));
        content.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 16, 0, 24));
        setContent(content);
    }

    private void renderError(Exception error) {
        LinearLayout content = createColumn();
        content.addView(createHandle(), LayoutHelper.createLinear(36, 4, Gravity.CENTER_HORIZONTAL));
        TextView title = createText(18, Theme.key_windowBackgroundWhiteBlackText, true);
        title.setText(LocaleController.getString(R.string.NextGramPluginInstallFailed));
        content.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 28, 0, 0));
        TextView message = createText(14, Theme.key_windowBackgroundWhiteGrayText2, false);
        message.setText(errorMessage(error));
        message.setLineSpacing(AndroidUtilities.dp(3), 1f);
        content.addView(message, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 10, 0, 0));
        ButtonWithCounterView close = new ButtonWithCounterView(context, resourcesProvider).setRound();
        close.setText(LocaleController.getString(R.string.NextGramMessageInfoClose));
        close.setOnClickListener(view -> {
            if (sheet != null) {
                sheet.dismiss();
            }
        });
        content.addView(close, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 0, 24, 0, 0));
        setContent(content);
    }

    private void renderContent() {
        PluginManifest manifest = verified.manifest();
        LinearLayout content = createColumn();
        content.addView(createHandle(), LayoutHelper.createLinear(36, 4, Gravity.CENTER_HORIZONTAL));
        content.addView(createAvatar(), LayoutHelper.createLinear(76, 76, Gravity.CENTER_HORIZONTAL, 0, 18, 0, 0));

        TextView title = createText(21, Theme.key_windowBackgroundWhiteBlackText, true);
        title.setText(manifest.name());
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        content.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 14, 0, 0));

        TextView subtitle = createText(14, Theme.key_windowBackgroundWhiteGrayText2, false);
        StringBuilder subtitleText = new StringBuilder(
                LocaleController.formatString(R.string.NextGramPluginsVersion, manifest.version()));
        if (!manifest.authorName().isEmpty()) {
            subtitleText.append(" · ").append(manifest.authorName());
        }
        subtitle.setText(subtitleText);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        content.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 4, 0, 0));

        content.addView(createSignature(), LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 12, 0, 0));

        TextView description = createText(15, Theme.key_windowBackgroundWhiteBlackText, false);
        description.setText(manifest.description());
        description.setLineSpacing(AndroidUtilities.dp(3), 1f);
        description.setMaxLines(8);
        description.setEllipsize(TextUtils.TruncateAt.END);
        content.addView(description, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 16, 0, 0));

        TextView trust = createText(13,
                manifest.kind().isTrustedCode() ? Theme.key_text_RedRegular : Theme.key_windowBackgroundWhiteGrayText, false);
        trust.setText(LocaleController.getString(manifest.kind().isTrustedCode()
                ? (manifest.kind() == PluginKind.HYBRID
                ? R.string.NextGramPluginInstallHybridTrust
                : R.string.NextGramPluginInstallTrust)
                : R.string.NextGramPluginInstallSandbox));
        trust.setLineSpacing(AndroidUtilities.dp(2), 1f);
        content.addView(trust, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 12, 0, 0));

        ButtonWithCounterView button = new ButtonWithCounterView(context, resourcesProvider).setRound();
        button.setText(LocaleController.getString(existing != null
                ? R.string.NextGramPluginUpdateButton
                : R.string.NextGramPluginInstallButton));
        button.setLoading(installing);
        boolean enabled = !installing;
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.5f);
        button.setOnClickListener(view -> install());
        content.addView(button, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 0, 24, 0, 0));

        setContent(content);
    }

    private LinearLayout createColumn() {
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(12), AndroidUtilities.dp(24), AndroidUtilities.dp(16));
        return content;
    }

    private void setContent(LinearLayout content) {
        if (root == null) {
            return;
        }
        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        ));
        root.removeAllViews();
        root.addView(scrollView, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT
        ));
    }

    private View createHandle() {
        View handle = new View(context);
        ThemeBind.fillBackground(
                handle,
                Theme.createRoundRectDrawable(AndroidUtilities.dp(2),
                        Theme.getColor(Theme.key_windowBackgroundWhiteGrayText3, resourcesProvider)),
                ThemeBind.of(Theme.key_windowBackgroundWhiteGrayText3),
                resourcesProvider
        );
        handle.setAlpha(0.45f);
        return handle;
    }

    private View createAvatar() {
        byte[] icon = verified.icon();
        if (icon != null && icon.length > 0) {
            PluginAvatarView avatar = new PluginAvatarView(context, 76);
            avatar.setIconBytes(verified.manifest().id(), verified.manifest().name(), icon);
            return avatar;
        }
        FrameLayout fallback = new FrameLayout(context);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(AndroidUtilities.dp(24));
        background.setColor(Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider));
        fallback.setBackground(background);
        ImageView iconView = new ImageView(context);
        iconView.setScaleType(ImageView.ScaleType.CENTER);
        iconView.setImageResource(R.drawable.input_attach);
        ThemeBind.colorFilter(iconView, Theme.key_windowBackgroundWhiteGrayText2,
                resourcesProvider, PorterDuff.Mode.SRC_IN);
        fallback.addView(iconView, LayoutHelper.createFrame(36, 36, Gravity.CENTER));
        return fallback;
    }

    private View createSignature() {
        boolean unsigned = verified.unsigned();
        int colorKey = unsigned ? Theme.key_text_RedRegular : Theme.key_windowBackgroundWhiteGrayText2;
        LinearLayout chip = new LinearLayout(context);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6),
                AndroidUtilities.dp(12), AndroidUtilities.dp(6));
        ThemeBind.fillBackground(
                chip,
                Theme.createRoundRectDrawable(AndroidUtilities.dp(14),
                        Theme.getColor(Theme.key_groupcreate_spanBackground, resourcesProvider)),
                ThemeBind.of(Theme.key_groupcreate_spanBackground),
                resourcesProvider
        );
        ImageView icon = new ImageView(context);
        icon.setImageResource(unsigned ? R.drawable.msg_warning : R.drawable.msg_check_s);
        ThemeBind.colorFilter(icon, colorKey, resourcesProvider, PorterDuff.Mode.SRC_IN);
        chip.addView(icon, LayoutHelper.createLinear(14, 14, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));

        TextView label = createText(13, colorKey, false);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setText(signatureText(unsigned));
        chip.addView(label, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        return chip;
    }

    private CharSequence signatureText(boolean unsigned) {
        if (unsigned) {
            return LocaleController.getString(R.string.NextGramPluginInstallUnsignedTitle);
        }
        String signer = verified.signerSubject();
        if (TextUtils.isEmpty(signer)) {
            signer = PluginFormat.shortHash(verified.fingerprint());
        }
        return LocaleController.formatString(R.string.NextGramPluginInstallSignedBy, signer);
    }

    private TextView createText(float size, int colorKey, boolean bold) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        view.setGravity(Gravity.CENTER);
        if (bold) {
            view.setTypeface(AndroidUtilities.bold());
        }
        ThemeBind.textColor(view, colorKey, resourcesProvider);
        return view;
    }

    private static String errorMessage(Exception exception) {
        if (exception == null) {
            return LocaleController.getString(R.string.NextGramPluginInstallFailed);
        }
        if (exception instanceof dev.nextgram.plugin.host.PluginFormatException) {
            dev.nextgram.plugin.host.PluginFormatException formatException =
                    (dev.nextgram.plugin.host.PluginFormatException) exception;
            return formatException.code() + ": " + exception.getMessage();
        }
        return exception.getMessage() != null ? exception.getMessage() : exception.getClass().getSimpleName();
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private final class GlassInstallSheet extends BottomSheet {

        private final View activityDecor = activity.getWindow().getDecorView();
        private final GlassCaptureSourceCanvas capture = new GlassCaptureSourceCanvas();
        private final GlassPositionsArray capturePositions = new GlassPositionsArray(1);
        private final int[] decorLocation = new int[2];
        private final int[] sheetLocation = new int[2];
        private boolean captureDirty = true;
        private int captureWidth;
        private int captureHeight;
        private ViewTreeObserver decorObserver;
        private final ViewTreeObserver.OnPreDrawListener decorListener = () -> {
            captureDirty = true;
            getContainerView().invalidate();
            return true;
        };

        GlassInstallSheet() {
            super(PluginInstallSheet.this.context, false, PluginInstallSheet.this.resourcesProvider);
            occupyNavigationBar = true;
            doNotOverlayNavigationBar = true;
            setBackgroundColor(Color.TRANSPARENT);
            AndroidUtilities.setNavigationBarColor(this, Color.TRANSPARENT, false);
            getWindow().setNavigationBarContrastEnforced(false);
            AndroidUtilities.setLightNavigationBar(this,
                    AndroidUtilities.computePerceivedBrightness(getThemedColor(Theme.key_dialogBackground)) > .721);
        }

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            ViewGroup panel = getContainerView();
            GlassSourceColor fallback = glassEngine.createThemedColorSource(
                    () -> getThemedColor(Theme.key_dialogBackground));
            capture.setRootView(activityDecor);
            capture.setAllowDownsample(true);
            capture.setCapture((canvas, position) -> activityDecor.draw(canvas));

            GlassSourceRenderNode liquid = new GlassSourceRenderNode(fallback);
            liquid.setUnderSource(fallback);
            liquid.setGlassCaptureSourceCanvas(capture, GlassCaptureSourceCanvas.SourceIndex.GLASS);
            GlassSourceRenderNode frosted = new GlassSourceRenderNode(fallback);
            frosted.setUnderSource(fallback);
            frosted.setGlassCaptureSourceCanvas(capture, GlassCaptureSourceCanvas.SourceIndex.FROSTED_GLASS);
            BlurredBackgroundDrawableViewFactory factory =
                    new BlurredBackgroundDrawableViewFactory(liquid, frosted, fallback);
            factory.setLiquidGlassEffectAllowed(true);
            float radius = AndroidUtilities.dp(16);
            BlurredBackgroundDrawable glass = factory.create(panel,
                    BlurredBackgroundProviderImpl.frostedSheet(resourcesProvider));
            glass.setRadius(radius, radius, 0, 0, false);

            int left = panel.getPaddingLeft();
            int top = panel.getPaddingTop();
            int right = panel.getPaddingRight();
            int bottom = panel.getPaddingBottom();
            panel.setBackground(new InsetDrawable(glass, left, getBackgroundPaddingTop() - 1, right, 0) {
                @Override
                public void draw(Canvas canvas) {
                    if (canvas.isHardwareAccelerated() && GlassEngine.getCurrentGlassSettings().isBlurEnabled) {
                        boolean recaptured = updateCapture();
                        activityDecor.getLocationOnScreen(decorLocation);
                        panel.getLocationOnScreen(sheetLocation);
                        glass.setSourceOffset(sheetLocation[0] - decorLocation[0],
                                sheetLocation[1] - decorLocation[1]);
                        if (recaptured) {
                            glass.invalidateDisplayList();
                        }
                    }
                    super.draw(canvas);
                }
            });
            panel.setPadding(left, top, right, bottom);
        }

        @Override
        protected void processLegacyContainerInsets(WindowInsets insets) {
            super.processLegacyContainerInsets(insets);
            if (insets != null) {
                root.setPadding(0, 0, 0, insets.getInsets(
                        WindowInsets.Type.navigationBars() | WindowInsets.Type.displayCutout()).bottom);
            }
        }

        @Override
        protected void onStart() {
            super.onStart();
            decorObserver = activityDecor.getViewTreeObserver();
            decorObserver.addOnPreDrawListener(decorListener);
        }

        @Override
        protected void onStop() {
            if (decorObserver != null && decorObserver.isAlive()) {
                decorObserver.removeOnPreDrawListener(decorListener);
            }
            decorObserver = null;
            super.onStop();
        }

        @Override
        protected void onContainerTranslationYChanged(float translationY) {
            getContainerView().invalidate();
        }

        private boolean updateCapture() {
            int width = activityDecor.getWidth();
            int height = activityDecor.getHeight();
            if (width <= 0 || height <= 0
                    || !captureDirty && width == captureWidth && height == captureHeight) {
                return false;
            }
            if (width != captureWidth || height != captureHeight) {
                captureWidth = width;
                captureHeight = height;
                capturePositions.clear();
                capturePositions.add(0, 0, width, height);
                capture.setPositions(capturePositions);
            }
            capture.invalidate();
            captureDirty = false;
            return true;
        }
    }
}

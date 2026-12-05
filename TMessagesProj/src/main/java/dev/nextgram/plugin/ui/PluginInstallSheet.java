package dev.nextgram.plugin.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadialProgressView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginConsentPolicy;
import dev.nextgram.plugin.host.PluginManifest;
import dev.nextgram.plugin.host.PluginPermissionDiff;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.VerifiedPackage;
import dev.nextgram.plugin.v1.Permissions;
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
    private Bitmap blurredScreen;
    private int blurredOriginX;
    private int blurredOriginY;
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
        BottomSheet.Builder builder = new BottomSheet.Builder(context, false, resourcesProvider);
        builder.setCustomView(root);
        sheet = builder.create();
        sheet.setOnDismissListener(() -> {
            if (!handedOff && temporary) {
                file.delete();
            }
        });
        captureBlurredScreen();
        renderLoading();
        sheet.show();
        setupFrostedBackground();
        if (blurredScreen == null) {
            root.post(() -> {
                captureBlurredScreen();
                setupFrostedBackground();
            });
        }
        load();
    }

    private void captureBlurredScreen() {
        View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
        if (decor == null || decor.getWidth() <= 0 || decor.getHeight() <= 0) {
            return;
        }
        final float downscale = 8f;
        int width = Math.max(1, (int) (decor.getWidth() / downscale));
        int height = Math.max(1, (int) (decor.getHeight() / downscale));
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        int[] location = new int[2];
        decor.getLocationOnScreen(location);
        canvas.drawColor(Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider));
        canvas.scale(1f / downscale, 1f / downscale);
        canvas.translate(-location[0], -location[1]);
        try {
            decor.draw(canvas);
        } catch (Exception ignored) {
        }
        Utilities.stackBlurBitmap(bitmap, Math.max(8, Math.max(width, height) / 180));
        blurredScreen = bitmap;
        blurredOriginX = location[0];
        blurredOriginY = location[1];
    }

    private void setupFrostedBackground() {
        if (blurredScreen == null || blurredScreen.isRecycled()) {
            return;
        }
        if (!(root.getParent() instanceof FrameLayout)) {
            return;
        }
        FrameLayout container = (FrameLayout) root.getParent();
        boolean dark = Theme.isCurrentThemeDark();
        int tint = Theme.multAlpha(
                Theme.getColor(Theme.key_dialogBackground, resourcesProvider),
                dark ? 0.34f : 0.42f
        );
        int rim = dark ? 0x38FFFFFF : 0x70FFFFFF;
        container.setBackground(new FrostedScreenDrawable(
                container,
                blurredScreen,
                blurredOriginX,
                blurredOriginY,
                8f,
                AndroidUtilities.dp(16),
                tint,
                rim,
                AndroidUtilities.dpf2(0.6f)
        ));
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
        if (needsReview(manifest)) {
            handOff();
            return;
        }
        Set<String> grants = new LinkedHashSet<>();
        if (existing != null) {
            grants.addAll(existing.granted());
        }
        for (String permission : manifest.permissions()) {
            if (Permissions.isDefaultGranted(permission)) {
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

    private boolean needsReview(PluginManifest manifest) {
        if (existing != null
                && !PluginConsentPolicy.newlyAddedCritical(
                        PluginPermissionDiff.between(existing, manifest)
                ).isEmpty()) {
            return true;
        }
        for (String permission : manifest.permissions()) {
            if (existing != null && existing.granted().contains(permission)) {
                continue;
            }
            if (!Permissions.isDefaultGranted(permission)) {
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

    private static final class FrostedScreenDrawable extends Drawable {

        private final View owner;
        private final Bitmap bitmap;
        private final float originX;
        private final float originY;
        private final float downscale;
        private final float radius;
        private final float rimWidth;
        private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final BitmapShader shader;
        private final Matrix matrix = new Matrix();
        private final Path clipPath = new Path();
        private final RectF rect = new RectF();
        private final int[] location = new int[2];

        FrostedScreenDrawable(View owner, Bitmap bitmap, float originX, float originY, float downscale,
                              float radius, int tintColor, int rimColor, float rimWidth) {
            this.owner = owner;
            this.bitmap = bitmap;
            this.originX = originX;
            this.originY = originY;
            this.downscale = downscale;
            this.radius = radius;
            this.rimWidth = rimWidth;
            shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            bitmapPaint.setShader(shader);
            tintPaint.setColor(tintColor);
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(rimWidth);
            rimPaint.setColor(rimColor);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            rect.set(bounds);
            clipPath.reset();
            clipPath.addRoundRect(
                    rect,
                    new float[]{radius, radius, radius, radius, 0, 0, 0, 0},
                    Path.Direction.CW
            );
        }

        @Override
        public void draw(Canvas canvas) {
            if (bitmap.isRecycled()) {
                return;
            }
            owner.getLocationOnScreen(location);
            matrix.reset();
            matrix.postScale(downscale, downscale);
            matrix.postTranslate(originX - location[0], originY - location[1]);
            shader.setLocalMatrix(matrix);
            canvas.save();
            canvas.clipPath(clipPath);
            canvas.drawRect(rect, bitmapPaint);
            canvas.drawRect(rect, tintPaint);
            canvas.save();
            canvas.clipRect(rect.left, rect.top, rect.right, rect.top + radius + rimWidth);
            canvas.drawRoundRect(rect, radius, radius, rimPaint);
            canvas.restore();
            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}

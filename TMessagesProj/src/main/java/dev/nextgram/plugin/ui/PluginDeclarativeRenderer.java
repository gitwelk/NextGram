package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

import dev.nextgram.plugin.v1.ui.declarative.A11y;
import dev.nextgram.plugin.v1.ui.declarative.Align;
import dev.nextgram.plugin.v1.ui.declarative.Border;
import dev.nextgram.plugin.v1.ui.declarative.CanvasOp;
import dev.nextgram.plugin.v1.ui.declarative.Dimension;
import dev.nextgram.plugin.v1.ui.declarative.FontWeight;
import dev.nextgram.plugin.v1.ui.declarative.Insets;
import dev.nextgram.plugin.v1.ui.declarative.Justify;
import dev.nextgram.plugin.v1.ui.declarative.Role;
import dev.nextgram.plugin.v1.ui.declarative.SelectOption;
import dev.nextgram.plugin.v1.ui.declarative.Style;
import dev.nextgram.plugin.v1.ui.declarative.TextAlign;
import dev.nextgram.plugin.v1.ui.declarative.TextSpan;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;
import dev.nextgram.plugin.v1.ui.declarative.UiTreeValidator;
import dev.nextgram.plugin.v1.ui.declarative.Visibility;

/**
 * Maps a declarative tree to framework views. The renderer is host-owned: it
 * applies density, font scale, layout direction and tokens, and never calls into
 * plugin code while building or drawing the view hierarchy.
 */
public final class PluginDeclarativeRenderer {

    public interface ActionListener {
        void onAction(String action, String nodeKey, Object value);
    }

    public interface Host {
        int resolveColor(String token, int fallback);

        Drawable resolveImage(String src);

        boolean isRtl();
    }

    public interface TextResolver {
        String resolve(String text);
    }

    private final Context context;
    private final float density;
    private final float fontScale;
    private final ActionListener actions;
    private final Host host;
    private final TextResolver texts;

    public PluginDeclarativeRenderer(
            Context context, ActionListener actions, Host host) {
        this(context, actions, host, null);
    }

    public PluginDeclarativeRenderer(
            Context context, ActionListener actions, Host host, TextResolver texts) {
        this.context = context;
        this.actions = actions;
        this.host = host;
        this.texts = texts;
        this.density = context.getResources().getDisplayMetrics().density;
        this.fontScale = context.getResources().getConfiguration().fontScale;
    }

    public View render(UiNode root) {
        UiTreeValidator.Result result = UiTreeValidator.validate(root);
        if (!result.valid()) {
            throw new IllegalArgumentException(result.error());
        }
        return create(root);
    }

    private View create(UiNode node) {
        View view = createView(node);
        applyEffects(view, node);
        return view;
    }

    private View createView(UiNode node) {
        String type = node.type();
        switch (type) {
            case "column":
                return container(node, LinearLayout.VERTICAL);
            case "row":
                return container(node, LinearLayout.HORIZONTAL);
            case "stack":
                return stack(node);
            case "scroll":
                return scroll(node);
            case "list":
                return list(node);
            case "grid":
                return grid(node);
            case "text":
                return text(node);
            case "richText":
                return richText(node);
            case "image":
                return image(node);
            case "icon":
                return icon(node);
            case "button":
                return button(node);
            case "iconButton":
                return iconButton(node);
            case "textField":
                return textField(node);
            case "switch":
                return toggle(node);
            case "slider":
                return slider(node);
            case "select":
                return select(node);
            case "checkbox":
                return checkbox(node);
            case "spacer":
                return spacer(node);
            case "divider":
                return divider(node);
            case "card":
                return card(node);
            case "avatar":
                return avatar(node);
            case "badge":
                return badge(node);
            case "progress":
                return progress(node);
            case "canvas":
                return canvas(node);
            default:
                throw new IllegalArgumentException("Unknown node type: " + type);
        }
    }

    private View container(UiNode node, int orientation) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(orientation);
        applyCommon(layout, node, true);
        layout.setGravity(containerGravity(node.style(), orientation));
        addChildren(layout, node, node.children(), orientation);
        return layout;
    }

    private void addChildren(
            LinearLayout layout, UiNode node, List<UiNode> children, int orientation) {
        Style style = node.style();
        double gap = style != null && style.gap() != null ? style.gap() : 0;
        int count = children.size();
        boolean reverse = orientation == LinearLayout.HORIZONTAL && isRtl();
        for (int position = 0; position < count; position++) {
            int index = reverse ? count - 1 - position : position;
            UiNode child = children.get(index);
            LinearLayout.LayoutParams params =
                    (LinearLayout.LayoutParams) layoutParams(child, orientation);
            if (position > 0 && gap > 0) {
                if (orientation == LinearLayout.HORIZONTAL) {
                    params.leftMargin += dp(gap);
                } else {
                    params.topMargin += dp(gap);
                }
            }
            layout.addView(create(child), params);
        }
    }

    private int containerGravity(Style style, int orientation) {
        Align align = style != null ? style.align() : null;
        Justify justify = style != null ? style.justify() : null;
        int horizontal = orientation == LinearLayout.VERTICAL
                ? horizontalGravity(align)
                : horizontalGravity(justify);
        int vertical = orientation == LinearLayout.VERTICAL
                ? verticalGravity(justify)
                : verticalGravity(align);
        return horizontal | vertical;
    }

    private int horizontalGravity(Align align) {
        if (align == null) {
            return horizontalStart();
        }
        switch (align) {
            case CENTER:
                return Gravity.CENTER_HORIZONTAL;
            case END:
                return horizontalEnd();
            default:
                return horizontalStart();
        }
    }

    private int horizontalGravity(Justify justify) {
        if (justify == null) {
            return horizontalStart();
        }
        switch (justify) {
            case CENTER:
                return Gravity.CENTER_HORIZONTAL;
            case END:
                return horizontalEnd();
            default:
                return horizontalStart();
        }
    }

    private int horizontalStart() {
        return isRtl() ? Gravity.RIGHT : Gravity.LEFT;
    }

    private int horizontalEnd() {
        return isRtl() ? Gravity.LEFT : Gravity.RIGHT;
    }

    private boolean isRtl() {
        return host != null && host.isRtl();
    }

    private static int verticalGravity(Align align) {
        if (align == null) {
            return Gravity.TOP;
        }
        switch (align) {
            case CENTER:
                return Gravity.CENTER_VERTICAL;
            case END:
                return Gravity.BOTTOM;
            default:
                return Gravity.TOP;
        }
    }

    private static int verticalGravity(Justify justify) {
        if (justify == null) {
            return Gravity.TOP;
        }
        switch (justify) {
            case CENTER:
                return Gravity.CENTER_VERTICAL;
            case END:
                return Gravity.BOTTOM;
            default:
                return Gravity.TOP;
        }
    }

    private View stack(UiNode node) {
        android.widget.FrameLayout layout = new android.widget.FrameLayout(context);
        applyCommon(layout, node, true);
        for (UiNode child : node.children()) {
            layout.addView(create(child), layoutParams(child, LinearLayout.VERTICAL));
        }
        return layout;
    }

    private View scroll(UiNode node) {
        ScrollView scroll = new ScrollView(context);
        applyCommon(scroll, node, false);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(containerGravity(node.style(), LinearLayout.VERTICAL));
        addChildren(content, node, node.children(), LinearLayout.VERTICAL);
        scroll.addView(content);
        return scroll;
    }

    private View list(UiNode node) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        applyCommon(layout, node, false);
        layout.setGravity(containerGravity(node.style(), LinearLayout.VERTICAL));
        addChildren(layout, node, node.items(), LinearLayout.VERTICAL);
        return layout;
    }

    private View grid(UiNode node) {
        GridLayout layout = new GridLayout(context);
        int columns = node.columns() != null ? Math.max(1, node.columns()) : 2;
        layout.setColumnCount(columns);
        applyCommon(layout, node, false);
        for (UiNode item : node.items()) {
            layout.addView(create(item));
        }
        return layout;
    }

    private View text(UiNode node) {
        TextView view = new TextView(context);
        view.setText(localize(node.text()));
        view.setGravity((isRtl() ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        applyText(view, node);
        applyCommon(view, node, false);
        return view;
    }

    private View richText(UiNode node) {
        TextView view = new TextView(context);
        SpannableStringBuilder builder = new SpannableStringBuilder();
        for (TextSpan span : node.spans()) {
            if (span == null) {
                continue;
            }
            int start = builder.length();
            builder.append(localize(span.text()));
            int end = builder.length();
            if (span.bold() || span.italic()) {
                int style = span.bold() && span.italic()
                        ? Typeface.BOLD_ITALIC
                        : span.bold() ? Typeface.BOLD : Typeface.ITALIC;
                builder.setSpan(new StyleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        view.setText(builder);
        view.setGravity((isRtl() ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        applyText(view, node);
        applyCommon(view, node, false);
        return view;
    }

    private View image(UiNode node) {
        ImageView view = new ImageView(context);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (host != null && node.src() != null) {
            view.setImageDrawable(host.resolveImage(node.src()));
        }
        applyCommon(view, node, false);
        return view;
    }

    private View icon(UiNode node) {
        ImageView view = new ImageView(context);
        if (host != null && node.name() != null) {
            view.setImageDrawable(host.resolveImage("icon://" + node.name()));
        }
        applyCommon(view, node, false);
        return view;
    }

    private View button(UiNode node) {
        Button view = new Button(context);
        view.setText(localize(node.text()));
        view.setFocusableInTouchMode(true);
        applyText(view, node);
        applyCommon(view, node, false);
        view.setOnClickListener(ignored -> dispatch(node.action(), node.key(), null));
        return view;
    }

    private View iconButton(UiNode node) {
        ImageView view = new ImageView(context);
        if (host != null && node.name() != null) {
            view.setImageDrawable(host.resolveImage("icon://" + node.name()));
        }
        view.setFocusableInTouchMode(true);
        applyCommon(view, node, false);
        view.setOnClickListener(ignored -> dispatch(node.action(), node.key(), null));
        return view;
    }

    private View textField(UiNode node) {
        EditText view = new EditText(context);
        view.setInputType(InputType.TYPE_CLASS_TEXT);
        view.setGravity((isRtl() ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        view.setText(localize(node.value()));
        view.setHint(localize(node.placeholder()));
        view.addTextChangedListener(new SimpleTextWatcher(value ->
                dispatch(node.action(), node.key(), value)));
        applyText(view, node);
        applyCommon(view, node, false);
        return view;
    }

    private View toggle(UiNode node) {
        Switch view = new Switch(context);
        view.setChecked(Boolean.TRUE.equals(node.booleanValue()));
        view.setOnCheckedChangeListener((ignored, checked) ->
                dispatch(node.action(), node.key(), checked));
        applyCommon(view, node, false);
        return view;
    }

    private View slider(UiNode node) {
        SeekBar view = new SeekBar(context);
        int max = node.max() != null ? (int) Math.round(node.max()) : 100;
        view.setMax(Math.max(1, max));
        if (node.numericValue() != null) {
            view.setProgress((int) Math.round(node.numericValue()));
        }
        view.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    dispatch(node.action(), node.key(), progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        applyCommon(view, node, false);
        return view;
    }

    private View select(UiNode node) {
        Spinner view = new Spinner(context);
        java.util.List<String> labels = new java.util.ArrayList<>();
        for (SelectOption option : node.options()) {
            labels.add(localize(option.label()));
        }
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                context, android.R.layout.simple_spinner_dropdown_item, labels);
        view.setAdapter(adapter);
        view.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View selected, int position, long id) {
                if (position >= 0 && position < node.options().size()) {
                    dispatch(node.action(), node.key(), node.options().get(position).value());
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
        applyCommon(view, node, false);
        return view;
    }

    private View checkbox(UiNode node) {
        CheckBox view = new CheckBox(context);
        view.setText(localize(node.text()));
        view.setChecked(Boolean.TRUE.equals(node.booleanValue()));
        view.setOnCheckedChangeListener((ignored, checked) ->
                dispatch(node.action(), node.key(), checked));
        applyCommon(view, node, false);
        return view;
    }

    private View spacer(UiNode node) {
        View view = new View(context);
        applyCommon(view, node, false);
        return view;
    }

    private View divider(UiNode node) {
        View view = new View(context);
        view.setBackgroundColor(Color.argb(40, 128, 128, 128));
        applyCommon(view, node, false);
        return view;
    }

    private View card(UiNode node) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        applyCommon(layout, node, true);
        addChildren(layout, node, node.children(), LinearLayout.VERTICAL);
        return layout;
    }

    private View avatar(UiNode node) {
        TextView view = new TextView(context);
        String name = localize(node.name() != null ? node.name() : node.text());
        if (name != null && !name.isEmpty()) {
            view.setText(name.substring(0, 1).toUpperCase());
        }
        view.setGravity(Gravity.CENTER);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(Color.rgb(90, 120, 160));
        view.setBackground(background);
        view.setTextColor(Color.WHITE);
        applyCommon(view, node, false);
        return view;
    }

    private View badge(UiNode node) {
        TextView view = new TextView(context);
        view.setText(localize(node.text()));
        view.setTextSize(11 * fontScale);
        view.setGravity(Gravity.CENTER);
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(12 * density);
        background.setColor(Color.rgb(200, 60, 60));
        view.setBackground(background);
        view.setTextColor(Color.WHITE);
        applyCommon(view, node, false);
        return view;
    }

    private View progress(UiNode node) {
        ProgressBar view = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        int max = 100;
        view.setMax(max);
        if (node.numericValue() != null) {
            view.setProgress((int) Math.round(node.numericValue()));
        }
        applyCommon(view, node, false);
        return view;
    }

    private View canvas(UiNode node) {
        PluginCanvasView view = new PluginCanvasView(context);
        view.setDisplayList(localizeOps(node.ops()));
        view.setAction(node.action());
        view.setDensity(density);
        view.setGestureListener(new PluginCanvasView.GestureListener() {
            @Override
            public void onGesture(String action, float x, float y) {
                PluginHaptics.play(view, node.haptic());
                dispatch(action, node.key(), "tap:" + x + "," + y);
            }

            @Override
            public void onLongPress(String action, float x, float y) {
                PluginHaptics.play(view, node.longPressHaptic());
                dispatch(node.onLongPress(), node.key(), "longPress:" + x + "," + y);
            }

            @Override
            public void onDrag(String action, String phase, float x, float y) {
                dispatch(action, node.key(), "drag:" + phase + ":" + x + "," + y);
            }
        });
        applyCommon(view, node, false);
        return view;
    }

    private void applyEffects(View view, UiNode node) {
        Style style = node.style();
        if (style != null) {
            PluginBackdrop.apply(view, style, density, this::color);
        }
        PluginNodeMotion.applyEnter(view, context, node.enter());
        PluginNodeMotion.applyPulse(view, context, node.animate());
        PluginNodeTouch.apply(view, node, this::dispatch);
    }

    private void applyCommon(View view, UiNode node, boolean group) {
        Style style = node.style();
        if (style != null) {
            if (style.padding() != null) {
                Insets padding = style.padding();
                int start = dp(padding.start());
                int end = dp(padding.end());
                if (start == 0 && end == 0) {
                    start = dp(padding.left());
                    end = dp(padding.right());
                }
                int left = isRtl() ? end : start;
                int right = isRtl() ? start : end;
                view.setPadding(
                        left, dp(padding.top()), right, dp(padding.bottom()));
            }
            if (style.background() != null) {
                view.setBackgroundColor(color(style.background(), Color.TRANSPARENT));
            }
            if (style.radius() != null && group) {
                GradientDrawable background = new GradientDrawable();
                background.setCornerRadius(dp(style.radius()));
                if (style.background() != null) {
                    background.setColor(color(style.background(), Color.TRANSPARENT));
                }
                view.setBackground(background);
            }
            if (style.elevation() != null) {
                view.setElevation(dp(style.elevation()));
            }
            if (style.opacity() != null) {
                view.setAlpha((float) Math.max(0, Math.min(1, style.opacity())));
            }
            if (style.visibility() != null) {
                view.setVisibility(visibility(style.visibility()));
            }
            if (style.border() != null && group) {
                Border border = style.border();
                GradientDrawable background = new GradientDrawable();
                background.setStroke(dp(border.width()), color(border.color(), Color.TRANSPARENT));
                background.setCornerRadius(dp(border.radius()));
                if (style.background() != null) {
                    background.setColor(color(style.background(), Color.TRANSPARENT));
                }
                view.setBackground(background);
            }
        }
        if (node.a11y() != null) {
            applyAccessibility(view, node.a11y());
        } else if (node.text() != null) {
            view.setContentDescription(localize(node.text()));
        }
    }

    private void applyText(TextView view, UiNode node) {
        Style style = node.style();
        if (host != null && (style == null || style.color() == null)) {
            view.setTextColor(host.resolveColor("text.primary", view.getCurrentTextColor()));
        }
        if (style == null) {
            return;
        }
        if (style.fontSize() != null) {
            view.setTextSize((float) (style.fontSize() * fontScale));
        }
        if (style.color() != null) {
            view.setTextColor(color(style.color(), view.getCurrentTextColor()));
        }
        if (style.fontWeight() != null) {
            view.setTypeface(Typeface.DEFAULT, typefaceStyle(style.fontWeight()));
        }
        if (style.textAlign() != null) {
            view.setGravity(textGravity(style.textAlign()));
        }
    }

    private void applyAccessibility(View view, A11y a11y) {
        if (a11y.label() != null) {
            view.setContentDescription(localize(a11y.label()));
        }
        if (a11y.hint() != null && android.os.Build.VERSION.SDK_INT >= 26) {
            view.setTooltipText(localize(a11y.hint()));
        }
        if (a11y.stateDescription() != null && android.os.Build.VERSION.SDK_INT >= 30) {
            view.setStateDescription(localize(a11y.stateDescription()));
        }
        Boolean focusable = a11y.focusable();
        if (focusable != null) {
            view.setFocusable(focusable);
        }
        Integer order = a11y.focusOrder();
        if (order != null) {
            view.setFocusableInTouchMode(true);
            view.setNextFocusForwardId(View.NO_ID);
        }
        Role role = a11y.role();
        if (role != null) {
            if (role == Role.BUTTON || role == Role.LINK) {
                view.setClickable(true);
            } else if (role == Role.HEADING && android.os.Build.VERSION.SDK_INT >= 28) {
                view.setAccessibilityHeading(true);
            }
        }
    }

    private ViewGroup.LayoutParams layoutParams(UiNode node, int orientation) {
        Style style = node.style();
        int width = ViewGroup.LayoutParams.WRAP_CONTENT;
        int height = ViewGroup.LayoutParams.WRAP_CONTENT;
        float weight = 0;
        ViewGroup.MarginLayoutParams params;
        if (style != null) {
            width = dimension(style.width());
            height = dimension(style.height());
            if (style.flex() != null) {
                weight = (float) (double) style.flex();
            }
        }
        if (style == null || style.height() == null) {
            boolean horizontal = orientation == LinearLayout.HORIZONTAL;
            if ("divider".equals(node.type())) {
                if (horizontal) {
                    width = dp(1);
                } else {
                    height = dp(1);
                }
            } else if ("spacer".equals(node.type())) {
                if (horizontal) {
                    width = 0;
                } else {
                    height = 0;
                }
            }
        }
        params = new LinearLayout.LayoutParams(width, height, weight);
        if (style != null && style.margin() != null) {
            Insets margin = style.margin();
            int start = dp(margin.start());
            int end = dp(margin.end());
            if (start == 0 && end == 0) {
                start = dp(margin.left());
                end = dp(margin.right());
            }
            params.leftMargin = isRtl() ? end : start;
            params.rightMargin = isRtl() ? start : end;
            params.topMargin = dp(margin.top());
            params.bottomMargin = dp(margin.bottom());
        }
        return params;
    }

    private int dimension(Dimension dimension) {
        if (dimension == null) {
            return ViewGroup.LayoutParams.WRAP_CONTENT;
        }
        if (!dimension.isDp()) {
            return dimension.type() == Dimension.Type.MATCH
                    ? ViewGroup.LayoutParams.MATCH_PARENT
                    : ViewGroup.LayoutParams.WRAP_CONTENT;
        }
        return dp(dimension.dp());
    }

    private int textGravity(TextAlign align) {
        switch (align) {
            case CENTER:
                return Gravity.CENTER;
            case END:
                return isRtl() ? Gravity.LEFT : Gravity.RIGHT;
            case START:
            default:
                return isRtl() ? Gravity.RIGHT : Gravity.LEFT;
        }
    }

    private static int typefaceStyle(FontWeight weight) {
        switch (weight) {
            case BOLD:
                return Typeface.BOLD;
            case MEDIUM:
                return Typeface.NORMAL;
            default:
                return Typeface.NORMAL;
        }
    }

    private static int visibility(Visibility visibility) {
        switch (visibility) {
            case HIDDEN:
                return View.INVISIBLE;
            case GONE:
                return View.GONE;
            case VISIBLE:
            default:
                return View.VISIBLE;
        }
    }

    private String localize(String value) {
        return texts != null ? texts.resolve(value) : value;
    }

    private List<CanvasOp> localizeOps(List<CanvasOp> ops) {
        if (texts == null || ops == null || ops.isEmpty()) {
            return ops;
        }
        List<CanvasOp> localized = new java.util.ArrayList<>(ops.size());
        for (CanvasOp op : ops) {
            if (op != null && op.op() == CanvasOp.Op.TEXT) {
                localized.add(CanvasOp.text(
                        localize(op.text()), op.x(), op.y(), op.size(), op.color(), op.align()));
            } else {
                localized.add(op);
            }
        }
        return localized;
    }

    private int color(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        if (value.startsWith("#")) {
            try {
                return Color.parseColor(value);
            } catch (IllegalArgumentException error) {
                return fallback;
            }
        }
        return host != null ? host.resolveColor(value, fallback) : fallback;
    }

    private int dp(double value) {
        return (int) Math.round(value * density);
    }

    private void dispatch(String action, String nodeKey, Object value) {
        if (actions != null && action != null) {
            actions.onAction(action, nodeKey, value);
        }
    }

    private static final class SimpleTextWatcher implements android.text.TextWatcher {
        private final java.util.function.Consumer<String> consumer;

        private SimpleTextWatcher(java.util.function.Consumer<String> consumer) {
            this.consumer = consumer;
        }

        @Override
        public void beforeTextChanged(CharSequence text, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence text, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(android.text.Editable editable) {
            consumer.accept(editable.toString());
        }
    }
}

package com.mastercook777.heimdall;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** A passive layout comparison. Only the footer action can hand a scheme to the editor. */
final class HomeLayoutSettingsView extends LinearLayout {
    private final WidgetLayout saved;
    private final boolean draftPending;
    private final Runnable edit;
    private final Consumer<WidgetLayout> stage;
    private final Map<HomeLayoutPreset, WidgetLayout> layouts = new LinkedHashMap<>();
    private final Map<HomeLayoutPreset, LinearLayout> choices = new LinkedHashMap<>();
    private final TextView previewTitle;
    private final TextView state;
    private final Diagram preview;
    private final Button showCurrent;
    private final TextView changes;
    private final Button primary;
    private HomeLayoutPreset selection;

    HomeLayoutSettingsView(Context context, String profileName, WidgetLayout saved,
                           boolean draftPending, Runnable back, Runnable edit,
                           Consumer<WidgetLayout> stage) {
        super(context);
        this.saved = saved;
        this.draftPending = draftPending;
        this.edit = edit;
        this.stage = stage;
        setOrientation(VERTICAL);

        ScrollView scroll = new ScrollView(context);
        scroll.setBackground(HeimdallUi.settingsContentPanel(context, 12));
        scroll.setFillViewport(true);
        addView(scroll, new LayoutParams(-1, 0, 1));
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(VERTICAL);
        body.setPadding(dp(14), dp(7), dp(14), dp(6));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        LinearLayout title = new LinearLayout(context);
        title.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(title, new LayoutParams(-1, -2));
        title.addView(LibraryPageUi.label(context, string(R.string.settings_category_main),
                HeimdallUi.TYPE_EDITOR_TITLE, true), new LayoutParams(0, -2, 1));
        TextView scope = detail(string(R.string.home_layout_profile_scope, profileName));
        scope.setGravity(Gravity.END);
        scope.setMaxLines(2);
        scope.setEllipsize(TextUtils.TruncateAt.END);
        title.addView(scope, new LayoutParams(0, -2, 2));

        LinearLayout heading = new LinearLayout(context);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams headingParams = new LayoutParams(-1, -2);
        heading.setMinimumHeight(dp(40));
        body.addView(heading, headingParams);
        previewTitle = LibraryPageUi.label(context, "", HeimdallUi.TYPE_BODY, true);
        heading.addView(previewTitle, new LayoutParams(0, -2, 1));
        state = detail("");
        state.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        heading.addView(state, new LayoutParams(-2, -2));
        showCurrent = LibraryPageUi.action(context, string(R.string.home_layout_show_current),
                () -> select(null));
        showCurrent.setPadding(dp(6), 0, dp(2), 0);
        heading.addView(showCurrent, new LayoutParams(-2, dp(40)));
        preview = new Diagram(context, saved, true);
        LayoutParams previewParams = new LayoutParams(-1, dp(101));
        previewParams.bottomMargin = dp(7);
        body.addView(preview, previewParams);

        body.addView(LibraryPageUi.divider(context));
        TextView schemes = LibraryPageUi.label(context, string(R.string.home_layout_schemes),
                HeimdallUi.TYPE_BODY, true);
        LayoutParams schemesParams = new LayoutParams(-1, -2);
        schemesParams.topMargin = dp(5);
        schemesParams.bottomMargin = dp(3);
        body.addView(schemes, schemesParams);

        LinearLayout row = new LinearLayout(context);
        row.setBaselineAligned(false);
        body.addView(row, new LayoutParams(-1, -2));
        for (HomeLayoutPreset preset : HomeLayoutPreset.values()) {
            WidgetLayout layout = preset.create(saved);
            layouts.put(preset, layout);
            LinearLayout choice = new LinearLayout(context);
            choice.setOrientation(VERTICAL);
            choice.setPadding(dp(4), dp(4), dp(4), dp(4));
            choice.setGravity(Gravity.CENTER_HORIZONTAL);
            choice.setFocusable(true);
            choice.setContentDescription(string(preset.title) + ", " + string(preset.detail));
            choice.setOnClickListener(view -> select(preset));
            choices.put(preset, choice);
            LayoutParams choiceParams = new LayoutParams(0, -2, 1);
            if (row.getChildCount() > 0) choiceParams.setMarginStart(dp(5));
            row.addView(choice, choiceParams);
            choice.addView(new Diagram(context, layout, false), new LayoutParams(-1, dp(35)));
            TextView label = LibraryPageUi.label(context, string(preset.title),
                    HeimdallUi.TYPE_HELP, true);
            label.setGravity(Gravity.CENTER);
            label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            choice.addView(label, new LayoutParams(-1, -2));
            TextView description = detail(string(preset.detail));
            description.setGravity(Gravity.CENTER);
            description.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            choice.addView(description, new LayoutParams(-1, -2));
        }

        changes = detail("");
        LayoutParams changesParams = new LayoutParams(-1, -2);
        changesParams.topMargin = dp(6);
        body.addView(changes, changesParams);

        LinearLayout footer = new LinearLayout(context);
        LayoutParams footerParams = new LayoutParams(-1, dp(HeimdallUi.HEIGHT_SETTINGS_FOOTER));
        footerParams.topMargin = dp(6);
        addView(footer, footerParams);
        Button backButton = LibraryPageUi.action(context, string(R.string.common_back), back);
        footer.addView(backButton, new LayoutParams(0, -1, 1));
        primary = LibraryPageUi.action(context, "", this::performPrimaryAction);
        HeimdallUi.applyPrimaryActionButton(context, primary);
        LayoutParams primaryParams = new LayoutParams(0, -1, 2);
        primaryParams.setMarginStart(dp(6));
        footer.addView(primary, primaryParams);
        select(null);
    }

    private void select(HomeLayoutPreset preset) {
        selection = preset;
        boolean showingSaved = preset == null;
        WidgetLayout layout = showingSaved ? saved : layouts.get(preset);
        preview.show(layout);
        previewTitle.setText(string(showingSaved ? R.string.home_layout_current : preset.title));
        state.setText(string(showingSaved ? R.string.home_layout_saved : R.string.home_layout_preview));
        state.setTextColor(showingSaved ? HeimdallUi.mutedTextColor(getContext())
                : HeimdallUi.accent(getContext()));
        showCurrent.setVisibility(showingSaved ? GONE : VISIBLE);
        primary.setText(string(showingSaved
                ? (draftPending ? R.string.home_layout_continue : R.string.home_layout_edit)
                : R.string.home_layout_use_draft));
        for (Map.Entry<HomeLayoutPreset, LinearLayout> entry : choices.entrySet()) {
            LinearLayout choice = entry.getValue();
            choice.setSelected(entry.getKey() == preset);
            choice.setBackground(choiceBackground(choice.isSelected()));
        }
        changes.setText(showingSaved ? string(draftPending ? R.string.home_layout_draft_pending
                : R.string.home_layout_preview_hint) : describeChanges(layout));
    }

    private void performPrimaryAction() {
        if (selection == null) {
            edit.run();
        } else {
            stage.accept(layouts.get(selection).copy());
        }
    }

    private String describeChanges(WidgetLayout layout) {
        Set<String> keptIds = new LinkedHashSet<>();
        Set<String> stagedTypes = new LinkedHashSet<>();
        Set<String> keptTypes = new LinkedHashSet<>();
        Set<String> replacedTypes = new LinkedHashSet<>();
        Set<String> removedTypes = new LinkedHashSet<>();
        for (WidgetLayout.Item item : layout.items) {
            keptIds.add(item.itemId);
            stagedTypes.add(item.type);
        }
        for (WidgetLayout.Item item : saved.items) {
            String name = WidgetGridEditor.widgetTypeLabel(getContext(), item.type);
            if (keptIds.contains(item.itemId)) keptTypes.add(name);
            else if (stagedTypes.contains(item.type)) replacedTypes.add(name);
            else removedTypes.add(name);
        }
        List<String> summary = new ArrayList<>();
        if (!removedTypes.isEmpty()) {
            summary.add(string(R.string.home_layout_removed, TextUtils.join(" / ", removedTypes)));
        }
        if (!replacedTypes.isEmpty()) {
            summary.add(string(R.string.home_layout_replaced, TextUtils.join(" / ", replacedTypes)));
        }
        if (!keptTypes.isEmpty()) {
            summary.add(string(R.string.home_layout_kept, TextUtils.join(" / ", keptTypes)));
        }
        String saveHint = string(R.string.home_layout_save_hint);
        return summary.isEmpty() ? saveHint : TextUtils.join(" · ", summary) + "\n" + saveHint;
    }

    private RippleDrawable choiceBackground(boolean selected) {
        int accent = HeimdallUi.accent(getContext());
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(7));
        background.setColor(selected ? (accent & 0x00FFFFFF) | 0x20000000 : Color.TRANSPARENT);
        if (selected) background.setStroke(dp(1), accent);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(7));
        return new RippleDrawable(ColorStateList.valueOf((accent & 0x00FFFFFF) | 0x28000000),
                background, mask);
    }

    private TextView detail(String value) {
        TextView label = LibraryPageUi.label(getContext(), value, HeimdallUi.TYPE_HELP, false);
        label.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        return label;
    }

    private String string(int resource, Object... arguments) {
        return UiText.string(getContext(), resource, arguments);
    }

    private int dp(int value) {
        return HeimdallUi.dp(getContext(), value);
    }

    private static final class Diagram extends View {
        private final TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final ThemeComponentColors colors;
        private final int textColor;
        private final float corner;
        private final boolean labelled;
        private WidgetLayout layout;

        Diagram(Context context, WidgetLayout layout, boolean labelled) {
            super(context);
            this.labelled = labelled;
            colors = HeimdallUi.componentColors(context);
            textColor = HeimdallUi.textColor(context);
            corner = HeimdallUi.dp(context, labelled ? 6 : 3);
            paint.setTypeface(HeimdallUi.typeface(true));
            paint.setTextSize(12 * context.getResources().getDisplayMetrics().scaledDensity);
            show(layout);
        }

        void show(WidgetLayout layout) {
            this.layout = layout;
            if (labelled) {
                Set<String> labels = new LinkedHashSet<>();
                for (WidgetLayout.Item item : layout.items) {
                    labels.add(WidgetGridEditor.widgetTypeLabel(getContext(), item.type));
                }
                setContentDescription(labels.isEmpty()
                        ? UiText.string(getContext(), R.string.home_layout_empty)
                        : TextUtils.join(", ", labels));
            } else {
                setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cell = Math.min((float) getWidth() / layout.columns,
                    (float) getHeight() / layout.rows);
            float left = (getWidth() - cell * layout.columns) / 2f;
            float top = (getHeight() - cell * layout.rows) / 2f;
            float gap = HeimdallUi.dp(getContext(), labelled ? 2 : 1);
            paint.setColor(colors.structuralDivider);
            box.set(left, top, left + cell * layout.columns, top + cell * layout.rows);
            canvas.drawRoundRect(box, corner, corner, paint);
            for (WidgetLayout.Item item : layout.items) {
                box.set(left + item.x * cell + gap, top + item.y * cell + gap,
                        left + (item.x + item.w) * cell - gap,
                        top + (item.y + item.h) * cell - gap);
                if (box.isEmpty()) continue;
                paint.setColor(colors.gridPreview(WidgetGridEditor.gridColorSlot(item.type)));
                canvas.drawRoundRect(box, corner, corner, paint);
                if (labelled && box.height() >= paint.getTextSize() && box.width() > gap * 4) {
                    drawLabel(canvas, item.type, gap);
                }
            }
        }

        private void drawLabel(Canvas canvas, String type, float gap) {
            CharSequence text = TextUtils.ellipsize(WidgetGridEditor.widgetTypeLabel(getContext(), type),
                    paint, box.width() - gap * 4, TextUtils.TruncateAt.END);
            paint.setColor(textColor);
            float x = box.centerX() - paint.measureText(text, 0, text.length()) / 2f;
            float y = box.centerY() - (paint.ascent() + paint.descent()) / 2f;
            canvas.drawText(text, 0, text.length(), x, y, paint);
        }
    }
}

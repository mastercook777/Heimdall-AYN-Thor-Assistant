package com.mastercook777.heimdall;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Controls and in-window panels for the non-focusable Grid editor. */
final class WidgetGridEditorPanel extends FrameLayout {
    private final LinearLayout chrome;
    private final LinearLayout canvas;
    private final TextView selection;
    private final TextView feedback;
    private final TextView draftStatus;
    private final Button add;
    private final Button copy;
    private final Button remove;
    private final Button reset;
    private final Button back;
    private final Button save;
    private FrameLayout overlay;
    private WidgetGridEditor editor;
    private String selectionHint = "";

    WidgetGridEditorPanel(Context context, String profileName) {
        super(context);
        setBackgroundColor(HeimdallUi.background(context));
        chrome = column();
        chrome.setPadding(dp(14), dp(9), dp(14), dp(8));
        addView(chrome, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout top = row();
        LinearLayout titleBlock = column();
        titleBlock.addView(label(R.string.grid_editor_layout_heading, HeimdallUi.TYPE_EDITOR_TITLE, true));
        TextView profile = muted(UiText.string(context, R.string.grid_editor_profile_size,
                profileName, WidgetGridEditor.COLUMNS, WidgetGridEditor.ROWS));
        profile.setSingleLine(true);
        profile.setEllipsize(TextUtils.TruncateAt.END);
        titleBlock.addView(profile);
        top.addView(titleBlock, new LinearLayout.LayoutParams(0, -2, 1));
        add = action(R.string.grid_editor_add_module, false);
        add.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_add, 0, 0, 0);
        add.setCompoundDrawablePadding(dp(5));
        add.setCompoundDrawableTintList(ColorStateList.valueOf(HeimdallUi.textColor(context)));
        HeimdallUi.applySecondaryButton(context, add);
        top.addView(add, new LinearLayout.LayoutParams(-2, dp(42)));
        chrome.addView(top, new LinearLayout.LayoutParams(-1, dp(44)));

        canvas = column();
        LinearLayout.LayoutParams canvasParams = new LinearLayout.LayoutParams(-1, 0, 1);
        canvasParams.setMargins(0, dp(5), 0, dp(4));
        chrome.addView(canvas, canvasParams);

        LinearLayout inspector = row();
        selection = label(R.string.grid_editor_select_module, HeimdallUi.TYPE_BODY, true);
        selection.setMaxLines(2);
        selection.setEllipsize(TextUtils.TruncateAt.END);
        inspector.addView(selection, new LinearLayout.LayoutParams(0, -2, 1));
        copy = action(R.string.grid_editor_copy, false);
        remove = action(R.string.grid_editor_delete, false);
        remove.setTextColor(HeimdallUi.semanticColor(context, HeimdallUi.SEMANTIC_ERROR));
        inspector.addView(copy, new LinearLayout.LayoutParams(-2, -1));
        inspector.addView(remove, new LinearLayout.LayoutParams(-2, -1));
        chrome.addView(inspector, new LinearLayout.LayoutParams(-1, dp(42)));
        chrome.addView(LibraryPageUi.divider(context));

        feedback = muted(UiText.string(context, R.string.grid_editor_help));
        feedback.setMaxLines(2);
        feedback.setEllipsize(TextUtils.TruncateAt.END);
        feedback.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        chrome.addView(feedback, new LinearLayout.LayoutParams(-1, dp(34)));
        chrome.addView(LibraryPageUi.divider(context));

        LinearLayout footer = row();
        draftStatus = label(R.string.grid_editor_saved_status, HeimdallUi.TYPE_HELP, true);
        draftStatus.setMaxLines(2);
        draftStatus.setEllipsize(TextUtils.TruncateAt.END);
        draftStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        footer.addView(draftStatus, new LinearLayout.LayoutParams(0, -2, 1));
        reset = action(R.string.grid_editor_restore_default, false);
        back = action(R.string.common_back, false);
        save = action(R.string.grid_editor_save_layout, true);
        footer.addView(reset, new LinearLayout.LayoutParams(-2, -1));
        footer.addView(back, new LinearLayout.LayoutParams(-2, -1));
        footer.addView(save, new LinearLayout.LayoutParams(-2, -1));
        chrome.addView(footer, new LinearLayout.LayoutParams(-1, dp(43)));
        setDraftDirty(false);
        setSelection(null, "", false);
    }

    void bindEditor(WidgetGridEditor grid, Runnable commit, Runnable leave, Runnable discard) {
        editor = grid;
        canvas.addView(grid, new LinearLayout.LayoutParams(-1, -1));
        add.setOnClickListener(view -> {
            if (!grid.isManipulating()) showModulePicker();
        });
        copy.setOnClickListener(view -> {
            if (!grid.isManipulating()) grid.duplicateSelectedWidget();
        });
        remove.setOnClickListener(view -> {
            if (!grid.isManipulating()) grid.deleteSelectedWidget();
        });
        reset.setOnClickListener(view -> {
            if (grid.isManipulating()) return;
            LinearLayout panel = decision(R.string.grid_editor_reset_confirm,
                    R.string.grid_editor_reset_preview);
            LinearLayout actions = row();
            addDecisionAction(actions, R.string.common_cancel, false, false, this::dismissOverlay);
            addDecisionAction(actions, R.string.grid_editor_restore_default, true, false, () -> {
                dismissOverlay();
                grid.resetPreview();
            });
            panel.addView(actions);
            showOverlay(panel, Gravity.CENTER);
        });
        back.setOnClickListener(view -> {
            if (grid.isManipulating()) return;
            if (!save.isEnabled()) {
                leave.run();
                return;
            }
            LinearLayout panel = decision(R.string.grid_editor_unsaved_status,
                    R.string.grid_editor_return_explanation);
            LinearLayout actions = row();
            addDecisionAction(actions, R.string.grid_editor_keep_draft, true, false, leave);
            addDecisionAction(actions, R.string.grid_editor_continue, false, false,
                    this::dismissOverlay);
            addDecisionAction(actions, R.string.grid_draft_discard, false, true, discard);
            panel.addView(actions);
            showOverlay(panel, Gravity.CENTER);
        });
        save.setOnClickListener(view -> {
            if (!grid.isManipulating()) commit.run();
        });
    }

    void setSelection(WidgetLayout.Item item, String name, boolean canCopy) {
        selection.setText(item == null ? UiText.string(getContext(), R.string.grid_editor_select_module)
                : UiText.string(getContext(), R.string.grid_editor_selection_summary,
                        name, item.w, item.h));
        copy.setVisibility(canCopy ? VISIBLE : GONE);
        remove.setVisibility(item == null ? GONE : VISIBLE);
    }

    void setDraftDirty(boolean dirty) {
        draftStatus.setText(UiText.string(getContext(), dirty
                ? R.string.grid_editor_unsaved_status : R.string.grid_editor_saved_status));
        draftStatus.setTextColor(dirty ? HeimdallUi.componentColors(getContext()).gridDraftWarning
                : HeimdallUi.textColor(getContext()));
        save.setEnabled(dirty);
        save.setAlpha(dirty ? 1f : 0.48f);
    }

    void setSelectionHint(String hint) {
        if (selectionHint.equals(hint)) return;
        selectionHint = hint;
        setFeedback("", false);
    }

    void setFeedback(String message, boolean error) {
        String detail = message.isEmpty() ? selectionHint : message;
        if (detail.isEmpty()) detail = UiText.string(getContext(), R.string.grid_editor_help);
        feedback.setText(detail);
        feedback.setTextColor(error
                ? HeimdallUi.semanticColor(getContext(), HeimdallUi.SEMANTIC_ERROR)
                : HeimdallUi.mutedTextColor(getContext()));
    }

    private void showModulePicker() {
        LinearLayout sheet = surface();
        LinearLayout header = row();
        header.addView(label(R.string.grid_editor_add_module, HeimdallUi.TYPE_EDITOR_TITLE, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        Button cancel = action(R.string.common_cancel, false);
        cancel.setOnClickListener(view -> dismissOverlay());
        header.addView(cancel, new LinearLayout.LayoutParams(-2, dp(42)));
        sheet.addView(header);

        ScrollView scroll = new ScrollView(getContext());
        LinearLayout groups = row();
        groups.setGravity(Gravity.TOP);
        LinearLayout controls = addGroup(groups, R.string.grid_editor_group_controls, false);
        addChoice(controls, WidgetLayout.TYPE_MACRO_GROUP, R.drawable.ic_macro,
                R.string.grid_editor_choice_macro);
        addChoice(controls, WidgetLayout.TYPE_KEYBOARD_PAD, R.drawable.ic_keyboard_full,
                R.string.grid_editor_choice_keypad);
        addChoice(controls, WidgetLayout.TYPE_TOUCHPAD, R.drawable.ic_touchpad,
                R.string.grid_editor_choice_touch);

        LinearLayout helpers = addGroup(groups, R.string.grid_editor_group_helpers, true);
        addChoice(helpers, WidgetLayout.TYPE_QUICK_ACTIONS, R.drawable.ic_overview,
                R.string.grid_editor_choice_quick);
        addChoice(helpers, WidgetLayout.TYPE_MAGNIFIER, R.drawable.ic_fullscreen,
                R.string.grid_editor_choice_portal);
        addChoice(helpers, WidgetLayout.TYPE_TRANSLATION, R.drawable.ic_guide,
                R.string.grid_editor_choice_translation);
        addChoice(helpers, WidgetLayout.TYPE_CANVAS, R.drawable.ic_map,
                R.string.grid_editor_choice_canvas);
        addChoice(helpers, WidgetLayout.TYPE_HARDWARE_MONITOR, R.drawable.ic_overview,
                R.string.grid_editor_choice_monitor);
        scroll.addView(groups, new ScrollView.LayoutParams(-1, -2));
        sheet.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        sheet.addView(LibraryPageUi.divider(getContext()));
        TextView note = muted(UiText.string(getContext(), R.string.grid_editor_add_full_hint));
        note.setPadding(0, dp(5), 0, 0);
        sheet.addView(note);
        showOverlay(sheet, Gravity.BOTTOM);
    }

    private LinearLayout addGroup(LinearLayout parent, int label, boolean second) {
        LinearLayout group = column();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        if (second) params.setMarginStart(dp(12));
        parent.addView(group, params);
        group.addView(muted(UiText.string(getContext(), label)));
        return group;
    }

    private void addChoice(LinearLayout group, String type, int iconRes, int detailRes) {
        Context context = getContext();
        int limit = editor.addLimit(type);
        group.addView(LibraryPageUi.divider(context));
        LinearLayout option = row();
        option.setMinimumHeight(dp(44));
        option.setPadding(dp(2), dp(3), dp(2), dp(3));
        boolean available = limit == 0;
        option.setBackground(LibraryPageUi.feedback(context));
        ImageView icon = icon(iconRes, HeimdallUi.mutedTextColor(context));
        option.addView(icon, new LinearLayout.LayoutParams(dp(17), dp(17)));

        String name = editor.widgetTypeLabel(type);
        String detail = UiText.string(context, available ? detailRes : limit);
        LinearLayout copy = column();
        copy.setPadding(dp(6), 0, dp(4), 0);
        copy.addView(LibraryPageUi.label(context, name, HeimdallUi.TYPE_BODY, true));
        TextView hint = muted(detail);
        hint.setMaxLines(2);
        hint.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(hint);
        option.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        if (available) {
            option.addView(icon(R.drawable.ic_add, HeimdallUi.accent(context)),
                    new LinearLayout.LayoutParams(dp(15), dp(15)));
            option.setFocusable(true);
            option.setOnClickListener(view -> {
                if (editor.addWidget(type)) dismissOverlay();
            });
        } else {
            option.setEnabled(false);
            option.setAlpha(0.65f);
        }
        option.setContentDescription(name + ", " + detail);
        group.addView(option, new LinearLayout.LayoutParams(-1, -2));
    }

    private void showOverlay(LinearLayout panel, int gravity) {
        dismissOverlay();
        overlay = new FrameLayout(getContext());
        overlay.setBackgroundColor(0x70000000);
        overlay.setOnClickListener(view -> dismissOverlay());
        panel.setClickable(true);
        int horizontalMargin = gravity == Gravity.CENTER ? dp(30) : dp(9);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -2,
                gravity | Gravity.CENTER_HORIZONTAL);
        params.setMargins(horizontalMargin, dp(8), horizontalMargin, dp(8));
        overlay.addView(panel, params);
        chrome.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        addView(overlay, new FrameLayout.LayoutParams(-1, -1));
    }

    private void dismissOverlay() {
        if (overlay == null) return;
        removeView(overlay);
        overlay = null;
        chrome.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }

    private LinearLayout decision(int title, int message) {
        LinearLayout panel = surface();
        panel.addView(label(title, HeimdallUi.TYPE_EDITOR_TITLE, true));
        TextView help = muted(UiText.string(getContext(), message));
        help.setPadding(0, dp(4), 0, dp(8));
        panel.addView(help);
        return panel;
    }

    private void addDecisionAction(LinearLayout row, int label, boolean primary, boolean danger,
            Runnable click) {
        Button button = action(label, primary);
        if (danger) {
            button.setTextColor(HeimdallUi.semanticColor(getContext(), HeimdallUi.SEMANTIC_ERROR));
        }
        button.setOnClickListener(view -> click.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(44), 1);
        params.setMarginEnd(dp(3));
        row.addView(button, params);
    }

    private LinearLayout surface() {
        Context context = getContext();
        LinearLayout panel = column();
        panel.setPadding(dp(12), dp(8), dp(12), dp(9));
        panel.setBackground(HeimdallUi.isFreyaFamily(context)
                ? HeimdallUi.cncFlush(context, HeimdallUi.RADIUS_PANEL)
                : HeimdallUi.glassSurface(context, ThemeGlassColors.OVERLAY,
                        HeimdallUi.RADIUS_PANEL, 2));
        return panel;
    }

    private Button action(int label, boolean primary) {
        Context context = getContext();
        Button button = LibraryPageUi.action(context, UiText.string(context, label), () -> {});
        if (primary) HeimdallUi.applyPrimaryActionButton(context, button);
        button.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        button.setMaxLines(2);
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setPadding(dp(6), 0, dp(6), 0);
        return button;
    }

    private TextView label(int label, int size, boolean bold) {
        return LibraryPageUi.label(getContext(), UiText.string(getContext(), label), size, bold);
    }

    private TextView muted(String value) {
        TextView text = LibraryPageUi.label(getContext(), value, HeimdallUi.TYPE_HELP, false);
        text.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        return text;
    }

    private ImageView icon(int resource, int tint) {
        ImageView icon = new ImageView(getContext());
        icon.setImageResource(resource);
        icon.setColorFilter(tint);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private int dp(int value) {
        return LibraryPageUi.dp(getContext(), value);
    }
}

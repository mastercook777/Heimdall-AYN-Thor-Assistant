package com.mastercook777.heimdall;

import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Macro module selection and a passive preview of the current Profile's draft. */
final class MacroModuleSettingsView extends LinearLayout {
    private final AssistantActivity activity;
    private final GameProfile profile;
    private final MacroSettingsDraft draft;
    private final HorizontalScrollView moduleScroll;
    private final ScrollView bodyScroll;
    private final List<Button> moduleTabs = new ArrayList<>();
    private final Map<String, Drawable.ConstantState> previewIcons = new HashMap<>();
    private final LinearLayout board;
    private final TextView gridSize;
    private final SettingsSwitch rightHand;
    private final SettingsSwitch iconOnly;
    private final AssistantActivity.NumberStepper firstCounter;
    private final AssistantActivity.NumberStepper countCounter;
    private final AssistantActivity.NumberStepper columnCounter;
    private final AssistantActivity.NumberStepper rowCounter;
    private final TextView status;
    private final Button save;
    private final Button reset;
    private boolean bindingSwitches;

    MacroModuleSettingsView(AssistantActivity activity, GameProfile profile, MacroSettingsDraft draft,
                            Runnable back, Runnable openLayout, Runnable openMapping,
                            Consumer<String> openMacros, Runnable onSave) {
        super(activity);
        this.activity = activity;
        this.profile = profile;
        this.draft = draft;
        setOrientation(VERTICAL);

        LinearLayout surface = vertical();
        surface.setBackground(HeimdallUi.settingsContentPanel(activity, 12));
        surface.setPadding(dp(14), dp(7), dp(12), dp(3));
        addView(surface, new LayoutParams(-1, 0, 1));

        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(34));
        surface.addView(header, new LayoutParams(-1, -2));
        header.addView(LibraryPageUi.label(activity, string(R.string.settings_category_macros),
                HeimdallUi.TYPE_EDITOR_TITLE, true), new LayoutParams(-1, -2));

        LinearLayout toolbar = new LinearLayout(activity);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        surface.addView(toolbar, new LayoutParams(-1, dp(46)));
        moduleScroll = new HorizontalScrollView(activity);
        moduleScroll.setHorizontalScrollBarEnabled(false);
        toolbar.addView(moduleScroll, new LayoutParams(0, -1, 1));
        LinearLayout tabList = new LinearLayout(activity);
        moduleScroll.addView(tabList, new HorizontalScrollView.LayoutParams(-2, -1));
        for (WidgetLayout.Item item : draft.modules()) {
            Button tab = LibraryPageUi.action(activity, "", () -> {
                if (item.itemId.equals(draft.selectedItemId)) return;
                draft.selectedItemId = item.itemId;
                refreshModule();
                bodyScrollToTop();
            });
            tab.setAllCaps(false);
            tab.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            tab.setPadding(dp(8), 0, dp(8), 0);
            tab.setMinWidth(dp(75));
            tabList.addView(tab, new LayoutParams(-2, -1));
            moduleTabs.add(tab);
        }
        Button mapping = LibraryPageUi.action(activity,
                string(R.string.macro_settings_mapping_title) + " \u203A", openMapping);
        mapping.setTextColor(HeimdallUi.mutedTextColor(activity));
        toolbar.addView(mapping, new LayoutParams(-2, -1));
        surface.addView(LibraryPageUi.divider(activity));

        bodyScroll = new ScrollView(activity);
        surface.addView(bodyScroll, new LayoutParams(-1, 0, 1));
        LinearLayout body = vertical();
        body.setPadding(0, dp(6), 0, dp(5));
        bodyScroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        if (draft.selected() == null) {
            body.addView(LibraryPageUi.label(activity, string(R.string.macro_settings_empty_title),
                    15, true), paddedRow(16, 4));
            body.addView(muted(string(R.string.macro_settings_empty_hint)), paddedRow(0, 7));
            Button open = LibraryPageUi.action(activity, string(R.string.macro_settings_open_layout), openLayout);
            HeimdallUi.applyPrimaryActionButton(activity, open);
            body.addView(open, new LayoutParams(-2, dp(46)));
            board = null;
            gridSize = null;
            rightHand = iconOnly = null;
            firstCounter = countCounter = columnCounter = rowCounter = null;
        } else {
            LinearLayout workspace = new LinearLayout(activity);
            workspace.setBaselineAligned(false);
            body.addView(workspace, new LayoutParams(-1, -2));
            LinearLayout preview = vertical();
            preview.setPadding(0, 0, dp(8), 0);
            workspace.addView(preview, new LayoutParams(0, -2, 0.88f));

            View divider = new View(activity);
            divider.setBackgroundColor(HeimdallUi.componentColors(activity).structuralDivider);
            divider.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            workspace.addView(divider, new LayoutParams(dp(1), -1));

            LinearLayout tuning = vertical();
            tuning.setPadding(dp(8), 0, 0, 0);
            workspace.addView(tuning, new LayoutParams(0, -2, 1.12f));

            LinearLayout previewHeading = new LinearLayout(activity);
            previewHeading.setGravity(Gravity.CENTER_VERTICAL);
            preview.addView(previewHeading, new LayoutParams(-1, dp(24)));
            previewHeading.addView(LibraryPageUi.label(activity, string(R.string.macro_settings_preview),
                    HeimdallUi.TYPE_BODY, true), new LayoutParams(0, -2, 1));
            gridSize = muted("");
            previewHeading.addView(gridSize, new LayoutParams(-2, -2));

            board = vertical();
            board.setPadding(dp(2), dp(2), dp(2), dp(2));
            board.setBackground(HeimdallUi.settingsContentPanel(activity, 7));
            preview.addView(board, new LayoutParams(-1, -2));

            Button edit = LibraryPageUi.action(activity,
                    string(R.string.macro_settings_edit_buttons) + " \u203A",
                    () -> openMacros.accept(draft.selected().itemId));
            HeimdallUi.applySecondaryButton(activity, edit);
            LayoutParams editParams = new LayoutParams(-2, dp(38));
            editParams.topMargin = dp(5);
            preview.addView(edit, editParams);

            rightHand = previewSwitch(preview, R.string.macro_settings_align_right);
            rightHand.setOnCheckedChangeListener((button, checked) -> {
                if (bindingSwitches) return;
                draft.selected().macroRightHandPriority = checked;
                renderBoard();
                refreshSaveState();
            });
            iconOnly = previewSwitch(preview, R.string.macro_settings_icon_only);
            iconOnly.setOnCheckedChangeListener((button, checked) -> {
                if (bindingSwitches) return;
                draft.selected().macroIconOnly = checked;
                renderBoard();
                refreshSaveState();
            });

            addHeading(tuning, R.string.macro_settings_range_title, 0);
            firstCounter = counter(tuning, R.string.macro_settings_first_button, value -> {
                draft.selected().macroStart = value - 1;
                normalizeAndRefresh();
            });
            countCounter = counter(tuning, R.string.macro_settings_button_count, value -> {
                draft.selected().macroCount = value;
                normalizeAndRefresh();
            });
            addHeading(tuning, R.string.macro_settings_arrangement_title, 6);
            columnCounter = counter(tuning, R.string.common_columns, value -> {
                draft.selected().macroColumns = value;
                normalizeAndRefresh();
            });
            rowCounter = counter(tuning, R.string.common_rows, value -> {
                draft.selected().macroRows = value;
                normalizeAndRefresh();
            });
        }

        LinearLayout footer = new LinearLayout(activity);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams footerParams = new LayoutParams(-1, dp(HeimdallUi.HEIGHT_SETTINGS_FOOTER));
        footerParams.topMargin = dp(6);
        addView(footer, footerParams);
        status = muted("");
        status.setPadding(dp(6), 0, dp(4), 0);
        status.setMaxLines(2);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        footer.addView(status, new LayoutParams(0, -2, 1.55f));
        addFooterAction(footer, R.string.common_back, back, 0.7f, false);
        reset = addFooterAction(footer, R.string.settings_restore_defaults, () -> {
            draft.reset();
            refreshModule();
        }, 1.1f, false);
        save = addFooterAction(footer, R.string.common_save, onSave, 0.9f, true);

        refreshModule();
        int selected = draft.modules().indexOf(draft.selected());
        if (selected > 0) {
            moduleScroll.post(() -> moduleScroll.smoothScrollTo(moduleTabs.get(selected).getLeft(), 0));
        }
    }

    void refreshSaveState() {
        boolean dirty = draft.hasChanges(profile);
        status.setText(string(dirty ? R.string.macro_settings_pending : R.string.home_layout_saved));
        status.setTextColor(dirty ? HeimdallUi.componentColors(activity).gridDraftWarning
                : HeimdallUi.mutedTextColor(activity));
        save.setEnabled(dirty);
        save.setAlpha(dirty ? 1f : 0.45f);
        boolean canReset = !draft.modules().isEmpty() || !draft.protectMapping;
        reset.setEnabled(canReset);
        reset.setAlpha(canReset ? 1f : 0.45f);
    }

    private void refreshModule() {
        WidgetLayout.Item item = draft.selected();
        if (item != null) {
            for (int i = 0; i < moduleTabs.size(); i++) {
                WidgetLayout.Item group = draft.modules().get(i);
                Button tab = moduleTabs.get(i);
                tab.setText(string(R.string.macro_settings_module_tab, i + 1) + "\n" + range(group));
                LibraryPageUi.styleTab(tab, group == item);
            }
            bindCounter(firstCounter, R.string.macro_settings_first_button, 1, 24, item.macroStart + 1);
            bindCounter(countCounter, R.string.macro_settings_button_count, 1, 24 - item.macroStart, item.macroCount);
            int columns = MacroSettingsDraft.columns(item);
            int rows = MacroSettingsDraft.rows(item);
            bindCounter(columnCounter, R.string.common_columns, 1, Math.min(4, item.macroCount), columns);
            bindCounter(rowCounter, R.string.common_rows, Math.min(6, (item.macroCount + columns - 1) / columns),
                    6, Math.min(6, rows));
            bindingSwitches = true;
            if (rightHand.isChecked() != item.macroRightHandPriority) {
                rightHand.setChecked(item.macroRightHandPriority);
            }
            if (iconOnly.isChecked() != item.macroIconOnly) iconOnly.setChecked(item.macroIconOnly);
            bindingSwitches = false;
            renderBoard();
        }
        refreshSaveState();
    }

    private void renderBoard() {
        WidgetLayout.Item item = draft.selected();
        int columns = MacroSettingsDraft.columns(item);
        int rows = MacroSettingsDraft.rows(item);
        String size = string(R.string.macro_settings_preview_size, columns, rows);
        gridSize.setText(size);
        board.setContentDescription(range(item) + " · " + size);
        board.removeAllViews();
        int cellHeight = Math.max(25, Math.min(36, 154 / rows));
        for (int row = 0; row < rows; row++) {
            LinearLayout line = new LinearLayout(activity);
            board.addView(line, new LayoutParams(-1, dp(cellHeight)));
            for (int column = 0; column < columns; column++) {
                int offset = activity.macroIndexForCell(item, row, column, rows, columns);
                View cell = offset < item.macroCount
                        ? previewCell(item.macroStart + offset, item.macroIconOnly, cellHeight)
                        : new View(activity);
                LayoutParams cellParams = new LayoutParams(0, -1, 1);
                cellParams.setMargins(dp(1), dp(1), dp(1), dp(1));
                line.addView(cell, cellParams);
            }
        }
    }

    private View previewCell(int index, boolean onlyIcon, int height) {
        LinearLayout cell = vertical();
        cell.setGravity(Gravity.CENTER);
        cell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        GradientDrawable tile = new GradientDrawable();
        tile.setCornerRadius(dp(5));
        tile.setColor(HeimdallUi.componentColors(activity).gridPreview(
                WidgetGridEditor.gridColorSlot(WidgetLayout.TYPE_MACRO_GROUP)));
        cell.setBackground(tile);
        Macro macro = index < profile.macros.size() ? profile.macros.get(index) : null;
        ImageView icon = new ImageView(activity);
        loadIcon(icon, macro);
        int size = dp(onlyIcon ? 16 : height >= 32 ? 12 : 10);
        cell.addView(icon, new LayoutParams(size, size));
        if (!onlyIcon) {
            String name = macro != null && !TextUtils.isEmpty(macro.label)
                    ? macro.label : string(R.string.macro_settings_range_single, index + 1);
            TextView label = LibraryPageUi.label(activity, name, 10, false);
            label.setGravity(Gravity.CENTER);
            label.setIncludeFontPadding(false);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            cell.addView(label, new LayoutParams(-1, -2));
        }
        return cell;
    }

    private void loadIcon(ImageView view, Macro macro) {
        MacroIconRepository.MacroIconOption option = macro == null ? null
                : MacroIconRepository.resolve(activity, macro);
        Drawable graphic = null;
        if (option != null) {
            Drawable.ConstantState cached = previewIcons.get(option.key);
            graphic = cached == null ? option.load(activity) : cached.newDrawable(getResources());
            if (cached == null && graphic != null && graphic.getConstantState() != null) {
                previewIcons.put(option.key, graphic.getConstantState());
            }
        }
        if (graphic == null) {
            view.setImageResource(R.drawable.ic_macro);
        } else {
            view.setImageDrawable(graphic);
        }
        if (graphic == null || option.tintable) {
            view.setImageTintList(ColorStateList.valueOf(HeimdallUi.textColor(activity)));
        }
    }

    private void bodyScrollToTop() {
        bodyScroll.scrollTo(0, 0);
    }

    private void normalizeAndRefresh() {
        MacroSettingsDraft.normalize(draft.selected());
        refreshModule();
    }

    private String range(WidgetLayout.Item item) {
        return item.macroCount == 1
                ? string(R.string.macro_settings_range_single, item.macroStart + 1)
                : string(R.string.macro_settings_range_span,
                        item.macroStart + 1, item.macroStart + item.macroCount);
    }

    private SettingsSwitch previewSwitch(LinearLayout parent, int label) {
        SettingsSwitch view = new SettingsSwitch(activity);
        UiText.setText(view, label);
        parent.addView(view, new LayoutParams(-1, -2));
        return view;
    }

    private void addHeading(LinearLayout parent, int title, int top) {
        parent.addView(LibraryPageUi.label(activity, string(title), HeimdallUi.TYPE_BODY, true),
                paddedRow(top, 2));
    }

    private AssistantActivity.NumberStepper counter(LinearLayout parent, int label, IntConsumer changed) {
        LinearLayout line = new LinearLayout(activity);
        line.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(line, new LayoutParams(-1, dp(40)));
        line.addView(LibraryPageUi.label(activity, string(label), HeimdallUi.TYPE_BODY, false),
                new LayoutParams(0, -2, 1));
        AssistantActivity.NumberStepper stepper = activity.compactNumberStepper(1, 24, 1);
        stepper.setOnValueChanged(changed);
        line.addView(stepper, new LayoutParams(dp(103), dp(36)));
        parent.addView(LibraryPageUi.divider(activity));
        return stepper;
    }

    private void bindCounter(AssistantActivity.NumberStepper counter, int label, int min, int max, int value) {
        counter.bind(min, max, value, string(label));
    }

    private Button addFooterAction(LinearLayout footer, int label, Runnable click, float weight, boolean primary) {
        Button button = LibraryPageUi.action(activity, string(label), click);
        if (primary) HeimdallUi.applyPrimaryActionButton(activity, button);
        LayoutParams params = new LayoutParams(0, -1, weight);
        params.setMarginStart(dp(4));
        footer.addView(button, params);
        return button;
    }

    private LayoutParams paddedRow(int top, int bottom) {
        LayoutParams params = new LayoutParams(-1, -2);
        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);
        return params;
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(VERTICAL);
        return layout;
    }

    private TextView muted(String label) {
        TextView view = LibraryPageUi.label(activity, label, HeimdallUi.TYPE_HELP, false);
        view.setTextColor(HeimdallUi.mutedTextColor(activity));
        return view;
    }

    private String string(int resource, Object... args) {
        return UiText.string(activity, resource, args);
    }

    private int dp(int value) {
        return HeimdallUi.dp(activity, value);
    }
}

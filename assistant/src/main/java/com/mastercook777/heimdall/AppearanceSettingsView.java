package com.mastercook777.heimdall;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Theme selection, global controls, and language settings share a single workspace. */
final class AppearanceSettingsView extends LinearLayout {
    static final int BUILT_IN = 0;
    static final int MY_THEMES = 1;
    static final int GLOBAL = 2;
    static final int LANGUAGE = 3;

    private final Button[] tabs = new Button[4];
    private final Button resetButton;
    private final Button save;
    private final TextView status;
    private final FrameLayout workspace;
    private final LinearLayout options;
    private final ScrollView optionsScroll;
    private final Runnable onCreate;
    private ScrollView libraryScroll;
    private int page = -1;

    AppearanceSettingsView(Context context, IntConsumer onTab, Runnable createTheme,
                           Runnable back, Runnable reset, Runnable onSave) {
        super(context);
        onCreate = createTheme;
        setOrientation(VERTICAL);

        LinearLayout surface = column();
        surface.setPadding(dp(14), dp(7), dp(12), dp(4));
        surface.setBackground(HeimdallUi.settingsContentPanel(context, 12));
        addView(surface, new LayoutParams(-1, 0, 1));

        TextView title = label(text(R.string.settings_category_appearance), HeimdallUi.TYPE_EDITOR_TITLE, true);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setMinHeight(dp(32));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) title.setAccessibilityHeading(true);
        surface.addView(title, new LayoutParams(-1, -2));

        LinearLayout toolbar = new LinearLayout(context);
        toolbar.setBaselineAligned(false);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        surface.addView(toolbar, new LayoutParams(-1, -2));
        int[] tabLabels = {R.string.appearance_builtin_tab, R.string.theme_preview_my_themes,
                R.string.appearance_global_tab, R.string.settings_language};
        for (int index = 0; index < tabs.length; index++) {
            final int target = index;
            Button button = LibraryPageUi.action(context, text(tabLabels[index]), () -> onTab.accept(target));
            button.setTextSize(HeimdallUi.TYPE_BODY);
            button.setSingleLine(false);
            button.setPadding(dp(3), 0, dp(3), 0);
            button.setMinHeight(dp(38));
            toolbar.addView(button, new LayoutParams(0, -2, 1));
            tabs[index] = button;
        }

        surface.addView(LibraryPageUi.divider(context));

        workspace = new FrameLayout(context);
        surface.addView(workspace, new LayoutParams(-1, 0, 1));
        options = column();
        options.setPadding(dp(2), dp(6), dp(2), dp(6));
        optionsScroll = scrollFor(options);

        LinearLayout footer = new LinearLayout(context);
        footer.setBaselineAligned(false);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams footerParams = new LayoutParams(-1, dp(HeimdallUi.HEIGHT_SETTINGS_FOOTER));
        footerParams.topMargin = dp(6);
        addView(footer, footerParams);
        status = label("", HeimdallUi.TYPE_META, false);
        status.setPadding(dp(6), 0, dp(3), 0);
        status.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        footer.addView(status, new LayoutParams(0, -2, 1.5f));
        addFooter(footer, R.string.common_back, back, 0.7f);
        resetButton = addFooter(footer, R.string.settings_restore_defaults, reset, 1f);
        save = addFooter(footer, R.string.common_save, onSave, 0.9f);
        HeimdallUi.applyPrimaryActionButton(context, save);
    }

    void render(int target, String current, String draft, List<CustomThemeStore.SavedTheme> custom,
                Consumer<String> select, Consumer<CustomThemeStore.SavedTheme> edit,
                Consumer<CustomThemeStore.SavedTheme> delete, Consumer<LinearLayout> fillOptions) {
        int libraryPosition = page == target && libraryScroll != null ? libraryScroll.getScrollY() : 0;
        int optionsPosition = page == target ? optionsScroll.getScrollY() : 0;
        page = target;
        for (int index = 0; index < tabs.length; index++) {
            LibraryPageUi.styleTab(tabs[index], index == target);
        }
        resetButton.setVisibility(target == LANGUAGE ? INVISIBLE : VISIBLE);
        workspace.removeAllViews();
        libraryScroll = null;
        if (target == GLOBAL || target == LANGUAGE) {
            options.removeAllViews();
            fillOptions.accept(options);
            workspace.addView(optionsScroll, new FrameLayout.LayoutParams(-1, -1));
            restoreScroll(optionsScroll, optionsPosition);
            return;
        }

        LinearLayout split = new LinearLayout(getContext());
        split.setBaselineAligned(false);
        split.setPadding(0, dp(7), 0, 0);
        workspace.addView(split, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout library = column();
        library.setPadding(0, 0, dp(9), dp(4));
        split.addView(library, new LayoutParams(0, -1, 44));
        if (target == MY_THEMES && !custom.isEmpty()) {
            Button create = HeimdallUi.baseButton(getContext(), text(R.string.appearance_new_theme), onCreate);
            create.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
            LayoutParams createParams = new LayoutParams(-1, dp(44));
            createParams.bottomMargin = dp(5);
            library.addView(create, createParams);
        }
        LinearLayout list = column();
        libraryScroll = scrollFor(list);
        library.addView(libraryScroll, new LayoutParams(-1, 0, 1));

        if (target == BUILT_IN) {
            addFamily(list, ThemeFamily.HEIMDALL, "Heimdall", current, draft, select);
            addFamily(list, ThemeFamily.FREYA, "Freya", current, draft, select);
        } else if (custom.isEmpty()) {
            addEmptyLibrary(list);
        } else {
            for (CustomThemeStore.SavedTheme theme : custom) {
                ResolvedTheme base = ThemeRegistry.resolve(theme.recipe.baseId);
                addChoice(list, theme.id, theme.name,
                        UiText.string(getContext(), R.string.appearance_based_on,
                                text(base.definition.displayNameRes)),
                        theme.theme, current, draft, select);
            }
        }
        restoreScroll(libraryScroll, libraryPosition);

        View rule = new View(getContext());
        rule.setBackgroundColor(HeimdallUi.componentColors(getContext()).structuralDivider);
        rule.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        split.addView(rule, new LayoutParams(dp(1), -1));

        LinearLayout preview = column();
        preview.setPadding(dp(10), 0, 0, dp(5));
        split.addView(scrollFor(preview), new LayoutParams(0, -1, 56));
        CustomThemeStore.SavedTheme selected = null;
        for (CustomThemeStore.SavedTheme candidate : custom) {
            if (candidate.id.equals(draft)) {
                selected = candidate;
                break;
            }
        }
        ResolvedTheme theme = selected == null ? ThemeRegistry.resolve(draft) : selected.theme;
        addPreview(preview, theme, selected, draft.equals(current), target == MY_THEMES, edit, delete);
    }

    void showThemeChoice(String id) {
        View choice = workspace.findViewWithTag(id);
        if (choice != null) {
            choice.post(() -> choice.requestRectangleOnScreen(
                    new android.graphics.Rect(0, 0, choice.getWidth(), choice.getHeight())));
        }
    }

    void setDirty(boolean dirty) {
        boolean showDraftFooter = page != LANGUAGE || dirty;
        status.setVisibility(showDraftFooter ? VISIBLE : INVISIBLE);
        save.setVisibility(showDraftFooter ? VISIBLE : INVISIBLE);
        status.setText(text(dirty ? R.string.appearance_unsaved : R.string.appearance_saved));
        status.setTextColor(dirty
                ? HeimdallUi.semanticColor(getContext(), HeimdallUi.SEMANTIC_WARNING)
                : HeimdallUi.mutedTextColor(getContext()));
        save.setEnabled(dirty);
        save.setAlpha(dirty ? 1f : 0.45f);
    }

    private void addFamily(LinearLayout list, ThemeFamily family, String name,
                           String current, String draft, Consumer<String> select) {
        TextView title = label(name, HeimdallUi.TYPE_META, true);
        title.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        title.setPadding(dp(4), dp(list.getChildCount() == 0 ? 1 : 5), 0, dp(2));
        list.addView(title, new LayoutParams(-1, -2));
        for (ThemeDefinition definition : ThemeRegistry.selectableThemes()) {
            if (definition.family != family) continue;
            String fullName = text(definition.displayNameRes);
            String titleText = fullName.startsWith(name + " ") ? fullName.substring(name.length() + 1) : fullName;
            addChoice(list, definition.id, titleText, null,
                    ThemeRegistry.resolve(definition.id), current, draft, select);
        }
    }

    private void addChoice(LinearLayout list, String id, String name, String base, ResolvedTheme theme,
                           String current, String draft, Consumer<String> select) {
        Context context = getContext();
        boolean selected = id.equals(draft);
        boolean active = id.equals(current);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBaselineAligned(false);
        row.setPadding(dp(4), dp(3), dp(3), dp(3));
        row.setMinimumHeight(dp(base == null ? 33 : 43));
        row.setBackground(selected ? HeimdallUi.rounded(context,
                HeimdallUi.withAlpha(HeimdallUi.accent(context), 0x18),
                HeimdallUi.accent(context), 7, 1) : LibraryPageUi.feedback(context));
        row.setTag(id);
        row.setSelected(selected);
        row.setFocusable(true);
        row.setOnClickListener(view -> select.accept(id));
        String accessibleName = base == null ? text(theme.definition.displayNameRes) : name + ", " + base;
        String state = text(active ? R.string.appearance_current : selected
                ? R.string.appearance_preview_selection : R.string.appearance_selectable);
        row.setContentDescription(accessibleName + ", " + state);
        list.addView(row, new LayoutParams(-1, -2));

        GradientDrawable swatch = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{theme.palette.pageBackground, theme.palette.pageBackground,
                        theme.palette.accent, theme.palette.accent});
        swatch.setCornerRadius(dp(4));
        swatch.setStroke(dp(1), theme.palette.edgeNeutral);
        View chip = new View(context);
        chip.setBackground(swatch);
        chip.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(chip, new LayoutParams(dp(19), dp(14)));

        LinearLayout copy = column();
        LayoutParams copyParams = new LayoutParams(0, -2, 1);
        copyParams.setMarginStart(dp(6));
        row.addView(copy, copyParams);
        TextView title = label(name, HeimdallUi.TYPE_BODY, selected);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        copy.addView(title, new LayoutParams(-1, -2));
        if (base != null) {
            TextView source = label(base, 9, false);
            source.setTextColor(HeimdallUi.mutedTextColor(context));
            source.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            copy.addView(source, new LayoutParams(-1, -2));
        }

        if (selected || active) {
            TextView marker = label(selected ? "\u2713" : text(R.string.appearance_current), 9, true);
            marker.setTextColor(selected ? HeimdallUi.accent(context) : HeimdallUi.mutedTextColor(context));
            marker.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            LayoutParams markerParams = new LayoutParams(-2, -2);
            markerParams.setMarginStart(dp(3));
            row.addView(marker, markerParams);
        }
    }

    private void addEmptyLibrary(LinearLayout list) {
        TextView title = label(text(R.string.appearance_empty_themes), HeimdallUi.TYPE_BODY, true);
        title.setPadding(dp(2), dp(22), 0, dp(6));
        list.addView(title, new LayoutParams(-1, -2));
        TextView hint = label(text(R.string.appearance_empty_theme_hint), HeimdallUi.TYPE_META, false);
        hint.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        hint.setPadding(dp(2), 0, 0, dp(8));
        list.addView(hint, new LayoutParams(-1, -2));
        Button button = HeimdallUi.baseButton(getContext(), text(R.string.appearance_new_theme), onCreate);
        HeimdallUi.applyPrimaryActionButton(getContext(), button);
        list.addView(button, new LayoutParams(-1, -2));
    }

    private void addPreview(LinearLayout preview, ResolvedTheme theme, CustomThemeStore.SavedTheme custom,
                            boolean current, boolean manage, Consumer<CustomThemeStore.SavedTheme> edit,
                            Consumer<CustomThemeStore.SavedTheme> delete) {
        LinearLayout titleRow = new LinearLayout(getContext());
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label(text(R.string.appearance_screen_preview), HeimdallUi.TYPE_BODY, true);
        titleRow.addView(title, new LayoutParams(0, -2, 1));
        TextView sample = label(text(R.string.appearance_example_layout), 9, false);
        sample.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        titleRow.addView(sample, new LayoutParams(-2, -2));
        preview.addView(titleRow, new LayoutParams(-1, -2));

        LayoutParams specimenParams = new LayoutParams(-1, -2);
        specimenParams.topMargin = dp(6);
        preview.addView(new AppearanceThemeSpecimen(getContext(), theme), specimenParams);
        TextView name = label(custom == null ? text(theme.definition.displayNameRes) : custom.name, 14, true);
        name.setPadding(0, dp(5), 0, dp(2));
        preview.addView(name, new LayoutParams(-1, -2));
        TextView hint = label(text(current ? R.string.appearance_current_theme : R.string.appearance_apply_hint),
                HeimdallUi.TYPE_META, false);
        hint.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        preview.addView(hint, new LayoutParams(-1, -2));
        if (!manage || custom == null) return;

        LinearLayout actions = new LinearLayout(getContext());
        actions.setBaselineAligned(false);
        Button editButton = LibraryPageUi.action(getContext(), text(R.string.theme_preview_edit_title),
                () -> edit.accept(custom));
        editButton.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        editButton.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        editButton.setPadding(0, 0, dp(4), 0);
        actions.addView(editButton, new LayoutParams(0, dp(36), 1));
        Button deleteButton = LibraryPageUi.action(getContext(), text(R.string.common_delete),
                () -> delete.accept(custom));
        deleteButton.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        deleteButton.setTextColor(HeimdallUi.semanticColor(getContext(), HeimdallUi.SEMANTIC_ERROR));
        deleteButton.setPadding(dp(5), 0, dp(3), 0);
        actions.addView(deleteButton, new LayoutParams(-2, dp(36)));
        preview.addView(actions, new LayoutParams(-1, -2));
    }

    private Button addFooter(LinearLayout footer, int title, Runnable run, float weight) {
        Button button = HeimdallUi.baseButton(getContext(), text(title), run);
        button.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        button.setSingleLine(false);
        button.setPadding(dp(3), 0, dp(3), 0);
        LayoutParams params = new LayoutParams(0, -1, weight);
        params.setMargins(dp(3), dp(2), dp(3), dp(2));
        footer.addView(button, params);
        return button;
    }

    private static void restoreScroll(ScrollView scroll, int y) {
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private ScrollView scrollFor(LinearLayout child) {
        ScrollView scroll = new ScrollView(getContext());
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(child, new FrameLayout.LayoutParams(-1, -2));
        return scroll;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(VERTICAL);
        return layout;
    }

    private TextView label(String value, int size, boolean bold) {
        TextView view = LibraryPageUi.label(getContext(), value, size, bold);
        view.setIncludeFontPadding(false);
        return view;
    }

    private String text(int resource) {
        return UiText.string(getContext(), resource);
    }

    private int dp(int value) {
        return HeimdallUi.dp(getContext(), value);
    }
}

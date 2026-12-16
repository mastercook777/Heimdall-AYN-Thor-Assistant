package com.mastercook777.heimdall;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

final class ThemeEditorPanel extends LinearLayout {
    private final List<ThemeDefinition> bases = ThemeRegistry.selectableThemes();
    private final ThemePreviewContext previewContext;
    private final Button heimdall;
    private final Button freya;
    private final LinearLayout baseChoices;
    private final TextView contrast;
    private final LinearLayout stage;
    private final LinearLayout dockShell;
    private final DockNavBar dock;
    private final DockNavButton home;
    private final DockNavButton gallery;
    private final DockNavButton guide;
    private final MacroButtonView idleMacro;
    private final MacroButtonView runningMacro;
    private final TouchSpecimen touch;
    private static final int BACKGROUND = 0;
    private static final int SURFACE = 1;
    private static final int ACCENT = 2;
    private static final int BORDER = 3;
    private static final int TEXT = 4;
    private static final int TOUCH_SURFACE = 5;
    private static final int[] COLOR_ROLES = {R.string.theme_preview_page_color,
            R.string.theme_preview_surface_color, R.string.theme_preview_accent,
            R.string.theme_preview_border_color, R.string.theme_preview_text_color,
            R.string.theme_preview_touch_surface_color};
    private final Button[] colorRows = new Button[COLOR_ROLES.length];
    private final Map<String, Draft> draftsByBase = new HashMap<>();
    private final TextView colorGroupTitle;
    private final Button colorGroupToggle;
    private final SettingsSwitch accentLighting;
    private final TextView lightingHelp;
    private final Button resetBaseColors;
    private final Button saveTheme;
    private final LinearLayout editor;
    private final LinearLayout overview;
    private final Runnable renderFrame = this::renderPreview;
    private final boolean editingSavedTheme;
    private ThemeColorPicker activePicker;
    private int editingRole = -1;
    private Integer originalSeed;
    private ResolvedTheme base;
    private boolean showDetails;

    private static final class Draft {
        final Integer[] colors = new Integer[COLOR_ROLES.length];
        boolean matchAccentLighting;
    }

    ThemeEditorPanel(Context context, String startingTheme, boolean editingSavedTheme, Runnable close,
            Consumer<CustomThemeStore.Recipe> save) {
        super(context);
        setOrientation(VERTICAL);
        this.editingSavedTheme = editingSavedTheme;
        setPadding(dp(12), dp(8), dp(12), dp(8));
        setBackground(HeimdallUi.settingsContentPanel(context, HeimdallUi.RADIUS_PANEL));
        CustomThemeStore.SavedTheme starting = CustomThemeStore.find(context, startingTheme);
        base = ThemeRegistry.resolve(starting == null ? startingTheme : starting.recipe.baseId);
        if (starting != null) {
            CustomThemeStore.Recipe recipe = starting.recipe;
            Draft draft = currentDraft();
            draft.colors[BACKGROUND] = recipe.background;
            draft.colors[SURFACE] = recipe.surface;
            draft.colors[ACCENT] = recipe.accent;
            draft.colors[BORDER] = recipe.border;
            draft.colors[TEXT] = recipe.text;
            draft.colors[TOUCH_SURFACE] = recipe.touchSurface;
            draft.matchAccentLighting = recipe.matchAccentLighting;
        }
        previewContext = new ThemePreviewContext(context);

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label(editingSavedTheme ? R.string.theme_preview_edit_title
                : R.string.theme_preview_title, 18);
        header.addView(title, new LayoutParams(0, -2, 1));
        saveTheme = button(UiText.string(context, R.string.theme_preview_save_theme),
                () -> save.accept(currentRecipe()));
        HeimdallUi.applyPrimaryActionButton(context, saveTheme);
        saveTheme.setTextSize(12);
        LayoutParams saveParams = new LayoutParams(dp(114), dp(44));
        saveParams.setMarginEnd(dp(6));
        header.addView(saveTheme, saveParams);
        Button back = button(UiText.string(context, R.string.common_back), close);
        header.addView(back, new LayoutParams(dp(76), dp(44)));
        addView(header, new LayoutParams(-1, dp(44)));

        boolean stacked = context.getResources().getConfiguration().screenWidthDp < 490;
        LinearLayout selectors = new LinearLayout(context);
        selectors.setOrientation(stacked ? VERTICAL : HORIZONTAL);
        LinearLayout materialGroup = new LinearLayout(context);
        materialGroup.setOrientation(VERTICAL);
        addGroupLabel(materialGroup, R.string.theme_preview_material, 0);
        LinearLayout families = new LinearLayout(context);
        families.setBaselineAligned(false);
        heimdall = button(UiText.string(context, R.string.theme_preview_glass),
                () -> selectFamily(ThemeFamily.HEIMDALL));
        freya = button(UiText.string(context, R.string.theme_preview_cnc),
                () -> selectFamily(ThemeFamily.FREYA));
        addChoice(families, heimdall);
        addChoice(families, freya);
        materialGroup.addView(families, new LayoutParams(-1, -2));
        selectors.addView(materialGroup, stacked ? new LayoutParams(-1, -2)
                : new LayoutParams(0, -2, 40));

        LinearLayout baseGroup = new LinearLayout(context);
        baseGroup.setOrientation(VERTICAL);
        addGroupLabel(baseGroup, R.string.theme_preview_base_label, stacked ? 6 : 0);
        baseChoices = new LinearLayout(context);
        baseChoices.setBaselineAligned(false);
        baseGroup.addView(baseChoices, new LayoutParams(-1, -2));
        LayoutParams baseParams = stacked ? new LayoutParams(-1, -2) : new LayoutParams(0, -2, 60);
        if (!stacked) {
            baseParams.setMarginStart(dp(12));
        }
        selectors.addView(baseGroup, baseParams);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(VERTICAL);
        scroll.addView(content, new FrameLayout.LayoutParams(-1, -2));
        content.addView(selectors, new LayoutParams(-1, -2));
        LayoutParams scrollParams = new LayoutParams(-1, 0, 1);
        scrollParams.topMargin = dp(4);
        addView(scroll, scrollParams);

        LinearLayout body = new LinearLayout(context);
        body.setOrientation(stacked ? VERTICAL : HORIZONTAL);
        body.setGravity(Gravity.TOP);
        LayoutParams bodyParams = new LayoutParams(-1, -2);
        bodyParams.topMargin = dp(10);
        content.addView(body, bodyParams);

        editor = new LinearLayout(context);
        editor.setOrientation(VERTICAL);
        overview = new LinearLayout(context);
        overview.setOrientation(VERTICAL);
        accentLighting = new SettingsSwitch(context);
        accentLighting.setText(UiText.string(context, R.string.theme_preview_lighting_match));
        accentLighting.setOnClickListener(view -> {
            currentDraft().matchAccentLighting = accentLighting.isChecked();
            renderPreview();
        });
        overview.addView(accentLighting, new LayoutParams(-1, -2));
        lightingHelp = caption();
        lightingHelp.setText(UiText.string(context, R.string.theme_preview_lighting_help));
        overview.addView(lightingHelp, new LayoutParams(-1, -2));
        LinearLayout colorHeading = new LinearLayout(context);
        colorHeading.setGravity(Gravity.CENTER_VERTICAL);
        colorGroupTitle = label(R.string.theme_preview_colors, 13);
        colorHeading.addView(colorGroupTitle, new LayoutParams(0, -2, 1));
        colorGroupToggle = button("", () -> {
            showDetails = !showDetails;
            updateColorGroup();
        });
        colorHeading.addView(colorGroupToggle, new LayoutParams(dp(102), dp(39)));
        LayoutParams headingParams = new LayoutParams(-1, dp(39));
        headingParams.bottomMargin = dp(5);
        overview.addView(colorHeading, headingParams);
        for (int index = 0; index < COLOR_ROLES.length; index++) {
            int role = index;
            Button row = button("", () -> openPicker(role));
            row.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            row.setCompoundDrawablePadding(dp(8));
            colorRows[index] = row;
            LayoutParams rowParams = new LayoutParams(-1, dp(51));
            rowParams.bottomMargin = dp(5);
            overview.addView(row, rowParams);
        }
        resetBaseColors = button(UiText.string(context, R.string.theme_preview_reset_base_colors), () -> {
            draftsByBase.remove(base.id());
            renderPreview();
        });
        overview.addView(resetBaseColors, new LayoutParams(-1, dp(46)));
        updateColorGroup();
        editor.addView(overview, new LayoutParams(-1, -2));
        body.addView(editor, stacked ? new LayoutParams(-1, -2) : new LayoutParams(0, -2, 44));

        LinearLayout preview = new LinearLayout(context);
        preview.setOrientation(VERTICAL);
        addGroupLabel(preview, R.string.theme_preview_live, 0);
        stage = new LinearLayout(previewContext) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent event) {
                return false;
            }
        };
        stage.setOrientation(VERTICAL);
        stage.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        stage.setPadding(dp(10), dp(10), dp(10), dp(10));

        LinearLayout macros = new LinearLayout(previewContext);
        idleMacro = new MacroButtonView(previewContext);
        idleMacro.setMacroLabel(UiText.string(context, R.string.theme_preview_macro_idle));
        runningMacro = new MacroButtonView(previewContext);
        runningMacro.setMacroLabel(UiText.string(context, R.string.theme_preview_macro_running));
        runningMacro.setMacroLoopRunning(true);
        macros.addView(idleMacro, new LayoutParams(0, dp(68), 1));
        LayoutParams runningParams = new LayoutParams(0, dp(68), 1);
        runningParams.setMarginStart(dp(7));
        macros.addView(runningMacro, runningParams);
        stage.addView(macros, new LayoutParams(-1, -2));

        touch = new TouchSpecimen(previewContext);
        touch.setContentDescription(UiText.string(context, R.string.theme_preview_touch));
        touch.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        addStageRow(touch, dp(68));

        dockShell = new LinearLayout(previewContext);
        dock = new DockNavBar(previewContext, 0);
        LinearLayout dockItems = new LinearLayout(previewContext);
        home = dockItem(dockItems, R.string.nav_home);
        gallery = dockItem(dockItems, R.string.nav_map);
        guide = dockItem(dockItems, R.string.nav_guide);
        dock.addView(dockItems, new FrameLayout.LayoutParams(-1, -1));
        dockShell.addView(dock, new LayoutParams(-1, -1));
        addStageRow(dockShell, dp(HeimdallUi.HEIGHT_DOCK));
        preview.addView(stage, new LayoutParams(-1, -2));

        contrast = caption();
        LayoutParams contrastParams = new LayoutParams(-1, -2);
        contrastParams.topMargin = dp(8);
        preview.addView(contrast, contrastParams);
        LayoutParams previewParams = stacked ? new LayoutParams(-1, -2)
                : new LayoutParams(0, -2, 56);
        if (stacked) {
            previewParams.topMargin = dp(20);
        } else {
            previewParams.setMarginStart(dp(12));
        }
        body.addView(preview, previewParams);

        populateBaseChoices();
        updateBase();
    }

    private void selectFamily(ThemeFamily family) {
        if (base.family() == family) {
            return;
        }
        for (ThemeDefinition candidate : bases) {
            if (candidate.family == family) {
                selectBase(candidate);
                return;
            }
        }
    }

    private void selectBase(ThemeDefinition candidate) {
        if (candidate.id.equals(base.id())) {
            return;
        }
        closePicker(false);
        boolean familyChanged = candidate.family != base.family();
        base = ThemeRegistry.resolve(candidate.id);
        if (familyChanged) {
            populateBaseChoices();
        }
        updateBase();
    }

    private Draft currentDraft() {
        return draftsByBase.computeIfAbsent(base.id(), id -> new Draft());
    }

    private CustomThemeStore.Recipe currentRecipe() {
        Draft draft = currentDraft();
        Integer[] seeds = draft.colors;
        return new CustomThemeStore.Recipe(base.id(), seeds[BACKGROUND], seeds[SURFACE], seeds[ACCENT],
                seeds[BORDER], seeds[TEXT], seeds[TOUCH_SURFACE], draft.matchAccentLighting);
    }

    private void updateColorGroup() {
        colorGroupTitle.setText(UiText.string(getContext(), showDetails
                ? R.string.theme_preview_more_colors : R.string.theme_preview_colors));
        colorGroupToggle.setText(UiText.string(getContext(), showDetails
                ? R.string.theme_preview_basic_colors : R.string.theme_preview_more_colors));
        for (int index = 0; index < colorRows.length; index++) {
            colorRows[index].setVisibility((index >= BORDER) == showDetails ? VISIBLE : GONE);
        }
    }

    private void populateBaseChoices() {
        baseChoices.removeAllViews();
        for (ThemeDefinition candidate : bases) {
            if (candidate.family != base.family()) {
                continue;
            }
            Button option = button(getContext().getString(candidate.displayNameRes),
                    () -> selectBase(candidate));
            option.setTag(candidate);
            addChoice(baseChoices, option);
        }
    }

    private void updateBase() {
        styleChoice(heimdall, base.family() == ThemeFamily.HEIMDALL);
        styleChoice(freya, base.family() == ThemeFamily.FREYA);
        for (int index = 0; index < baseChoices.getChildCount(); index++) {
            Button option = (Button) baseChoices.getChildAt(index);
            styleChoice(option, option.getTag() == base.definition);
        }
        renderPreview();
    }

    private int baseColor(int role) {
        if (role == BACKGROUND) {
            return base.palette.pageBackground;
        }
        if (role == SURFACE) {
            return CustomThemeColors.surfaceColor(base);
        }
        if (role == BORDER) {
            return base.family() == ThemeFamily.FREYA ? base.cncColors.menuEdge : base.palette.edgeNeutral;
        }
        if (role == TOUCH_SURFACE) {
            return CustomThemeColors.linkedTouchSurfaceColor(base, currentRecipe());
        }
        return role == TEXT ? base.palette.textPrimary : base.palette.accent;
    }

    private int currentColor(int role) {
        Integer seed = currentDraft().colors[role];
        return seed == null ? baseColor(role) : seed;
    }

    private void openPicker(int role) {
        editingRole = role;
        Integer[] seeds = currentDraft().colors;
        originalSeed = seeds[role];
        overview.setVisibility(GONE);
        saveTheme.setVisibility(GONE);
        activePicker = new ThemeColorPicker(getContext(), COLOR_ROLES[role],
                currentColor(role), baseColor(role), role == TOUCH_SURFACE
                        ? R.string.theme_preview_touch_surface_auto : R.string.theme_preview_reset_color,
                color -> {
                    seeds[role] = color;
                    removeCallbacks(renderFrame);
                    postOnAnimation(renderFrame);
                }, () -> closePicker(false), () -> closePicker(true));
        activePicker.setPreviewAccent(previewContext.theme.palette.accent);
        editor.addView(activePicker, new LayoutParams(-1, -2));
    }

    private void closePicker(boolean keep) {
        if (editingRole < 0) {
            return;
        }
        if (!keep) {
            currentDraft().colors[editingRole] = originalSeed;
        }
        editingRole = -1;
        originalSeed = null;
        editor.removeView(activePicker);
        activePicker = null;
        overview.setVisibility(VISIBLE);
        saveTheme.setVisibility(VISIBLE);
        removeCallbacks(renderFrame);
        renderPreview();
    }

    private void renderPreview() {
        CustomThemeStore.Recipe recipe = currentRecipe();
        boolean modified = recipe.hasColors();
        if (accentLighting.isChecked() != recipe.matchAccentLighting) {
            accentLighting.setChecked(recipe.matchAccentLighting);
        }
        lightingHelp.setVisibility(recipe.matchAccentLighting ? VISIBLE : GONE);
        resetBaseColors.setVisibility(modified ? VISIBLE : GONE);
        saveTheme.setEnabled(modified || editingSavedTheme);
        saveTheme.setAlpha(saveTheme.isEnabled() ? 1f : 0.45f);
        CustomThemeColors.Result result = CustomThemeColors.generate(base, recipe);
        ResolvedTheme theme = result.theme;
        previewContext.theme = theme;
        if (activePicker != null) {
            activePicker.setPreviewAccent(theme.palette.accent);
        }
        for (int index = 0; index < colorRows.length; index++) {
            int color = currentColor(index);
            Button row = colorRows[index];
            String name = UiText.string(getContext(), COLOR_ROLES[index]);
            row.setText(index == TOUCH_SURFACE && recipe.touchSurface == null
                    ? UiText.string(getContext(), R.string.theme_preview_color_linked, name)
                    : UiText.string(getContext(), R.string.theme_preview_color_value, name, color & 0xFFFFFF));
            Drawable swatch = HeimdallUi.rounded(getContext(), color | 0xFF000000, editorEdge(), 6, 1);
            swatch.setBounds(0, 0, dp(23), dp(23));
            row.setCompoundDrawablesRelative(swatch, null, null, null);
        }
        stage.setBackground(HeimdallUi.rounded(previewContext, theme.palette.pageBackground,
                theme.palette.edgeNeutral, HeimdallUi.RADIUS_PANEL, 1));
        styleMacro(idleMacro);
        styleMacro(runningMacro);
        ThemeComponentColors colors = theme.componentColors;
        touch.setBackground(theme.family() == ThemeFamily.FREYA ? null
                : HeimdallUi.glass(previewContext, colors.inputFaceIdleTop,
                        colors.inputFaceIdleBottom, theme.palette.inputEdgeIdle, HeimdallUi.RADIUS_CARD));
        HeimdallUi.applyBottomDockPanel(previewContext, dockShell);
        styleDockItem(home, R.drawable.ic_overview, true);
        styleDockItem(gallery, R.drawable.ic_map, false);
        styleDockItem(guide, R.drawable.ic_guide, false);
        contrast.setText(UiText.string(getContext(), R.string.theme_preview_contrast, result.minimumContrast));
        dock.invalidate();
        runningMacro.invalidate();
        touch.invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(renderFrame);
        super.onDetachedFromWindow();
    }

    private void styleMacro(MacroButtonView macro) {
        HeimdallUi.applyMacroButton(previewContext, macro, false);
        macro.setMacroIcon(MacroIconRepository.defaultOption(previewContext),
                previewContext.theme.componentColors.macroIconDefault, dp(26));
        macro.setClickable(false);
        macro.setFocusable(false);
    }

    private void styleDockItem(DockNavButton button, int icon, boolean selected) {
        HeimdallUi.applyNavButton(previewContext, button, selected);
        button.setNavIcon(icon, selected);
    }

    private DockNavButton dockItem(LinearLayout row, int label) {
        DockNavButton item = new DockNavButton(previewContext);
        item.setText(label);
        item.setAllCaps(false);
        item.setClickable(false);
        item.setFocusable(false);
        row.addView(item, new LayoutParams(0, -1, 1));
        return item;
    }



    private void addChoice(LinearLayout row, Button button) {
        LayoutParams params = new LayoutParams(0, dp(46), 1);
        if (row.getChildCount() > 0) {
            params.setMarginStart(dp(5));
        }
        row.addView(button, params);
    }

    private void addGroupLabel(LinearLayout group, int text, int topMargin) {
        LayoutParams params = new LayoutParams(-1, -2);
        params.topMargin = dp(topMargin);
        params.bottomMargin = dp(3);
        group.addView(label(text, 13), params);
    }

    private TextView label(int text, int size) {
        TextView label = new TextView(getContext());
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(HeimdallUi.textColor(getContext()));
        label.setTypeface(HeimdallUi.typeface(true));
        return label;
    }

    private TextView caption() {
        TextView caption = new TextView(getContext());
        caption.setTextSize(12);
        caption.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        return caption;
    }

    private void addStageRow(View view, int height) {
        LayoutParams params = new LayoutParams(-1, height);
        params.topMargin = dp(8);
        stage.addView(view, params);
    }

    private Button button(String label, Runnable action) {
        Button button = new Button(getContext());
        button.setText(label);
        button.setAllCaps(false);
        styleChoice(button, false);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private int editorEdge() {
        return HeimdallUi.withAlpha(HeimdallUi.textColor(getContext()), 85);
    }

    private void styleChoice(Button button, boolean selected) {
        Context context = getContext();
        ThemePalette p = HeimdallUi.resolvedTheme(context).palette;
        button.setSelected(selected);
        button.setBackgroundTintList(null);
        button.setBackground(HeimdallUi.rounded(context,
                selected ? p.surfaceRaised : p.surfaceBase,
                selected ? p.accent : editorEdge(), 10, selected ? 2 : 1));
        button.setTextColor(p.textPrimary);
        button.setTextSize(12);
        button.setMaxLines(2);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(7), 0, dp(7), 0);
    }

    private int dp(int value) {
        return HeimdallUi.dp(getContext(), value);
    }

    /** The idle touchpad markings and face, shown at a smaller scale. */
    static final class TouchSpecimen extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF face = new RectF();
        private final RectF bounds = new RectF();

        TouchSpecimen(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            Context context = getContext();
            int inset = HeimdallUi.dp(context, 4);
            bounds.set(inset, inset, getWidth() - inset, getHeight() - inset);
            if (bounds.isEmpty()) {
                return;
            }
            face.set(bounds);
            if (HeimdallUi.isFreyaFamily(context)) {
                float radius = TouchSurfaceMarks.drawCncFrame(context, canvas, paint, face,
                        HeimdallUi.dp(context, HeimdallUi.RADIUS_CARD), 0.72f);
                ThemeComponentColors colors = HeimdallUi.componentColors(context);
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new LinearGradient(0, face.top, 0, face.bottom,
                        colors.inputFaceIdleTop, colors.inputFaceIdleBottom, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(face, radius, radius, paint);
            }
            TouchSurfaceMarks.drawCorners(context, canvas, paint, face, 0f, 0.72f,
                    HeimdallUi.componentColors(context).inputFocusCornerIdle);
            TouchSurfaceMarks.drawCenter(context, canvas, paint, face, 0.72f);
        }
    }
}

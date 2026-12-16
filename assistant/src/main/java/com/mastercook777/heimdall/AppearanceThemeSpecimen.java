package com.mastercook777.heimdall;

import android.content.Context;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Passive, isolated preview of the registered theme at the Thor lower-screen ratio. */
final class AppearanceThemeSpecimen extends FrameLayout {
    AppearanceThemeSpecimen(Context context, ResolvedTheme theme) {
        super(context);
        ThemePreviewContext sample = new ThemePreviewContext(context);
        sample.theme = theme;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setBackground(HeimdallUi.rounded(sample, theme.palette.pageBackground,
                theme.palette.edgeNeutral, 8, 1));

        LinearLayout layout = new LinearLayout(sample);
        layout.setOrientation(LinearLayout.VERTICAL);
        int inset = dp(4);
        layout.setPadding(inset, inset, inset, inset);
        addView(layout, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout header = new LinearLayout(sample);
        HeimdallUi.applyHeaderPanel(sample, header);
        TextView label = label(sample, "Heimdall", 8, true);
        header.addView(label, new LinearLayout.LayoutParams(-1, -1));
        layout.addView(header, new LinearLayout.LayoutParams(-1, dp(20)));

        LinearLayout modules = new LinearLayout(sample);
        modules.setBaselineAligned(false);
        LinearLayout.LayoutParams moduleParams = new LinearLayout.LayoutParams(-1, 0, 1);
        moduleParams.setMargins(0, dp(4), 0, dp(4));
        layout.addView(modules, moduleParams);
        LinearLayout macros = new LinearLayout(sample);
        macros.setOrientation(LinearLayout.VERTICAL);
        HeimdallUi.applyModulePanel(sample, macros);
        macros.setPadding(dp(3), dp(3), dp(3), dp(3));
        modules.addView(macros, new LinearLayout.LayoutParams(0, -1, 1));
        addMacro(macros, sample, R.string.appearance_preview_combo, true);
        addMacro(macros, sample, R.string.appearance_preview_map, false);
        addMacro(macros, sample, R.string.appearance_preview_item, false);

        FrameLayout touchFrame = new FrameLayout(sample);
        ThemeEditorPanel.TouchSpecimen touch = new ThemeEditorPanel.TouchSpecimen(sample);
        ThemeComponentColors colors = theme.componentColors;
        if (theme.family() != ThemeFamily.FREYA) {
            touch.setBackground(HeimdallUi.glass(sample, colors.inputFaceIdleTop,
                    colors.inputFaceIdleBottom, theme.palette.inputEdgeIdle, 6));
        }
        touchFrame.addView(touch, new FrameLayout.LayoutParams(-1, -1));
        TextView touchLabel = label(sample, UiText.string(context, R.string.appearance_preview_touch), 7, false);
        FrameLayout.LayoutParams nameParams = new FrameLayout.LayoutParams(-1, dp(18), Gravity.BOTTOM);
        nameParams.bottomMargin = dp(5);
        touchFrame.addView(touchLabel, nameParams);
        LinearLayout.LayoutParams touchParams = new LinearLayout.LayoutParams(0, -1, 1.15f);
        touchParams.setMarginStart(dp(4));
        modules.addView(touchFrame, touchParams);

        LinearLayout dock = new LinearLayout(sample);
        HeimdallUi.applyBottomDockPanel(sample, dock);
        int[] dockLabels = {R.string.nav_home, R.string.nav_map, R.string.nav_guide,
                R.string.nav_settings};
        for (int index = 0; index < dockLabels.length; index++) {
            TextView item = label(sample, UiText.string(context, dockLabels[index]), 7, index == 0);
            if (index == 0) item.setTextColor(HeimdallUi.accentStrong(sample));
            dock.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
        }
        layout.addView(dock, new LinearLayout.LayoutParams(-1, dp(23)));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(
                Math.round(width * 27f / 31f), MeasureSpec.EXACTLY));
    }

    private void addMacro(LinearLayout parent, Context sample, int title, boolean highlighted) {
        Button button = new Button(sample);
        button.setText(UiText.string(sample, title));
        button.setAllCaps(false);
        HeimdallUi.applyMacroButton(sample, button, highlighted);
        button.setTextSize(8);
        button.setPadding(0, 0, 0, 0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setClickable(false);
        button.setFocusable(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, 0, 1);
        if (parent.getChildCount() > 0) params.topMargin = dp(2);
        parent.addView(button, params);
    }

    private static TextView label(Context sample, String text, int size, boolean bold) {
        TextView label = LibraryPageUi.label(sample, text, size, bold);
        label.setIncludeFontPadding(false);
        label.setGravity(Gravity.CENTER);
        return label;
    }

    private int dp(int value) {
        return HeimdallUi.dp(getContext(), value);
    }
}

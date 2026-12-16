package com.mastercook777.heimdall;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RotateDrawable;
import android.os.Build;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Presentation for the connection status and action rows. */
final class ConnectionSettingsView extends LinearLayout {
    ConnectionSettingsView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        TextView title = label(UiText.string(context, R.string.settings_category_connection),
                HeimdallUi.TYPE_EDITOR_TITLE, true);
        title.setMinHeight(dp(31));
        title.setGravity(Gravity.CENTER_VERTICAL);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) title.setAccessibilityHeading(true);
        addView(title, new LayoutParams(-1, -2));
    }

    void addSection(int titleRes, int summaryRes) {
        TextView title = label(UiText.string(getContext(), titleRes), 13, true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) title.setAccessibilityHeading(true);
        LayoutParams titleParams = new LayoutParams(-1, -2);
        titleParams.setMargins(0, dp(13), 0, dp(3));
        addView(title, titleParams);
        if (summaryRes != 0) {
            TextView summary = muted(UiText.string(getContext(), summaryRes), 10);
            LayoutParams summaryParams = new LayoutParams(-1, -2);
            summaryParams.bottomMargin = dp(6);
            addView(summary, summaryParams);
        }
    }

    void addRoute(int titleRes, int summaryRes, int stateRes, int semantic,
                  int actionRes, boolean enabled, boolean primary, Runnable action) {
        Context context = getContext();
        addView(LibraryPageUi.divider(context));
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBaselineAligned(false);
        row.setPadding(0, dp(4), 0, dp(4));
        addView(row, new LayoutParams(-1, -2));

        LinearLayout copy = new LinearLayout(context);
        copy.setOrientation(VERTICAL);
        row.addView(copy, new LayoutParams(0, -2, 5));
        copy.addView(label(UiText.string(context, titleRes), 13, true));
        TextView summary = muted(UiText.string(context, summaryRes), 10);
        LayoutParams summaryParams = new LayoutParams(-1, -2);
        summaryParams.topMargin = dp(3);
        copy.addView(summary, summaryParams);

        TextView state = muted(UiText.string(context, stateRes), 10);
        if (semantic != HeimdallUi.SEMANTIC_NEUTRAL) {
            state.setTextColor(HeimdallUi.semanticColor(context, semantic));
        }
        GradientDrawable marker = new GradientDrawable();
        marker.setShape(GradientDrawable.OVAL);
        if (semantic == HeimdallUi.SEMANTIC_NEUTRAL) {
            marker.setStroke(dp(1), state.getCurrentTextColor());
        } else {
            marker.setColor(state.getCurrentTextColor());
        }
        marker.setBounds(0, 0, dp(4), dp(4));
        state.setCompoundDrawablesRelative(marker, null, null, null);
        state.setCompoundDrawablePadding(dp(5));
        LayoutParams stateParams = new LayoutParams(0, -2, 2);
        stateParams.setMarginStart(dp(8));
        stateParams.setMarginEnd(dp(8));
        row.addView(state, stateParams);

        Button button = HeimdallUi.baseButton(context, UiText.string(context, actionRes), action);
        if (primary) HeimdallUi.applyPrimaryActionButton(context, button);
        button.setSingleLine(false);
        button.setMinHeight(dp(44));
        button.setMinimumHeight(dp(44));
        button.setPadding(dp(6), dp(3), dp(6), dp(3));
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
        row.addView(button, new LayoutParams(dp(78), -2));
    }

    void addDetailsToggle(boolean expanded, Runnable action) {
        Context context = getContext();
        addView(LibraryPageUi.divider(context));
        Button toggle = LibraryPageUi.action(context, UiText.string(context, expanded
                ? R.string.connection_collapse_technical_details
                : R.string.connection_technical_disclosure), action);
        toggle.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        toggle.setPadding(0, 0, dp(2), 0);
        toggle.setMinHeight(dp(38));
        toggle.setTextColor(HeimdallUi.mutedTextColor(context));

        Drawable chevron = context.getDrawable(R.drawable.ic_chevron_forward).mutate();
        chevron.setTint(HeimdallUi.mutedTextColor(context));
        if (expanded) {
            RotateDrawable down = new RotateDrawable();
            down.setDrawable(chevron);
            down.setFromDegrees(90);
            down.setToDegrees(90);
            down.setLevel(10000);
            chevron = down;
        }
        chevron.setBounds(0, 0, dp(13), dp(13));
        toggle.setCompoundDrawablesRelative(null, null, chevron, null);
        addView(toggle, new LayoutParams(-1, -2));
    }

    private TextView label(String label, int size, boolean bold) {
        TextView view = LibraryPageUi.label(getContext(), label, size, bold);
        view.setIncludeFontPadding(false);
        return view;
    }

    private TextView muted(String label, int size) {
        TextView view = label(label, size, false);
        view.setTextColor(HeimdallUi.mutedTextColor(getContext()));
        return view;
    }

    private int dp(int value) {
        return HeimdallUi.dp(getContext(), value);
    }
}

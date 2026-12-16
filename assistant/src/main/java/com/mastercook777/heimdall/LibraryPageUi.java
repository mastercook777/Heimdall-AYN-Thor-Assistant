package com.mastercook777.heimdall;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Flat content rows and category navigation shared by Guide and Gallery. */
final class LibraryPageUi {
    private LibraryPageUi() {}

    static TextView label(Context context, CharSequence text, int size, boolean bold) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextSize(size);
        label.setTypeface(HeimdallUi.typeface(bold));
        label.setTextColor(HeimdallUi.textColor(context));
        return label;
    }

    static Button action(Context context, String title, Runnable click) {
        Button button = HeimdallUi.baseButton(context, title, click);
        button.setBackground(feedback(context));
        button.setTextColor(HeimdallUi.textColor(context));
        button.setTextSize(HeimdallUi.TYPE_BODY);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        return button;
    }

    static void styleTab(Button button, boolean selected) {
        Context context = button.getContext();
        button.setSelected(selected);
        button.setTypeface(HeimdallUi.typeface(selected));
        button.setTextColor(selected ? HeimdallUi.textColor(context)
                : HeimdallUi.mutedTextColor(context));
        LayerDrawable indicator = null;
        if (selected) {
            indicator = new LayerDrawable(new Drawable[] {
                    new ColorDrawable(HeimdallUi.accent(context)) });
            indicator.setLayerHeight(0, dp(context, 2));
            indicator.setLayerGravity(0, Gravity.FILL_HORIZONTAL | Gravity.BOTTOM);
            indicator.setLayerInset(0, dp(context, 10), 0, dp(context, 10), 0);
        }
        button.setForeground(indicator);
    }

    static View divider(Context context) {
        View rule = new View(context);
        rule.setBackgroundColor(HeimdallUi.componentColors(context).structuralDivider);
        rule.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(context, 1)));
        rule.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return rule;
    }

    static LinearLayout row(Context context, int icon, String title, String subtitle,
            Runnable open, Runnable more) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout body = new LinearLayout(context);
        body.setGravity(Gravity.CENTER_VERTICAL);
        body.setPadding(dp(context, 4), dp(context, 5), dp(context, 6), dp(context, 5));
        body.setMinimumHeight(dp(context, 49));
        body.setBackground(feedback(context));
        body.setFocusable(true);
        body.setOnClickListener(view -> open.run());
        row.addView(body, new LinearLayout.LayoutParams(0, -2, 1));

        ImageView symbol = icon(context, icon);
        LinearLayout.LayoutParams symbolParams = new LinearLayout.LayoutParams(
                dp(context, 19), dp(context, 19));
        symbolParams.setMarginEnd(dp(context, 12));
        body.addView(symbol, symbolParams);

        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        body.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView name = label(context, title, HeimdallUi.TYPE_BODY, true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        labels.addView(name, new LinearLayout.LayoutParams(-1, -2));
        if (!subtitle.isEmpty()) {
            TextView detail = label(context, subtitle, HeimdallUi.TYPE_HELP, false);
            detail.setTextColor(HeimdallUi.mutedTextColor(context));
            detail.setMaxLines(1);
            detail.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(detail, new LinearLayout.LayoutParams(-1, -2));
        }
        if (more != null) {
            ImageButton options = new ImageButton(context);
            options.setImageResource(R.drawable.ic_more_horizontal);
            options.setColorFilter(HeimdallUi.mutedTextColor(context));
            options.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
            options.setScaleType(ImageView.ScaleType.FIT_CENTER);
            options.setBackground(feedback(context));
            options.setContentDescription(UiText.string(context, R.string.library_item_actions, title));
            options.setFocusable(true);
            options.setOnClickListener(view -> more.run());
            row.addView(options, new LinearLayout.LayoutParams(dp(context, 48), dp(context, 48)));
        } else {
            body.addView(icon(context, R.drawable.ic_chevron_forward),
                    new LinearLayout.LayoutParams(dp(context, 15), dp(context, 15)));
        }
        return row;
    }

    private static ImageView icon(Context context, int resource) {
        ImageView icon = new ImageView(context);
        icon.setImageResource(resource);
        icon.setColorFilter(HeimdallUi.mutedTextColor(context));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return icon;
    }

    static Drawable feedback(Context context) {
        int tint = (HeimdallUi.accent(context) & 0x00FFFFFF) | 0x28000000;
        return new RippleDrawable(ColorStateList.valueOf(tint), null, new ColorDrawable(Color.WHITE));
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}

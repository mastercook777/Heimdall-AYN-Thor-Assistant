package com.mastercook777.heimdall;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;
import java.util.function.Consumer;

/** Local color draft with a direct wheel and optional precise sliders. */
final class ThemeColorPicker extends LinearLayout {
    private static final int[] PRESETS = {0xFF399EFF, 0xFFA266FF, 0xFFF08A42, 0xFF48B986};
    private static final int[] PRESET_NAMES = {R.string.theme_preview_blue, R.string.theme_preview_purple,
            R.string.theme_preview_orange, R.string.theme_preview_green};
    private static final int[] CHANNEL_NAMES = {R.string.theme_preview_hue,
            R.string.theme_preview_saturation, R.string.theme_preview_value};
    private final float[] hsv = new float[3];
    private final Consumer<Integer> onChange;
    private final ColorWheel wheel;
    private final TextView readout;
    private final SeekBar[] sliders = new SeekBar[3];
    private final View[] presetDots = new View[PRESETS.length];

    ThemeColorPicker(Context context, int roleName, int initial, int original, int resetLabel,
            Consumer<Integer> onChange, Runnable cancel, Runnable done) {
        super(context);
        setOrientation(VERTICAL);
        this.onChange = onChange;
        Color.colorToHSV(initial, hsv);

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(roleName, 14);
        title.setTypeface(HeimdallUi.typeface(true));
        header.addView(title, new LayoutParams(0, -2, 1));
        readout = text(0, 11);
        Button fineToggle = button(R.string.theme_preview_fine, null);
        header.addView(readout, new LayoutParams(-2, -2));
        LayoutParams fineParams = new LayoutParams(dp(64), dp(40));
        fineParams.setMarginStart(dp(5));
        header.addView(fineToggle, fineParams);
        addView(header, new LayoutParams(-1, dp(40)));

        LinearLayout presets = new LinearLayout(context);
        TextView common = text(R.string.theme_preview_common_colors, 12);
        common.setGravity(Gravity.CENTER_VERTICAL);
        presets.addView(common, new LayoutParams(-2, -1));
        for (int index = 0; index < PRESETS.length; index++) {
            int preset = PRESETS[index];
            FrameLayout target = new FrameLayout(context);
            target.setContentDescription(context.getString(PRESET_NAMES[index]));
            target.setOnClickListener(view -> {
                Color.colorToHSV(preset, hsv);
                changed();
            });
            View dot = new View(context);
            presetDots[index] = dot;
            target.addView(dot, new FrameLayout.LayoutParams(dp(23), dp(23), Gravity.CENTER));
            presets.addView(target, new LayoutParams(0, -1, 1));
        }
        addView(presets, new LayoutParams(-1, dp(43)));

        wheel = new ColorWheel(context);
        LinearLayout wheelControls = new LinearLayout(context);
        wheelControls.setOrientation(VERTICAL);
        LayoutParams wheelParams = new LayoutParams(dp(102), dp(102));
        wheelParams.gravity = Gravity.CENTER_HORIZONTAL;
        wheelControls.addView(wheel, wheelParams);
        addView(wheelControls, new LayoutParams(-1, -2));

        LinearLayout fine = new LinearLayout(context);
        fine.setOrientation(VERTICAL);
        fine.setVisibility(GONE);
        fine.addView(sliderRow(0, 359));
        fine.addView(sliderRow(1, 100));
        addView(fine, new LayoutParams(-1, -2));

        LinearLayout brightness = sliderRow(2, 100);
        addView(brightness, new LayoutParams(-1, -2));

        fineToggle.setOnClickListener(view -> {
            boolean showSliders = fine.getVisibility() != VISIBLE;
            fine.setVisibility(showSliders ? VISIBLE : GONE);
            wheelControls.setVisibility(showSliders ? GONE : VISIBLE);
            fineToggle.setText(showSliders ? R.string.theme_preview_wheel : R.string.theme_preview_fine);
        });
        Button reset = button(resetLabel, () -> {
            Color.colorToHSV(original, hsv);
            updateControls();
            onChange.accept(null);
        });
        LinearLayout actions = new LinearLayout(context);
        actions.setBaselineAligned(false);
        appendButton(actions, button(R.string.common_cancel, cancel));
        appendButton(actions, reset);
        Button finish = button(R.string.theme_preview_picker_done, done);
        HeimdallUi.applyPrimaryActionButton(context, finish);
        finish.setTextSize(12);
        appendButton(actions, finish);
        LayoutParams actionsParams = new LayoutParams(-1, -2);
        actionsParams.topMargin = dp(4);
        addView(actions, actionsParams);
        updateControls();
    }

    private void changed() {
        updateControls();
        onChange.accept(Color.HSVToColor(hsv));
    }

    void setPreviewAccent(int color) {
        ResolvedTheme chrome = HeimdallUi.resolvedTheme(getContext());
        ColorStateList accent = ColorStateList.valueOf(
                CustomThemeColors.readableAccent(color, chrome.palette.surfaceBase));
        for (SeekBar slider : sliders) {
            slider.setThumbTintList(accent);
            slider.setProgressTintList(accent);
        }
    }

    private void updateControls() {
        int selected = Color.HSVToColor(hsv);
        readout.setText(String.format(Locale.ROOT, "#%06X", selected & 0xFFFFFF));
        wheel.invalidate();
        for (int index = 0; index < sliders.length; index++) {
            sliders[index].setProgress(Math.round(hsv[index] * (index == 0 ? 1 : 100)));
        }
        for (int index = 0; index < PRESETS.length; index++) {
            presetDots[index].setBackground(HeimdallUi.rounded(getContext(), PRESETS[index],
                    HeimdallUi.textColor(getContext()), 12, selected == PRESETS[index] ? 2 : 0));
        }
    }

    private LinearLayout sliderRow(int channel, int max) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text(CHANNEL_NAMES[channel], 12), new LayoutParams(dp(58), -2));
        SeekBar slider = new SeekBar(getContext());
        slider.setProgressBackgroundTintList(
                ColorStateList.valueOf(HeimdallUi.componentColors(getContext()).sliderTrack));
        slider.setContentDescription(getContext().getString(CHANNEL_NAMES[channel]));
        slider.setMax(max);
        sliders[channel] = slider;
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    hsv[channel] = channel == 0 ? progress : progress / 100f;
                    changed();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        row.addView(slider, new LayoutParams(0, dp(42), 1));
        return row;
    }

    private void appendButton(LinearLayout row, Button button) {
        LayoutParams params = new LayoutParams(0, dp(44), 1);
        if (row.getChildCount() > 0) {
            params.setMarginStart(dp(5));
        }
        row.addView(button, params);
    }

    private Button button(int label, Runnable action) {
        Button button = new Button(getContext());
        button.setText(label);
        button.setAllCaps(false);
        HeimdallUi.applyChoiceButton(getContext(), button, false);
        button.setTextSize(12);
        button.setPadding(dp(4), 0, dp(4), 0);
        if (action != null) {
            button.setOnClickListener(view -> action.run());
        }
        return button;
    }

    private TextView text(int label, int size) {
        TextView view = new TextView(getContext());
        view.setTextSize(size);
        view.setTextColor(HeimdallUi.textColor(getContext()));
        if (label != 0) {
            view.setText(label);
        }
        return view;
    }

    private int dp(int dp) {
        return HeimdallUi.dp(getContext(), dp);
    }

    private final class ColorWheel extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Bitmap wheelImage;
        private int radius;

        ColorWheel(Context context) {
            super(context);
            setContentDescription(UiText.string(context, R.string.theme_preview_wheel));
        }

        @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            if (width < 1 || height < 1) {
                return;
            }
            radius = Math.max(1, Math.min(width, height) / 2 - dp(8));
            int diameter = radius * 2;
            int[] pixels = new int[diameter * diameter];
            float[] sample = {0f, 0f, 1f};
            for (int y = 0; y < diameter; y++) {
                float dy = y + 0.5f - radius;
                for (int x = 0; x < diameter; x++) {
                    float dx = x + 0.5f - radius;
                    double distance = Math.hypot(dx, dy);
                    if (distance >= radius + 0.5) {
                        continue;
                    }
                    sample[0] = hue(dx, dy);
                    sample[1] = (float) Math.min(distance / radius, 1);
                    int opacity = (int) Math.round(255 * Math.min(radius + 0.5 - distance, 1));
                    pixels[y * diameter + x] = Color.HSVToColor(opacity, sample);
                }
            }
            wheelImage = Bitmap.createBitmap(pixels, diameter, diameter, Bitmap.Config.ARGB_8888);
            wheelImage.setDensity(Bitmap.DENSITY_NONE);
        }

        @Override protected void onDraw(Canvas canvas) {
            if (wheelImage == null) {
                return;
            }
            float x = getWidth() / 2f;
            float y = getHeight() / 2f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawBitmap(wheelImage, x - radius, y - radius, paint);
            double angle = Math.toRadians(hsv[0]);
            float markerX = x + (float) Math.cos(angle) * radius * hsv[1];
            float markerY = y + (float) Math.sin(angle) * radius * hsv[1];
            paint.setStrokeWidth(dp(2));
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Color.BLACK);
            canvas.drawCircle(markerX, markerY, dp(6), paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(markerX, markerY, dp(4), paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            float x = event.getX() - getWidth() / 2f;
            float y = event.getY() - getHeight() / 2f;
            double distance = Math.hypot(x, y);
            if (action == MotionEvent.ACTION_DOWN) {
                if (distance > radius + dp(6)) {
                    return false;
                }
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE
                    || action == MotionEvent.ACTION_UP) {
                if (distance > 0) {
                    hsv[0] = hue(x, y);
                }
                hsv[1] = (float) Math.min(distance / radius, 1);
                changed();
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            if (action == MotionEvent.ACTION_UP) {
                performClick();
            }
            return true;
        }

        private float hue(float x, float y) {
            return (float) ((Math.toDegrees(Math.atan2(y, x)) + 360) % 360);
        }

        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}

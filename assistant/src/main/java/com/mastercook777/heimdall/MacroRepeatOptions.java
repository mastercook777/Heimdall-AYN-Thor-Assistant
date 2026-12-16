package com.mastercook777.heimdall;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.Consumer;

final class MacroRepeatOptions extends LinearLayout {
    private static final int CUSTOM = -2;
    private static final int[] OPTIONS = {30, 60, 180, 300, CUSTOM, Macro.UNLIMITED_LOOP};

    private final SettingsSwitch toggle;
    private final Button[] choices = new Button[OPTIONS.length];
    private final LinearLayout customFields;
    private final EditText minutes;
    private final EditText seconds;
    private int selected;

    MacroRepeatOptions(Context context, int savedDuration, Consumer<EditText> styleInput) {
        super(context);
        setOrientation(VERTICAL);
        int duration = Macro.normalizeLoopSeconds(savedDuration);
        selected = duration;
        if (duration > 0 && !isPreset(duration)) selected = CUSTOM;
        toggle = new SettingsSwitch(context);
        UiText.setText(toggle, R.string.macro_loop_title);
        toggle.setChecked(duration != 0);

        LinearLayout presets = new LinearLayout(context);
        addView(presets, new LayoutParams(-1, dp(44)));
        for (int i = 0; i < OPTIONS.length; i++) {
            int option = OPTIONS[i];
            Button choice = LibraryPageUi.action(context, choiceLabel(option), () -> {
                selected = option;
                refreshChoices();
                if (option == CUSTOM) customFieldsReveal();
            });
            choice.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
            choice.setSingleLine(true);
            choice.setPadding(dp(2), 0, dp(2), 0);
            choices[i] = choice;
            presets.addView(choice, new LayoutParams(0, -1, 1));
        }

        customFields = new LinearLayout(context);
        customFields.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        addView(customFields, new LayoutParams(-1, dp(43)));
        int initial = duration > 0 ? duration : Macro.DEFAULT_LOOP_SECONDS;
        minutes = addDurationField(initial / 60, R.string.macro_loop_custom_minutes, styleInput);
        seconds = addDurationField(initial % 60, R.string.macro_loop_custom_seconds, styleInput);

        TextView help = LibraryPageUi.label(context, UiText.string(context, R.string.macro_loop_help),
                HeimdallUi.TYPE_META, false);
        help.setTextColor(HeimdallUi.mutedTextColor(context));
        help.setPadding(0, dp(4), 0, dp(6));
        addView(help, new LayoutParams(-1, -2));

        toggle.setOnCheckedChangeListener((button, checked) -> {
            selected = checked ? Macro.DEFAULT_LOOP_SECONDS : 0;
            refreshChoices();
        });
        refreshChoices();
    }

    SettingsSwitch toggle() {
        return toggle;
    }

    int durationSeconds() {
        if (selected != CUSTOM) return selected;
        int minuteValue = number(minutes);
        int secondValue = number(seconds);
        long total = minuteValue * 60L + secondValue;
        if (minuteValue < 0 || secondValue < 0 || secondValue >= 60
                || total <= 0 || total > Integer.MAX_VALUE) throw new NumberFormatException();
        return (int) total;
    }

    private void refreshChoices() {
        setVisibility(selected == 0 ? GONE : VISIBLE);
        customFields.setVisibility(selected == CUSTOM ? VISIBLE : GONE);
        for (int i = 0; i < choices.length; i++) {
            LibraryPageUi.styleTab(choices[i], selected == OPTIONS[i]);
        }
    }

    private void customFieldsReveal() {
        customFields.post(() -> customFields.requestRectangleOnScreen(new android.graphics.Rect(
                0, 0, customFields.getWidth(), customFields.getHeight()), true));
    }

    private EditText addDurationField(int value, int label, Consumer<EditText> styleInput) {
        Context context = getContext();
        EditText input = new EditText(context);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(Integer.toString(value));
        input.setTextSize(HeimdallUi.TYPE_BODY);
        input.setGravity(Gravity.CENTER);
        input.setId(generateViewId());
        styleInput.accept(input);
        customFields.addView(input, new LayoutParams(dp(58), dp(37)));

        TextView unit = LibraryPageUi.label(context, UiText.string(context, label),
                HeimdallUi.TYPE_META, false);
        unit.setTextColor(HeimdallUi.mutedTextColor(context));
        unit.setPaddingRelative(dp(5), 0, dp(8), 0);
        unit.setLabelFor(input.getId());
        customFields.addView(unit, new LayoutParams(-2, -2));
        return input;
    }

    private String choiceLabel(int duration) {
        Context context = getContext();
        if (duration == CUSTOM) return UiText.string(context, R.string.macro_loop_custom);
        if (duration == Macro.UNLIMITED_LOOP) {
            return UiText.string(context, R.string.macro_loop_unlimited);
        }
        return UiText.string(context, R.string.macro_loop_minutes_seconds,
                duration < 60 ? duration : duration / 60,
                UiText.string(context, duration < 60 ? R.string.macro_loop_seconds_unit
                        : R.string.macro_loop_minutes_unit));
    }

    private static int number(EditText input) {
        String value = input.getText().toString().trim();
        return value.isEmpty() ? 0 : Integer.parseInt(value);
    }

    private static boolean isPreset(int duration) {
        for (int option : OPTIONS) {
            if (option == duration) return true;
        }
        return false;
    }

    private int dp(int value) {
        return LibraryPageUi.dp(getContext(), value);
    }
}

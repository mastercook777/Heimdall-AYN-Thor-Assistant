package com.mastercook777.heimdall;

import android.content.res.ColorStateList;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.json.JSONException;

import java.util.Locale;

final class TouchpadSettingsController {
    interface Host {
        TouchpadSettings draft();
        TouchpadSettings saved();
        String mode();
        void setMode(String mode);
        boolean advancedVisible();
        void setAdvancedVisible(boolean visible);
        boolean modeAvailable(String mode);
        boolean relativeMouseBackendAvailable();
        void refresh();
        void showError(String message);
    }

    private final AssistantActivity activity;
    private final Host host;
    private LinearLayout modeList;
    private ScrollView tuningScroll;
    private TextView draftStatus;
    private Button saveAction;
    private boolean dirty;
    private SliderInput sensitivityInput;
    private SliderInput intervalInput;
    private SliderInput minDeltaInput;
    private SliderInput anchorXInput;
    private SliderInput anchorYInput;
    private SliderInput strokeInput;
    private SliderInput shizukuSensitivityXInput;
    private SliderInput shizukuSensitivityYInput;
    private SliderInput shizukuFrameInput;
    private SliderInput shizukuMinDeltaInput;
    private SliderInput shizukuCurveInput;
    private SliderInput shizukuSmoothingInput;
    private SliderInput rightStickSensitivityInput;
    private SliderInput rightStickDeadzoneInput;
    private SliderInput rightStickCurveInput;
    private SliderInput rightStickMaxInput;
    private SliderInput rightStickRadiusInput;
    private SliderInput rightStickRecenterInput;
    private String rightStickCenterMode;
    private SliderInput relativeMouseSensitivityInput;
    private SliderInput relativeMouseMaxOutputInput;
    private SliderInput relativeMousePulseInput;
    private SettingsSwitch relativeMouseInvertYInput;
    private String relativeMouseAcceleration;
    private SliderInput virtualMouseSensitivityInput;
    private SliderInput virtualMouseScrollInput;
    private SettingsSwitch virtualMouseInvertYInput;
    private SettingsSwitch virtualMouseGesturesEnabledInput;
    private SettingsSwitch virtualMouseMiddleClickGestureEnabledInput;
    private SettingsSwitch virtualMouseFullGestureAreaInput;

    TouchpadSettingsController(AssistantActivity activity, Host host) {
        this.activity = activity;
        this.host = host;
    }

    void attachPanel(FrameLayout frame, ScrollView tuningScroll, String profileName) {
        this.tuningScroll = tuningScroll;
        saveAction = null;
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(7), dp(11), dp(3));
        frame.addView(panel, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(34));
        panel.addView(header, new LinearLayout.LayoutParams(-1, -2));
        header.addView(LibraryPageUi.label(activity,
                UiText.string(activity, R.string.settings_category_controls),
                HeimdallUi.TYPE_EDITOR_TITLE, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView scope = LibraryPageUi.label(activity,
                UiText.string(activity, R.string.home_layout_profile_scope, profileName),
                HeimdallUi.TYPE_HELP, false);
        scope.setGravity(Gravity.END);
        scope.setMaxLines(2);
        scope.setEllipsize(android.text.TextUtils.TruncateAt.END);
        scope.setTextColor(HeimdallUi.mutedTextColor(activity));
        header.addView(scope, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout workspace = new LinearLayout(activity);
        panel.addView(workspace, new LinearLayout.LayoutParams(-1, 0, 1));
        ScrollView menu = new ScrollView(activity);
        menu.setVerticalScrollBarEnabled(false);
        menu.setPadding(0, 0, dp(8), 0);
        workspace.addView(menu, new LinearLayout.LayoutParams(0, -1, 1));
        modeList = new LinearLayout(activity);
        modeList.setOrientation(LinearLayout.VERTICAL);
        menu.addView(modeList, new ScrollView.LayoutParams(-1, -2));
        View divider = new View(activity);
        divider.setBackgroundColor(HeimdallUi.componentColors(activity).structuralDivider);
        divider.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        workspace.addView(divider, new LinearLayout.LayoutParams(dp(1), -1));
        workspace.addView(tuningScroll, new LinearLayout.LayoutParams(0, -1, 2));
    }

    void bindSaveAction(Button save) {
        saveAction = save;
        showDraftStatus(dirty);
    }

    void populate(LinearLayout content) {
        clearInputs();
        TouchpadSettings draft = host.draft();
        String mode = TouchpadSettings.normalizeMode(draft.mode);
        host.setMode(mode);
        populateModes();

        LinearLayout heading = new LinearLayout(activity);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setMinimumHeight(dp(30));
        content.addView(heading, new LinearLayout.LayoutParams(-1, -2));
        heading.addView(LibraryPageUi.label(activity, localizedModeLabel(activity, mode),
                15, true), new LinearLayout.LayoutParams(0, -2, 2));
        draftStatus = LibraryPageUi.label(activity, "", HeimdallUi.TYPE_HELP, false);
        draftStatus.setGravity(Gravity.END);
        draftStatus.setTextColor(HeimdallUi.componentColors(activity).gridDraftWarning);
        draftStatus.setSingleLine(true);
        heading.addView(draftStatus, new LinearLayout.LayoutParams(0, -2, 1));
        String savedMode = TouchpadSettings.normalizeMode(host.saved().mode);
        if (!mode.equals(savedMode)) {
            addLabel(content, UiText.string(activity, R.string.controls_effective_mode,
                    localizedModeLabel(activity, savedMode)));
        }
        int unavailable = modeUnavailableReason(mode);
        if (unavailable != 0) addHelp(content, UiText.string(activity, unavailable));

        if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)) {
            populateVirtualMouse(content, draft);
        } else if (TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode)) {
            populateRelativeMouse(content, draft);
        } else if (TouchpadSettings.MODE_RIGHT_STICK.equals(mode)) {
            populateRightStick(content, draft);
        } else if (TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(mode)) {
            populateEnhancedTouch(content, draft);
        } else if (TouchpadSettings.MODE_TOUCH_DRAG.equals(mode)) {
            populateCompatibleTouch(content, draft);
        } else {
            addHelp(content, UiText.string(activity, R.string.touch_no_extra_tuning,
                    localizedModeLabel(activity, mode)));
        }
        updateDraftStatus();
    }

    private void populateVirtualMouse(LinearLayout content, TouchpadSettings draft) {
        virtualMouseSensitivityInput = slider(content,
                UiText.string(activity, R.string.touch_virtual_mouse_sensitivity),
                0.2f, 4f, draft.virtualMouseSensitivity, 10, "x");
        virtualMouseInvertYInput = settingSwitch(content,
                R.string.touch_invert_vertical, draft.virtualMouseInvertY);
        virtualMouseGesturesEnabledInput = settingSwitch(content,
                R.string.touch_virtual_mouse_gestures_enabled,
                draft.virtualMouseGesturesEnabled);
        LinearLayout gestureOptions = new LinearLayout(activity);
        gestureOptions.setOrientation(LinearLayout.VERTICAL);
        content.addView(gestureOptions, new LinearLayout.LayoutParams(-1, -2));
        virtualMouseGesturesEnabledInput.setOnCheckedChangeListener((button, checked) -> {
            if (!checked) host.setAdvancedVisible(false);
            updateDraftStatus();
            populateVirtualMouseGestureOptions(gestureOptions, draft);
        });
        populateVirtualMouseGestureOptions(gestureOptions, draft);
    }

    private void populateVirtualMouseGestureOptions(LinearLayout content, TouchpadSettings draft) {
        virtualMouseMiddleClickGestureEnabledInput = null;
        virtualMouseScrollInput = null;
        virtualMouseFullGestureAreaInput = null;
        content.removeAllViews();
        if (draft.virtualMouseGesturesEnabled) {
            addAdvancedToggle(content, () -> populateVirtualMouseGestureOptions(content, draft));
            if (host.advancedVisible()) {
                virtualMouseMiddleClickGestureEnabledInput = settingSwitch(content,
                        R.string.touch_virtual_mouse_middle_click_gesture,
                        draft.virtualMouseMiddleClickGestureEnabled);
                virtualMouseScrollInput = slider(content,
                        UiText.string(activity, R.string.touch_virtual_mouse_scroll),
                        16f, 96f, draft.virtualMouseScrollDistance, 1, "px");
                virtualMouseFullGestureAreaInput = settingSwitch(content,
                        R.string.touch_virtual_mouse_full_gesture_area,
                        draft.virtualMouseFullGestureArea);
                addHelp(content, UiText.string(activity,
                        R.string.touch_virtual_mouse_full_gesture_area_help));
                addHelp(content, UiText.string(activity, R.string.touch_virtual_mouse_help));
            }
        } else {
            addHelp(content, UiText.string(activity,
                    R.string.touch_virtual_mouse_gestures_disabled_help));
        }
    }

    private void populateRelativeMouse(LinearLayout content, TouchpadSettings draft) {
        relativeMouseSensitivityInput = slider(content,
                UiText.string(activity, R.string.touch_aim_sensitivity),
                0.2f, 4f, draft.relativeMouseSensitivity, 10, "x");
        relativeMouseMaxOutputInput = slider(content,
                UiText.string(activity, R.string.touch_max_output),
                10f, 100f, Math.round(draft.relativeMouseMaxOutputPercent * 100f), 1, "%");
        addLabel(content, UiText.string(activity, R.string.touch_response_curve));
        relativeMouseAcceleration = TouchpadSettings.normalizeRelativeMouseAcceleration(
                draft.relativeMouseAcceleration);
        LinearLayout row = actionRow(content);
        row.addView(accelerationButton(UiText.string(activity, R.string.touch_curve_off),
                TouchpadSettings.RELATIVE_MOUSE_ACCELERATION_OFF));
        row.addView(accelerationButton(UiText.string(activity, R.string.touch_curve_gentle),
                TouchpadSettings.RELATIVE_MOUSE_ACCELERATION_LOW));
        row.addView(accelerationButton(UiText.string(activity, R.string.touch_curve_balanced),
                TouchpadSettings.RELATIVE_MOUSE_ACCELERATION_MEDIUM));
        row.addView(accelerationButton(UiText.string(activity, R.string.touch_curve_fast),
                TouchpadSettings.RELATIVE_MOUSE_ACCELERATION_HIGH));
        relativeMouseInvertYInput = settingSwitch(content,
                R.string.touch_invert_vertical, draft.relativeMouseInvertY);
        addAdvancedToggle(content);
        if (host.advancedVisible()) {
            relativeMousePulseInput = slider(content,
                    UiText.string(activity, R.string.touch_response_duration),
                    8f, 24f, draft.relativeMousePulseDurationMs, 1, "ms");
        }
        addHelp(content, UiText.string(activity, R.string.touch_precision_help));
    }

    private void populateRightStick(LinearLayout content, TouchpadSettings draft) {
        rightStickCenterMode = TouchpadSettings.normalizeRightStickCenterMode(
                draft.rightStickCenterMode);
        rightStickSensitivityInput = slider(content,
                UiText.string(activity, R.string.touch_sensitivity),
                0.2f, 4f, draft.rightStickSensitivity, 10, "x");
        rightStickDeadzoneInput = slider(content,
                UiText.string(activity, R.string.touch_deadzone),
                0f, 40f, Math.round(draft.rightStickDeadzone * 100f), 1, "%");
        rightStickCurveInput = slider(content,
                UiText.string(activity, R.string.touch_feel_curve),
                0.5f, 3f, draft.rightStickCurve, 10, "");
        rightStickMaxInput = slider(content,
                UiText.string(activity, R.string.touch_max_output),
                10f, 100f, Math.round(draft.rightStickMaxOutput * 100f), 1, "%");
        addLabel(content, UiText.string(activity, R.string.touch_stick_center));
        LinearLayout row = actionRow(content);
        row.addView(centerModeButton(UiText.string(activity, R.string.touch_center_dynamic),
                TouchpadSettings.RIGHT_STICK_CENTER_FLOAT));
        row.addView(centerModeButton(UiText.string(activity, R.string.touch_center_fixed),
                TouchpadSettings.RIGHT_STICK_CENTER_STATIC));
        addAdvancedToggle(content);
        if (host.advancedVisible()) {
            rightStickRadiusInput = slider(content,
                    UiText.string(activity, R.string.touch_operation_radius),
                    18f, 80f, Math.round(draft.rightStickRadius * 100f), 1, "%");
            rightStickRecenterInput = slider(content,
                    UiText.string(activity, R.string.touch_recenter_strength),
                    1f, 8f, draft.rightStickRecenterBursts, 1, "");
            intervalInput = slider(content,
                    UiText.string(activity, R.string.touch_response_interval),
                    0f, 80f, draft.intervalMs, 1, "ms");
        }
        addHelp(content, UiText.string(activity, R.string.touch_right_stick_help));
    }

    private void populateEnhancedTouch(LinearLayout content, TouchpadSettings draft) {
        shizukuSensitivityXInput = slider(content,
                UiText.string(activity, R.string.touch_horizontal_sensitivity),
                0.2f, 12f, draft.shizukuTouchSensitivityX, 10, "x");
        shizukuSensitivityYInput = slider(content,
                UiText.string(activity, R.string.touch_vertical_sensitivity),
                0.2f, 12f, draft.shizukuTouchSensitivityY, 10, "x");
        shizukuSmoothingInput = slider(content,
                UiText.string(activity, R.string.touch_smoothing),
                0f, 90f, Math.round(draft.shizukuTouchSmoothing * 100f), 1, "%");
        addAdvancedToggle(content);
        if (host.advancedVisible()) {
            shizukuFrameInput = slider(content,
                    UiText.string(activity, R.string.touch_response_interval),
                    4f, 33f, draft.shizukuTouchFrameMs, 1, "ms");
            shizukuMinDeltaInput = slider(content,
                    UiText.string(activity, R.string.touch_minimum_movement),
                    0f, 20f, draft.shizukuTouchMinDelta, 10, "px");
            shizukuCurveInput = slider(content,
                    UiText.string(activity, R.string.touch_feel_curve),
                    0.5f, 3f, draft.shizukuTouchCurve, 10, "");
            anchorXInput = slider(content, UiText.string(activity, R.string.touch_start_x),
                    5f, 95f, Math.round(draft.anchorX * 100f), 1, "%");
            anchorYInput = slider(content, UiText.string(activity, R.string.touch_start_y),
                    5f, 95f, Math.round(draft.anchorY * 100f), 1, "%");
        }
        addHelp(content, UiText.string(activity, R.string.touch_enhanced_help));
    }

    private void populateCompatibleTouch(LinearLayout content, TouchpadSettings draft) {
        sensitivityInput = slider(content, UiText.string(activity, R.string.touch_sensitivity),
                0.2f, 12f, draft.sensitivity, 10, "x");
        addAdvancedToggle(content);
        if (host.advancedVisible()) {
            intervalInput = slider(content, UiText.string(activity, R.string.touch_response_interval),
                    0f, 160f, draft.intervalMs, 1, "ms");
            minDeltaInput = slider(content, UiText.string(activity, R.string.touch_minimum_movement),
                    0f, 20f, draft.minDelta, 10, "px");
            anchorXInput = slider(content, UiText.string(activity, R.string.touch_start_x),
                    5f, 95f, Math.round(draft.anchorX * 100f), 1, "%");
            anchorYInput = slider(content, UiText.string(activity, R.string.touch_start_y),
                    5f, 95f, Math.round(draft.anchorY * 100f), 1, "%");
            strokeInput = slider(content, UiText.string(activity, R.string.touch_press_duration),
                    1f, 80f, draft.strokeMs, 1, "ms");
        }
        addHelp(content, UiText.string(activity, R.string.touch_compatible_help));
    }

    void selectMode(String mode) {
        if (mode.equals(host.mode())) return;
        if (!host.modeAvailable(mode)) {
            int message = TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode)
                    ? R.string.action_controller_enhancement_required
                    : (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)
                            ? R.string.virtual_mouse_unavailable
                            : R.string.action_connection_setup_required);
            host.showError(activity.getString(message));
            return;
        }
        applyInputs();
        host.draft().mode = mode;
        host.setMode(TouchpadSettings.normalizeMode(mode));
        host.setAdvancedVisible(false);
        if (tuningScroll != null) tuningScroll.scrollTo(0, 0);
        host.refresh();
    }

    void applyInputs() {
        TouchpadSettings draft = host.draft();
        if (host.mode() != null) draft.mode = host.mode();
        if (rightStickCenterMode != null) draft.rightStickCenterMode = rightStickCenterMode;
        if (edited(sensitivityInput)) draft.sensitivity = sensitivityInput.floatValue();
        if (edited(intervalInput)) draft.intervalMs = intervalInput.intValue();
        if (edited(minDeltaInput)) draft.minDelta = minDeltaInput.floatValue();
        if (edited(anchorXInput)) draft.anchorX = anchorXInput.floatValue() / 100f;
        if (edited(anchorYInput)) draft.anchorY = anchorYInput.floatValue() / 100f;
        if (edited(strokeInput)) draft.strokeMs = strokeInput.intValue();
        if (edited(shizukuSensitivityXInput)) draft.shizukuTouchSensitivityX = shizukuSensitivityXInput.floatValue();
        if (edited(shizukuSensitivityYInput)) draft.shizukuTouchSensitivityY = shizukuSensitivityYInput.floatValue();
        if (edited(shizukuFrameInput)) draft.shizukuTouchFrameMs = shizukuFrameInput.intValue();
        if (edited(shizukuMinDeltaInput)) draft.shizukuTouchMinDelta = shizukuMinDeltaInput.floatValue();
        if (edited(shizukuCurveInput)) draft.shizukuTouchCurve = shizukuCurveInput.floatValue();
        if (edited(shizukuSmoothingInput)) draft.shizukuTouchSmoothing = shizukuSmoothingInput.floatValue() / 100f;
        if (edited(rightStickSensitivityInput)) draft.rightStickSensitivity = rightStickSensitivityInput.floatValue();
        if (edited(rightStickDeadzoneInput)) draft.rightStickDeadzone = rightStickDeadzoneInput.floatValue() / 100f;
        if (edited(rightStickCurveInput)) draft.rightStickCurve = rightStickCurveInput.floatValue();
        if (edited(rightStickMaxInput)) draft.rightStickMaxOutput = rightStickMaxInput.floatValue() / 100f;
        if (edited(rightStickRadiusInput)) draft.rightStickRadius = rightStickRadiusInput.floatValue() / 100f;
        if (edited(rightStickRecenterInput)) draft.rightStickRecenterBursts = rightStickRecenterInput.intValue();
        if (edited(relativeMouseSensitivityInput)) draft.relativeMouseSensitivity = relativeMouseSensitivityInput.floatValue();
        if (edited(relativeMouseMaxOutputInput)) draft.relativeMouseMaxOutputPercent = relativeMouseMaxOutputInput.floatValue() / 100f;
        if (edited(relativeMousePulseInput)) draft.relativeMousePulseDurationMs = relativeMousePulseInput.intValue();
        if (relativeMouseInvertYInput != null) draft.relativeMouseInvertY = relativeMouseInvertYInput.isChecked();
        if (relativeMouseAcceleration != null) draft.relativeMouseAcceleration = TouchpadSettings.normalizeRelativeMouseAcceleration(relativeMouseAcceleration);
        if (edited(virtualMouseSensitivityInput)) draft.virtualMouseSensitivity = virtualMouseSensitivityInput.floatValue();
        if (edited(virtualMouseScrollInput)) draft.virtualMouseScrollDistance = virtualMouseScrollInput.floatValue();
        if (virtualMouseInvertYInput != null) draft.virtualMouseInvertY = virtualMouseInvertYInput.isChecked();
        if (virtualMouseGesturesEnabledInput != null) {
            draft.virtualMouseGesturesEnabled = virtualMouseGesturesEnabledInput.isChecked();
        }
        if (virtualMouseMiddleClickGestureEnabledInput != null) {
            draft.virtualMouseMiddleClickGestureEnabled =
                    virtualMouseMiddleClickGestureEnabledInput.isChecked();
        }
        if (virtualMouseFullGestureAreaInput != null) {
            draft.virtualMouseFullGestureArea = virtualMouseFullGestureAreaInput.isChecked();
        }
    }

    void clearInputs() {
        sensitivityInput = intervalInput = minDeltaInput = anchorXInput = anchorYInput = strokeInput = null;
        shizukuSensitivityXInput = shizukuSensitivityYInput = shizukuFrameInput = null;
        shizukuMinDeltaInput = shizukuCurveInput = shizukuSmoothingInput = null;
        rightStickSensitivityInput = rightStickDeadzoneInput = rightStickCurveInput = null;
        rightStickMaxInput = rightStickRadiusInput = rightStickRecenterInput = null;
        rightStickCenterMode = null;
        relativeMouseSensitivityInput = relativeMouseMaxOutputInput = relativeMousePulseInput = null;
        relativeMouseInvertYInput = null;
        relativeMouseAcceleration = null;
        virtualMouseSensitivityInput = virtualMouseScrollInput = null;
        virtualMouseInvertYInput = virtualMouseGesturesEnabledInput = null;
        virtualMouseMiddleClickGestureEnabledInput = null;
        virtualMouseFullGestureAreaInput = null;
    }

    static String localizedModeLabel(AssistantActivity activity, String mode) {
        String normalized = TouchpadSettings.normalizeMode(mode);
        if (TouchpadSettings.MODE_RELATIVE_MOVE.equals(normalized)) return UiText.string(activity, R.string.touch_mode_relative_move);
        if (TouchpadSettings.MODE_MOUSE_POINTER.equals(normalized)) return UiText.string(activity, R.string.touch_mode_mouse_pointer);
        if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(normalized)) return UiText.string(activity, R.string.touch_mode_virtual_mouse);
        if (TouchpadSettings.MODE_RIGHT_STICK.equals(normalized)) return UiText.string(activity, R.string.touch_mode_virtual_right_stick);
        if (TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(normalized)) return UiText.string(activity, R.string.touch_mode_enhanced);
        if (TouchpadSettings.MODE_RELATIVE_MOUSE.equals(normalized)) return UiText.string(activity, R.string.touch_mode_precision_aim);
        return UiText.string(activity, R.string.touch_mode_compatible);
    }

    private void populateModes() {
        modeList.removeAllViews();
        TextView heading = LibraryPageUi.label(activity,
                UiText.string(activity, R.string.controls_modes), HeimdallUi.TYPE_HELP, true);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setTextColor(HeimdallUi.mutedTextColor(activity));
        modeList.addView(heading, new LinearLayout.LayoutParams(-1, dp(30)));
        addMode(TouchpadSettings.MODE_TOUCH_DRAG, R.string.controls_mode_compatible_detail);
        addMode(TouchpadSettings.MODE_RELATIVE_MOUSE, R.string.controls_mode_aim_detail);
        addMode(TouchpadSettings.MODE_RIGHT_STICK, R.string.controls_mode_stick_detail);
        addMode(TouchpadSettings.MODE_SHIZUKU_TOUCH, R.string.controls_mode_enhanced_detail);
        addMode(TouchpadSettings.MODE_VIRTUAL_MOUSE, R.string.controls_mode_mouse_detail);
    }

    private void addMode(String mode, int detailRes) {
        boolean selected = mode.equals(host.mode());
        int unavailable = modeUnavailableReason(mode);
        String title = localizedModeLabel(activity, mode);
        String detail = UiText.string(activity, unavailable == 0
                ? detailRes : R.string.controls_mode_unavailable);
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        row.setBackground(LibraryPageUi.feedback(activity));
        row.setSelected(selected);
        row.setFocusable(true);
        row.setOnClickListener(view -> selectMode(mode));
        row.setEnabled(unavailable == 0);
        row.setAlpha(unavailable == 0 ? 1f : 0.52f);
        row.setContentDescription(title + ", " + (unavailable == 0
                ? detail : UiText.string(activity, unavailable)));
        modeList.addView(row, new LinearLayout.LayoutParams(-1, -2));

        int accent = HeimdallUi.accent(activity);
        View indicator = new View(activity);
        if (selected) indicator.setBackgroundColor(accent);
        row.addView(indicator, new LinearLayout.LayoutParams(dp(2), dp(36)));
        LinearLayout labels = new LinearLayout(activity);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(6), dp(3), dp(1), dp(3));
        labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView name = LibraryPageUi.label(activity, title, HeimdallUi.TYPE_BODY, selected);
        if (selected) name.setTextColor(accent);
        labels.addView(name);
        TextView description = LibraryPageUi.label(activity, detail, 11, false);
        description.setTextColor(HeimdallUi.mutedTextColor(activity));
        labels.addView(description);
    }

    private int modeUnavailableReason(String mode) {
        if (TouchpadSettings.MODE_RELATIVE_MOUSE.equals(mode)
                && !host.relativeMouseBackendAvailable()) {
            return R.string.touch_precision_requires_controller_description;
        }
        if (TouchpadSettings.MODE_VIRTUAL_MOUSE.equals(mode)
                && !host.modeAvailable(mode)) {
            return R.string.virtual_mouse_unavailable;
        }
        if (TouchpadSettings.MODE_SHIZUKU_TOUCH.equals(mode)
                && !host.modeAvailable(mode)) {
            return R.string.action_connection_setup_required;
        }
        if (TouchpadSettings.MODE_RIGHT_STICK.equals(mode)
                && !host.modeAvailable(mode)) {
            return R.string.action_controller_enhancement_required;
        }
        return 0;
    }

    private Button centerModeButton(String label, String mode) {
        Button button = editorButton(label, () -> {
            applyInputs();
            rightStickCenterMode = TouchpadSettings.normalizeRightStickCenterMode(mode);
            host.draft().rightStickCenterMode = rightStickCenterMode;
            host.refresh();
        });
        HeimdallUi.applyChoiceButton(activity, button, mode.equals(rightStickCenterMode));
        return button;
    }

    private Button accelerationButton(String label, String acceleration) {
        Button button = editorButton(label, () -> {
            applyInputs();
            relativeMouseAcceleration = TouchpadSettings.normalizeRelativeMouseAcceleration(acceleration);
            host.draft().relativeMouseAcceleration = relativeMouseAcceleration;
            host.refresh();
        });
        button.setTextSize(HeimdallUi.TYPE_BUTTON_COMPACT);
        button.setPadding(dp(HeimdallUi.SPACE_1), 0, dp(HeimdallUi.SPACE_1), 0);
        HeimdallUi.applyChoiceButton(activity, button,
                acceleration.equals(relativeMouseAcceleration));
        return button;
    }

    private void addAdvancedToggle(LinearLayout content) {
        addAdvancedToggle(content, host::refresh);
    }

    private void addAdvancedToggle(LinearLayout content, Runnable refreshOptions) {
        content.addView(LibraryPageUi.divider(activity));
        Button toggle = LibraryPageUi.action(activity, host.advancedVisible()
                ? UiText.string(activity, R.string.touch_collapse_advanced_tuning)
                : UiText.string(activity, R.string.touch_advanced_tuning), () -> {
            applyInputs();
            host.setAdvancedVisible(!host.advancedVisible());
            refreshOptions.run();
        });
        toggle.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        content.addView(toggle, new LinearLayout.LayoutParams(-1, dp(42)));
    }

    private LinearLayout actionRow(LinearLayout content) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(row, new LinearLayout.LayoutParams(-1, dp(48)));
        return row;
    }

    private void addLabel(LinearLayout content, String label) {
        TextView title = HeimdallUi.text(activity, label, 12, HeimdallUi.COLOR_TEXT_MUTED, true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(24));
        params.setMargins(0, dp(2), 0, 0);
        content.addView(title, params);
    }

    private void addHelp(LinearLayout content, String message) {
        TextView help = HeimdallUi.text(activity, message, 11, HeimdallUi.COLOR_TEXT_MUTED, false);
        help.setGravity(Gravity.TOP | Gravity.LEFT);
        help.setMinHeight(dp(34));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(4), 0, dp(8));
        content.addView(help, params);
    }

    private SettingsSwitch settingSwitch(LinearLayout content, int labelRes, boolean checked) {
        SettingsSwitch input = new SettingsSwitch(activity);
        UiText.setText(input, labelRes);
        input.setChecked(checked);
        input.setOnCheckedChangeListener((view, value) -> updateDraftStatus());
        content.addView(input, new LinearLayout.LayoutParams(-1, -2));
        return input;
    }

    private void updateDraftStatus() {
        applyInputs();
        try {
            showDraftStatus(!host.draft().toJson().toString().equals(host.saved().toJson().toString()));
        } catch (JSONException invalidValue) {
            showDraftStatus(true);
        }
    }

    private void showDraftStatus(boolean changed) {
        if (draftStatus != null) {
            draftStatus.setText(UiText.string(activity, R.string.controls_draft_status));
            draftStatus.setVisibility(changed ? View.VISIBLE : View.INVISIBLE);
        }
        dirty = changed;
        if (saveAction != null) {
            saveAction.setEnabled(changed);
            saveAction.setAlpha(changed ? 1f : 0.45f);
        }
    }

    private Button editorButton(String label, Runnable action) {
        Button button = HeimdallUi.baseButton(activity, label, action);
        HeimdallUi.applySecondaryButton(activity, button);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(3), dp(4), dp(3), dp(4));
        button.setLayoutParams(params);
        return button;
    }

    private SliderInput slider(LinearLayout parent, String label,
            float min, float max, float value, int scale, String suffix) {
        SliderInput input = new SliderInput(min, max, value, scale, suffix);
        LinearLayout labelRow = new LinearLayout(activity);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(labelRow, new LinearLayout.LayoutParams(-1, -2));
        TextView title = HeimdallUi.text(activity, label, 13, HeimdallUi.COLOR_TEXT, true);
        labelRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        input.valueLabel = HeimdallUi.text(activity, "", 13, HeimdallUi.COLOR_TEXT_MUTED, true);
        input.valueLabel.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(-2, -2);
        valueParams.setMarginStart(dp(8));
        labelRow.addView(input.valueLabel, valueParams);
        input.seekBar = new SeekBar(activity);
        input.seekBar.setContentDescription(label);
        input.seekBar.setPaddingRelative(dp(7), input.seekBar.getPaddingTop(),
                dp(7), input.seekBar.getPaddingBottom());
        input.seekBar.setMax(input.maxUnits - input.minUnits);
        input.seekBar.setProgress(input.currentUnits - input.minUnits);
        styleSeekBar(input.seekBar);
        input.seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                input.currentUnits = input.minUnits + progress;
                input.updateLabel();
                if (!fromUser) return;
                input.edited = true;
                if (input.tracking) {
                    if (!dirty) showDraftStatus(true);
                } else {
                    updateDraftStatus();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {
                input.tracking = true;
            }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                input.tracking = false;
                updateDraftStatus();
            }
        });
        input.updateLabel();
        parent.addView(input.seekBar, new LinearLayout.LayoutParams(-1, dp(42)));
        return input;
    }

    private void styleSeekBar(SeekBar seekBar) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return;
        int active = HeimdallUi.accent(activity);
        int track = HeimdallUi.componentColors(activity).sliderTrack;
        seekBar.setProgressTintList(ColorStateList.valueOf(active));
        seekBar.setProgressBackgroundTintList(ColorStateList.valueOf(track));
        seekBar.setThumbTintList(ColorStateList.valueOf(active));
        seekBar.setSplitTrack(false);
    }

    private int dp(int value) {
        return HeimdallUi.dp(activity, value);
    }

    private static boolean edited(SliderInput input) {
        return input != null && input.edited;
    }

    private static final class SliderInput {
        final int minUnits;
        final int maxUnits;
        final int scale;
        final String suffix;
        int currentUnits;
        boolean edited;
        boolean tracking;
        SeekBar seekBar;
        TextView valueLabel;

        SliderInput(float min, float max, float value, int scale, String suffix) {
            this.scale = scale;
            this.suffix = suffix == null ? "" : suffix;
            minUnits = Math.round(min * scale);
            maxUnits = Math.round(max * scale);
            currentUnits = Math.max(minUnits, Math.min(maxUnits, Math.round(value * scale)));
        }

        int intValue() { return Math.round(floatValue()); }
        float floatValue() { return currentUnits / (float) scale; }

        void updateLabel() {
            if (valueLabel == null) return;
            String value = scale == 1 ? String.valueOf(currentUnits)
                    : String.format(Locale.US, "%.1f", floatValue());
            valueLabel.setText(value + suffix);
        }
    }
}

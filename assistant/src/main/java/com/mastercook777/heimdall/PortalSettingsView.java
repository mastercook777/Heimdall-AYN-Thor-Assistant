package com.mastercook777.heimdall;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;
import java.util.function.Consumer;

/** Portal Settings uses a schematic of the crop and the saved projection's live status. */
final class PortalSettingsView extends LinearLayout {
    private final AssistantActivity activity;
    private final GameProfile profile;
    private final PortalSettingsDraft draft;
    private final LinearLayout tabs;
    private final LinearLayout body;
    private final ScrollView scroll;
    private final TextView status;
    private final Button backButton;
    private final Button save;
    private final Button reset;
    private final Button stop;
    private final Runnable openLayout;
    private final Runnable openConnection;
    private final Consumer<WidgetLayout.Item> reselect;
    private boolean interactiveReady;
    private boolean captureBusy;

    PortalSettingsView(AssistantActivity activity, GameProfile profile, PortalSettingsDraft draft,
                       Runnable back, Runnable openLayout, Runnable openConnection,
                       Consumer<WidgetLayout.Item> reselect, Runnable stopProjection, Runnable onSave) {
        super(activity);
        this.activity = activity;
        this.profile = profile;
        this.draft = draft;
        this.openLayout = openLayout;
        this.openConnection = openConnection;
        this.reselect = reselect;
        setOrientation(VERTICAL);

        LinearLayout surface = column();
        surface.setBackground(HeimdallUi.settingsContentPanel(activity, 12));
        surface.setPadding(dp(12), dp(6), dp(10), dp(4));
        addView(surface, new LayoutParams(-1, 0, 1));

        LinearLayout header = line();
        header.setMinimumHeight(dp(43));
        surface.addView(header, new LayoutParams(-1, -2));
        header.addView(heading(R.string.settings_category_magnifier, HeimdallUi.TYPE_EDITOR_TITLE),
                new LayoutParams(0, -2, 1));
        stop = action(string(draft.entries().size() > 1
                ? R.string.portal_settings_stop_all : R.string.magnifier_stop), stopProjection);
        stop.setTextColor(HeimdallUi.semanticColor(activity, HeimdallUi.SEMANTIC_ERROR));
        header.addView(stop, new LayoutParams(-2, -2));

        tabs = line();
        surface.addView(tabs, new LayoutParams(-1, dp(43)));
        surface.addView(LibraryPageUi.divider(activity));
        scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        surface.addView(scroll, new LayoutParams(-1, 0, 1));
        body = column();
        body.setPadding(0, dp(8), 0, dp(4));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        LinearLayout footer = line();
        LayoutParams footerParams = new LayoutParams(-1, dp(HeimdallUi.HEIGHT_SETTINGS_FOOTER));
        footerParams.topMargin = dp(6);
        addView(footer, footerParams);
        backButton = action(string(R.string.common_back), back);
        HeimdallUi.applySecondaryButton(activity, backButton);
        status = muted("");
        status.setPadding(dp(5), 0, dp(5), 0);
        footer.addView(status, new LayoutParams(0, -2, 1));
        footer.addView(backButton, footerActionSpacing());
        reset = action(string(R.string.settings_restore_defaults), () -> {
            draft.selected().resetDisplayAndMode();
            render(false, false);
        });
        HeimdallUi.applySecondaryButton(activity, reset);
        footer.addView(reset, footerActionSpacing());
        save = action(string(R.string.common_save), onSave);
        HeimdallUi.applyPrimaryActionButton(activity, save);
        footer.addView(save, footerActionSpacing());
    }

    void refresh(boolean ready, boolean busy) {
        interactiveReady = ready;
        captureBusy = busy;
        render(false, false);
    }

    private void render(boolean scrollToTop, boolean revealOptions) {
        int previousY = scroll.getScrollY();
        PortalSettingsDraft.Entry entry = draft.selected();
        boolean hasPortal = entry != null;
        boolean changed = draft.hasChanges(profile);
        stop.setVisibility(hasPortal && UpperScreenProjectionService.isActiveOrStarting() ? VISIBLE : GONE);
        stop.setEnabled(!captureBusy);
        backButton.setEnabled(!captureBusy);
        reset.setVisibility(hasPortal ? VISIBLE : GONE);
        reset.setEnabled(!captureBusy);
        save.setVisibility(hasPortal ? VISIBLE : GONE);
        save.setEnabled(changed && !captureBusy);
        save.setAlpha(save.isEnabled() ? 1f : 0.52f);
        status.setText(hasPortal ? string(changed
                ? R.string.portal_settings_unsaved : R.string.portal_settings_saved) : "");
        status.setTextColor(changed ? HeimdallUi.accent(activity) : HeimdallUi.mutedTextColor(activity));

        tabs.removeAllViews();
        tabs.setVisibility(draft.entries().size() > 1 ? VISIBLE : GONE);
        if (draft.entries().size() > 1) {
            int index = 0;
            for (PortalSettingsDraft.Entry portal : draft.entries()) {
                String name = string(index++ == 0 ? R.string.portal_instance_1 : R.string.portal_instance_2);
                boolean edited = portal.dirtyMask(draft.savedItem(profile, portal)) != 0;
                Button tab = action(edited ? name + "  \u2022" : name, () -> {
                    if (draft.selected() == portal) return;
                    draft.select(portal);
                    render(true, false);
                });
                LibraryPageUi.styleTab(tab, portal == entry);
                if (edited) tab.setContentDescription(name + ", " + string(R.string.portal_settings_unsaved));
                tab.setMinimumWidth(dp(73));
                LayoutParams tabParams = new LayoutParams(-2, -1);
                tabParams.setMarginStart(dp(index == 1 ? 0 : 5));
                tabs.addView(tab, tabParams);
            }
        }

        body.removeAllViews();
        if (!hasPortal) {
            body.addView(heading(R.string.magnifier_missing_title, 16), flow(12));
            body.addView(muted(string(R.string.magnifier_missing_help)), flow(4));
            Button add = action(string(R.string.macro_settings_open_layout), openLayout);
            HeimdallUi.applyPrimaryActionButton(activity, add);
            LayoutParams addParams = new LayoutParams(-2, dp(44));
            addParams.topMargin = dp(12);
            body.addView(add, addParams);
            return;
        }
        WidgetLayout.Item item = entry.item;
        LinearLayout workspace = line();
        workspace.setGravity(Gravity.TOP);
        workspace.setBaselineAligned(false);
        body.addView(workspace, flow(0));

        LinearLayout region = column();
        region.setPadding(0, 0, dp(9), 0);
        workspace.addView(region, new LayoutParams(0, -2, 1));
        LinearLayout regionHeader = line();
        regionHeader.setGravity(Gravity.CENTER_VERTICAL);
        regionHeader.addView(heading(R.string.portal_settings_upper_screen, 14),
                new LayoutParams(0, -2, 1.1f));
        region.addView(regionHeader, flow(0));
        int runningStatus = R.string.magnifier_status_stopped;
        if (ScreenRecordingService.isRecording()) {
            runningStatus = R.string.portal_settings_recording;
        } else if (UpperScreenProjectionService.isRunning()) {
            runningStatus = UpperScreenProjectionService.isPortalFrozen(item.itemId)
                    ? R.string.magnifier_status_paused : R.string.magnifier_status_running;
        } else if (UpperScreenProjectionService.isActiveOrStarting()) {
            runningStatus = R.string.magnifier_connecting;
        }
        TextView projection = muted(string(runningStatus));
        if (runningStatus == R.string.magnifier_status_running) {
            projection.setTextColor(HeimdallUi.accent(activity));
        }
        projection.setGravity(Gravity.END);
        regionHeader.addView(projection, new LayoutParams(0, -2, 1f));
        region.addView(new CropDiagram(item), flow(7));
        Button edit = action(string(R.string.portal_reselect_region), () -> reselect.accept(item));
        HeimdallUi.applySecondaryButton(activity, edit);
        edit.setEnabled(!captureBusy && !ScreenRecordingService.isRecording());
        LayoutParams reselectParams = new LayoutParams(-2, dp(43));
        reselectParams.topMargin = dp(6);
        region.addView(edit, reselectParams);

        View rule = new View(activity);
        rule.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        rule.setBackgroundColor(HeimdallUi.componentColors(activity).structuralDivider);
        workspace.addView(rule, new LayoutParams(dp(1), -1));

        LinearLayout mode = column();
        mode.setPadding(dp(9), 0, 0, 0);
        workspace.addView(mode, new LayoutParams(0, -2, 1.06f));
        mode.addView(heading(R.string.portal_mode, 14), flow(0));
        boolean interactive = WidgetLayout.isInteractiveMagnifier(item);
        addMode(mode, entry, R.string.portal_mode_view, R.string.portal_settings_view_hint,
                WidgetLayout.MAGNIFIER_MODE_VIEW, !interactive);
        addMode(mode, entry, R.string.portal_mode_interactive, R.string.portal_settings_touch_hint,
                WidgetLayout.MAGNIFIER_MODE_INTERACTIVE, interactive);
        if (interactive) {
            mode.addView(muted(string(interactiveReady
                    ? R.string.portal_interactive_ready : R.string.portal_settings_touch_unavailable)), flow(6));
            if (!interactiveReady) {
                Button connection = action(string(R.string.settings_category_connection) + "  \u203A", openConnection);
                connection.setEnabled(!captureBusy);
                mode.addView(connection, flow(2));
            }
        }

        LayoutParams dividerParams = flow(8);
        dividerParams.height = dp(1);
        body.addView(LibraryPageUi.divider(activity), dividerParams);
        LinearLayout disclosure = line();
        disclosure.setMinimumHeight(dp(45));
        disclosure.setFocusable(true);
        disclosure.setOnClickListener(v -> {
            draft.displayOptionsExpanded = !draft.displayOptionsExpanded;
            render(false, draft.displayOptionsExpanded);
        });
        body.addView(disclosure, flow(0));
        disclosure.addView(heading(R.string.portal_settings_display, 14),
                new LayoutParams(-2, -2));
        String shape = string(WidgetLayout.isCircularMagnifier(item)
                ? R.string.magnifier_shape_circle : R.string.magnifier_shape_rectangle);
        TextView displayValues = muted(zoomLabel(item.magnifierZoom) + "  \u00B7  " + shape + "  \u00B7  "
                + item.magnifierFps + " FPS");
        displayValues.setGravity(Gravity.END);
        displayValues.setPadding(dp(5), 0, dp(5), 0);
        disclosure.addView(displayValues, new LayoutParams(0, -2, 1));
        disclosure.addView(LibraryPageUi.label(activity, draft.displayOptionsExpanded ? "\u2303" : "\u2304",
                17, true), new LayoutParams(dp(23), -2));
        disclosure.setContentDescription(string(R.string.portal_settings_display) + ", "
                + string(draft.displayOptionsExpanded
                        ? R.string.portal_settings_collapse : R.string.portal_settings_expand));

        if (draft.displayOptionsExpanded) addDisplayControls(entry);
        scroll.post(() -> scroll.scrollTo(0, scrollToTop ? 0 : revealOptions ? disclosure.getTop() : previousY));
    }

    private void addMode(LinearLayout group, PortalSettingsDraft.Entry entry, int label, int description,
                         String value, boolean selected) {
        LinearLayout row = line();
        row.setPadding(dp(7), dp(5), dp(6), dp(5));
        row.setMinimumHeight(dp(45));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(selected ? HeimdallUi.settingsContentPanel(activity, 7) : null);
        row.setSelected(selected);
        row.setFocusable(true);
        row.setEnabled(!captureBusy);
        row.setContentDescription(string(label) + ", " + string(description));
        row.setOnClickListener(v -> {
            if (captureBusy || selected) return;
            entry.item.magnifierMode = value;
            entry.touched |= PortalSettingsDraft.MODE;
            render(false, false);
        });
        TextView mark = LibraryPageUi.label(activity, selected ? "\u25C9" : "\u25CB", 14, false);
        mark.setTextColor(selected ? HeimdallUi.accent(activity) : HeimdallUi.mutedTextColor(activity));
        mark.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(mark, new LayoutParams(dp(20), -2));
        LinearLayout labels = column();
        labels.addView(heading(label, 13));
        labels.addView(muted(string(description)), flow(2));
        row.addView(labels, new LayoutParams(0, -2, 1));
        group.addView(row, flow(4));
    }

    private void addDisplayControls(PortalSettingsDraft.Entry entry) {
        WidgetLayout.Item item = entry.item;
        LinearLayout zoom = options(R.string.magnifier_zoom);
        for (float value : new float[]{1f, 1.2f, 1.5f, 2f}) {
            choice(zoom, zoomLabel(value), item.magnifierZoom == value, () -> {
                item.magnifierZoom = value;
                entry.touched |= PortalSettingsDraft.ZOOM;
            });
        }
        LinearLayout shape = options(R.string.magnifier_shape);
        boolean circle = WidgetLayout.isCircularMagnifier(item);
        choice(shape, string(R.string.magnifier_shape_rectangle), !circle, () -> {
            item.magnifierShape = WidgetLayout.MAGNIFIER_SHAPE_RECTANGLE;
            entry.touched |= PortalSettingsDraft.SHAPE;
        });
        choice(shape, string(R.string.magnifier_shape_circle), circle, () -> {
            item.magnifierShape = WidgetLayout.MAGNIFIER_SHAPE_CIRCLE;
            entry.touched |= PortalSettingsDraft.SHAPE;
        });
        LinearLayout fps = options(R.string.magnifier_frame_rate);
        for (int rate : new int[]{15, 30, 60}) {
            choice(fps, rate + " FPS", rate == item.magnifierFps, () -> {
                item.magnifierFps = rate;
                entry.touched |= PortalSettingsDraft.FPS;
            });
        }
    }

    private LinearLayout options(int label) {
        body.addView(heading(label, 13), flow(8));
        LinearLayout row = line();
        body.addView(row, flow(2));
        return row;
    }

    private void choice(LinearLayout row, String name, boolean selected, Runnable edit) {
        Button choice = action(name, () -> {
            edit.run();
            render(false, false);
        });
        choice.setEnabled(!captureBusy);
        LibraryPageUi.styleTab(choice, selected);
        row.addView(choice, spacedWeight(row.getChildCount() == 0 ? 0 : 4, dp(43)));
    }

    private static String zoomLabel(float value) {
        return String.format(Locale.US, "%.1fx", value);
    }

    private TextView heading(int id, int size) {
        return LibraryPageUi.label(activity, string(id), size, true);
    }

    private TextView muted(String value) {
        TextView text = LibraryPageUi.label(activity, value, 11, false);
        text.setTextColor(HeimdallUi.mutedTextColor(activity));
        return text;
    }

    private Button action(String name, Runnable click) {
        Button result = LibraryPageUi.action(activity, name, click);
        result.setAllCaps(false);
        result.setMinHeight(dp(43));
        result.setMinimumHeight(dp(43));
        result.setMinWidth(0);
        result.setMinimumWidth(0);
        result.setPadding(dp(7), 0, dp(7), 0);
        return result;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(VERTICAL);
        return layout;
    }

    private LinearLayout line() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private LayoutParams flow(int top) {
        LayoutParams params = new LayoutParams(-1, -2);
        params.topMargin = dp(top);
        return params;
    }

    private LayoutParams footerActionSpacing() {
        LayoutParams params = new LayoutParams(-2, -1);
        params.setMarginStart(dp(5));
        return params;
    }

    private LayoutParams spacedWeight(int start, int height) {
        LayoutParams params = new LayoutParams(0, height, 1);
        params.setMarginStart(dp(start));
        return params;
    }

    private int dp(int value) {
        return HeimdallUi.dp(activity, value);
    }

    private String string(int id) {
        return UiText.string(activity, id);
    }

    private final class CropDiagram extends View {
        private final WidgetLayout.Item item;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF();
        private final RectF crop = new RectF();

        CropDiagram(WidgetLayout.Item item) {
            super(activity);
            this.item = item;
            setContentDescription(string(R.string.portal_settings_region_diagram));
            setBackground(HeimdallUi.settingsContentPanel(activity, 7));
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            setMeasuredDimension(width, Math.round(width * 9f / 16f));
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float inset = dp(4);
            bounds.set(inset, inset, getWidth() - inset, getHeight() - inset);
            crop.set(bounds.left + bounds.width() * item.magnifierLeft,
                    bounds.top + bounds.height() * item.magnifierTop,
                    bounds.left + bounds.width() * item.magnifierRight,
                    bounds.top + bounds.height() * item.magnifierBottom);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(HeimdallUi.componentColors(activity).structuralDivider);
            canvas.drawRoundRect(bounds, dp(3), dp(3), paint);
            canvas.drawLine(bounds.centerX(), bounds.top, bounds.centerX(), bounds.bottom, paint);
            canvas.drawLine(bounds.left, bounds.centerY(), bounds.right, bounds.centerY(), paint);

            if (WidgetLayout.isCircularMagnifier(item)) {
                float radius = Math.min(crop.width(), crop.height()) * 0.5f;
                crop.set(crop.centerX() - radius, crop.centerY() - radius,
                        crop.centerX() + radius, crop.centerY() + radius);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(HeimdallUi.accent(activity));
            paint.setAlpha(54);
            canvas.drawRoundRect(crop, cornerRadius(), cornerRadius(), paint);
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            canvas.drawRoundRect(crop, cornerRadius(), cornerRadius(), paint);
        }

        private float cornerRadius() {
            return WidgetLayout.isCircularMagnifier(item) ? crop.width() * 0.5f : dp(2);
        }
    }
}

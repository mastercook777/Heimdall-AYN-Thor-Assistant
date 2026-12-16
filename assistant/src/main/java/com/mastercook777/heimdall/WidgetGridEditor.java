package com.mastercook777.heimdall;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;

final class WidgetGridEditor extends View {
    static final int COLUMNS = 12;
    static final int ROWS = 8;

    interface Host {
        WidgetLayout currentLayout();
        WidgetLayout editableLayout();
        void replaceDraftLayout(WidgetLayout layout);
        void showDebug(String message);
        void showError(String message);
        void onSelectionChanged(WidgetLayout.Item item);
    }

    private static final int MODE_NONE = 0;
    private static final int MODE_MOVE = 1;
    private static final int MODE_RESIZE = 2;

    private final Host host;
    private final TextPaint editorPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF editorRect = new RectF();
    private int selectedIndex = -1;
    private int mode = MODE_NONE;
    private int originalX;
    private int originalY;
    private int originalW;
    private int originalH;
    private float downX;
    private float downY;
    private int grabCellX;
    private int grabCellY;

    WidgetGridEditor(Context context, Host host) {
        super(context);
        this.host = host;
        setBackground(HeimdallUi.insetPanel(context, 10));
        setContentDescription(UiText.string(context, R.string.grid_editor_canvas_description));
    }

    int addLimit(String type) {
        WidgetLayout layout = host.currentLayout();
        if (WidgetLayout.TYPE_MAGNIFIER.equals(type)
                && layout.findItems(type).size() >= 2) {
            return R.string.grid_editor_magnifier_limit;
        }
        if (WidgetLayout.TYPE_TRANSLATION.equals(type) && layout.findItem(type) != null) {
            return R.string.grid_editor_translation_limit;
        }
        if (WidgetLayout.TYPE_HARDWARE_MONITOR.equals(type) && layout.findItem(type) != null) {
            return R.string.grid_editor_hardware_monitor_limit;
        }
        return 0;
    }

    boolean isManipulating() {
        return mode != MODE_NONE;
    }

    static boolean canDuplicate(WidgetLayout.Item item) {
        return item != null && (WidgetLayout.TYPE_MACRO_GROUP.equals(item.type)
                || WidgetLayout.TYPE_KEYBOARD_PAD.equals(item.type));
    }

    boolean addWidget(String type) {
        int limit = addLimit(type);
        if (limit != 0) {
            host.showError(UiText.string(getContext(), limit));
            return false;
        }
        WidgetLayout layout = host.editableLayout();
        int[] size = defaultWidgetSize(type);
        boolean keepMonitorReadable = WidgetLayout.TYPE_HARDWARE_MONITOR.equals(type);
        WidgetLayout.Item item = firstAvailableWidgetItem(layout, type, size[0], size[1]);
        if (item == null && !keepMonitorReadable) {
            item = bestAvailableWidgetItem(layout, type, size[0], size[1]);
        }

        WidgetLayout.Item adjusted = null;
        boolean shrankColumn = false;
        if (item == null) {
            int minimumSourceWidth = keepMonitorReadable ? size[0] : 1;
            int minimumSourceHeight = keepMonitorReadable ? size[1] + 2 : 1;
            adjusted = largestResizableItem(layout, minimumSourceWidth, minimumSourceHeight);
            if (adjusted != null) {
                if (keepMonitorReadable) {
                    // Keep the horizontal measurements readable and leave two rows for the source.
                    adjusted.h -= size[1];
                    item = new WidgetLayout.Item(type, adjusted.x, adjusted.y + adjusted.h,
                            size[0], size[1]);
                } else {
                    int widthBefore = adjusted.w;
                    item = carveSpaceForWidget(adjusted, type);
                    shrankColumn = adjusted.w < widthBefore;
                }
            }
        }
        if (item == null) {
            host.showError(UiText.string(getContext(), R.string.grid_editor_no_space_add));
            return false;
        }
        configureNewWidgetItem(layout, item);
        layout.items.add(item);
        layout.preset = WidgetLayout.PRESET_CUSTOM;
        layout.sanitize();
        selectedIndex = layout.items.indexOf(item);
        invalidate();
        notifySelection(layout);
        String addedLabel = widgetTypeLabel(type);
        if (adjusted != null) {
            int message = shrankColumn ? R.string.grid_editor_added_after_column
                    : R.string.grid_editor_added_after_row;
            host.showDebug(UiText.string(getContext(), message,
                    addedLabel, widgetTypeLabel(adjusted.type)));
        } else if (item.w < size[0] || item.h < size[1]) {
            host.showDebug(UiText.string(getContext(), R.string.grid_editor_added_compact, addedLabel));
        } else {
            host.showDebug(UiText.string(getContext(), R.string.grid_editor_added, addedLabel));
        }
        return true;
    }

    void duplicateSelectedWidget() {
        WidgetLayout layout = host.editableLayout();
        if (selectedIndex < 0 || selectedIndex >= layout.items.size()) {
            host.showError(UiText.string(getContext(), R.string.grid_editor_select_copy));
            return;
        }
        WidgetLayout.Item source = layout.items.get(selectedIndex);
        if (!canDuplicate(source)) {
            host.showError(UiText.string(getContext(), R.string.grid_editor_copy_macro_only));
            return;
        }
        WidgetLayout.Item copy = firstAvailableWidgetItem(
                layout, source.type, source.w, source.h);
        if (copy == null) {
            host.showError(UiText.string(getContext(), R.string.grid_editor_no_space_copy));
            return;
        }
        copy.macroStart = source.macroStart;
        copy.macroCount = source.macroCount;
        copy.macroColumns = source.macroColumns;
        copy.macroRows = source.macroRows;
        copy.macroRightHandPriority = source.macroRightHandPriority;
        copy.macroIconOnly = source.macroIconOnly;
        if (WidgetLayout.TYPE_KEYBOARD_PAD.equals(source.type)) {
            copy.keyboardPad = source.safeKeyboardPad().copy();
        }
        layout.items.add(copy);
        layout.preset = WidgetLayout.PRESET_CUSTOM;
        layout.sanitize();
        selectedIndex = layout.items.size() - 1;
        invalidate();
        notifySelection(layout);
        host.showDebug(UiText.string(getContext(), R.string.grid_editor_copied));
    }

    void deleteSelectedWidget() {
        WidgetLayout layout = host.editableLayout();
        if (selectedIndex < 0 || selectedIndex >= layout.items.size()) {
            host.showError(UiText.string(getContext(), R.string.grid_editor_select_delete));
            return;
        }
        layout.items.remove(selectedIndex);
        layout.preset = WidgetLayout.PRESET_CUSTOM;
        layout.sanitize();
        selectedIndex = -1;
        invalidate();
        notifySelection(layout);
        host.showDebug(UiText.string(getContext(), R.string.grid_editor_deleted));
    }

    void resetPreview() {
        host.replaceDraftLayout(WidgetLayout.defaultLayout());
        invalidate();
        selectedIndex = -1;
        host.onSelectionChanged(null);
        host.showDebug(UiText.string(getContext(), R.string.grid_editor_reset_preview));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int availableW = Math.max(1, MeasureSpec.getSize(widthMeasureSpec));
        int availableH = Math.max(1, MeasureSpec.getSize(heightMeasureSpec));
        if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            setMeasuredDimension(availableW, availableH);
            return;
        }
        int targetH = Math.round(availableW * realGridAspectHeight());
        setMeasuredDimension(availableW, Math.min(availableH, targetH));
    }

    private float realGridAspectHeight() {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        float width = Math.max(1f, metrics.widthPixels - dp(8));
        float height = Math.max(1f, metrics.heightPixels
                - dp(8) - dp(44) - dp(6) - dp(50) - dp(6));
        return height / width;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        WidgetLayout layout = host.currentLayout();
        float cellW = getWidth() / (float) layout.columns;
        float cellH = getHeight() / (float) layout.rows;

        editorPaint.setStyle(Paint.Style.STROKE);
        editorPaint.setStrokeWidth(dp(1));
        ThemeComponentColors colors = HeimdallUi.componentColors(getContext());
        editorPaint.setColor(colors.gridLine);
        for (int col = 1; col < layout.columns; col++) {
            canvas.drawLine(col * cellW, 0, col * cellW, getHeight(), editorPaint);
        }
        for (int row = 1; row < layout.rows; row++) {
            canvas.drawLine(0, row * cellH, getWidth(), row * cellH, editorPaint);
        }

        editorPaint.setStrokeWidth(dp(2));
        editorPaint.setColor(colors.gridOuterBoundary);
        canvas.drawRect(0, 0, getWidth(), getHeight(), editorPaint);
        if (layout.items.isEmpty()) {
            editorPaint.setStyle(Paint.Style.FILL);
            editorPaint.setTextAlign(Paint.Align.CENTER);
            editorPaint.setTextSize(dp(15));
            editorPaint.setColor(HeimdallUi.mutedTextColor(getContext()));
            canvas.drawText(UiText.string(getContext(), R.string.grid_editor_empty_add),
                    getWidth() * 0.5f, getHeight() * 0.5f, editorPaint);
            editorPaint.setTextAlign(Paint.Align.LEFT);
            return;
        }
        for (int i = 0; i < layout.items.size(); i++) {
            drawEditorItem(canvas, layout.items.get(i), i, cellW, cellH);
        }
    }

    private void drawEditorItem(Canvas canvas, WidgetLayout.Item item,
            int index, float cellW, float cellH) {
        float gap = dp(4);
        editorRect.set(item.x * cellW + gap, item.y * cellH + gap,
                (item.x + item.w) * cellW - gap, (item.y + item.h) * cellH - gap);
        if (editorRect.isEmpty()) return;
        boolean selected = index == selectedIndex;
        editorPaint.setStyle(Paint.Style.FILL);
        editorPaint.setColor(selected ? selectedWidgetColor(item.type) : widgetPreviewColor(item.type));
        canvas.drawRoundRect(editorRect, dp(10), dp(10), editorPaint);
        editorPaint.setStyle(Paint.Style.STROKE);
        editorPaint.setStrokeWidth(selected ? dp(3) : dp(1));
        editorPaint.setColor(selected ? HeimdallUi.accent(getContext())
                : HeimdallUi.componentColors(getContext()).gridItemBoundary);
        canvas.drawRoundRect(editorRect, dp(10), dp(10), editorPaint);
        editorPaint.setStyle(Paint.Style.FILL);
        editorPaint.setColor(HeimdallUi.textColor(getContext()));
        canvas.save();
        canvas.clipRect(editorRect);
        boolean compact = editorRect.height() < dp(48);
        editorPaint.setTextSize(dp(compact ? 13 : 15));
        editorPaint.setTextAlign(Paint.Align.LEFT);
        float inset = Math.min(dp(10), editorRect.width() / 5f);
        float textWidth = editorRect.width() - 2 * inset;
        float x = editorRect.left + inset;
        float titleBaseline = compact ? editorRect.centerY()
                - (editorPaint.ascent() + editorPaint.descent()) / 2f : editorRect.top + dp(24);
        canvas.drawText(TextUtils.ellipsize(widgetTypeLabel(item.type), editorPaint, textWidth,
                TextUtils.TruncateAt.END).toString(), x, titleBaseline, editorPaint);
        if (!compact) {
            editorPaint.setColor(HeimdallUi.mutedTextColor(getContext()));
            editorPaint.setTextSize(dp(12));
            canvas.drawText(TextUtils.ellipsize(widgetEditorMeta(item), editorPaint, textWidth,
                    TextUtils.TruncateAt.END).toString(), x, editorRect.top + dp(44), editorPaint);
        }
        if (selected) {
            editorPaint.setColor(HeimdallUi.accent(getContext()));
            editorPaint.setStrokeWidth(dp(2));
            float right = editorRect.right - dp(5);
            float bottom = editorRect.bottom - dp(5);
            float grip = Math.min(dp(9), Math.min(editorRect.width(), editorRect.height()) / 3f);
            canvas.drawLine(right - grip, bottom, right, bottom, editorPaint);
            canvas.drawLine(right, bottom - grip, right, bottom, editorPaint);
        }
        canvas.restore();
    }


    @Override
    public boolean onTouchEvent(MotionEvent event) {
        WidgetLayout layout = host.editableLayout();
        if (layout.items.isEmpty()) {
            return true;
        }
        float cellW = getWidth() / (float) layout.columns;
        float cellH = getHeight() / (float) layout.rows;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                downX = event.getX();
                downY = event.getY();
                selectedIndex = hitTest(layout, downX, downY, cellW, cellH);
                notifySelection(layout);
                if (selectedIndex < 0) {
                    mode = MODE_NONE;
                    invalidate();
                    return true;
                }
                WidgetLayout.Item item = layout.items.get(selectedIndex);
                originalX = item.x;
                originalY = item.y;
                originalW = item.w;
                originalH = item.h;
                grabCellX = Math.max(0, Math.min(item.w - 1,
                        (int) ((downX - item.x * cellW) / cellW)));
                grabCellY = Math.max(0, Math.min(item.h - 1,
                        (int) ((downY - item.y * cellH) / cellH)));
                mode = hitResizeHandle(item, downX, downY, cellW, cellH)
                        ? MODE_RESIZE : MODE_MOVE;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (selectedIndex >= 0 && selectedIndex < layout.items.size()) {
                    updateDraggedItem(layout, layout.items.get(selectedIndex),
                            event.getX(), event.getY(), cellW, cellH);
                    invalidate();
                    notifySelection(layout);
                }
                return true;
            case MotionEvent.ACTION_UP:
                getParent().requestDisallowInterceptTouchEvent(false);
                finishDrag(layout);
                notifySelection(layout);
                mode = MODE_NONE;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                getParent().requestDisallowInterceptTouchEvent(false);
                restoreOriginal(layout);
                notifySelection(layout);
                mode = MODE_NONE;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void notifySelection(WidgetLayout layout) {
        host.onSelectionChanged(selectedIndex >= 0 && selectedIndex < layout.items.size()
                ? layout.items.get(selectedIndex) : null);
    }

    private int hitTest(WidgetLayout layout, float x, float y, float cellW, float cellH) {
        for (int i = layout.items.size() - 1; i >= 0; i--) {
            WidgetLayout.Item item = layout.items.get(i);
            if (x >= item.x * cellW && x <= (item.x + item.w) * cellW
                    && y >= item.y * cellH && y <= (item.y + item.h) * cellH) {
                return i;
            }
        }
        return -1;
    }

    private boolean hitResizeHandle(WidgetLayout.Item item,
            float x, float y, float cellW, float cellH) {
        float right = (item.x + item.w) * cellW;
        float bottom = (item.y + item.h) * cellH;
        float handle = dp(34);
        return x >= right - handle && x <= right && y >= bottom - handle && y <= bottom;
    }

    private void updateDraggedItem(WidgetLayout layout, WidgetLayout.Item item,
            float x, float y, float cellW, float cellH) {
        if (mode == MODE_RESIZE) {
            int right = Math.max(item.x + 1,
                    Math.min(layout.columns, (int) Math.ceil(x / cellW)));
            int bottom = Math.max(item.y + 1,
                    Math.min(layout.rows, (int) Math.ceil(y / cellH)));
            item.w = Math.max(1, Math.min(layout.columns - item.x, right - item.x));
            item.h = Math.max(1, Math.min(layout.rows - item.y, bottom - item.y));
        } else if (mode == MODE_MOVE) {
            int nextX = Math.round(x / cellW) - grabCellX;
            int nextY = Math.round(y / cellH) - grabCellY;
            item.x = Math.max(0, Math.min(layout.columns - item.w, nextX));
            item.y = Math.max(0, Math.min(layout.rows - item.h, nextY));
        }
    }

    private void finishDrag(WidgetLayout layout) {
        if (selectedIndex < 0 || selectedIndex >= layout.items.size()) {
            return;
        }
        WidgetLayout.Item item = layout.items.get(selectedIndex);
        if (mode == MODE_NONE || (item.x == originalX && item.y == originalY
                && item.w == originalW && item.h == originalH)) {
            return;
        }
        if (mode == MODE_RESIZE) {
            if (widgetOverlaps(layout, item, selectedIndex)) {
                restoreOriginal(layout);
                host.showError(UiText.string(getContext(), R.string.grid_editor_resize_overlap));
                return;
            }
            markCustom(layout);
            host.showDebug(UiText.string(getContext(), R.string.grid_editor_resized));
            return;
        }
        int overlap = singleOverlapIndex(layout, item, selectedIndex);
        if (overlap == -1) {
            markCustom(layout);
            host.showDebug(UiText.string(getContext(), R.string.grid_editor_moved));
        } else if (overlap >= 0 && trySwap(layout, selectedIndex, overlap)) {
            markCustom(layout);
            host.showDebug(UiText.string(getContext(), R.string.grid_editor_swapped));
        } else {
            restoreOriginal(layout);
            host.showError(UiText.string(getContext(), R.string.grid_editor_position_conflict));
        }
    }

    private void markCustom(WidgetLayout layout) {
        layout.preset = WidgetLayout.PRESET_CUSTOM;
        layout.sanitize();
        invalidate();
    }

    private boolean trySwap(WidgetLayout layout, int movingIndex, int targetIndex) {
        WidgetLayout.Item moving = layout.items.get(movingIndex);
        WidgetLayout.Item target = layout.items.get(targetIndex);
        WidgetLayout.Item movingAtTarget =
                new WidgetLayout.Item(moving.type, target.x, target.y, moving.w, moving.h);
        WidgetLayout.Item targetAtOriginal =
                new WidgetLayout.Item(target.type, originalX, originalY, target.w, target.h);
        clampWidgetItem(layout, movingAtTarget);
        clampWidgetItem(layout, targetAtOriginal);
        if (movingAtTarget.x != target.x || movingAtTarget.y != target.y
                || targetAtOriginal.x != originalX || targetAtOriginal.y != originalY) {
            return false;
        }
        if (!canPlaceWidget(layout, movingAtTarget, movingIndex, targetIndex)
                || !canPlaceWidget(layout, targetAtOriginal, movingIndex, targetIndex)) {
            return false;
        }
        moving.x = movingAtTarget.x;
        moving.y = movingAtTarget.y;
        target.x = targetAtOriginal.x;
        target.y = targetAtOriginal.y;
        return true;
    }

    private void restoreOriginal(WidgetLayout layout) {
        if (selectedIndex < 0 || selectedIndex >= layout.items.size()) {
            return;
        }
        WidgetLayout.Item item = layout.items.get(selectedIndex);
        item.x = originalX;
        item.y = originalY;
        item.w = originalW;
        item.h = originalH;
    }

    private void configureNewWidgetItem(WidgetLayout layout, WidgetLayout.Item item) {
        if (WidgetLayout.TYPE_KEYBOARD_PAD.equals(item.type)) {
            item.keyboardPad = KeyboardPad.defaultPad();
            return;
        }
        if (!WidgetLayout.TYPE_MACRO_GROUP.equals(item.type)) {
            return;
        }
        int start = nextMacroStart(layout);
        item.macroStart = start;
        item.macroCount = 4;
        item.macroColumns = 2;
        item.macroRows = 2;
        item.macroRightHandPriority = true;

    }

    private int nextMacroStart(WidgetLayout layout) {
        int next = 0;
        for (WidgetLayout.Item item : layout.items) {
            if (WidgetLayout.TYPE_MACRO_GROUP.equals(item.type)) {
                next = Math.max(next, item.macroStart + item.macroCount);
            }
        }
        return Math.max(0, Math.min(23, next));
    }

    private int singleOverlapIndex(WidgetLayout layout,
            WidgetLayout.Item candidate, int ignoreIndex) {
        int overlap = -1;
        for (int i = 0; i < layout.items.size(); i++) {
            if (i == ignoreIndex) {
                continue;
            }
            if (rectsOverlap(candidate, layout.items.get(i))) {
                if (overlap >= 0) {
                    return -2;
                }
                overlap = i;
            }
        }
        return overlap;
    }

    private boolean canPlaceWidget(WidgetLayout layout,
            WidgetLayout.Item candidate, int ignoreA, int ignoreB) {
        for (int i = 0; i < layout.items.size(); i++) {
            if (i != ignoreA && i != ignoreB
                    && rectsOverlap(candidate, layout.items.get(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean rectsOverlap(WidgetLayout.Item a, WidgetLayout.Item b) {
        return a.x < b.x + b.w && a.x + a.w > b.x
                && a.y < b.y + b.h && a.y + a.h > b.y;
    }

    private int[] defaultWidgetSize(String type) {
        if (WidgetLayout.TYPE_TOUCHPAD.equals(type)) return new int[]{6, 4};
        if (WidgetLayout.TYPE_MACRO_GROUP.equals(type)) return new int[]{4, 4};
        if (WidgetLayout.TYPE_KEYBOARD_PAD.equals(type)) return new int[]{6, 4};
        if (WidgetLayout.TYPE_QUICK_ACTIONS.equals(type)) return new int[]{4, 2};
        if (WidgetLayout.TYPE_MAGNIFIER.equals(type)) return new int[]{6, 3};
        if (WidgetLayout.TYPE_CANVAS.equals(type)) return new int[]{6, 3};
        if (WidgetLayout.TYPE_TRANSLATION.equals(type)) return new int[]{6, 3};
        if (WidgetLayout.TYPE_HARDWARE_MONITOR.equals(type)) return new int[]{5, 2};
        return new int[]{4, 1};
    }

    private WidgetLayout.Item firstAvailableWidgetItem(WidgetLayout layout,
            String type, int width, int height) {
        for (int y = 0; y <= layout.rows - height; y++) {
            for (int x = 0; x <= layout.columns - width; x++) {
                WidgetLayout.Item candidate = new WidgetLayout.Item(type, x, y, width, height);
                if (!widgetOverlaps(layout, candidate, -1)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private WidgetLayout.Item bestAvailableWidgetItem(WidgetLayout layout,
            String type, int preferredWidth, int preferredHeight) {
        WidgetLayout.Item best = null;
        int bestArea = 0;
        float preferredRatio = preferredWidth / (float) preferredHeight;
        float bestRatioError = Float.MAX_VALUE;
        for (int height = 1; height <= Math.min(preferredHeight, layout.rows); height++) {
            for (int width = 1; width <= Math.min(preferredWidth, layout.columns); width++) {
                int area = width * height;
                if (area < bestArea) continue;
                WidgetLayout.Item candidate = firstAvailableWidgetItem(layout,
                        type, width, height);
                if (candidate == null) continue;
                float ratioError = Math.abs(width / (float) height - preferredRatio);
                if (area > bestArea || ratioError < bestRatioError) {
                    best = candidate;
                    bestArea = area;
                    bestRatioError = ratioError;
                }
            }
        }
        return best;
    }

    private WidgetLayout.Item largestResizableItem(WidgetLayout layout,
            int minimumWidth, int minimumHeight) {
        WidgetLayout.Item source = null;
        int bestArea = 0;
        for (WidgetLayout.Item candidate : layout.items) {
            if (candidate.w < minimumWidth || candidate.h < minimumHeight) continue;
            int area = candidate.w * candidate.h;
            if (area > bestArea && (candidate.w > 1 || candidate.h > 1)) {
                source = candidate;
                bestArea = area;
            }
        }
        return source;
    }

    private WidgetLayout.Item carveSpaceForWidget(WidgetLayout.Item source, String type) {
        if ((source.w >= source.h && source.w > 1) || source.h == 1) {
            source.w--;
            return new WidgetLayout.Item(type, source.x + source.w, source.y, 1, source.h);
        }
        source.h--;
        return new WidgetLayout.Item(type, source.x, source.y + source.h, source.w, 1);
    }

    private void clampWidgetItem(WidgetLayout layout, WidgetLayout.Item item) {
        item.x = Math.max(0, Math.min(layout.columns - 1, item.x));
        item.y = Math.max(0, Math.min(layout.rows - 1, item.y));
        item.w = Math.max(1, Math.min(layout.columns - item.x, item.w));
        item.h = Math.max(1, Math.min(layout.rows - item.y, item.h));
    }

    private boolean widgetOverlaps(WidgetLayout layout,
            WidgetLayout.Item candidate, int ignoreIndex) {
        for (int i = 0; i < layout.items.size(); i++) {
            if (i == ignoreIndex) continue;
            WidgetLayout.Item item = layout.items.get(i);
            boolean separated = candidate.x + candidate.w <= item.x
                    || item.x + item.w <= candidate.x
                    || candidate.y + candidate.h <= item.y
                    || item.y + item.h <= candidate.y;
            if (!separated) return true;
        }
        return false;
    }

    private int widgetPreviewColor(String type) {
        return HeimdallUi.componentColors(getContext()).gridPreview(gridColorSlot(type));
    }

    private int selectedWidgetColor(String type) {
        return HeimdallUi.componentColors(getContext()).gridSelected(gridColorSlot(type));
    }

    static int gridColorSlot(String type) {
        if (WidgetLayout.TYPE_TOUCHPAD.equals(type)) return ThemeComponentColors.GRID_TOUCHPAD;
        if (WidgetLayout.TYPE_MACRO_GROUP.equals(type)) return ThemeComponentColors.GRID_MACRO_GROUP;
        if (WidgetLayout.TYPE_KEYBOARD_PAD.equals(type)) return ThemeComponentColors.GRID_KEYBOARD_PAD;
        if (WidgetLayout.TYPE_QUICK_ACTIONS.equals(type)) return ThemeComponentColors.GRID_QUICK_ACTIONS;
        if (WidgetLayout.TYPE_MAGNIFIER.equals(type)) return ThemeComponentColors.GRID_MAGNIFIER;
        if (WidgetLayout.TYPE_CANVAS.equals(type)) return ThemeComponentColors.GRID_CANVAS;
        return ThemeComponentColors.GRID_OTHER;
    }

    String widgetTypeLabel(String type) {
        return widgetTypeLabel(getContext(), type);
    }

    static String widgetTypeLabel(Context context, String type) {
        if (WidgetLayout.TYPE_TOUCHPAD.equals(type)) return UiText.string(context, R.string.grid_widget_touch);
        if (WidgetLayout.TYPE_MACRO_GROUP.equals(type)) return UiText.string(context, R.string.grid_widget_macro);
        if (WidgetLayout.TYPE_KEYBOARD_PAD.equals(type)) return UiText.string(context, R.string.grid_widget_keyboard_pad);
        if (WidgetLayout.TYPE_STATUS.equals(type)) return UiText.string(context, R.string.grid_widget_status);
        if (WidgetLayout.TYPE_CANVAS.equals(type)) return UiText.string(context, R.string.canvas_name);
        if (WidgetLayout.TYPE_QUICK_ACTIONS.equals(type)) return UiText.string(context, R.string.grid_widget_quick_actions);
        if (WidgetLayout.TYPE_MAGNIFIER.equals(type)) return UiText.string(context, R.string.grid_widget_magnifier);
        if (WidgetLayout.TYPE_TRANSLATION.equals(type)) return UiText.string(context, R.string.grid_widget_translation);
        if (WidgetLayout.TYPE_HARDWARE_MONITOR.equals(type)) return UiText.string(context, R.string.grid_widget_hardware_monitor);
        return UiText.string(context, R.string.grid_widget_module);
    }

    private String widgetEditorMeta(WidgetLayout.Item item) {
        String size = item.w + " x " + item.h;
        if (WidgetLayout.TYPE_KEYBOARD_PAD.equals(item.type)) {
            return size + "  " + item.safeKeyboardPad().keys.size()
                    + " " + UiText.string(getContext(), R.string.keyboard_pad_keys_short);
        }
        if (!WidgetLayout.TYPE_MACRO_GROUP.equals(item.type)) return size;
        return size + "  M" + (item.macroStart + 1) + "-"
                + (item.macroStart + item.macroCount);
    }

    private int dp(int value) {
        return HeimdallUi.dp(getContext(), value);
    }
}

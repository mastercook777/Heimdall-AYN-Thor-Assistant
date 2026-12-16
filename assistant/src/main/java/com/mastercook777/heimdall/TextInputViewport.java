package com.mastercook777.heimdall;

import android.content.Context;
import android.graphics.Rect;
import android.text.Layout;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;

/** Keeps an editing surface above the keyboard without resizing the play-time window. */
final class TextInputViewport extends FrameLayout {
    private final Rect editorBounds = new Rect();
    private int coveredHeight;
    private EditText activeEditor;
    private EditText revealAfterLayout;

    TextInputViewport(Context context) {
        super(context);
    }

    void updateKeyboardOverlap(int overlap, EditText editor) {
        EditText nextEditor = overlap > 0 ? editor : null;
        if (coveredHeight == overlap && activeEditor == nextEditor) {
            return;
        }
        activeEditor = nextEditor;
        revealAfterLayout = nextEditor;
        if (coveredHeight == overlap) {
            requestLayout();
            return;
        }
        coveredHeight = overlap;
        setPadding(0, 0, 0, overlap);
    }

    @Override
    protected void measureChildWithMargins(View child, int parentWidthSpec, int widthUsed,
            int parentHeightSpec, int heightUsed) {
        LayoutParams params = (LayoutParams) child.getLayoutParams();
        if (coveredHeight == 0 || params.height < 0
                || MeasureSpec.getMode(parentHeightSpec) == MeasureSpec.UNSPECIFIED) {
            super.measureChildWithMargins(child, parentWidthSpec, widthUsed,
                    parentHeightSpec, heightUsed);
            return;
        }

        int availableHeight = Math.max(0, MeasureSpec.getSize(parentHeightSpec)
                - coveredHeight - params.topMargin - params.bottomMargin - heightUsed);
        int childWidthSpec = getChildMeasureSpec(parentWidthSpec,
                params.leftMargin + params.rightMargin + widthUsed, params.width);
        child.measure(childWidthSpec, MeasureSpec.makeMeasureSpec(
                Math.min(params.height, availableHeight), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        EditText editor = revealAfterLayout;
        revealAfterLayout = null;
        if (editor != null && editor.hasFocus()) {
            // Existing scroll containers can reveal the field after their viewport shrinks.
            editorBounds.set(0, 0, editor.getWidth(), editor.getHeight());
            Layout textLayout = editor.getLayout();
            int selection = editor.getSelectionEnd();
            if (editor.getMaxLines() != 1 && textLayout != null && selection >= 0) {
                int line = textLayout.getLineForOffset(selection);
                editorBounds.top = editor.getTotalPaddingTop() + textLayout.getLineTop(line);
                editorBounds.bottom = editor.getTotalPaddingTop() + textLayout.getLineBottom(line);
            }
            editor.requestRectangleOnScreen(editorBounds, true);
        }
    }
}

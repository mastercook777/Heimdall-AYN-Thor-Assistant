package com.mastercook777.heimdall;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.view.View;
import android.view.ViewParent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

/** Grants Heimdall window focus only for an explicit lower-screen text-input session. */
final class ThorTextInputFocusLease {
    private static final String TAG = "HeimdallTextFocus";
    private static final int RELEASE_MAX_FRAMES = 6;
    private static final int CONNECTION_MAX_FRAMES = 8;

    private Activity activity;
    private View activeInput;
    private Runnable onReleased;
    private Runnable pendingAfterRelease;
    private boolean holdingWindowFocus;
    private boolean releasingWindowFocus;
    private int releaseFramesRemaining;
    private int connectionFramesRemaining;
    private boolean nativeInputRestarted;
    private boolean nativeKeyboardRequested;

    private final Runnable nativeKeyboardCheck = new Runnable() {
        @Override
        public void run() {
            EditText editor = activeEditor();
            if (editor == null || !editor.isShown() || !editor.hasWindowFocus()
                    || nativeKeyboardRequested) return;
            if (!editor.hasFocus() && !editor.requestFocus()) return;
            InputMethodManager manager = inputMethodManager(editor);
            if (manager == null) return;
            if (manager.isActive(editor)) {
                if (nativeInputRestarted) {
                    nativeKeyboardRequested =
                            manager.showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT);
                    if (nativeKeyboardRequested) {
                        Log.i(TAG, "text-input keyboard requested for served editor");
                        return;
                    }
                } else {
                    // Refresh the connection for this display before Gboard starts sending edits.
                    manager.restartInput(editor);
                    nativeInputRestarted = true;
                }
            }
            if (connectionFramesRemaining-- > 0) editor.postOnAnimation(this);
        }
    };

    private final Runnable releaseCheck = new Runnable() {
        @Override
        public void run() {
            if (!releasingWindowFocus) {
                return;
            }
            View decor = activity == null ? null : activity.getWindow().getDecorView();
            boolean windowFocusReleased = decor == null || !decor.hasWindowFocus();
            if (windowFocusReleased || releaseFramesRemaining-- <= 0) {
                finishRelease(windowFocusReleased);
                return;
            }
            View target = activeInput != null ? activeInput : decor;
            if (target == null) {
                finishRelease(false);
                return;
            }
            target.postOnAnimation(this);
        }
    };

    void acquire(Activity activity, ThorGameFocusProtection focusProtection, View input) {
        if (activity == null || focusProtection == null || input == null
                || releasingWindowFocus) {
            return;
        }
        if (input != activeInput || !holdingWindowFocus) resetNativeKeyboardRequest();
        this.activity = activity;
        activeInput = input;
        holdingWindowFocus = true;
        if (input instanceof EditText) {
            EditText editor = (EditText) input;
            editor.setShowSoftInputOnFocus(false);
            int options = editor.getImeOptions()
                    | EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_EXTRACT_UI;
            if (options != editor.getImeOptions()) editor.setImeOptions(options);
        }
        focusProtection.apply(activity, false);
        requestInputFocus();
        Log.i(TAG, "text-input focus requested");
    }

    void onWindowFocusChanged(boolean hasFocus) {
        if (!hasFocus) {
            resetNativeKeyboardRequest();
        } else if (holdingWindowFocus && !releasingWindowFocus) {
            requestInputFocus();
        }
    }

    boolean release(
            Activity activity,
            ThorGameFocusProtection focusProtection,
            Runnable onReleased,
            Runnable afterRelease) {
        if (releasingWindowFocus) {
            if (pendingAfterRelease == null && afterRelease != null) {
                pendingAfterRelease = afterRelease;
            }
            return true;
        }
        if (!holdingWindowFocus) {
            return false;
        }

        this.activity = activity;
        this.onReleased = onReleased;
        pendingAfterRelease = afterRelease;
        holdingWindowFocus = false;
        releasingWindowFocus = true;
        releaseFramesRemaining = RELEASE_MAX_FRAMES;

        resetNativeKeyboardRequest();
        hideKeyboard();
        focusProtection.apply(activity, true);
        View target = activeInput != null
                ? activeInput
                : activity.getWindow().getDecorView();
        if (target == null) {
            finishRelease(false);
        } else {
            target.postOnAnimation(releaseCheck);
        }
        Log.i(TAG, "text-input focus release requested");
        return true;
    }

    boolean isHoldingWindowFocus() {
        return holdingWindowFocus;
    }

    EditText activeEditor() {
        return holdingWindowFocus && activeInput instanceof EditText ? (EditText) activeInput : null;
    }

    boolean isActiveInputInside(View root) {
        if (root == null || activeInput == null) {
            return false;
        }
        if (activeInput == root) {
            return true;
        }
        ViewParent current = activeInput.getParent();
        while (current != null) {
            if (current == root) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    void cancel() {
        resetNativeKeyboardRequest();
        View target = activeInput;
        if (target != null) {
            target.removeCallbacks(releaseCheck);
            target.clearFocus();
        }
        activity = null;
        activeInput = null;
        onReleased = null;
        pendingAfterRelease = null;
        holdingWindowFocus = false;
        releasingWindowFocus = false;
    }

    private void requestInputFocus() {
        View input = activeInput;
        if (input == null) {
            return;
        }
        if (input instanceof EditText) {
            if (!input.hasWindowFocus() || nativeKeyboardRequested) return;
            connectionFramesRemaining = CONNECTION_MAX_FRAMES;
            input.removeCallbacks(nativeKeyboardCheck);
            input.post(nativeKeyboardCheck);
            return;
        }
        input.post(() -> {
            if (!holdingWindowFocus || releasingWindowFocus || input != activeInput
                    || input.getWindowToken() == null || !input.hasWindowFocus()
                    || !input.requestFocus()) {
                return;
            }
            InputMethodManager manager = inputMethodManager(input);
            if (manager != null) {
                boolean requested = manager.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
                Log.i(TAG, "text-input keyboard request accepted=" + requested);
            }
        });
    }

    private void resetNativeKeyboardRequest() {
        if (activeInput != null) activeInput.removeCallbacks(nativeKeyboardCheck);
        nativeInputRestarted = false;
        nativeKeyboardRequested = false;
    }

    private static InputMethodManager inputMethodManager(View input) {
        return (InputMethodManager) input.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
    }

    private void hideKeyboard() {
        View input = activeInput;
        if (input == null) {
            return;
        }
        InputMethodManager manager = inputMethodManager(input);
        if (manager != null && input.getWindowToken() != null) {
            manager.hideSoftInputFromWindow(input.getWindowToken(), 0);
        }
    }

    private void finishRelease(boolean windowFocusReleased) {
        View input = activeInput;
        if (input != null) {
            input.removeCallbacks(releaseCheck);
            input.clearFocus();
        }
        Runnable released = onReleased;
        Runnable after = pendingAfterRelease;
        activity = null;
        activeInput = null;
        onReleased = null;
        pendingAfterRelease = null;
        holdingWindowFocus = false;
        releasingWindowFocus = false;
        Log.i(TAG, "text-input focus released windowFocusReleased=" + windowFocusReleased);
        if (released != null) {
            released.run();
        }
        if (after != null) {
            after.run();
        }
    }
}

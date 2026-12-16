package com.mastercook777.heimdall;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.view.MotionEvent;
import android.view.Surface;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public final class ShizukuInputBackend implements InputBackend {
    private final AccessibilityInputBackend fallback = new AccessibilityInputBackend();
    private final Object touchLock = new Object();
    private final ExecutorService touchExecutor = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService portalTouchLeaseExecutor =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "portal-touch-heartbeat");
                thread.setDaemon(true);
                return thread;
            });
    private final ShizukuTouchMacroReplay touchMacroReplay =
            new ShizukuTouchMacroReplay(touchExecutor);
    private boolean nativeTouchActive;
    private boolean nativeTouchFrameScheduled;
    private InputBridge.MappedTouchRoute nativeTouchRoute =
            InputBridge.MappedTouchRoute.UNAVAILABLE;
    private ScheduledFuture<?> nativeTouchHeartbeat;
    private boolean nativeTouchHeartbeatQueued;
    private int nativeTouchGeneration;
    private int nativeTouchDisplayId;
    private int nativeTouchWidth;
    private int nativeTouchHeight;
    private int nativeTouchRotation;
    private float nativeTouchX;
    private float nativeTouchY;
    private float pendingNativeTouchDx;
    private float pendingNativeTouchDy;
    private int pendingNativeTouchFrameMs = 8;
    private InputBridge.Callback nativeTouchCallback;
    private Context nativeTouchContext;
    private boolean portalTouchActive;
    private InputBridge.MappedTouchRoute portalTouchRoute =
            InputBridge.MappedTouchRoute.UNAVAILABLE;
    private boolean portalTouchMoveScheduled;
    private int portalTouchGeneration;
    private int portalTouchMoveSerial;
    private int portalTouchWidth;
    private int portalTouchHeight;
    private int portalTouchRotation;
    private int portalTouchX;
    private int portalTouchY;
    private Context portalTouchContext;
    private InputBridge.Callback portalTouchCallback;
    private ScheduledFuture<?> portalTouchHeartbeat;
    private final Object macroLock = new Object();
    private int nativeMacroGeneration;
    private Thread nativeMacroThread;
    private InputBridge.Callback nativeMacroCallback;
    private String nativeMacroLabel = "";
    private boolean nativeMacroCancelRequested;

    ShizukuInputBackend() {
        ShizukuNativeController.addServiceLossListener(this::handleServiceLoss);
        ThorDirectController.addStateListener(this::handleDirectStateChange);
    }

    @Override
    public String name() {
        return "Shizuku / Shell";
    }

    @Override
    public boolean isReady() {
        return ShizukuNativeController.isReady();
    }

    @Override
    public void openSettings(Context context) {
        ShizukuNativeController.requestPermission();
    }

    @Override
    public void dispatchMacro(Context context, Macro macro, InputBridge.Callback callback) {
        if (isNativeOnlyMacro(macro)) {
            int generation = beginNativeMacro(macro, callback);
            dispatchNativeOnlyMacro(context, macro, callback, 0, generation);
            return;
        }
        fallback.dispatchMacro(context, macro, callback);
    }

    public void dispatchMappedTouchMacro(Context context, Macro macro,
            boolean allowControllerSteps, InputBridge.Callback callback) {
        synchronized (touchLock) {
            if (nativeTouchActive || portalTouchActive) {
                callback.onError(UiText.string(context,
                        R.string.macro_enhanced_touch_gesture_busy));
                return;
            }
            touchMacroReplay.replay(context, macro, allowControllerSteps, callback);
        }
    }

    private boolean isNativeOnlyMacro(Macro macro) {
        if (macro == null || macro.steps.isEmpty()) {
            return false;
        }
        for (MacroStep step : macro.steps) {
            if (!MacroStep.TYPE_WAIT.equals(step.type) && !MacroStep.TYPE_GAMEPAD.equals(step.type)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void cancelMacro(Context context) {
        touchMacroReplay.cancel(context);
        fallback.cancelMacro(context);
        InputBridge.Callback callback;
        Thread worker;
        String label;
        boolean finishImmediately;
        synchronized (macroLock) {
            callback = nativeMacroCallback;
            worker = nativeMacroThread;
            label = nativeMacroLabel;
            finishImmediately = callback != null && worker == null;
            if (finishImmediately) {
                nativeMacroGeneration++;
                nativeMacroCallback = null;
                nativeMacroLabel = "";
            } else if (callback != null) {
                nativeMacroCancelRequested = true;
            }
        }
        if (worker != null) {
            worker.interrupt();
        }
        if (finishImmediately) {
            callback.onStatus(UiText.string(context, R.string.macro_status_cancelled,
                    label.length() == 0
                            ? UiText.string(context, R.string.common_macro_fallback) : label));
            callback.onMacroFinished(true);
        }
    }

    private int beginNativeMacro(Macro macro, InputBridge.Callback callback) {
        synchronized (macroLock) {
            nativeMacroGeneration++;
            nativeMacroCallback = callback;
            nativeMacroThread = null;
            nativeMacroLabel = macro == null || macro.label == null ? "" : macro.label;
            nativeMacroCancelRequested = false;
            return nativeMacroGeneration;
        }
    }

    private boolean isNativeMacroActive(int generation, InputBridge.Callback callback) {
        synchronized (macroLock) {
            return generation == nativeMacroGeneration && nativeMacroCallback == callback;
        }
    }

    private void finishNativeMacro(int generation, InputBridge.Callback callback) {
        synchronized (macroLock) {
            if (generation == nativeMacroGeneration && nativeMacroCallback == callback) {
                nativeMacroCallback = null;
                nativeMacroThread = null;
                nativeMacroLabel = "";
                nativeMacroCancelRequested = false;
            }
        }
    }

    private boolean isNativeMacroCancellationRequested(
            int generation, InputBridge.Callback callback) {
        synchronized (macroLock) {
            return generation == nativeMacroGeneration
                    && nativeMacroCallback == callback
                    && nativeMacroCancelRequested;
        }
    }

    private void dispatchNativeOnlyMacro(Context context, Macro macro,
            InputBridge.Callback callback, int index, int generation) {
        if (!isNativeMacroActive(generation, callback)) {
            return;
        }
        if (index >= macro.steps.size()) {
            callback.onStatus(UiText.string(context, R.string.macro_status_completed, macro.label));
            finishNativeMacro(generation, callback);
            callback.onMacroFinished(false);
            return;
        }
        MacroStep step = macro.steps.get(index);
        if (MacroStep.TYPE_WAIT.equals(step.type)) {
            AssistantMainHandler.postDelayed(() -> dispatchNativeOnlyMacro(
                            context, macro, callback, index + 1, generation),
                    parseDuration(step.value, 80));
            return;
        }
        if (MacroStep.TYPE_GAMEPAD.equals(step.type)) {
            Thread worker = new Thread(() -> {
                String result;
                try {
                    result = NativeGamepadPath.userFacingError(context,
                            InputBridge.replayNativeGamepadSequence(context, step.value));
                } catch (Throwable t) {
                    result = UiText.string(context, R.string.native_controller_replay_failed);
                }
                String finalResult = result;
                AssistantMainHandler.post(() -> {
                    if (!isNativeMacroActive(generation, callback)) {
                        return;
                    }
                    synchronized (macroLock) {
                        if (generation == nativeMacroGeneration
                                && nativeMacroCallback == callback) {
                            nativeMacroThread = null;
                        }
                    }
                    if (isNativeMacroCancellationRequested(generation, callback)) {
                        finishNativeMacro(generation, callback);
                        callback.onStatus(UiText.string(context,
                                R.string.macro_status_cancelled, macro.label));
                        callback.onMacroFinished(true);
                        return;
                    }
                    if (NativeGamepadPath.operationSucceeded(finalResult)) {
                        callback.onStatus(UiText.string(context, R.string.native_controller_step_complete));
                        AssistantMainHandler.postDelayed(() -> dispatchNativeOnlyMacro(
                                context, macro, callback, index + 1, generation), 60);
                    } else {
                        finishNativeMacro(generation, callback);
                        callback.onError(finalResult);
                    }
                });
            }, "shizuku-controller-macro");
            synchronized (macroLock) {
                if (generation != nativeMacroGeneration || nativeMacroCallback != callback) {
                    return;
                }
                nativeMacroThread = worker;
            }
            worker.start();
            return;
        }
        finishNativeMacro(generation, callback);
        callback.onError(UiText.string(context, R.string.macro_status_unknown_step, step.toString()));
    }

    private long parseDuration(String value, long fallbackValue) {
        if (value == null) {
            return fallbackValue;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace("ms", "");
        try {
            return Math.max(0L, Long.parseLong(normalized));
        } catch (NumberFormatException ignored) {
            return fallbackValue;
        }
    }

    @Override
    public boolean dispatchTouchMove(Context context, int displayId, int width, int height,
            float dx, float dy, InputBridge.Callback callback) {
        return fallback.dispatchTouchMove(context, displayId, width, height, dx, dy, callback);
    }

    @Override
    public boolean startTouchpadDrag(Context context, int displayId, int width, int height,
            float anchorX, float anchorY, InputBridge.Callback callback) {
        return fallback.startTouchpadDrag(context, displayId, width, height, anchorX, anchorY, callback);
    }

    @Override
    public boolean moveTouchpadDrag(Context context, float dx, float dy, int strokeMs,
            InputBridge.Callback callback) {
        return fallback.moveTouchpadDrag(context, dx, dy, strokeMs, callback);
    }

    @Override
    public boolean endTouchpadDrag(Context context, int strokeMs, InputBridge.Callback callback) {
        return fallback.endTouchpadDrag(context, strokeMs, callback);
    }

    public boolean startNativeTouchDrag(Context context, int displayId, int width, int height,
            float anchorX, float anchorY, InputBridge.Callback callback) {
        InputBridge.MappedTouchRoute route = ThorDirectController.isReady(context)
                ? InputBridge.MappedTouchRoute.THOR_DIRECT
                : InputBridge.MappedTouchRoute.SHIZUKU;
        if (displayId != Display.DEFAULT_DISPLAY) {
            callback.onError(UiText.string(context, R.string.macro_enhanced_touch_upper_only));
            return false;
        }
        if (width <= 0 || height <= 0) {
            callback.onError(UiText.string(context, R.string.native_touch_missing_dimensions));
            return false;
        }
        if (route == InputBridge.MappedTouchRoute.SHIZUKU
                && !ShizukuNativeController.isReady()) {
            callback.onError(UiText.string(context, R.string.native_touch_shizuku_required));
            ShizukuNativeController.requestPermission();
            return false;
        }
        if (route == InputBridge.MappedTouchRoute.SHIZUKU
                && !ShizukuNativeController.isServiceBound()) {
            boolean bindingRequested = ShizukuNativeController.requestServiceBinding(context);
            if (bindingRequested && ShizukuNativeController.isServiceBinding()) {
                callback.onStatus(UiText.string(context, R.string.native_touch_preparing));
            } else if (!ShizukuNativeController.isServiceBound()) {
                callback.onError(UiText.string(context, R.string.native_touch_connection_failed));
            }
            return false;
        }
        synchronized (touchLock) {
            if (touchMacroReplay.isRunning() || portalTouchActive || nativeTouchActive) {
                callback.onError(UiText.string(context,
                        R.string.touchpad_enhanced_touch_macro_busy));
                return false;
            }
            nativeTouchDisplayId = displayId;
            nativeTouchWidth = width;
            nativeTouchHeight = height;
            nativeTouchRotation = resolveDisplayRotation(context, displayId);
            nativeTouchX = clamp(width * anchorX, 1f, width - 1f);
            nativeTouchY = clamp(height * anchorY, 1f, height - 1f);
            pendingNativeTouchDx = 0f;
            pendingNativeTouchDy = 0f;
            nativeTouchCallback = callback;
            nativeTouchContext = context.getApplicationContext();
            nativeTouchActive = true;
            nativeTouchRoute = route;
            nativeTouchFrameScheduled = false;
            nativeTouchGeneration++;
            if (route == InputBridge.MappedTouchRoute.THOR_DIRECT) {
                scheduleNativeTouchHeartbeatLocked(context.getApplicationContext());
            }
        }
        enqueueNativeTouchEvent(context, MotionEvent.ACTION_DOWN,
                Math.round(nativeTouchX), Math.round(nativeTouchY), callback);
        return true;
    }

    public boolean moveNativeTouchDrag(Context context, float dx, float dy, int strokeMs,
            InputBridge.Callback callback) {
        synchronized (touchLock) {
            if (!nativeTouchActive) {
                callback.onError(UiText.string(context, R.string.native_touch_not_pressed));
                return false;
            }
            nativeTouchCallback = callback;
            pendingNativeTouchDx += dx;
            pendingNativeTouchDy += dy;
            pendingNativeTouchFrameMs = Math.max(4, strokeMs);
            scheduleNativeTouchLocked(context);
        }
        return true;
    }

    public boolean endNativeTouchDrag(Context context, int strokeMs, InputBridge.Callback callback) {
        int x;
        int y;
        synchronized (touchLock) {
            nativeTouchCallback = callback;
            x = Math.round(nativeTouchX);
            y = Math.round(nativeTouchY);
            nativeTouchActive = false;
            nativeTouchGeneration++;
            pendingNativeTouchDx = 0f;
            pendingNativeTouchDy = 0f;
            cancelNativeTouchHeartbeatLocked();
        }
        enqueueNativeTouchEvent(context, MotionEvent.ACTION_UP, x, y, callback);
        return true;
    }

    public void cancelNativeTouchDrag(Context context) {
        touchMacroReplay.cancel(context);
        int x;
        int y;
        InputBridge.Callback callback;
        synchronized (touchLock) {
            if (!nativeTouchActive) {
                return;
            }
            x = Math.round(nativeTouchX);
            y = Math.round(nativeTouchY);
            callback = nativeTouchCallback;
            nativeTouchActive = false;
            nativeTouchGeneration++;
            pendingNativeTouchDx = 0f;
            pendingNativeTouchDy = 0f;
            cancelNativeTouchHeartbeatLocked();
        }
        enqueueNativeTouchEvent(context, MotionEvent.ACTION_CANCEL, x, y, callback);
    }

    boolean startPortalTouch(Context context, int width, int height, float x, float y,
            InputBridge.Callback callback) {
        InputBridge.MappedTouchRoute route = context == null
                ? InputBridge.MappedTouchRoute.UNAVAILABLE
                : InputBridge.mappedTouchRoute(context);
        if (context == null || callback == null || width <= 0 || height <= 0
                || route == InputBridge.MappedTouchRoute.UNAVAILABLE) {
            if (context != null && callback != null) {
                callback.onError(UiText.string(context, R.string.portal_interactive_unavailable));
            }
            return false;
        }
        Context appContext = context.getApplicationContext();
        int generation;
        int touchX = clampCoordinate(x, width);
        int touchY = clampCoordinate(y, height);
        synchronized (touchLock) {
            if (touchMacroReplay.isRunning() || nativeTouchActive || portalTouchActive) {
                callback.onError(UiText.string(context, R.string.portal_touch_busy));
                return false;
            }
            generation = ++portalTouchGeneration;
            portalTouchActive = true;
            portalTouchRoute = route;
            portalTouchMoveScheduled = false;
            portalTouchMoveSerial = 0;
            portalTouchWidth = width;
            portalTouchHeight = height;
            portalTouchRotation = resolveDisplayRotation(context, Display.DEFAULT_DISPLAY);
            portalTouchX = touchX;
            portalTouchY = touchY;
            portalTouchContext = appContext;
            portalTouchCallback = callback;
            schedulePortalHeartbeatLocked(generation);
        }
        touchExecutor.execute(() -> emitPortalFrame(appContext, generation,
                MotionEvent.ACTION_DOWN, touchX, touchY, callback));
        return true;
    }

    boolean movePortalTouch(Context context, float x, float y) {
        synchronized (touchLock) {
            if (!portalTouchActive) {
                return false;
            }
            portalTouchX = clampCoordinate(x, portalTouchWidth);
            portalTouchY = clampCoordinate(y, portalTouchHeight);
            portalTouchMoveSerial++;
            schedulePortalMoveLocked(portalTouchContext, portalTouchGeneration);
            return true;
        }
    }

    boolean endPortalTouch(Context context, float x, float y) {
        return finishPortalTouch(context, MotionEvent.ACTION_UP, x, y);
    }

    void cancelPortalTouch(Context context) {
        int x;
        int y;
        synchronized (touchLock) {
            if (!portalTouchActive) {
                return;
            }
            x = portalTouchX;
            y = portalTouchY;
        }
        finishPortalTouch(context, MotionEvent.ACTION_CANCEL, x, y);
    }

    private boolean finishPortalTouch(Context context, int action, float x, float y) {
        Context appContext;
        InputBridge.Callback callback;
        int generation;
        int touchX;
        int touchY;
        int width;
        int height;
        int rotation;
        InputBridge.MappedTouchRoute route;
        synchronized (touchLock) {
            if (!portalTouchActive) {
                return false;
            }
            appContext = portalTouchContext != null
                    ? portalTouchContext : context.getApplicationContext();
            callback = portalTouchCallback;
            generation = portalTouchGeneration;
            touchX = clampCoordinate(x, portalTouchWidth);
            touchY = clampCoordinate(y, portalTouchHeight);
            width = portalTouchWidth;
            height = portalTouchHeight;
            rotation = portalTouchRotation;
            route = portalTouchRoute;
            portalTouchX = touchX;
            portalTouchY = touchY;
            portalTouchActive = false;
            portalTouchMoveSerial++;
            cancelPortalHeartbeatLocked();
        }
        touchExecutor.execute(() -> {
            String result = emitPortalTouchEvent(appContext, route, action,
                    touchX, touchY, width, height, rotation);
            if (!"ok".equals(result)) {
                releasePortalTouch(appContext, route);
                notifyPortalFailure(generation, callback, appContext);
            } else if (action == MotionEvent.ACTION_CANCEL) {
                releasePortalTouch(appContext, route);
            }
            synchronized (touchLock) {
                if (generation == portalTouchGeneration && !portalTouchActive) {
                    portalTouchContext = null;
                    portalTouchCallback = null;
                    portalTouchRoute = InputBridge.MappedTouchRoute.UNAVAILABLE;
                }
            }
        });
        return true;
    }

    private void schedulePortalMoveLocked(Context context, int generation) {
        if (portalTouchMoveScheduled || context == null) {
            return;
        }
        portalTouchMoveScheduled = true;
        touchExecutor.execute(() -> drainPortalMove(context, generation));
    }

    private void drainPortalMove(Context context, int generation) {
        int x;
        int y;
        int width;
        int height;
        int rotation;
        int serial;
        InputBridge.Callback callback;
        InputBridge.MappedTouchRoute route;
        synchronized (touchLock) {
            if (generation != portalTouchGeneration || !portalTouchActive) {
                portalTouchMoveScheduled = false;
                return;
            }
            x = portalTouchX;
            y = portalTouchY;
            width = portalTouchWidth;
            height = portalTouchHeight;
            rotation = portalTouchRotation;
            serial = portalTouchMoveSerial;
            callback = portalTouchCallback;
            route = portalTouchRoute;
        }
        String result = emitPortalTouchEvent(context, route, MotionEvent.ACTION_MOVE,
                x, y, width, height, rotation);
        if (!"ok".equals(result)) {
            releasePortalTouch(context, route);
            notifyPortalFailure(generation, callback, context);
            return;
        }
        synchronized (touchLock) {
            portalTouchMoveScheduled = false;
            if (generation == portalTouchGeneration && portalTouchActive
                    && serial != portalTouchMoveSerial) {
                schedulePortalMoveLocked(context, generation);
            }
        }
    }

    private void emitPortalFrame(Context context, int generation, int action,
            int x, int y, InputBridge.Callback callback) {
        int width;
        int height;
        int rotation;
        InputBridge.MappedTouchRoute route;
        synchronized (touchLock) {
            if (generation != portalTouchGeneration) {
                return;
            }
            width = portalTouchWidth;
            height = portalTouchHeight;
            rotation = portalTouchRotation;
            route = portalTouchRoute;
        }
        String result = emitPortalTouchEvent(context, route, action,
                x, y, width, height, rotation);
        if (!"ok".equals(result)) {
            releasePortalTouch(context, route);
            notifyPortalFailure(generation, callback, context);
        }
    }

    private String emitPortalTouchEvent(Context context, InputBridge.MappedTouchRoute route,
            int action, int x, int y, int width, int height, int rotation) {
        if (route == InputBridge.MappedTouchRoute.THOR_DIRECT) {
            return ThorDirectController.emitMappedTouch(context, Display.DEFAULT_DISPLAY,
                    action, x, y, width, height, rotation);
        }
        if (route == InputBridge.MappedTouchRoute.SHIZUKU) {
            return ShizukuNativeController.injectPortalTouchEvent(context,
                    Display.DEFAULT_DISPLAY, action, x, y, width, height, rotation);
        }
        return UiText.string(context, R.string.portal_interactive_unavailable);
    }

    private void releasePortalTouch(Context context, InputBridge.MappedTouchRoute route) {
        if (route == InputBridge.MappedTouchRoute.THOR_DIRECT) {
            ThorDirectController.releaseMappedTouch(context);
        } else if (route == InputBridge.MappedTouchRoute.SHIZUKU) {
            ShizukuNativeController.releaseMappedTouch(context);
        }
    }

    private void notifyPortalFailure(int generation, InputBridge.Callback callback,
            Context context) {
        synchronized (touchLock) {
            if (generation != portalTouchGeneration) {
                return;
            }
            portalTouchActive = false;
            portalTouchMoveScheduled = false;
            portalTouchMoveSerial++;
            portalTouchContext = null;
            portalTouchCallback = null;
            portalTouchRoute = InputBridge.MappedTouchRoute.UNAVAILABLE;
            cancelPortalHeartbeatLocked();
            portalTouchGeneration++;
        }
        if (callback != null) {
            AssistantMainHandler.post(() -> callback.onError(
                    UiText.string(context, R.string.portal_touch_failed)));
        }
    }

    private void handleServiceLoss() {
        handlePortalRouteLoss(InputBridge.MappedTouchRoute.SHIZUKU);
        handleNativeTouchRouteLoss(InputBridge.MappedTouchRoute.SHIZUKU);
    }

    private void handleDirectStateChange() {
        Context portalContext;
        Context dragContext;
        synchronized (touchLock) {
            portalContext = portalTouchActive
                    && portalTouchRoute == InputBridge.MappedTouchRoute.THOR_DIRECT
                    ? portalTouchContext : null;
            dragContext = nativeTouchActive
                    && nativeTouchRoute == InputBridge.MappedTouchRoute.THOR_DIRECT
                    ? nativeTouchContext : null;
        }
        if (portalContext != null && !ThorDirectController.isReady(portalContext)) {
            handlePortalRouteLoss(InputBridge.MappedTouchRoute.THOR_DIRECT);
        }
        if (dragContext != null && !ThorDirectController.isReady(dragContext)) {
            handleNativeTouchRouteLoss(InputBridge.MappedTouchRoute.THOR_DIRECT);
        }
    }

    private void handleNativeTouchRouteLoss(InputBridge.MappedTouchRoute lostRoute) {
        Context context;
        InputBridge.Callback callback;
        synchronized (touchLock) {
            if (!nativeTouchActive || nativeTouchRoute != lostRoute) return;
            context = nativeTouchContext;
            callback = nativeTouchCallback;
            nativeTouchActive = false;
            nativeTouchGeneration++;
            pendingNativeTouchDx = 0f;
            pendingNativeTouchDy = 0f;
            cancelNativeTouchHeartbeatLocked();
        }
        if (context != null) {
            touchExecutor.execute(() -> releasePortalTouch(context, lostRoute));
        }
        if (callback != null && context != null) {
            AssistantMainHandler.post(() -> callback.onError(
                    UiText.string(context, R.string.native_touch_connection_failed)));
        }
    }

    private void handlePortalRouteLoss(InputBridge.MappedTouchRoute lostRoute) {
        InputBridge.Callback callback;
        Context context;
        synchronized (touchLock) {
            if (!portalTouchActive || portalTouchRoute != lostRoute) {
                return;
            }
            callback = portalTouchCallback;
            context = portalTouchContext;
            portalTouchActive = false;
            portalTouchMoveScheduled = false;
            portalTouchMoveSerial++;
            portalTouchContext = null;
            portalTouchCallback = null;
            portalTouchRoute = InputBridge.MappedTouchRoute.UNAVAILABLE;
            cancelPortalHeartbeatLocked();
            portalTouchGeneration++;
        }
        if (context != null) {
            touchExecutor.execute(() -> releasePortalTouch(context, lostRoute));
        }
        if (callback != null && context != null) {
            AssistantMainHandler.post(() -> callback.onError(
                    UiText.string(context, R.string.portal_interactive_unavailable)));
        }
    }

    private int clampCoordinate(float value, int size) {
        return Math.round(clamp(value, 1f, Math.max(1f, size - 1f)));
    }

    private void schedulePortalHeartbeatLocked(int generation) {
        cancelPortalHeartbeatLocked();
        portalTouchHeartbeat = portalTouchLeaseExecutor.scheduleAtFixedRate(() -> {
            synchronized (touchLock) {
                if (!portalTouchActive || generation != portalTouchGeneration) {
                    cancelPortalHeartbeatLocked();
                    return;
                }
                portalTouchMoveSerial++;
                schedulePortalMoveLocked(portalTouchContext, generation);
            }
        }, 300L, 300L, TimeUnit.MILLISECONDS);
    }

    private void cancelPortalHeartbeatLocked() {
        if (portalTouchHeartbeat != null) {
            portalTouchHeartbeat.cancel(false);
            portalTouchHeartbeat = null;
        }
    }

    private void scheduleNativeTouchLocked(Context context) {
        if (nativeTouchFrameScheduled) {
            return;
        }
        if (Math.abs(pendingNativeTouchDx) < 0.01f && Math.abs(pendingNativeTouchDy) < 0.01f) {
            return;
        }
        nativeTouchFrameScheduled = true;
        int frameMs = pendingNativeTouchFrameMs;
        int generation = nativeTouchGeneration;
        touchExecutor.execute(() -> {
            sleepQuietly(frameMs);
            int displayId;
            int width;
            int height;
            int rotation;
            int x2;
            int y2;
            InputBridge.MappedTouchRoute route;
            synchronized (touchLock) {
                if (!nativeTouchActive || generation != nativeTouchGeneration) return;
                if (Math.abs(pendingNativeTouchDx) < 0.01f && Math.abs(pendingNativeTouchDy) < 0.01f) {
                    nativeTouchFrameScheduled = false;
                    return;
                }
                float endX = clamp(nativeTouchX + pendingNativeTouchDx, 1f, nativeTouchWidth - 1f);
                float endY = clamp(nativeTouchY + pendingNativeTouchDy, 1f, nativeTouchHeight - 1f);
                pendingNativeTouchDx = 0f;
                pendingNativeTouchDy = 0f;
                nativeTouchX = endX;
                nativeTouchY = endY;
                displayId = nativeTouchDisplayId;
                width = nativeTouchWidth;
                height = nativeTouchHeight;
                rotation = nativeTouchRotation;
                x2 = Math.round(endX);
                y2 = Math.round(endY);
                route = nativeTouchRoute;
            }
            String result = emitNativeTouchEvent(context, route, displayId,
                    MotionEvent.ACTION_MOVE, x2, y2, width, height, rotation);
            InputBridge.Callback callback;
            synchronized (touchLock) {
                if (generation != nativeTouchGeneration) return;
                nativeTouchFrameScheduled = false;
                callback = nativeTouchCallback;
                if (nativeTouchActive) {
                    scheduleNativeTouchLocked(context);
                }
            }
            if (!"ok".equals(result)) {
                handleNativeTouchFailure(context, route, generation, callback);
            }
        });
    }

    private void sleepQuietly(int frameMs) {
        try {
            Thread.sleep(Math.max(1L, frameMs));
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private void enqueueNativeTouchEvent(Context context, int action, int x, int y, InputBridge.Callback callback) {
        int displayId;
        int width;
        int height;
        int rotation;
        int generation;
        InputBridge.MappedTouchRoute route;
        synchronized (touchLock) {
            displayId = nativeTouchDisplayId;
            width = nativeTouchWidth;
            height = nativeTouchHeight;
            rotation = nativeTouchRotation;
            generation = nativeTouchGeneration;
            route = nativeTouchRoute;
        }
        touchExecutor.execute(() -> {
            String result = emitNativeTouchEvent(context, route, displayId,
                    action, x, y, width, height, rotation);
            if (!"ok".equals(result)) {
                handleNativeTouchFailure(context, route, generation, callback);
            }
        });
    }

    private String emitNativeTouchEvent(Context context, InputBridge.MappedTouchRoute route,
            int displayId, int action, int x, int y, int width, int height, int rotation) {
        if (route == InputBridge.MappedTouchRoute.THOR_DIRECT) {
            return ThorDirectController.emitMappedTouch(context, displayId, action,
                    x, y, width, height, rotation);
        }
        if (route == InputBridge.MappedTouchRoute.SHIZUKU) {
            return ShizukuNativeController.injectTouchEvent(context, displayId, action,
                    x, y, width, height, rotation);
        }
        return UiText.string(context, R.string.native_touch_connection_failed);
    }

    private void handleNativeTouchFailure(Context context,
            InputBridge.MappedTouchRoute route, int generation,
            InputBridge.Callback callback) {
        if (route == InputBridge.MappedTouchRoute.THOR_DIRECT) {
            synchronized (touchLock) {
                if (generation == nativeTouchGeneration) {
                    nativeTouchActive = false;
                    nativeTouchGeneration++;
                    pendingNativeTouchDx = 0f;
                    pendingNativeTouchDy = 0f;
                    cancelNativeTouchHeartbeatLocked();
                }
            }
            ThorDirectController.releaseMappedTouch(context);
        }
        if (callback != null) {
            AssistantMainHandler.post(() -> callback.onError(
                    UiText.string(context, R.string.native_touch_injection_failed)));
        }
    }

    private void scheduleNativeTouchHeartbeatLocked(Context context) {
        cancelNativeTouchHeartbeatLocked();
        int generation = nativeTouchGeneration;
        nativeTouchHeartbeat = portalTouchLeaseExecutor.scheduleAtFixedRate(() -> {
            synchronized (touchLock) {
                if (!nativeTouchActive || generation != nativeTouchGeneration
                        || nativeTouchHeartbeatQueued) return;
                nativeTouchHeartbeatQueued = true;
            }
            touchExecutor.execute(() -> {
                    int displayId;
                    int width;
                    int height;
                    int rotation;
                    int x;
                    int y;
                    InputBridge.Callback callback;
                    synchronized (touchLock) {
                        if (!nativeTouchActive || generation != nativeTouchGeneration
                                || nativeTouchRoute != InputBridge.MappedTouchRoute.THOR_DIRECT) {
                            return;
                        }
                        displayId = nativeTouchDisplayId;
                        width = nativeTouchWidth;
                        height = nativeTouchHeight;
                        rotation = nativeTouchRotation;
                        x = Math.round(nativeTouchX);
                        y = Math.round(nativeTouchY);
                        callback = nativeTouchCallback;
                    }
                    String result = emitNativeTouchEvent(context,
                            InputBridge.MappedTouchRoute.THOR_DIRECT, displayId,
                            MotionEvent.ACTION_MOVE, x, y, width, height, rotation);
                    synchronized (touchLock) {
                        if (generation == nativeTouchGeneration) {
                            nativeTouchHeartbeatQueued = false;
                        }
                    }
                    if (!"ok".equals(result)) {
                        handleNativeTouchFailure(context,
                                InputBridge.MappedTouchRoute.THOR_DIRECT,
                                generation, callback);
                    }
                });
        }, 300L, 300L, TimeUnit.MILLISECONDS);
    }

    private void cancelNativeTouchHeartbeatLocked() {
        nativeTouchHeartbeatQueued = false;
        if (nativeTouchHeartbeat != null) {
            nativeTouchHeartbeat.cancel(false);
            nativeTouchHeartbeat = null;
        }
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private int resolveDisplayRotation(Context context, int displayId) {
        DisplayManager displayManager = context.getSystemService(DisplayManager.class);
        Display display = displayManager == null ? null : displayManager.getDisplay(displayId);
        return display == null ? Surface.ROTATION_0 : display.getRotation();
    }

    @Override
    public boolean supportsMouseMode() {
        return false;
    }

    @Override
    public boolean supportsRelativeMove() {
        return true;
    }
}

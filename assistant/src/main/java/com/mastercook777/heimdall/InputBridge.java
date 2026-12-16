package com.mastercook777.heimdall;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

public final class InputBridge {
    enum AdvancedControlsState {
        SHIZUKU_STOPPED,
        AUTHORIZATION_REQUIRED,
        AUTHORIZED,
        PREPARING,
        READY
    }

    public interface Callback {
        void onStatus(String message);

        default void onError(String message) {
            onStatus(message);
        }

        default void onGestureCancelled() {
        }

        default void onMacroFinished(boolean cancelled) {
        }
    }

    public enum MacroDispatchResult {
        STARTED,
        CANCEL_REQUESTED,
        CANCEL_PENDING,
        IGNORED_REPEAT,
        BUSY,
        REJECTED
    }

    public static final class BackendOption {
        public final String id;
        public final String name;
        public final String description;
        public final boolean available;
        public final boolean supportsMouseMode;
        public final boolean supportsRelativeMove;

        private BackendOption(String id, String name, String description, boolean available,
                boolean supportsMouseMode, boolean supportsRelativeMove) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.available = available;
            this.supportsMouseMode = supportsMouseMode;
            this.supportsRelativeMove = supportsRelativeMove;
        }
    }

    public static final String BACKEND_ACCESSIBILITY = "accessibility";
    public static final String BACKEND_SHIZUKU = "shizuku";
    public static final String BACKEND_ROOT_UINPUT = "root_uinput";
    public static final String BACKEND_VIRTUAL_HID = "virtual_hid";

    private static final String PREFS = "input_backend";
    private static final String KEY_SELECTED_BACKEND = "selected_backend";
    private static final String KEY_ADVANCED_CONTROLS_ENABLED =
            "advanced_controls_enabled";
    private static final InputBackend ACCESSIBILITY_BACKEND = new AccessibilityInputBackend();
    private static final ShizukuInputBackend SHIZUKU_BACKEND = new ShizukuInputBackend();
    private static final ExecutorService CONTROLLER_REPLAY_EXECUTOR =
            Executors.newSingleThreadExecutor(runnable -> {
                Thread thread = new Thread(runnable, "native-controller-replay-guard");
                thread.setDaemon(true);
                return thread;
            });
    private static final MacroDispatchGate<InputBackend> MACRO_DISPATCH_GATE =
            new MacroDispatchGate<>();
    private static volatile MacroLoopSession activeMacroLoop;

    private InputBridge() {
    }

    public static String backendName() {
        return ACCESSIBILITY_BACKEND.name();
    }

    public static String backendName(Context context) {
        return activeBackend(context).name();
    }

    public static BackendOption[] backendOptions(Context context) {
        return new BackendOption[] {
                new BackendOption(BACKEND_ACCESSIBILITY, "Accessibility",
                        resourceText(context, R.string.backend_description_accessibility),
                        true, false, false),
                new BackendOption(BACKEND_SHIZUKU, "Shizuku / Shell",
                        resourceText(context, R.string.backend_description_shizuku),
                        ShizukuNativeController.isBinderAlive(), false, true),
                new BackendOption(BACKEND_ROOT_UINPUT, "Root / uinput",
                        resourceText(context, R.string.backend_description_root_uinput),
                        false, true, true),
                new BackendOption(BACKEND_VIRTUAL_HID, "Virtual HID",
                        resourceText(context, R.string.backend_description_virtual_hid),
                        false, true, true)
        };
    }

    public static BackendOption[] backendOptions() {
        return backendOptions(null);
    }

    public static String selectedBackendId(Context context) {
        if (context == null) {
            return BACKEND_ACCESSIBILITY;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getString(KEY_SELECTED_BACKEND, BACKEND_ACCESSIBILITY);
    }

    public static boolean setSelectedBackendId(Context context, String backendId) {
        BackendOption option = findOption(backendId);
        if (context == null || option == null || !option.available) {
            return false;
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SELECTED_BACKEND, option.id)
                .apply();
        return true;
    }

    static boolean advancedControlsEnabled(Context context) {
        if (context == null) {
            return false;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.contains(KEY_ADVANCED_CONTROLS_ENABLED)) {
            return prefs.getBoolean(KEY_ADVANCED_CONTROLS_ENABLED, false);
        }
        boolean selectedShizuku = BACKEND_SHIZUKU.equals(
                prefs.getString(KEY_SELECTED_BACKEND, BACKEND_ACCESSIBILITY));
        if (selectedShizuku) {
            prefs.edit().putBoolean(KEY_ADVANCED_CONTROLS_ENABLED, true).apply();
            return true;
        }
        if (!ShizukuNativeController.isBinderAlive()) {
            return false;
        }
        boolean authorized = ShizukuNativeController.isPermissionGranted();
        prefs.edit().putBoolean(KEY_ADVANCED_CONTROLS_ENABLED, authorized).apply();
        return authorized;
    }

    static boolean enableAdvancedControls(Context context) {
        if (context == null || !ShizukuNativeController.isPermissionGranted()) {
            return false;
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ADVANCED_CONTROLS_ENABLED, true)
                .apply();
        return true;
    }

    static AdvancedControlsState advancedControlsState(Context context) {
        return resolveAdvancedControlsState(
                ShizukuNativeController.isBinderAlive(),
                ShizukuNativeController.isPermissionGranted(),
                advancedControlsEnabled(context),
                ShizukuNativeController.isServiceBound(),
                ShizukuNativeController.isServiceBinding());
    }

    static AdvancedControlsState resolveAdvancedControlsState(boolean binderAlive,
            boolean permissionGranted, boolean enabled, boolean serviceBound,
            boolean serviceBinding) {
        if (!binderAlive) {
            return AdvancedControlsState.SHIZUKU_STOPPED;
        }
        if (!permissionGranted) {
            return AdvancedControlsState.AUTHORIZATION_REQUIRED;
        }
        if (!enabled) {
            return AdvancedControlsState.AUTHORIZED;
        }
        if (serviceBound) {
            return AdvancedControlsState.READY;
        }
        if (serviceBinding) {
            return AdvancedControlsState.PREPARING;
        }
        return AdvancedControlsState.AUTHORIZED;
    }

    static boolean advancedControlsReady(Context context) {
        return advancedControlsState(context) == AdvancedControlsState.READY;
    }

    public static boolean isReady() {
        return ACCESSIBILITY_BACKEND.isReady();
    }

    public static boolean isReady(Context context) {
        return activeBackend(context).isReady();
    }

    public static void openSettings(Context context) {
        activeBackend(context).openSettings(context);
    }

    public static void openAccessibilitySettings(Context context) {
        ACCESSIBILITY_BACKEND.openSettings(context);
    }

    public static MacroDispatchResult dispatch(Context context, Macro macro, Callback callback) {
        if (!controllerMacroAllowed(context, macro, callback)) {
            return MacroDispatchResult.REJECTED;
        }
        return dispatchMacro(context, macro, activeBackend(context), false,
                false, callback);
    }

    public static MacroDispatchResult dispatch(Context context, Macro macro,
            boolean enhancedTouchMode, boolean protectThorMapping,
            Callback callback) {
        MacroLoopSession runningLoop = activeMacroLoop;
        if (runningLoop != null && runningLoop.macro == macro) {
            return dispatchMacro(context, macro, runningLoop.backend,
                    runningLoop.mappedTouch, runningLoop.allowControllerSteps, callback);
        }
        if (!controllerMacroAllowed(context, macro, callback)) {
            return MacroDispatchResult.REJECTED;
        }
        if (enhancedTouchMode) {
            if (!ThorDirectController.isReady(context)
                    && !advancedControlsEnabled(context)) {
                callback.onError(UiText.string(context,
                        R.string.controller_enhancement_unavailable));
                return MacroDispatchResult.REJECTED;
            }
            return dispatchMacro(context, macro, SHIZUKU_BACKEND, true,
                    !protectThorMapping, callback);
        }
        return dispatchMacro(context, macro, activeBackend(context), false,
                false, callback);
    }

    private static MacroDispatchResult dispatchMacro(Context context, Macro macro,
            InputBackend backend, boolean mappedTouch, boolean allowControllerSteps,
            Callback callback) {
        if (context == null || macro == null || backend == null || callback == null) {
            if (context != null && callback != null) {
                callback.onError(UiText.string(context, R.string.macro_status_no_steps,
                        UiText.string(context, R.string.common_macro_fallback)));
            }
            return MacroDispatchResult.REJECTED;
        }

        MacroDispatchGate.Result<InputBackend> gate = MACRO_DISPATCH_GATE.onTap(
                macro, macro.isLoopEnabled() || macro.hasCancellableControllerHold(), backend);
        if (gate.decision == MacroDispatchGate.Decision.BUSY) {
            return MacroDispatchResult.BUSY;
        }
        if (gate.decision == MacroDispatchGate.Decision.IGNORE_REPEAT) {
            return MacroDispatchResult.IGNORED_REPEAT;
        }
        if (gate.decision == MacroDispatchGate.Decision.CANCEL_PENDING) {
            return MacroDispatchResult.CANCEL_PENDING;
        }
        if (gate.decision == MacroDispatchGate.Decision.CANCEL) {
            try {
                MacroLoopSession loop = activeMacroLoop;
                if (loop != null && loop.id == gate.id) {
                    loop.stop();
                    return MacroDispatchResult.CANCEL_REQUESTED;
                }
                gate.payload.cancelMacro(context.getApplicationContext());
                return MacroDispatchResult.CANCEL_REQUESTED;
            } catch (Throwable ignored) {
                callback.onError(UiText.string(context, R.string.macro_status_dispatch_failed));
                return MacroDispatchResult.REJECTED;
            }
        }

        if (macro.isLoopEnabled()) {
            MacroLoopSession loop = new MacroLoopSession(context, macro, backend,
                    mappedTouch, allowControllerSteps, gate.id, callback);
            activeMacroLoop = loop;
            loop.start();
            return loop.finished ? MacroDispatchResult.REJECTED : MacroDispatchResult.STARTED;
        }
        GuardedMacroCallback guarded = new GuardedMacroCallback(gate.id, callback);
        try {
            if (mappedTouch) {
                SHIZUKU_BACKEND.dispatchMappedTouchMacro(context, macro,
                        allowControllerSteps, guarded);
            } else {
                backend.dispatchMacro(context, macro, guarded);
            }
        } catch (Throwable ignored) {
            guarded.onError(UiText.string(context, R.string.macro_status_dispatch_failed));
        }
        return guarded.isFinished()
                ? MacroDispatchResult.REJECTED : MacroDispatchResult.STARTED;
    }

    static boolean hasActiveMacroDispatch() {
        return MACRO_DISPATCH_GATE.hasActive();
    }

    static boolean isMacroLoopRunning(Macro macro) {
        MacroLoopSession loop = activeMacroLoop;
        return loop != null && loop.macro == macro && !loop.finished;
    }

    static void stopActiveMacroLoop() {
        MacroLoopSession loop = activeMacroLoop;
        if (loop != null) {
            loop.stop();
        }
    }

    private static void finishMacroDispatch(long id) {
        MACRO_DISPATCH_GATE.finish(id);
    }

    private static final class MacroLoopSession {
        private static final long REPEAT_PAUSE_MS = 120L;
        final long id;
        final Macro macro;
        final Macro playbackMacro;
        final Context context;
        final InputBackend backend;
        final boolean mappedTouch;
        final boolean allowControllerSteps;
        final Callback delegate;
        final Handler handler = new Handler(Looper.getMainLooper());
        final long deadline;
        volatile boolean finished;
        private boolean stopping;
        private boolean inFlight;
        private boolean timedOut;
        private volatile long lastStatusAt;
        private final Runnable timeout = () -> {
            timedOut = true;
            stop();
        };

        MacroLoopSession(Context context, Macro macro, InputBackend backend,
                boolean mappedTouch, boolean allowControllerSteps, long id, Callback delegate) {
            this.context = context.getApplicationContext();
            this.macro = macro;
            List<MacroStep> snapshot = new java.util.ArrayList<>();
            for (MacroStep step : macro.steps) {
                snapshot.add(new MacroStep(step.type, step.value));
            }
            playbackMacro = new Macro(macro.label, snapshot);
            this.backend = backend;
            this.mappedTouch = mappedTouch;
            this.allowControllerSteps = allowControllerSteps;
            this.id = id;
            this.delegate = delegate;
            int seconds = Macro.normalizeLoopSeconds(macro.loopMaxSeconds);
            deadline = seconds == Macro.UNLIMITED_LOOP ? 0
                    : SystemClock.elapsedRealtime() + seconds * 1000L;
        }

        void start() {
            if (deadline != 0) {
                handler.postDelayed(timeout, Math.max(1L,
                        deadline - SystemClock.elapsedRealtime()));
            }
            dispatchNext();
        }

        void stop() {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                stopOnMain();
            } else {
                handler.post(this::stopOnMain);
            }
        }

        private void stopOnMain() {
            if (finished || stopping) return;
            stopping = true;
            handler.removeCallbacks(timeout);
            if (!inFlight) {
                finish(true);
                return;
            }
            try {
                backend.cancelMacro(context);
            } catch (Throwable ignored) {
                delegate.onError(UiText.string(context, R.string.macro_status_dispatch_failed));
            }
        }

        private void dispatchNext() {
            if (finished || stopping) return;
            if (deadline != 0 && SystemClock.elapsedRealtime() >= deadline) {
                timedOut = true;
                stop();
                return;
            }
            inFlight = true;
            Callback iteration = new Callback() {
                private final AtomicBoolean completed = new AtomicBoolean();

                @Override public void onStatus(String message) {
                    long now = SystemClock.elapsedRealtime();
                    if (!finished && !stopping && now - lastStatusAt >= 2000L) {
                        lastStatusAt = now;
                        delegate.onStatus(message);
                    }
                }

                @Override public void onError(String message) {
                    if (completed.compareAndSet(false, true)) {
                        handler.post(() -> {
                            if (finished) return;
                            delegate.onError(message);
                            finish(false);
                        });
                    }
                }

                @Override public void onMacroFinished(boolean cancelled) {
                    if (completed.compareAndSet(false, true)) {
                        handler.post(() -> {
                            if (finished) return;
                            inFlight = false;
                            if (cancelled || stopping) {
                                finish(true);
                            } else {
                                handler.postDelayed(MacroLoopSession.this::dispatchNext,
                                        REPEAT_PAUSE_MS);
                            }
                        });
                    }
                }
            };
            try {
                if (mappedTouch) {
                    SHIZUKU_BACKEND.dispatchMappedTouchMacro(context, playbackMacro,
                            allowControllerSteps, iteration);
                } else {
                    backend.dispatchMacro(context, playbackMacro, iteration);
                }
            } catch (Throwable ignored) {
                iteration.onError(UiText.string(context, R.string.macro_status_dispatch_failed));
            }
        }

        private void finish(boolean cancelled) {
            if (finished) return;
            finished = true;
            handler.removeCallbacks(timeout);
            if (activeMacroLoop == this) activeMacroLoop = null;
            finishMacroDispatch(id);
            if (cancelled) {
                delegate.onStatus(context.getString(timedOut
                        ? R.string.macro_loop_time_limit_reached
                        : R.string.macro_loop_stopped, macro.label));
            }
            delegate.onMacroFinished(cancelled);
        }
    }

    public static boolean dispatchTouchMove(Context context, int displayId, int width, int height,
            float dx, float dy, Callback callback) {
        return activeBackend(context).dispatchTouchMove(context, displayId, width, height, dx, dy, callback);
    }

    public static boolean startTouchpadDrag(Context context, int displayId, int width, int height,
            float anchorX, float anchorY, Callback callback) {
        return activeBackend(context).startTouchpadDrag(context, displayId, width, height, anchorX, anchorY, callback);
    }

    public static boolean moveTouchpadDrag(Context context, float dx, float dy, int strokeMs, Callback callback) {
        return activeBackend(context).moveTouchpadDrag(context, dx, dy, strokeMs, callback);
    }

    public static boolean endTouchpadDrag(Context context, int strokeMs, Callback callback) {
        return activeBackend(context).endTouchpadDrag(context, strokeMs, callback);
    }

    public static boolean startShizukuTouchpadDrag(Context context, int displayId, int width, int height,
            float anchorX, float anchorY, Callback callback) {
        return SHIZUKU_BACKEND.startNativeTouchDrag(context, displayId, width, height, anchorX, anchorY, callback);
    }

    public static boolean moveShizukuTouchpadDrag(Context context, float dx, float dy, int strokeMs, Callback callback) {
        return SHIZUKU_BACKEND.moveNativeTouchDrag(context, dx, dy, strokeMs, callback);
    }

    public static boolean endShizukuTouchpadDrag(Context context, int strokeMs, Callback callback) {
        return SHIZUKU_BACKEND.endNativeTouchDrag(context, strokeMs, callback);
    }

    public static void cancelShizukuTouchpadDrag(Context context) {
        SHIZUKU_BACKEND.cancelNativeTouchDrag(context);
    }

    enum MappedTouchRoute { THOR_DIRECT, SHIZUKU, UNAVAILABLE }

    static MappedTouchRoute mappedTouchRoute(Context context) {
        if (ThorDirectController.isReady(context)) return MappedTouchRoute.THOR_DIRECT;
        if (advancedControlsReady(context) && ShizukuNativeController.isServiceBound()) {
            return MappedTouchRoute.SHIZUKU;
        }
        return MappedTouchRoute.UNAVAILABLE;
    }

    static boolean portalInteractiveReady(Context context) {
        return mappedTouchRoute(context) != MappedTouchRoute.UNAVAILABLE;
    }

    enum VirtualMouseRoute { THOR_DIRECT, SHIZUKU, UNAVAILABLE }

    static VirtualMouseRoute virtualMouseRoute(Context context) {
        if (ThorDirectController.isReady(context)) return VirtualMouseRoute.THOR_DIRECT;
        if (advancedControlsEnabled(context) && ShizukuNativeController.isReady()) {
            return VirtualMouseRoute.SHIZUKU;
        }
        return VirtualMouseRoute.UNAVAILABLE;
    }

    enum KeyboardRoute { THOR_DIRECT, SHIZUKU, UNAVAILABLE }

    static KeyboardRoute keyboardRoute(Context context) {
        if (ThorDirectController.isReady(context)) return KeyboardRoute.THOR_DIRECT;
        // Selection is separate from readiness: an explicit key press may still
        // start the established Shizuku authorization/bind flow.
        if (advancedControlsEnabled(context)) {
            return KeyboardRoute.SHIZUKU;
        }
        return KeyboardRoute.UNAVAILABLE;
    }

    static void preparePortalInteractive(Context context) {
        if (context != null && !ThorDirectController.isReady(context)
                && advancedControlsEnabled(context)
                && ShizukuNativeController.isPermissionGranted()) {
            ShizukuNativeController.requestServiceBinding(context);
        }
    }

    static boolean startPortalTouch(Context context, int width, int height,
            float x, float y, Callback callback) {
        return SHIZUKU_BACKEND.startPortalTouch(
                context, width, height, x, y, callback);
    }

    static boolean movePortalTouch(Context context, float x, float y) {
        return SHIZUKU_BACKEND.movePortalTouch(context, x, y);
    }

    static boolean endPortalTouch(Context context, float x, float y) {
        return SHIZUKU_BACKEND.endPortalTouch(context, x, y);
    }

    static void cancelPortalTouch(Context context) {
        SHIZUKU_BACKEND.cancelPortalTouch(context);
    }

    public static boolean supportsMouseMode() {
        return ACCESSIBILITY_BACKEND.supportsMouseMode();
    }

    public static boolean supportsMouseMode(Context context) {
        return activeBackend(context).supportsMouseMode();
    }

    public static boolean supportsRelativeMove() {
        return ACCESSIBILITY_BACKEND.supportsRelativeMove();
    }

    public static boolean supportsRelativeMove(Context context) {
        return activeBackend(context).supportsRelativeMove();
    }

    enum NativeStickRoute { THOR_DIRECT, SHIZUKU, APP_DIRECT, UNAVAILABLE }

    static NativeStickRoute nativeStickRoute(Context context, boolean allowAppDirect) {
        if (ThorDirectController.isReady(context)) return NativeStickRoute.THOR_DIRECT;
        if (advancedControlsEnabled(context) && ShizukuNativeController.isReady()) {
            return NativeStickRoute.SHIZUKU;
        }
        if (allowAppDirect) {
            NativeGamepadPath.Device device = NativeGamepadPath.resolveDevice();
            if (device != null && device.writable) return NativeStickRoute.APP_DIRECT;
        }
        return NativeStickRoute.UNAVAILABLE;
    }

    static String emitNativeRightStick(Context context, NativeStickRoute route,
            NativeGamepadPath.Device device, float x, float y) {
        switch (route) {
            case THOR_DIRECT:
                return ThorDirectController.emitRightStick(context, x, y);
            case SHIZUKU:
                return ShizukuNativeController.emitRightStick(context, device, x, y);
            case APP_DIRECT:
                String path = NativeGamepadPath.requireWritable();
                return UinputNativeProbe.emitNativeRightStick(path, x, y,
                        device.rightStickAxisX, device.rightStickAxisY);
            case UNAVAILABLE:
            default:
                return UiText.string(context, R.string.native_controller_write_failed);
        }
    }

    public static String captureNativeGamepadSequence(Context context, String path, int durationMs) {
        if (ThorDirectController.isReady(context)) {
            return ThorDirectController.captureSequence(context, durationMs);
        }
        if (advancedControlsEnabled(context)) {
            if (!ShizukuNativeController.isReady()) {
                return UiText.string(context, R.string.controller_enhancement_unavailable);
            }
            return ShizukuNativeController.captureSequence(context, path, durationMs);
        }
        return UinputNativeProbe.captureEvdevSequence(NativeGamepadPath.requireReadable(), durationMs);
    }

    public static String replayNativeGamepadSequence(Context context, String sequence) {
        GamepadSequencePolicy.Inspection inspection = GamepadSequencePolicy.inspect(sequence);
        if (inspection.hasUnreleasedSystemNavigationKey) {
            return UiText.string(context, R.string.native_controller_replay_missing_release);
        }
        if (inspection.exceedsReplayLimits()) {
            return UiText.string(context, R.string.native_controller_replay_too_large);
        }

        Context appContext = context.getApplicationContext();
        Future<String> replay = CONTROLLER_REPLAY_EXECUTOR.submit(
                () -> replayNativeGamepadSequenceBlocking(appContext, sequence));
        try {
            return replay.get(inspection.replayTimeoutMs(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            replay.cancel(true);
            if (ThorDirectController.isReady(appContext)) {
                ThorDirectController.invalidate();
            } else if (advancedControlsEnabled(appContext)) {
                ShizukuNativeController.invalidateService();
            }
            return UiText.string(context, R.string.native_controller_replay_timed_out);
        } catch (InterruptedException e) {
            replay.cancel(true);
            Thread.currentThread().interrupt();
            return UiText.string(context, R.string.native_controller_replay_failed);
        } catch (ExecutionException e) {
            return UiText.string(context, R.string.native_controller_replay_failed);
        }
    }

    private static String replayNativeGamepadSequenceBlocking(Context context, String sequence) {
        if (ThorDirectController.isReady(context)) {
            return ThorDirectController.replaySequence(context, sequence);
        }
        if (advancedControlsEnabled(context)) {
            if (!ShizukuNativeController.isReady()) {
                return UiText.string(context, R.string.controller_enhancement_unavailable);
            }
            return ShizukuNativeController.replayGamepadStep(
                    context, NativeGamepadPath.require(), sequence, 90);
        }
        String path = NativeGamepadPath.requireWritable();
        if (GamepadSequenceComposer.isComposedSequence(sequence)) {
            return ShizukuGamepadSequenceReplay.replay(sequence,
                    frame -> UinputNativeProbe.emitEvdevCombo(path, frame, 90));
        }
        return UinputNativeProbe.emitEvdevCombo(path, sequence, 90);
    }

    private static boolean controllerMacroAllowed(Context context, Macro macro,
            Callback callback) {
        if (macro == null) {
            return true;
        }
        for (MacroStep step : macro.steps) {
            if (!MacroStep.TYPE_GAMEPAD.equals(step.type)) {
                continue;
            }
            GamepadSequencePolicy.Inspection inspection =
                    GamepadSequencePolicy.inspect(step.value);
            if (inspection.hasUnreleasedSystemNavigationKey) {
                callback.onError(UiText.string(context,
                        R.string.native_controller_replay_missing_release));
                return false;
            }
            if (inspection.exceedsReplayLimits()) {
                callback.onError(UiText.string(context,
                        R.string.native_controller_replay_too_large));
                return false;
            }
        }
        return true;
    }

    public static String getLastExternalPackageName() {
        return ThorAccessibilityService.getLastExternalPackageName();
    }

    public static List<String> getRecentPackageNames() {
        return ThorAccessibilityService.getRecentPackageNames();
    }

    private static InputBackend activeBackend(Context context) {
        String selected = selectedBackendId(context);
        BackendOption option = findOption(selected);
        if (option == null || !option.available) {
            return ACCESSIBILITY_BACKEND;
        }
        if (BACKEND_ACCESSIBILITY.equals(option.id)) {
            return ACCESSIBILITY_BACKEND;
        }
        if (BACKEND_SHIZUKU.equals(option.id)) {
            return SHIZUKU_BACKEND;
        }
        return ACCESSIBILITY_BACKEND;
    }

    private static final class GuardedMacroCallback implements Callback {
        private final long id;
        private final Callback delegate;
        private final AtomicBoolean finished = new AtomicBoolean();

        GuardedMacroCallback(long id, Callback delegate) {
            this.id = id;
            this.delegate = delegate;
        }

        boolean isFinished() {
            return finished.get();
        }

        @Override
        public void onStatus(String message) {
            if (!finished.get()) {
                delegate.onStatus(message);
            }
        }

        @Override
        public void onError(String message) {
            if (!finished.compareAndSet(false, true)) {
                return;
            }
            finishMacroDispatch(id);
            delegate.onError(message);
            delegate.onMacroFinished(false);
        }

        @Override
        public void onGestureCancelled() {
            if (!finished.get()) {
                delegate.onGestureCancelled();
            }
        }

        @Override
        public void onMacroFinished(boolean cancelled) {
            if (!finished.compareAndSet(false, true)) {
                return;
            }
            finishMacroDispatch(id);
            delegate.onMacroFinished(cancelled);
        }
    }

    private static BackendOption findOption(String backendId) {
        for (BackendOption option : backendOptions()) {
            if (option.id.equals(backendId)) {
                return option;
            }
        }
        return null;
    }

    private static String resourceText(Context context, int resourceId) {
        return context == null ? "" : context.getString(resourceId);
    }
}

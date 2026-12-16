package com.mastercook777.heimdall;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.Parcel;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;

import rikka.shizuku.Shizuku;

final class ShizukuGameContextController implements AutoCloseable {
    interface Listener {
        void onGameContextChanged(GameContextSnapshot snapshot);
    }

    static final class GuideRead {
        final UpperGameActivity upper;
        final GameContextSnapshot game;

        GuideRead(UpperGameActivity upper, GameContextSnapshot game) {
            this.upper = upper;
            this.game = game;
        }
    }

    private static final long BIND_TIMEOUT_MS = 8_000L;
    static final String SERVICE_PROCESS_SUFFIX = "game_context_v17";
    static final String SERVICE_TAG = "heimdall_game_context_v17";
    static final int SERVICE_VERSION = 16;
    private final Context appContext;
    private final Listener listener;
    private final Object lock = new Object();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "heimdall-game-context-client");
        thread.setDaemon(true);
        return thread;
    });
    // The Activity and bound-service callbacks run on the main thread.
    private boolean requestInFlight;
    private String requestedPackage = "";
    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            synchronized (lock) {
                if (closed || !boundRequested) return;
                binder = service;
                if (bindLatch != null) bindLatch.countDown();
            }
            recordDiagnostic("service connected");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            synchronized (lock) {
                if (!boundRequested) return;
                binder = null;
                boundRequested = false;
                if (bindLatch != null) bindLatch.countDown();
                bindLatch = null;
            }
            recordDiagnostic("service disconnected");
            publish(GameContextSnapshot.UNKNOWN);
        }
    };

    private Shizuku.UserServiceArgs serviceArgs;
    private IBinder binder;
    private CountDownLatch bindLatch;
    private boolean boundRequested;
    private String reportedRoute = "";
    private volatile boolean enabled;
    private volatile int queryGeneration;
    private volatile boolean closed;
    private String lastDiagnostic = "";

    ShizukuGameContextController(Context context, Listener listener) {
        appContext = context.getApplicationContext();
        this.listener = listener;
    }

    void setEnabled(boolean enabled) {
        boolean changed = this.enabled != enabled;
        this.enabled = enabled;
        if (changed) queryGeneration++;
        if (changed) recordDiagnostic("controller enabled=" + enabled);
        if (!enabled) {
            publish(GameContextSnapshot.UNKNOWN);
            releaseService();
            executor.execute(() -> ThorGameContextController.stop(appContext));
        }
    }

    /** Pauses UI-driven queries across a temporary lower-Activity stop without
     * destroying the detector that still observes the unchanged upper game. */
    void suspend() {
        if (!enabled) return;
        enabled = false;
        queryGeneration++;
        recordDiagnostic("controller suspended; service retained");
    }

    /** Stop process/log polling during device sleep without losing same-PID identity. */
    void suspendForStandby() {
        enabled = false;
        queryGeneration++;
        if (closed) return;
        executor.execute(() -> {
            try {
                ThorGameContextController.pause(appContext);
            } catch (Throwable error) {
                recordDiagnostic("direct monitor pause failed type="
                        + error.getClass().getSimpleName());
            }
            IBinder service;
            synchronized (lock) { service = binder; }
            if (service == null || !service.isBinderAlive()) return;
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            try {
                data.writeInterfaceToken(ShizukuGameContextUserService.DESCRIPTOR);
                data.writeInt(1);
                service.transact(ShizukuGameContextUserService.TRANSACTION_SET_MONITOR_PAUSED,
                        data, reply, 0);
                reply.readException();
                recordDiagnostic("monitor paused for standby; identity retained");
            } catch (Throwable error) {
                recordDiagnostic("monitor pause failed type=" + error.getClass().getSimpleName());
            } finally {
                data.recycle();
                reply.recycle();
            }
        });
    }

    void refresh(ForegroundAppTracker.Snapshot foreground) {
        if (closed) return;
        if (!enabled) {
            publish(GameContextSnapshot.UNKNOWN);
            return;
        }
        String packageName = supportedForegroundPackage(foreground);
        if (!requestedPackage.equals(packageName)) {
            requestedPackage = packageName;
            queryGeneration++;
            if (!packageName.equals(GameContextTracker.latest().packageName)) {
                publish(GameContextSnapshot.UNKNOWN);
            }
        }
        if (packageName.isEmpty()) {
            releaseService();
            executor.execute(() -> ThorGameContextController.stop(appContext));
            publish(GameContextSnapshot.UNKNOWN);
            return;
        }
        submit(packageName);
    }

    private void submit(String packageName) {
        if (requestInFlight) return;
        requestInFlight = true;
        final int generation = queryGeneration;
        executor.execute(() -> {
            GameContextSnapshot result = GameContextSnapshot.UNKNOWN;
            try {
                if (isCurrentForeground(packageName, generation)) {
                    result = readPackage(packageName, generation);
                }
            } finally {
                GameContextSnapshot snapshot = result;
                AssistantMainHandler.post(() -> completeRefresh(packageName, generation, snapshot));
            }
        });
    }

    private void completeRefresh(String packageName, int generation, GameContextSnapshot snapshot) {
        requestInFlight = false;
        if (isCurrentForeground(packageName, generation)) {
            publish(snapshot);
        } else if (enabled && !closed && generation != queryGeneration
                && !requestedPackage.isEmpty()
                && scopeMatches(requestedPackage, ForegroundAppTracker.latest())) {
            submit(requestedPackage);
        }
    }

    void readForGuide(ForegroundAppTracker.Snapshot foreground,
            Consumer<GameContextSnapshot> callback) {
        String packageName = supportedForegroundPackage(foreground);
        if (!enabled || closed || packageName.isEmpty()) {
            callback.accept(GameContextSnapshot.UNKNOWN);
            return;
        }
        int generation = queryGeneration;
        executor.execute(() -> {
            GameContextSnapshot snapshot = isCurrentForeground(packageName, generation)
                    ? readPackage(packageName, generation) : GameContextSnapshot.UNKNOWN;
            AssistantMainHandler.post(() -> callback.accept(isCurrentForeground(packageName, generation)
                    ? snapshot : GameContextSnapshot.UNKNOWN));
        });
    }

    void readUpperForGuide(Consumer<GuideRead> callback) {
        if (!enabled || closed) {
            callback.accept(null);
            return;
        }
        int generation = queryGeneration;
        executor.execute(() -> {
            GuideRead result = readContext(generation, "upper display", this::queryUpperRemote);
            AssistantMainHandler.post(() -> callback.accept(isCurrent(generation) ? result : null));
        });
    }

    private boolean isCurrentForeground(String packageName, int generation) {
        return isCurrent(generation) && scopeMatches(packageName, ForegroundAppTracker.latest());
    }

    static boolean scopeMatches(String packageName, ForegroundAppTracker.Snapshot foreground) {
        return !packageName.isEmpty() && packageName.equals(supportedForegroundPackage(foreground));
    }

    private static String supportedForegroundPackage(ForegroundAppTracker.Snapshot foreground) {
        return foreground != null && foreground.isUpperOrUnknownDisplay()
                && isSupportedPackage(foreground.packageName) ? foreground.packageName : "";
    }

    private boolean isCurrent(int generation) {
        return enabled && !closed && generation == queryGeneration;
    }

    private GameContextSnapshot readPackage(String packageName, int generation) {
        GameContextSnapshot result = readContext(generation, packageName,
                service -> queryRemote(service, packageName));
        return result == null ? GameContextSnapshot.UNKNOWN : result;
    }

    private <Result> Result readContext(int generation, String subject, Function<IBinder, Result> query) {
        if (!isCurrent(generation)) return null;
        if (ThorDirectController.isThorDevice()) {
            if (!ThorDirectController.isReady(appContext)) {
                recordRoute("thor-direct-unavailable");
                return null;
            }
            Result direct = isCurrent(generation) ? query.apply(null) : null;
            recordRoute(direct == null ? "thor-direct-failed" : "thor-direct");
            return direct;
        }
        IBinder service = awaitService();
        if (service == null) {
            recordRoute("unavailable");
            recordDiagnostic("query unavailable " + subject);
            return null;
        }
        if (!isCurrent(generation)) return null;
        Result shell = query.apply(service);
        recordRoute(shell == null ? "shizuku-failed" : "shizuku");
        return shell;
    }

    private GameContextSnapshot queryRemote(IBinder service, String packageName) {
        Parcel data = Parcel.obtain();
        Parcel reply = null;
        try {
            if (service == null) {
                reply = ThorGameContextController.query(appContext, packageName);
            } else {
                reply = Parcel.obtain();
                data.writeInterfaceToken(ShizukuGameContextUserService.DESCRIPTOR);
                data.writeString(packageName);
                if (!service.transact(ShizukuGameContextUserService.TRANSACTION_QUERY_CONTEXT,
                        data, reply, 0)) throw new IllegalStateException("transaction rejected");
            }
            reply.readException();
            return readSnapshot(reply, packageName);
        } catch (Throwable error) {
            recordDiagnostic("query failed type=" + error.getClass().getSimpleName());
            if (service != null) invalidateBinder();
            return null;
        } finally {
            data.recycle();
            if (reply != null) reply.recycle();
        }
    }

    private GuideRead queryUpperRemote(IBinder service) {
        Parcel data = Parcel.obtain();
        Parcel reply = null;
        try {
            if (service == null) {
                reply = ThorGameContextController.queryUpper(appContext);
            } else {
                reply = Parcel.obtain();
                data.writeInterfaceToken(ShizukuGameContextUserService.DESCRIPTOR);
                if (!service.transact(ShizukuGameContextUserService.TRANSACTION_QUERY_UPPER_CONTEXT,
                        data, reply, 0)) throw new IllegalStateException("upper transaction rejected");
            }
            reply.readException();
            String packageName = reply.readString();
            if (packageName == null || packageName.isEmpty()) {
                return new GuideRead(null, GameContextSnapshot.UNKNOWN);
            }
            UpperGameActivity upper = new UpperGameActivity(packageName,
                    reply.readString(), reply.readString(), reply.readLong());
            reply.readException();
            return new GuideRead(upper, readSnapshot(reply, packageName));
        } catch (Throwable error) {
            recordDiagnostic("upper query failed type=" + error.getClass().getSimpleName());
            if (service != null) invalidateBinder();
            return null;
        } finally {
            data.recycle();
            if (reply != null) reply.recycle();
        }
    }

    private static GameContextSnapshot readSnapshot(Parcel reply, String packageName) {
        String resolvedPackage = reply.readString();
        int activityState = reply.readInt();
        int pid = reply.readInt();
        String identityValue = reply.readString();
        String identityLabel = reply.readString();
        long observedAt = reply.readLong();
        String platformValue = reply.readString();
        String platformLabel = reply.readString();
        boolean platformAffectsContentIdentity = reply.readInt() != 0;
        GameContextSnapshot snapshot;
        if (!packageName.equals(resolvedPackage)) {
            snapshot = GameContextSnapshot.UNKNOWN;
        } else if (AetherSx2GameContext.PACKAGE_NAME.equals(packageName)) {
            if (activityState == AetherSx2GameContext.ACTIVITY_MAIN) {
                snapshot = GameContextSnapshot.none(packageName, pid,
                        AetherSx2GameContext.DETECTOR_ID);
            } else if (activityState == AetherSx2GameContext.ACTIVITY_EMULATION) {
                snapshot = AetherSx2GameContext.snapshot(pid,
                        identityValue == null ? "" : identityValue, observedAt);
            } else {
                snapshot = GameContextSnapshot.UNKNOWN;
            }
        } else if (GameNativeGameContext.supportsPackage(packageName)) {
            snapshot = GameNativeGameContext.snapshot(activityState, pid,
                    identityValue == null ? "" : identityValue,
                    identityLabel == null ? "" : identityLabel, observedAt);
        } else if (RetroArchGameContext.supportsPackage(packageName)) {
            RetroArchGameContext.LaunchRecord record =
                    new RetroArchGameContext.LaunchRecord(
                            identityValue == null ? "" : identityValue,
                            identityLabel == null ? "" : identityLabel,
                            platformValue == null ? "" : platformValue,
                            platformLabel == null ? "" : platformLabel,
                            platformAffectsContentIdentity,
                            observedAt);
            snapshot = RetroArchGameContext.snapshot(packageName, pid, record);
        } else if (PpssppGameContext.supportsPackage(packageName)) {
            snapshot = PpssppGameContext.snapshot(packageName, pid,
                    identityValue == null ? "" : identityValue, observedAt);
        } else if (EdenGameContext.supportsPackage(packageName)) {
            if (activityState == EdenGameContext.ACTIVITY_MAIN) {
                snapshot = GameContextSnapshot.none(packageName, pid,
                        EdenGameContext.DETECTOR_ID);
            } else if (activityState == EdenGameContext.ACTIVITY_EMULATION) {
                snapshot = EdenGameContext.snapshot(packageName, pid,
                        identityValue == null ? "" : identityValue,
                        identityLabel == null ? "" : identityLabel, observedAt);
            } else {
                snapshot = GameContextSnapshot.UNKNOWN;
            }
        } else {
            snapshot = GameContextSnapshot.UNKNOWN;
        }
        return snapshot;
    }

    private IBinder awaitService() {
        if (!isAuthorized()) {
            recordDiagnostic("authorization unavailable");
            return null;
        }
        CountDownLatch latch;
        synchronized (lock) {
            if (closed) return null;
            if (binder != null && binder.isBinderAlive()) return binder;
            if (!boundRequested) {
                serviceArgs = new Shizuku.UserServiceArgs(new ComponentName(
                        appContext.getPackageName(),
                        ShizukuGameContextUserService.class.getName()))
                        .daemon(false)
                        .debuggable(BuildConfig.DEBUG)
                        .processNameSuffix(SERVICE_PROCESS_SUFFIX)
                        .tag(SERVICE_TAG)
                        .version(SERVICE_VERSION);
                bindLatch = new CountDownLatch(1);
                boundRequested = true;
                try {
                    recordDiagnostic("service bind requested");
                    Shizuku.bindUserService(serviceArgs, connection);
                } catch (Throwable error) {
                    recordDiagnostic("service bind failed type="
                            + error.getClass().getSimpleName());
                    boundRequested = false;
                    bindLatch = null;
                    return null;
                }
            }
            latch = bindLatch;
        }
        try {
            if (latch != null) latch.await(BIND_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
        synchronized (lock) {
            if (binder != null && binder.isBinderAlive()) return binder;
            binder = null;
            boundRequested = false;
            bindLatch = null;
            recordDiagnostic("service bind timeout");
            return null;
        }
    }

    private boolean isAuthorized() {
        try {
            return Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static boolean isSupportedPackage(String packageName) {
        return AetherSx2GameContext.PACKAGE_NAME.equals(packageName)
                || GameNativeGameContext.supportsPackage(packageName)
                || RetroArchGameContext.supportsPackage(packageName)
                || PpssppGameContext.supportsPackage(packageName)
                || EdenGameContext.supportsPackage(packageName);
    }

    private void invalidateBinder() {
        synchronized (lock) {
            binder = null;
            boundRequested = false;
            if (bindLatch != null) bindLatch.countDown();
            bindLatch = null;
        }
    }

    private void releaseService() {
        Shizuku.UserServiceArgs args;
        boolean unbind;
        synchronized (lock) {
            args = serviceArgs;
            unbind = boundRequested;
            serviceArgs = null;
            binder = null;
            boundRequested = false;
            if (bindLatch != null) bindLatch.countDown();
            bindLatch = null;
        }
        if (args != null && unbind) {
            try {
                Shizuku.unbindUserService(args, connection, true);
                recordDiagnostic("service released");
            } catch (Throwable ignored) {
            }
        }
    }

    private void publish(GameContextSnapshot snapshot) {
        if (!GameContextTracker.publish(snapshot)) return;
        recordDiagnostic("snapshot state=" + snapshot.state
                + " package=" + snapshot.packageName
                + " pid=" + snapshot.pid
                + " detector=" + snapshot.detectorId
                + " kind=" + snapshot.kind
                + " platform=" + snapshot.hasPlatformIdentity());
        if (listener != null) {
            AssistantMainHandler.post(() -> listener.onGameContextChanged(
                    GameContextTracker.latest()));
        }
    }

    @Override
    public void close() {
        synchronized (lock) {
            if (closed) return;
            closed = true;
        }
        executor.execute(() -> ThorGameContextController.stop(appContext));
        executor.shutdown();
        releaseService();
        GameContextTracker.clear();
    }

    private void recordDiagnostic(String message) {
        synchronized (lock) {
            if (message.equals(lastDiagnostic)) return;
            lastDiagnostic = message;
        }
        HeimdallStabilityDiagnostics.recordGameContextDiagnostic(appContext, message);
    }

    private void recordRoute(String route) {
        synchronized (lock) {
            if (route.equals(reportedRoute)) return;
            reportedRoute = route;
        }
        recordDiagnostic("route=" + route);
    }
}

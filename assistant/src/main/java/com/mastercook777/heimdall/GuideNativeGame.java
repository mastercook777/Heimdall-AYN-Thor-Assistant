package com.mastercook777.heimdall;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.view.Display;

/** Package-based Guide context for standalone Android games. */
final class GuideNativeGame {
    final String title;
    final boolean confirmed;

    private GuideNativeGame(String title, boolean confirmed) {
        this.title = title;
        this.confirmed = confirmed;
    }

    static GuideNativeGame detect(Context context, ForegroundAppTracker.Snapshot foreground,
            GameProfile profile) {
        if (foreground == null || foreground.displayId != Display.DEFAULT_DISPLAY) return null;
        String pkg = foreground.packageName;
        if (pkg.isEmpty() || AetherSx2GameContext.PACKAGE_NAME.equals(pkg)
                || EdenGameContext.supportsPackage(pkg) || GameNativeGameContext.supportsPackage(pkg)
                || PpssppGameContext.supportsPackage(pkg) || RetroArchGameContext.supportsPackage(pkg)) {
            return null;
        }
        if (profile != null && pkg.equals(profile.packageHint)
                && profile.safeGameContextBinding().isPlatformBinding()) return null;

        PackageManager packages = context.getPackageManager();
        try {
            ApplicationInfo info = packages.getApplicationInfo(pkg, 0);
            boolean bound = profile != null && pkg.equals(profile.packageHint);
            boolean declaredGame = isGame(info);
            if (!bound && !declaredGame && info.category != ApplicationInfo.CATEGORY_UNDEFINED) {
                return null;
            }
            CharSequence label = packages.getApplicationLabel(info);
            String title = label == null ? "" : GuideAskSearch.bounded(label.toString(), 100);
            if (title.isEmpty() || title.equals(pkg)) return null;
            return new GuideNativeGame(title, declaredGame || bound);
        } catch (PackageManager.NameNotFoundException ignored) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static boolean isGame(ApplicationInfo info) {
        return info.category == ApplicationInfo.CATEGORY_GAME
                || (info.flags & ApplicationInfo.FLAG_IS_GAME) != 0;
    }
}

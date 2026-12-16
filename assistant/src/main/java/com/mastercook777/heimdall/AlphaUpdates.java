package com.mastercook777.heimdall;

import android.content.Context;
import android.os.SystemClock;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

final class AlphaUpdates {
    static final String PACKAGE = "com.mastercook777.heimdall";
    private static final String MANIFEST = "updates/alpha.json";
    private static final long REFRESH_MS = 6 * 60 * 60 * 1000L;
    private static final Object LOCK = new Object();
    private static long lastAttempt = -REFRESH_MS;
    private static Release latest;

    interface Callback {
        void complete(Release release);
    }

    static final class Release {
        final int versionCode;
        final String versionName;
        final long size;
        final String sha256;
        final Map<String, String> notes;

        Release(int versionCode, String versionName, long size, String sha256, Map<String, String> notes) {
            this.versionCode = versionCode;
            this.versionName = versionName;
            this.size = size;
            this.sha256 = sha256;
            this.notes = Collections.unmodifiableMap(notes);
        }

        boolean newerThan(int installedVersionCode) {
            return versionCode > installedVersionCode;
        }

        String notesFor(Locale locale) {
            return notes.getOrDefault(LanguagePack.canonicalTag(locale), notes.get("en"));
        }

        String cnbUrl() {
            return OnlineDelivery.CNB_REPOSITORY + "/-/releases/download/" + assetPath();
        }

        String githubUrl() {
            return OnlineDelivery.GITHUB_REPOSITORY + "/releases/download/" + assetPath();
        }

        private String assetPath() {
            return "v" + versionName + "/heimdall-v" + versionName + ".apk";
        }
    }

    private AlphaUpdates() {}

    static boolean enabled(Context context) {
        return !BuildConfig.DEBUG && PACKAGE.equals(context.getPackageName());
    }

    static void check(Context context, boolean force, Callback callback) {
        if (!enabled(context)) return;
        OnlineDelivery.execute(() -> {
            Release result;
            synchronized (LOCK) {
                long now = SystemClock.elapsedRealtime();
                if (force || now - lastAttempt >= REFRESH_MS) {
                    lastAttempt = now;
                    try {
                        latest = OnlineDelivery.read(MANIFEST, 128 * 1024, AlphaUpdates::parse);
                    } catch (IOException e) {
                        latest = null;
                    }
                }
                result = latest;
            }
            if (callback != null) OnlineDelivery.post(() -> callback.complete(result));
        });
    }

    static Release parse(byte[] bytes) throws JSONException {
        JSONObject root = new JSONObject(OnlineDelivery.utf8(bytes));
        if (root.getInt("schema") != 1 || !"alpha".equals(root.getString("channel"))
                || !PACKAGE.equals(root.getString("packageName"))) {
            throw new JSONException("Unsupported Alpha manifest");
        }
        int code = root.getInt("versionCode");
        String name = root.getString("versionName");
        long size = root.getLong("size");
        String hash = root.getString("sha256");
        if (code < 1 || name.length() > 48 || !name.matches("[0-9]+\\.[0-9]+\\.[0-9]+-alpha\\.[1-9][0-9]*")
                || size < 1 || size > 512L * 1024 * 1024 || !hash.matches("[a-f0-9]{64}")) {
            throw new JSONException("Invalid Alpha version or APK integrity");
        }
        JSONObject translations = root.getJSONObject("notes");
        if (translations.length() > 32 || !translations.has("en")) {
            throw new JSONException("Invalid Alpha release notes");
        }
        Map<String, String> notes = new HashMap<>();
        for (Iterator<String> keys = translations.keys(); keys.hasNext(); ) {
            String language = keys.next();
            Object value = translations.get(language);
            if (!(value instanceof String) || ((String) value).trim().isEmpty()
                    || ((String) value).length() > 2500) {
                throw new JSONException("Invalid Alpha release note");
            }
            notes.put(language, (String) value);
        }
        return new Release(code, name, size, hash, notes);
    }
}

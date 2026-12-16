package com.mastercook777.heimdall;

import android.content.Context;
import android.content.res.Resources;
import android.os.LocaleList;
import android.util.AtomicFile;

import org.json.JSONException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class LanguagePacks {
    private static final String CATALOG = "languages/catalog.json";
    private static final Object STORAGE_LOCK = new Object();
    private static volatile LanguagePack active;
    private static String activeTag;

    interface CatalogCallback {
        void complete(List<LanguagePack.Entry> entries, boolean online);
    }

    interface InstallCallback {
        void complete(boolean installed);
    }

    private LanguagePacks() {}

    static void initialize(Context context) {
        String tag = configuredTag(context);
        activate(context, tag);
        Context app = context.getApplicationContext();
        OnlineDelivery.execute(() -> {
            try {
                for (LanguagePack.Entry entry : fetchCatalog()) {
                    if (entry.tag.equals(tag)) {
                        install(app, entry);
                        return;
                    }
                }
            } catch (IOException ignored) {
                // The UI continues to use the last verified pack or APK resources.
            }
        });
    }

    static void select(Context context, String overrideTag) {
        LocaleList system = Resources.getSystem().getConfiguration().getLocales();
        String tag = overrideTag.isEmpty()
                ? LanguagePack.canonicalTag(system.isEmpty() ? Locale.ENGLISH : system.get(0))
                : overrideTag;
        activate(context, tag);
    }

    static void syncActiveLocale(Context context) {
        String tag = configuredTag(context);
        if (!tag.equals(activeTag)) activate(context, tag);
    }

    private static void activate(Context context, String tag) {
        active = readInstalled(context, tag);
        activeTag = tag;
    }

    static LanguagePack current(Context context) {
        LanguagePack pack = active;
        return pack != null && pack.tag.equals(configuredTag(context)) ? pack : null;
    }

    private static String configuredTag(Context context) {
        LocaleList locales = context.getResources().getConfiguration().getLocales();
        return LanguagePack.canonicalTag(locales.isEmpty() ? Locale.ENGLISH : locales.get(0));
    }

    static void browse(Context context, CatalogCallback callback) {
        Context app = context.getApplicationContext();
        OnlineDelivery.execute(() -> {
            List<LanguagePack.Entry> entries;
            boolean online = false;
            try {
                entries = fetchCatalog();
                online = true;
            } catch (IOException e) {
                entries = installedEntries(app);
            }
            List<LanguagePack.Entry> result = entries;
            boolean current = online;
            OnlineDelivery.post(() -> callback.complete(result, current));
        });
    }

    static void download(Context context, LanguagePack.Entry entry, InstallCallback callback) {
        Context app = context.getApplicationContext();
        OnlineDelivery.execute(() -> {
            boolean installed;
            try {
                install(app, entry);
                installed = true;
            } catch (IOException e) {
                installed = false;
            }
            boolean success = installed;
            OnlineDelivery.post(() -> callback.complete(success));
        });
    }

    private static List<LanguagePack.Entry> fetchCatalog() throws IOException {
        return OnlineDelivery.read(CATALOG, LanguagePack.MAX_CATALOG_BYTES,
                bytes -> LanguagePack.parseCatalog(bytes, BuildConfig.VERSION_CODE));
    }

    private static void install(Context context, LanguagePack.Entry entry) throws IOException {
        LanguagePack stored = readInstalled(context, entry.tag);
        if (stored != null && stored.revision >= entry.revision) return;
        byte[] bytes = OnlineDelivery.read(entry.path(), LanguagePack.MAX_BYTES, candidate -> {
            if (candidate.length != entry.size || !OnlineDelivery.sha256(candidate).equals(entry.sha256)) {
                throw new IOException("Language pack integrity mismatch");
            }
            LanguagePack parsed = LanguagePack.parse(candidate, BuildConfig.VERSION_CODE);
            if (!parsed.tag.equals(entry.tag) || parsed.revision != entry.revision
                    || !parsed.label.equals(entry.label)) {
                throw new IOException("Language pack identity mismatch");
            }
            return candidate;
        });
        synchronized (STORAGE_LOCK) {
            stored = readInstalled(context, entry.tag);
            if (stored != null && stored.revision >= entry.revision) return;
            File folder = directory(context);
            if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("Cache unavailable");
            AtomicFile file = new AtomicFile(new File(folder, entry.tag + ".json"));
            FileOutputStream out = null;
            try {
                out = file.startWrite();
                out.write(bytes);
                file.finishWrite(out);
            } catch (IOException e) {
                file.failWrite(out);
                throw e;
            }
            LanguagePack verified = readInstalled(context, entry.tag);
            if (verified == null || verified.revision != entry.revision) {
                throw new IOException("Could not commit language pack");
            }
        }
    }

    private static File directory(Context context) {
        return new File(context.getNoBackupFilesDir(), "language_packs_v1");
    }

    private static LanguagePack readInstalled(Context context, String tag) {
        if (!tag.matches("[A-Za-z0-9-]{1,40}")) return null;
        synchronized (STORAGE_LOCK) {
            File source = new File(directory(context), tag + ".json");
            if (!source.isFile() || source.length() > LanguagePack.MAX_BYTES) return null;
            try {
                LanguagePack pack = LanguagePack.parse(new AtomicFile(source).readFully(),
                        BuildConfig.VERSION_CODE);
                return pack.tag.equals(tag) ? pack : null;
            } catch (IOException | JSONException e) {
                return null;
            }
        }
    }

    private static List<LanguagePack.Entry> installedEntries(Context context) {
        File[] files = directory(context).listFiles((dir, name) -> name.endsWith(".json"));
        List<LanguagePack.Entry> entries = new ArrayList<>();
        if (files != null) {
            for (File file : files) {
                String name = file.getName();
                LanguagePack pack = readInstalled(context, name.substring(0, name.length() - 5));
                if (pack != null) entries.add(new LanguagePack.Entry(pack.tag, pack.label,
                        pack.revision, 0, ""));
            }
        }
        return entries;
    }
}

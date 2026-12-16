package com.mastercook777.heimdall;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

final class GuideAskArchive {
    private static final String DIAGNOSTICS_FILE = "guide-ask-diagnostics.json";
    private static final String SAVED_FILE = "guide-ask-history.json";
    private static final int MAX_RECORDS = 50;
    private static final ExecutorService DISK = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "HeimdallGuideArchive");
        thread.setDaemon(true);
        return thread;
    });

    private GuideAskArchive() {}

    static void record(Context context, JSONObject entry) {
        enqueue(context, DIAGNOSTICS_FILE, entry, null);
    }

    static void save(Context context, long time, String game, String question, String answer,
            List<GuideAskSearch.Source> sources, Consumer<Boolean> completed) {
        JSONObject entry = new JSONObject();
        put(entry, "time", time);
        put(entry, "game", GuideAskSearch.bounded(game, 100));
        put(entry, "question", GuideAskSearch.bounded(question, 350));
        put(entry, "answer", GuideAskSearch.bounded(answer, 900));
        JSONArray references = new JSONArray();
        for (GuideAskSearch.Source source : sources) {
            if (references.length() >= 6) break;
            JSONObject reference = new JSONObject();
            put(reference, "title", GuideAskSearch.bounded(source.title, 140));
            String url = GuideAskWebSources.profileUrl(source.url);
            if (url != null) put(reference, "url", url);
            references.put(reference);
        }
        put(entry, "sources", references);
        enqueue(context, SAVED_FILE, entry, completed);
    }

    static void readSaved(Context context, Consumer<JSONArray> completed) {
        Context app = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        DISK.execute(() -> {
            JSONArray rows;
            try {
                rows = read(file(app, SAVED_FILE));
            } catch (IOException | JSONException failure) {
                rows = null;
            }
            JSONArray result = rows;
            main.post(() -> completed.accept(result));
        });
    }

    static void deleteSaved(Context context, JSONObject selected, Consumer<JSONArray> completed) {
        Context app = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        String match = selected.toString();
        DISK.execute(() -> {
            JSONArray result;
            try {
                AtomicFile archive = file(app, SAVED_FILE);
                JSONArray rows = read(archive);
                if (removeSavedRow(rows, match)) write(archive, rows);
                result = rows;
            } catch (IOException | JSONException failure) {
                Log.w("HeimdallGuideArchive", "Delete failed: " + failure.getClass().getSimpleName());
                result = null;
            }
            JSONArray updated = result;
            main.post(() -> completed.accept(updated));
        });
    }

    // Compare the original row so a newly inserted entry cannot shift the deletion target.
    static boolean removeSavedRow(JSONArray rows, String match) {
        for (int index = 0; index < rows.length(); index++) {
            JSONObject row = rows.optJSONObject(index);
            if (row != null && match.equals(row.toString())) {
                rows.remove(index);
                return true;
            }
        }
        return false;
    }

    private static void enqueue(Context context, String name, JSONObject entry,
            Consumer<Boolean> completed) {
        Context app = context.getApplicationContext();
        DISK.execute(() -> {
            boolean saved = false;
            try {
                AtomicFile file = file(app, name);
                JSONArray old = read(file);
                JSONArray rows = new JSONArray().put(entry);
                for (int i = 0; i < old.length() && rows.length() < MAX_RECORDS; i++) {
                    JSONObject row = old.optJSONObject(i);
                    if (row != null) rows.put(row);
                }
                write(file, rows);
                saved = true;
            } catch (IOException | JSONException failure) {
                Log.w("HeimdallGuideArchive", "Write failed: " + failure.getClass().getSimpleName());
            }
            if (completed != null) {
                boolean result = saved;
                new Handler(Looper.getMainLooper()).post(() -> completed.accept(result));
            }
        });
    }

    private static AtomicFile file(Context context, String name) {
        return new AtomicFile(new File(context.getNoBackupFilesDir(), name));
    }

    private static JSONArray read(AtomicFile file) throws IOException, JSONException {
        try {
            return new JSONArray(new String(file.readFully(), StandardCharsets.UTF_8));
        } catch (FileNotFoundException absent) {
            return new JSONArray();
        }
    }

    private static void write(AtomicFile file, JSONArray rows) throws IOException {
        FileOutputStream output = file.startWrite();
        try {
            output.write(rows.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(output);
        } catch (IOException failure) {
            file.failWrite(output);
            throw failure;
        }
    }

    static void put(JSONObject item, String key, Object value) {
        try {
            item.put(key, value);
        } catch (JSONException failure) {
            throw new IllegalArgumentException(key, failure);
        }
    }
}

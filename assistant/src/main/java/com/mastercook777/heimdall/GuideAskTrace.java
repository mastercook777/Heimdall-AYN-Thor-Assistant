package com.mastercook777.heimdall;

import android.content.Context;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

final class GuideAskTrace {
    final long startedAt = System.currentTimeMillis();
    private final Context app;
    private final long started = System.nanoTime();
    private final JSONObject fields = new JSONObject();
    private final JSONObject counts = new JSONObject();
    private final JSONObject elapsed = new JSONObject();
    private boolean finished;

    GuideAskTrace(Context context, String requestKind) {
        app = context.getApplicationContext();
        GuideAskArchive.put(fields, "time", startedAt);
        GuideAskArchive.put(fields, "request", requestKind);
    }

    synchronized void field(String key, String value) {
        if (!finished) GuideAskArchive.put(fields, key, value);
    }

    synchronized void mark(String stage) {
        if (!finished) GuideAskArchive.put(elapsed, stage,
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
    }

    synchronized void add(String key, int amount) {
        if (!finished) GuideAskArchive.put(counts, key, counts.optInt(key) + amount);
    }

    synchronized void duration(String key, long startNanos) {
        if (finished) return;
        String name = key + "_ms";
        GuideAskArchive.put(counts, name, counts.optLong(name)
                + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
    }

    synchronized String unanswered() {
        if (counts.optInt("source_rejected") > 0 || counts.optInt("shape_rejected") > 0
                || counts.optInt("language_rejected") > 0) return "validation_rejected";
        if (counts.optInt("model_abstained") > 0) return "model_abstained";
        if (counts.optInt("pages_read") > 0) return "no_matching_passage";
        if (counts.optInt("pages_unavailable") > 0) return "pages_unavailable";
        return "no_search_hits";
    }

    synchronized void finish(String result) {
        if (finished) return;
        mark("finished");
        finished = true;
        GuideAskArchive.put(fields, "result", result);
        GuideAskArchive.put(fields, "counts", counts);
        GuideAskArchive.put(fields, "elapsed_ms", elapsed);
        GuideAskArchive.record(app, fields);
    }
}

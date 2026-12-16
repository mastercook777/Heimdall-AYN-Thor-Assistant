package com.mastercook777.heimdall;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Reads a local suggestion for a Guide request, independently of the ROM monitor. */
final class GuideRetroArchHistory {
    private static final int LIMIT = 256 * 1024;
    private static final ExecutorService READER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "HeimdallGuideHistory");
        thread.setDaemon(true);
        return thread;
    });

    private GuideRetroArchHistory() {}

    static void read(String packageName, Consumer<String> callback) {
        if (!RetroArchGameContext.supportsPackage(packageName)) {
            callback.accept("");
            return;
        }
        READER.execute(() -> callback.accept(lastTitle(packageName)));
    }

    private static String lastTitle(String packageName) {
        RetroArchGameContext.LaunchRecord newest = null;
        for (String path : RetroArchGameContext.historyPathsForPackage(packageName)) {
            if (!path.startsWith("/storage/emulated/0/RetroArch/playlists/")) continue;
            File file = new File(path);
            long modified = file.lastModified();
            if (modified <= 0L || file.length() > LIMIT
                    || (newest != null && newest.observedAt >= modified)) continue;
            RetroArchGameContext.LaunchRecord record =
                    RetroArchGameContext.parseHistory(readBounded(file), modified);
            if (record != null && record.isValid() && file.lastModified() == modified) {
                newest = record;
            }
        }
        return newest == null ? "" : GuideAskSearch.bounded(newest.contentLabel, 100);
    }

    private static String readBounded(File file) {
        try (FileInputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            for (int count; (count = input.read(buffer)) != -1;) {
                if (output.size() + count > LIMIT) return "";
                output.write(buffer, 0, count);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException | SecurityException unavailable) {
            return "";
        }
    }
}

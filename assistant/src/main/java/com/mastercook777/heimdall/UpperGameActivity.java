package com.mastercook777.heimdall;

import android.view.Display;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only evidence of the resumed Activity on the upper display. */
final class UpperGameActivity {
    private static final Pattern DISPLAY = Pattern.compile("^Display #([0-9]+)\\b.*:$");
    private static final Pattern RESUMED = Pattern.compile(
            "^\\s*(?:topResumedActivity=|mResumedActivity:|Resumed:)\\s*ActivityRecord\\{"
            + "([0-9a-f]+) u[0-9]+ ([A-Za-z0-9_.]+)/([A-Za-z0-9_.$]+)(?:\\s|\\})");

    final ForegroundAppTracker.Snapshot foreground;
    final String recordId;

    UpperGameActivity(String packageName, String className, String recordId, long observedAt) {
        foreground = new ForegroundAppTracker.Snapshot(
                packageName, className, "", Display.DEFAULT_DISPLAY, observedAt);
        this.recordId = recordId;
    }

    static UpperGameActivity read() {
        Process process = null;
        try {
            long startedAt = System.currentTimeMillis();
            process = new ProcessBuilder("dumpsys", "-t", "2", "activity", "activities")
                    .redirectErrorStream(true).start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    process.getInputStream(), StandardCharsets.UTF_8))) {
                return parse(reader, startedAt);
            }
        } catch (IOException | RuntimeException unavailable) {
            return null;
        } finally {
            if (process != null) process.destroy();
        }
    }

    static UpperGameActivity parse(BufferedReader reader, long observedAt) throws IOException {
        boolean upper = false;
        UpperGameActivity result = null;
        String line;
        while ((line = reader.readLine()) != null) {
            Matcher display = DISPLAY.matcher(line);
            if (display.matches()) {
                if (upper) break;
                upper = "0".equals(display.group(1));
            }
            if (!upper) continue;
            Matcher resumed = RESUMED.matcher(line);
            if (!resumed.find()) continue;
            String packageName = resumed.group(2);
            String className = resumed.group(3);
            if (className.startsWith(".")) className = packageName + className;
            UpperGameActivity candidate = new UpperGameActivity(
                    packageName, className, resumed.group(1), observedAt);
            if (result != null && !result.sameRecord(candidate)) return null;
            result = candidate;
        }
        return result;
    }

    boolean sameRecord(UpperGameActivity other) {
        return other != null && recordId.equals(other.recordId)
                && foreground.packageName.equals(other.foreground.packageName)
                && foreground.className.equals(other.foreground.className);
    }

    String forDetector() {
        return "topResumedActivity=" + foreground.packageName + "/" + foreground.className;
    }
}

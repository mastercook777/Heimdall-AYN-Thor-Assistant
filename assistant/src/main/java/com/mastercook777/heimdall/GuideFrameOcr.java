package com.mastercook777.heimdall;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.SystemClock;

import com.google.mlkit.vision.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.function.Consumer;

final class GuideFrameOcr {
    private static final long PASS_BUDGET_MS = 1100;
    private static final String LATIN = TranslationConfig.SCRIPT_LATIN;
    private static final String CHINESE = TranslationConfig.SCRIPT_CHINESE;
    private static final String JAPANESE = TranslationConfig.SCRIPT_JAPANESE;
    private static final String KOREAN = TranslationConfig.SCRIPT_KOREAN;
    private final TranslationOcrEngine engine = new TranslationOcrEngine();
    private String lastScript = "";
    private boolean closed;
    private boolean running;

    private static final class Line {
        final String text;
        final Rect bounds;
        final float score;

        Line(String text, Rect bounds, float score) {
            this.text = text;
            this.bounds = bounds;
            this.score = score;
        }
    }

    void read(Bitmap frame, Locale locale, Consumer<String> callback) {
        if (closed || running) {
            frame.recycle();
            return;
        }
        running = true;
        LinkedHashSet<String> order = new LinkedHashSet<>();
        if (!lastScript.isEmpty()) order.add(lastScript);
        switch (locale.getLanguage()) {
            case "zh": order.add(CHINESE); break;
            case "ja": order.add(JAPANESE); break;
            case "ko": order.add(KOREAN); break;
            default: order.add(LATIN);
        }
        order.addAll(Arrays.asList(LATIN, CHINESE, JAPANESE, KOREAN));
        pass(frame, new ArrayList<>(order), 0, SystemClock.uptimeMillis() + PASS_BUDGET_MS,
                new ArrayList<>(), callback);
    }

    private void pass(Bitmap frame, ArrayList<String> order, int index, long deadline,
            ArrayList<Line> lines, Consumer<String> callback) {
        if (closed || index == order.size() || (index > 0
                && SystemClock.uptimeMillis() >= deadline)) {
            finish(frame, lines, callback);
            return;
        }
        String script = order.get(index);
        try {
            engine.recognizeFrame(frame, script).addOnCompleteListener(task -> {
                if (closed) {
                    finish(frame, lines, callback);
                    return;
                }
                int reliable = task.isSuccessful() ? collect(task.getResult(), script, lines) : 0;
                if (reliable >= 14) {
                    lastScript = script;
                    finish(frame, lines, callback);
                } else {
                    pass(frame, order, index + 1, deadline, lines, callback);
                }
            });
        } catch (RuntimeException failure) {
            pass(frame, order, index + 1, deadline, lines, callback);
        }
    }

    private int collect(Text result, String script, ArrayList<Line> lines) {
        if (result == null) return 0;
        int reliable = 0;
        for (Text.TextBlock block : result.getTextBlocks()) {
            for (Text.Line row : block.getLines()) {
                String text = row.getText().trim();
                if (text.length() < 2 || row.getBoundingBox() == null) continue;
                int letters = (int) text.codePoints().filter(Character::isLetter).count();
                float confidence = row.getConfidence();
                if (letters < 2 || confidence < 0.37f) continue;
                String language = row.getRecognizedLanguage();
                boolean specific = scriptMatches(text, script, language);
                float score = confidence + (specific ? 0.17f : 0f);
                if (specific && confidence >= 0.77f) reliable += letters;
                Line candidate = new Line(text, row.getBoundingBox(), score);
                merge(lines, candidate);
            }
        }
        return reliable;
    }

    private static boolean scriptMatches(String text, String script, String language) {
        return text.codePoints().anyMatch(cp -> {
            Character.UnicodeScript unicode = Character.UnicodeScript.of(cp);
            if (LATIN.equals(script)) return unicode == Character.UnicodeScript.LATIN
                    && language != null && !"und".equals(language);
            if (KOREAN.equals(script)) return unicode == Character.UnicodeScript.HANGUL;
            if (JAPANESE.equals(script)) return unicode == Character.UnicodeScript.HIRAGANA
                    || unicode == Character.UnicodeScript.KATAKANA;
            return unicode == Character.UnicodeScript.HAN && language != null
                    && language.startsWith("zh");
        });
    }

    private static void merge(ArrayList<Line> lines, Line candidate) {
        for (int i = 0; i < lines.size(); i++) {
            Line existing = lines.get(i);
            Rect intersection = new Rect(existing.bounds);
            if (!intersection.intersect(candidate.bounds)) continue;
            int area = intersection.width() * intersection.height();
            int smaller = Math.min(existing.bounds.width() * existing.bounds.height(),
                    candidate.bounds.width() * candidate.bounds.height());
            if (area * 2 < smaller) continue;
            if (candidate.score > existing.score) lines.set(i, candidate);
            return;
        }
        if (lines.size() < 32) lines.add(candidate);
    }

    private void finish(Bitmap frame, ArrayList<Line> lines, Consumer<String> callback) {
        frame.recycle();
        running = false;
        if (closed) {
            engine.close();
            return;
        }
        lines.sort(Comparator.comparingInt((Line line) -> line.bounds.top)
                .thenComparingInt(line -> line.bounds.left));
        LinkedHashSet<String> words = new LinkedHashSet<>();
        for (Line line : lines) words.add(line.text);
        callback.accept(String.join(" ", words));
    }

    void close() {
        closed = true;
        if (!running) engine.close();
    }
}

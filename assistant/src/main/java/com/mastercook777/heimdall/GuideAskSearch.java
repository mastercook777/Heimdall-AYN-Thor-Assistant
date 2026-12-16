package com.mastercook777.heimdall;

import android.content.Context;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class GuideAskSearch {
    private static final int PRIMARY_WEIGHT = 4;
    private static final int MAX_SOURCES = 4;
    private static final int PASSAGE_LENGTH = 440;
    private static final int PASSAGE_OVERLAP = 120;
    private static final int PASSAGE_CONTEXT_BEFORE = 100;
    private static final int PASSAGE_CONTEXT_AFTER = 420;
    private static final Pattern LATIN = Pattern.compile("[a-z0-9]{2,}");
    private static final Pattern SEPARATOR = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern ASIAN = Pattern.compile(
            "[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}]+");
    private static final Pattern DOUBLE_JUMP = Pattern.compile(
            "(?:(?:[\u4e8c\u4e24\u5169]|(?<![0-9])2)\\s*[\u6bb5\u8fde\u9023]"
            + "|[\u53cc\u96d9]\\s*(?:[\u6bb5\u91cd]\\s*)?)\\s*\u8df3(?:[\u8dc3\u8e8d])?");
    private static final Pattern ALTERNATIVE_ROUTE = Pattern.compile(
            "\\b(?:speed[ -]?run(?:ning|s)?|sequence[ -]+break(?:ing|s)?|"
            + "out[ -]+of[ -]+bounds|glitch[ -]+(?:route|skip)|tas|rta)\\b"
            + "|\u901f\u901a|\u901f\u901a\u95dc|\u6781\u9650\u901a\u5173"
            + "|\u6975\u9650\u901a\u95dc|\u908a\u754c\u5916|\u90aa\u9053"
            + "|\u8df3\u5173|\u8df3\u95dc|\u30bf\u30a4\u30e0\u30a2\u30bf\u30c3\u30af");
    private static final Pattern QUESTION_FILLER = Pattern.compile(
            "what|where|when|which|how|does|the|this|that|can|could|should|would|next|"
            + "quest|game|do|is|it|to|at|on|in|go|my|me|of|an|you|up|"
            + "get|obtain|find|help|for|from|with|about|please|step|then|guide|walkthrough|"
            + "chapter|episode|case|scene|dialogue|character|menu|screen|press|button");
    private static final Pattern ASIAN_FILLER = Pattern.compile(
            "在哪里|在哪裡|下一步|這個|这个|那個|那个|怎麼|怎么|怎麽|如何|任務|任务|攻略|"
            + "怎樣|怎样|請問|请问|請|请|哪裡|哪里|在哪|怎麼辦|怎么办|獲得|获得|取得|"
            + "完成|道具|這裡|这里|怎麼去|怎么去|哪里去|哪裡去|去哪");

    static final class Source {
        final GuideEntry guide;
        final String title;
        final String excerpt;
        final String fingerprint;
        final int anchor;
        final String url;
        final int primaryHits;
        final int score;

        Source(GuideEntry guide, String title, String excerpt, String fingerprint,
                int anchor, String url) {
            this(guide, title, excerpt, fingerprint, anchor, url, 0, 0);
        }

        Source(GuideEntry guide, String title, String excerpt, String fingerprint,
                int anchor, String url, int primaryHits, int score) {
            this.guide = guide;
            this.title = title;
            this.excerpt = excerpt;
            this.fingerprint = fingerprint;
            this.anchor = anchor;
            this.url = url;
            this.primaryHits = primaryHits;
            this.score = score;
        }
    }

    private static final class Match {
        final Source source;
        final int end;

        Match(Source source, int end) {
            this.source = source;
            this.end = end;
        }
    }

    private static final Comparator<Source> SOURCE_RANK = Comparator
            .comparingInt((Source source) -> source.primaryHits)
            .thenComparingInt(source -> source.score).reversed();
    private static final Comparator<Match> RANK =
            Comparator.comparing(match -> match.source, SOURCE_RANK);

    static void rankEvidence(List<Source> sources) {
        sources.sort(SOURCE_RANK);
    }

    static List<Source> find(Context context, List<GuideEntry> guides, String question,
            String objective, String screenText, GuideWork work, boolean alternativeRoute)
            throws InterruptedException {
        Map<String, Integer> terms = retrievalTerms(question, objective, screenText);
        List<Match> matches = new ArrayList<>();
        if (!terms.isEmpty()) {
            for (GuideEntry guide : guides) {
                if (GuideEntry.TYPE_LINK.equals(guide.type)
                        || !allowsRoute(work, guide.title, alternativeRoute)) continue;
                checkCancelled();
                GuideTextDocument document = GuideTextLoader.readForAsk(context, guide).document;
                if (document != null) {
                    searchDocument(new Source(guide, guide.title, document.text,
                            document.fingerprint, 0, ""), terms, matches, work);
                }
            }
        }
        return sources(matches);
    }

    static boolean mentionsAlternativeRoute(GuideWork work, String text) {
        String label = normalize(text);
        String title = normalize(work.title);
        String canonical = normalize(work.searchTitle);
        if (!title.isEmpty()) label = label.replace(title, "");
        if (!canonical.isEmpty()) label = label.replace(canonical, "");
        return ALTERNATIVE_ROUTE.matcher(label).find();
    }

    static boolean allowsRoute(GuideWork work, String title, boolean alternativeRoute) {
        return alternativeRoute || !mentionsAlternativeRoute(work, title);
    }

    static List<Source> findWebPassages(String title, String content, String url,
            String question, String objective, String screenText, GuideWork work)
            throws InterruptedException {
        Map<String, Integer> terms = retrievalTerms(question, objective, screenText);
        List<Match> matches = new ArrayList<>();
        if (!terms.isEmpty()) {
            searchDocument(new Source(null, title, content, "", 0, url), terms, matches, work);
        }
        List<Source> results = sources(matches);
        return results.size() > 2 ? new ArrayList<>(results.subList(0, 2)) : results;
    }

    private static Map<String, Integer> retrievalTerms(String question, String objective,
            String screenText) {
        Map<String, Integer> terms = new LinkedHashMap<>();
        addTerms(question, PRIMARY_WEIGHT, 20, terms);
        addTerms(objective, 3, 20, terms);
        addTerms(screenText, 1, 14, terms);
        return terms;
    }

    private static List<Source> sources(List<Match> matches) {
        List<Source> sources = new ArrayList<>();
        for (Match match : matches) sources.add(match.source);
        return sources;
    }

    private static void searchDocument(Source document,
            Map<String, Integer> terms, List<Match> matches, GuideWork work)
            throws InterruptedException {
        for (GuideWork.Range range : work.verifiedRanges(document.title,
                document.excerpt, document.url)) {
            searchRange(document, terms, matches, range);
        }
    }

    private static void searchRange(Source document, Map<String, Integer> terms,
            List<Match> matches, GuideWork.Range range) throws InterruptedException {
        String text = document.excerpt;
        for (int start = range.start; start < range.end;) {
            checkCancelled();
            int end = Math.min(range.end, start + PASSAGE_LENGTH);
            if (end < range.end) {
                int newline = text.lastIndexOf('\n', end - 1);
                if (newline > start + PASSAGE_LENGTH / 2) end = newline + 1;
                else if (Character.isLowSurrogate(text.charAt(end))) end--;
            }
            String excerpt = text.substring(start, end).trim();
            String window = " " + SEPARATOR.matcher(normalize(canonicalWording(excerpt)))
                    .replaceAll(" ") + " ";
            int score = 0;
            int hits = 0;
            int primaryHits = 0;
            for (Map.Entry<String, Integer> term : terms.entrySet()) {
                String token = term.getKey();
                String lookup = token.charAt(0) < 128 ? " " + token + " " : token;
                if (window.contains(lookup)) {
                    score += term.getValue();
                    hits++;
                    if (term.getValue() == PRIMARY_WEIGHT) primaryHits++;
                }
            }
            if (score >= 4 || hits >= 2) {
                int contextStart = Math.max(range.start, start - PASSAGE_CONTEXT_BEFORE);
                int contextEnd = Math.min(range.end, end + PASSAGE_CONTEXT_AFTER);
                if (Character.isLowSurrogate(text.charAt(contextStart))) contextStart++;
                if (contextEnd < range.end
                        && Character.isLowSurrogate(text.charAt(contextEnd))) contextEnd--;
                String evidence = text.substring(contextStart, contextEnd).trim();
                Source source = new Source(document.guide, document.title, evidence,
                        document.fingerprint, start, document.url, primaryHits, score);
                insertMatch(new Match(source, end), matches);
            }
            if (end == range.end) break;
            start = end - PASSAGE_OVERLAP;
            if (Character.isLowSurrogate(text.charAt(start))) start--;
        }
    }

    private static void insertMatch(Match candidate, List<Match> matches) {
        // The original scoring windows overlap. Keep the stronger window before applying the cap.
        for (Match existing : matches) {
            if (overlaps(candidate, existing) && RANK.compare(existing, candidate) <= 0) return;
        }
        matches.removeIf(existing -> overlaps(candidate, existing));
        matches.add(candidate);
        matches.sort(RANK);
        if (matches.size() > MAX_SOURCES) matches.remove(MAX_SOURCES);
    }

    private static boolean overlaps(Match left, Match right) {
        return left.source.guide == right.source.guide && left.source.url.equals(right.source.url)
                && left.source.anchor < right.end && right.source.anchor < left.end;
    }

    private static void addTerms(String text, int weight, int limit,
            Map<String, Integer> terms) {
        String clean = ASIAN_FILLER.matcher(normalize(canonicalWording(text))).replaceAll(" ");
        Map<String, Integer> added = new LinkedHashMap<>();
        Matcher latin = LATIN.matcher(clean);
        while (latin.find() && added.size() < limit) {
            String token = latin.group();
            if (!QUESTION_FILLER.matcher(token).matches()) added.put(token, weight);
        }
        Matcher asian = ASIAN.matcher(clean);
        int asianLimit = added.size() + limit;
        while (asian.find() && added.size() < asianLimit) {
            String span = asian.group();
            for (int i = 0; i + 1 < span.length() && added.size() < asianLimit; i++) {
                if (!Character.isSurrogate(span.charAt(i))
                        && !Character.isSurrogate(span.charAt(i + 1))) {
                    added.put(span.substring(i, i + 2), weight);
                }
            }
        }
        added.forEach((term, value) -> terms.merge(term, value, Math::max));
    }

    static String searchKeywords(String text) {
        String clean = ASIAN_FILLER.matcher(GuideAskWebSources.words(canonicalWording(text)))
                .replaceAll(" ");
        StringBuilder keywords = new StringBuilder();
        for (String word : clean.split(" +")) {
            if (word.isEmpty() || (word.length() < 2 && !Character.isDigit(word.charAt(0)))
                    || QUESTION_FILLER.matcher(word.toLowerCase(Locale.ROOT)).matches()) continue;
            if (keywords.length() > 0) keywords.append(' ');
            keywords.append(word);
        }
        return keywords.toString();
    }

    static String canonicalWording(String text) {
        return DOUBLE_JUMP.matcher(text == null ? "" : text)
                .replaceAll("\u4e8c\u6bb5\u8df3");
    }

    static String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT);
    }

    static String bounded(String value, int limit) {
        String clean = value == null ? "" : value.trim();
        if (clean.length() <= limit) return clean;
        return clean.substring(0, Character.isLowSurrogate(clean.charAt(limit)) ? limit - 1 : limit)
                .trim();
    }

    static void checkCancelled() throws InterruptedException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
    }
}

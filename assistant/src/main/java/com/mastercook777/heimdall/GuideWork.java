package com.mastercook777.heimdall;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Identifies the selected work independently of scene text and answer generation. */
final class GuideWork {
    private static final Pattern PLATFORM_PREFIX = Pattern.compile(
            "^(?:gba|nds|snes|nes|psp|ps[1-5]|pc|switch)(?= |\\p{IsHan}) *");
    private static final Pattern PLATFORM_SUFFIX = Pattern.compile(
            " (?:gba|nds|snes|nes|psp|ps[1-5]|pc|switch)$");
    private static final Pattern RELEASE_SUFFIX = Pattern.compile(
            "(?: \\((?:japan|usa|europe|world|region free|gba|nds|snes|psp|"
            + "switch|pc|game boy advance|nintendo ds|[^)]*[\u6c49\u6f22]\u5316[^)]*)\\))+$",
            Pattern.CASE_INSENSITIVE);
    // Remove distribution labels while retaining subtitles, numbered games and named editions.
    private static final Pattern UNBRACKETED_RELEASE_SUFFIX = Pattern.compile(
            "(?:[\\s_-]+|(?<=[\\p{IsHan}\\p{N}]))(?:(?:[\\u7b80\\u7c21\\u7e41][\\u4e2d\\u4f53\\u9ad4])?\\u4e2d\\u6587(?:\\u7248)?|"
            + "(?:[\\u7b80\\u7c21\\u7e41][\\u4e2d\\u4f53\\u9ad4])?\\u6c49\\u5316(?:\\u7248)?|"
            + "[\\u6f22\\u6c49]\\u5316\\u7248|[\\u65e5\\u7f8e\\u6b27\\u6b50\\u97e9\\u97d3]\\u7248)$");
    private static final Pattern NUMBERED_TOPIC_TITLE = Pattern.compile(
            "^([\\p{IsHan}][\\p{IsHan} ]{1,38}[0-9]+)(?=[\\p{IsHan}\\s:\\uFF1A])");
    private static final Pattern TOPIC_VERSION = Pattern.compile("^\\d+(?:\\.\\d+)+.*");
    private static final Pattern OTHER_TOPIC_EDITION = Pattern.compile(
            "^(?:\\u91cd\\u5236|\\u91cd\\u88fd|\\u91cd\\u7f6e|\\u5f3a\\u5316"
            + "|\\u5f37\\u5316|\\u7ec8\\u6781|\\u7d42\\u6975|\\u79fb\\u690d"
            + "|remake\\b|remaster\\b|hd\\b)");
    private static final Pattern EAST_ASIAN = Pattern.compile(
            "[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}]");
    private static final Pattern FAQ = Pattern.compile("^/[^/]+/([0-9]+)-([^/]+)(?:/|$)");
    private static final Pattern QUOTED_TITLE = Pattern.compile(
            "\u300a([^\u300b]+)\u300b|<([^<>]+)>");
    private static final Pattern GUIDE_SUFFIX = Pattern.compile(
            "(?: +(?:(?:game +)?guide(?: +and +walkthrough)?|walkthrough|faq|"
            + "table of contents)| *(?:\u5168\u6d41\u7a0b|\u5168\u7ae0\u8282|\u56fe\u6587|\u5168\u90e8)?"
            + "(?:\u653b\u7565|\u653b\u7565\u30c1\u30e3\u30fc\u30c8|\u653b\u7565\u6d41\u7a0b)).*$");
    private static final Pattern HEADING = Pattern.compile("(?m)^ {0,3}(#{1,6})[ \\t]+([^\\r\\n]+)");
    private static final Pattern COLLECTION = Pattern.compile(
            "(?:^| )(?:trilogy|collection|anthology)(?: |$)|\u4e09\u90e8\u66f2|\u5408[\u96c6\u8f91]");
    // Blizzard's Eternal Collection bundles Diablo III with its own expansion and DLC.
    private static final String DIABLO_III_TITLE = "diablo iii";
    private static final Pattern DIABLO_III = Pattern.compile(
            "^(?:diablo (?:iii|3)|\u6697\u9ed1(?:\u7834[\u574f\u58de]\u795e)? *(?:iii|3))"
            + "(?: eternal collection)?$");
    private static final String[] ROMAN = {"i", "ii", "iii", "iv", "v", "vi", "vii", "viii",
            "ix", "x", "xi", "xii", "xiii", "xiv", "xv", "xvi"};

    static final class Range {
        final int start;
        final int end;

        Range(int start, int end) {
            this.start = start;
            this.end = end;
        }
    }

    final String title;
    final String catalogId;
    final String searchTitle;
    private final Set<String> names = new LinkedHashSet<>();
    private final Set<String> faqIds;
    private final Map<String, String> localizedTitles;

    GuideWork(String title) {
        this(title, "", "", Collections.emptySet(), Collections.emptySet());
    }

    GuideWork(String title, String catalogId, String canonical, Set<String> aliases,
            Set<String> faqIds) {
        this(title, catalogId, canonical, aliases, faqIds, Collections.emptyMap());
    }

    GuideWork(String title, String catalogId, String canonical, Set<String> aliases,
            Set<String> faqIds, Map<String, String> localizedTitles) {
        this.title = title;
        this.catalogId = catalogId;
        String titleForSearch = lookupTitle(title);
        searchTitle = canonical.isEmpty() || DIABLO_III_TITLE.equals(titleForSearch)
                ? titleForSearch : canonical;
        addName(title);
        addName(searchTitle);
        for (String alias : aliases) addName(alias);
        this.faqIds = new LinkedHashSet<>(faqIds);
        this.localizedTitles = new LinkedHashMap<>(localizedTitles);
        for (String localized : localizedTitles.values()) addName(localized);
    }

    String chineseSearchTitle(Locale displayLocale) {
        boolean traditional = "Hant".equals(displayLocale.getScript())
                || "TW".equals(displayLocale.getCountry()) || "HK".equals(displayLocale.getCountry())
                || "MO".equals(displayLocale.getCountry());
        String preferred = localizedTitles.getOrDefault(traditional ? "zh-hant" : "zh-hans", "");
        if (!preferred.isEmpty()) return preferred;
        String generic = localizedTitles.getOrDefault("zh",
                localizedTitles.getOrDefault(traditional ? "zh-hans" : "zh-hant", ""));
        if (!generic.isEmpty()) return generic;
        String original = cleanedTitle(title);
        return GuideAskWebSources.isChineseText(original) ? original : "";
    }

    private void addName(String value) {
        String name = key(value);
        if (name.codePointCount(0, name.length()) >= 2) names.add(name);
    }

    String chinesePublisherQuery(Locale locale) {
        String chinese = chineseSearchTitle(locale);
        return withArabicSequel(GuideAskWebSources.words(chinese.isEmpty() ? searchTitle : chinese));
    }

    static String lookupTitle(String value) {
        String simple = cleanedTitle(value);
        return DIABLO_III.matcher(GuideAskWebSources.words(simple)).matches()
                ? DIABLO_III_TITLE : simple;
    }

    private static String cleanedTitle(String value) {
        String simple = GuideAskSearch.normalize(value).trim();
        simple = simple.replaceFirst("\\.(?:gba|gbc?|nds|sfc|smc|nes|zip|7z|chd|iso|nsp|xci)$", "");
        String previous;
        do {
            previous = simple;
            simple = RELEASE_SUFFIX.matcher(simple).replaceFirst("");
            simple = UNBRACKETED_RELEASE_SUFFIX.matcher(simple).replaceFirst("").trim();
        } while (!previous.equals(simple));
        simple = PLATFORM_PREFIX.matcher(simple).replaceFirst("").trim();
        return PLATFORM_SUFFIX.matcher(simple).replaceFirst("");
    }

    static String key(String value) {
        return withArabicSequel(GuideAskWebSources.words(lookupTitle(value).replace("&", " and ")))
                .replace(" ", "");
    }

    private static String withArabicSequel(String plain) {
        for (int i = 0; i < ROMAN.length; i++) {
            if (plain.endsWith(" " + ROMAN[i])) {
                plain = plain.substring(0, plain.length() - ROMAN[i].length()) + (i + 1);
                break;
            }
        }
        return plain;
    }

    static GuideWork forProfile(String observedTitle, String boundName, List<GuideEntry> library) {
        GuideWork observed = new GuideWork(observedTitle);
        if (key(boundName).length() < 2 || observed.matchesName(boundName)
                || EAST_ASIAN.matcher(observedTitle).find() == EAST_ASIAN.matcher(boundName).find()) {
            return observed;
        }

        // A profile label is usable only when its exact ROM binding and an imported
        // text guide independently connect it to a recognizable work title.
        GuideWork candidate = new GuideWork(boundName);
        for (GuideEntry source : library) {
            if (GuideEntry.TYPE_FILE.equals(source.type) && candidate.matchesPage(source.title, "")) {
                return candidate.withObservedTitle(observedTitle);
            }
        }
        return observed;
    }

    GuideWork withObservedTitle(String observedTitle) {
        return new GuideWork(observedTitle, catalogId, searchTitle, names, faqIds, localizedTitles);
    }

    boolean matchesName(String value) {
        return names.contains(key(value));
    }

    boolean matchesPage(String pageTitle, String url) {
        if (url != null && !url.isEmpty()) {
            try {
                URI uri = new URI(url);
                String host = uri.getHost();
                String path = uri.getPath();
                if (path != null && "gamefaqs.gamespot.com".equalsIgnoreCase(host)) {
                    Matcher match = FAQ.matcher(path);
                    if (!match.find()) return false;
                    if (!faqIds.isEmpty()) return faqIds.contains(match.group(1));
                    return matchesName(match.group(2));
                }
                if (path != null && GuideAskWebSources.isWalkthroughWiki(host)) {
                    if (!path.startsWith("/wiki/")) return false;
                    String first = path.substring(6).split("/", 2)[0];
                    return matchesName(first);
                }
            } catch (URISyntaxException ignored) {
                return false;
            }
        }

        String title = pageTitle == null ? "" : pageTitle.trim();
        Matcher quoted = QUOTED_TITLE.matcher(title);
        if (quoted.find()) {
            boolean target = matchesName(quoted.group(1) != null ? quoted.group(1) : quoted.group(2));
            while (quoted.find()) {
                if (!matchesName(quoted.group(1) != null ? quoted.group(1) : quoted.group(2))) {
                    return false;
                }
            }
            return target;
        }
        if (matchesName(title)) return true;
        String heading = GuideAskWebSources.words(lookupTitle(title));
        String withoutSuffix = GUIDE_SUFFIX.matcher(heading).replaceFirst("").trim();
        if (!heading.equals(withoutSuffix) && matchesName(withoutSuffix)) return true;
        return matchesNumberedTopicHeading(title, url);
    }

    private boolean matchesNumberedTopicHeading(String title, String url) {
        if (!matchesName(GuideAskWebSources.gamerSkyTopic(url))) return false;
        // These publisher headings append an article subject to the game name.
        // Require the exact topic and a complete numbered work name in the heading.
        String heading = GuideAskSearch.normalize(title);
        Matcher named = NUMBERED_TOPIC_TITLE.matcher(heading);
        if (!named.find() || !matchesName(named.group(1))) return false;
        String rest = heading.substring(named.end()).trim();
        return !rest.isEmpty() && !OTHER_TOPIC_EDITION.matcher(rest).find()
                && (!Character.isDigit(rest.charAt(0)) || TOPIC_VERSION.matcher(rest).matches());
    }

    List<Range> verifiedRanges(String title, String text, String url) {
        if (text.isEmpty()) return Collections.emptyList();
        if (matchesPage(title, url)) return Collections.singletonList(new Range(0, text.length()));
        if (url != null && !url.isEmpty()) {
            try {
                if ("gamefaqs.gamespot.com".equalsIgnoreCase(new URI(url).getHost())) {
                    return Collections.emptyList();
                }
            } catch (URISyntaxException ignored) {
                return Collections.emptyList();
            }
        }
        List<Range> ranges = new ArrayList<>();
        Matcher heading = HEADING.matcher(text);
        int start = -1;
        int level = 0;
        while (heading.find()) {
            if (start >= 0 && heading.group(1).length() <= level) {
                ranges.add(new Range(start, heading.start()));
                start = -1;
            }
            if (start < 0 && matchesName(heading.group(2))) {
                start = heading.start();
                level = heading.group(1).length();
            }
        }
        if (start >= 0) ranges.add(new Range(start, text.length()));
        return ranges;
    }

    String modelTitle() {
        return searchTitle.equals(title) ? title : title + " (" + searchTitle + ")";
    }

    boolean needsWorkSelection() {
        return COLLECTION.matcher(GuideAskWebSources.words(lookupTitle(title))).find()
                || COLLECTION.matcher(GuideAskWebSources.words(lookupTitle(searchTitle))).find();
    }
}

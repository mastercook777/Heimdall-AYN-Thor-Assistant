package com.mastercook777.heimdall;

import java.net.URI;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class GuideAskWebSources {
    private static final int MAX_PROFILE_LINKS = 2;
    private static final Pattern PUBLIC_HOST = Pattern.compile(
            "(?i)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}");
    private static final Pattern PRIVATE_SUFFIX = Pattern.compile(
            ".*\\.(?:local|localhost|internal|lan|home|test|invalid|example|onion|arpa)$");
    private static final Pattern GUIDE_FAQ = Pattern.compile(
            "^/[a-z0-9-]+/[a-z0-9-]+/faqs/[0-9]+(?:/.*)?$");
    private static final Pattern GUIDE_THREAD = Pattern.compile("^/thread-[0-9]+-[0-9]+-[0-9]+\\.html$");
    private static final Pattern GAMERSKY_HANDBOOK = Pattern.compile(
            "^/handbook/[0-9]{6}/[0-9]+(?:_[0-9]+)?\\.shtml$");
    private static final Pattern GAMERSKY_TOPIC = Pattern.compile(
            "^/z/([a-z0-9-]+)/[0-9]{6}/[0-9]+(?:_[0-9]+)?\\.shtml$");
    private static final Pattern HAN = Pattern.compile("\\p{IsHan}");
    private static final Pattern OTHER_EAST_ASIAN = Pattern.compile(
            "[\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}]");

    private GuideAskWebSources() {}

    static boolean isChineseText(String text) {
        return HAN.matcher(text).find() && !OTHER_EAST_ASIAN.matcher(text).find();
    }

    static List<String> profileLinks(List<GuideEntry> guides, String question, String screen) {
        List<GuideEntry> links = new ArrayList<>();
        for (GuideEntry guide : guides) {
            if (GuideEntry.TYPE_LINK.equals(guide.type)
                    && allowsShared(profileUrl(guide.content))) {
                links.add(guide);
            }
        }
        String keywords = GuideAskSearch.searchKeywords(question + " " + screen);
        links.sort((left, right) -> Integer.compare(linkScore(right, keywords),
                linkScore(left, keywords)));
        Set<String> urls = new LinkedHashSet<>();
        for (GuideEntry link : links) {
            urls.add(profileUrl(link.content));
            if (urls.size() == MAX_PROFILE_LINKS) break;
        }
        return new ArrayList<>(urls);
    }

    private static int linkScore(GuideEntry link, String keywords) {
        if (keywords.isEmpty()) return 0;
        String title = words(link.title + " " + link.content).toLowerCase(Locale.ROOT);
        int score = 0;
        for (String token : keywords.toLowerCase(Locale.ROOT).split(" ")) {
            if (token.length() >= 2 && title.contains(token)) score++;
        }
        return score;
    }

    static String profileUrl(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) return null;
        URI uri = articleUri(value.contains("://") ? value : "https://" + value);
        if (uri == null || uri.getRawQuery() != null || uri.getPath().length() < 2
                || uri.getPath().startsWith("//")) return null;
        String url = uri.toASCIIString();
        int fragment = url.indexOf('#');
        return fragment < 0 ? url : url.substring(0, fragment);
    }

    static boolean allowsShared(String value) {
        URI uri = articleUri(value);
        if (uri == null || uri.getRawQuery() != null) return false;
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String path = uri.getPath().toLowerCase(Locale.ROOT);
        if ("gamefaqs.gamespot.com".equals(host)) return GUIDE_FAQ.matcher(path).matches();
        if (isWalkthroughWiki(host)) {
            return path.startsWith("/wiki/") && path.length() > 6
                    && !path.startsWith("/wiki/category:") && !path.startsWith("/wiki/special:")
                    && !path.startsWith("/wiki/strategywiki:") && !path.equals("/wiki/main_page");
        }
        if ("bbs.newwise.com".equals(host)) return GUIDE_THREAD.matcher(path).matches();
        return isGamerSkyArticle(uri);
    }

    static boolean isGamerSkyArticle(URI uri) {
        String host = uri.getHost();
        String path = uri.getPath();
        return (("gamersky.com".equalsIgnoreCase(host) || "www.gamersky.com".equalsIgnoreCase(host))
                && GAMERSKY_HANDBOOK.matcher(path).matches())
                || ("ol.gamersky.com".equalsIgnoreCase(host) && GAMERSKY_TOPIC.matcher(path).matches());
    }

    static String gamerSkyTopic(String url) {
        URI uri = articleUri(url);
        if (uri == null || !"ol.gamersky.com".equalsIgnoreCase(uri.getHost())
                || uri.getRawQuery() != null) return "";
        Matcher topic = GAMERSKY_TOPIC.matcher(uri.getPath());
        return topic.matches() ? topic.group(1) : "";
    }

    static boolean isWalkthroughWiki(String host) {
        return "strategywiki.org".equalsIgnoreCase(host)
                || "www.strategywiki.org".equalsIgnoreCase(host)
                || "en.wikibooks.org".equalsIgnoreCase(host);
    }

    private static URI articleUri(String value) {
        if (value == null || value.length() > 2048) return null;
        try {
            URI uri = new URI(value).normalize();
            String host = uri.getHost();
            if (!"https".equals(uri.getScheme()) || host == null
                    || !PUBLIC_HOST.matcher(host).matches()
                    || PRIVATE_SUFFIX.matcher(host.toLowerCase(Locale.ROOT)).matches()
                    || uri.getRawUserInfo() != null || uri.getPort() != -1
                    || uri.getPath() == null || uri.getPath().startsWith("/../")) return null;
            return uri;
        } catch (java.net.URISyntaxException ignored) {
            return null;
        }
    }

    static String words(String value) {
        String decomposed = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFKD)
                .replaceAll("(\\p{IsLatin})\\p{M}+", "$1");
        return Normalizer.normalize(decomposed, Normalizer.Form.NFC)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
}

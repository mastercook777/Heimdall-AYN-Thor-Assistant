package com.mastercook777.heimdall;

import android.text.Html;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Anonymous, read-only publisher retrieval. The configured model receives selected passages. */
final class GuideAskPublicWeb {
    private static final String[] PUBLISHERS = {"strategywiki.org", "en.wikibooks.org"};
    private static final int MAX_BYTES = 768 * 1024;
    private static final int MAX_PAGES_PER_PUBLISHER = 4;
    private static final int MAX_PASSAGES = 8;
    private static final int MAX_CHINESE_ARTICLES = 3;
    private static final String CHINESE_SEARCH = "https://so.gamersky.com/all/handbook?s=";
    private static final Pattern INCOMPATIBLE_CHINESE_ARTICLE = Pattern.compile(
            "(?i)(?<![a-z])ptr(?![a-z])|\\u7834\\u89e3\\u7248|\\u5c01\\u6d4b|\\u5c01\\u6e2c");
    private static final Pattern CHINESE_ARTICLE_LINK = Pattern.compile(
            "(?is)<a\\b[^>]*?\\bhref\\s*=\\s*([\"'])((?:https:)?//"
            + "(?:(?:www\\.)?gamersky\\.com/handbook|ol\\.gamersky\\.com/z/[a-z0-9-]+)"
            + "/[0-9]{6}/[0-9]+(?:_[0-9]+)?\\.shtml)\\1[^>]*>(.*?)</a>");
    private static final Pattern ARTICLE_TITLE = Pattern.compile("(?is)<h1\\b[^>]*>(.*?)</h1>");
    private static final Pattern ARTICLE_BODY = Pattern.compile(
            "(?is)<div\\b[^>]*?\\bclass\\s*=\\s*([\"'])Mid2L_con\\1[^>]*>");
    private static final Pattern DIV_TAG = Pattern.compile("(?is)</?div(?:\\s[^>]*)?>");
    private static final Pattern IGNORED_HTML = Pattern.compile(
            "(?is)<!--.*?-->|<(script|style|head|nav|noscript)\\b[^>]*>.*?</\\1\\s*>");
    private static final Pattern TITLE = Pattern.compile("(?is)<title\\b[^>]*>(.*?)</title>");
    private static final Pattern HEADING_START = Pattern.compile("(?i)<h([1-6])\\b[^>]*>");
    private static final Pattern BREAKS = Pattern.compile("(?i)</(?:h[1-6]|tr|p|li|pre|section)\\s*>");
    private static final Pattern CELLS = Pattern.compile("(?i)</t[dh]\\s*>");
    private static final Pattern OTHER_TAGS = Pattern.compile("(?i)<(?!br\\s*/?>)[^>]+>");
    private final GuideAskTrace trace;
    private final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(14);

    GuideAskPublicWeb(GuideAskTrace trace) {
        this.trace = trace;
    }

    List<GuideAskSearch.Source> readSaved(GuideWork game, List<String> links, GuideAskIntent intent,
            String screenText, boolean alternativeRoute) throws InterruptedException {
        List<GuideAskSearch.Source> sources = new ArrayList<>();
        for (String url : links) {
            if (!GuideAskWebSources.allowsShared(url)) continue;
            try {
                URI uri = URI.create(url);
                String host = uri.getHost().toLowerCase(Locale.ROOT);
                if (GuideAskWebSources.isWalkthroughWiki(host)) {
                    if ("www.strategywiki.org".equals(host)) host = "strategywiki.org";
                    String title = uri.getPath().substring("/wiki/".length()).replace('_', ' ');
                    readWiki(sources, host, "titles=" + encode(title), game, intent, screenText,
                            alternativeRoute);
                } else if (GuideAskWebSources.isGamerSkyArticle(uri)) {
                    readChineseArticle(sources, url, game, intent, screenText, alternativeRoute, deadline);
                } else {
                    trace.add("fetch_attempts", 1);
                    String html = get(url, false);
                    Matcher title = TITLE.matcher(html);
                    if (!title.find()) continue;
                    addPassages(sources, plain(title.group(1)), url, plain(html), game, intent, screenText,
                            alternativeRoute);
                }
            } catch (IOException | JSONException unavailable) {
                trace.add("pages_unavailable", 1);
            }
        }
        GuideAskSearch.rankEvidence(sources);
        return sources;
    }

    List<GuideAskSearch.Source> search(GuideWork game, GuideAskIntent intent, String screenText,
            boolean alternativeRoute, Locale locale) throws InterruptedException {
        List<GuideAskSearch.Source> sources = new ArrayList<>();
        String chineseTitle = game.chineseSearchTitle(locale);
        String domesticTitle = game.chinesePublisherQuery(locale);
        boolean preferChinese = "zh".equals(locale.getLanguage())
                || GuideAskWebSources.isChineseText(intent.nativePrimary);
        if (preferChinese && !domesticTitle.isEmpty()) {
            searchChinese(sources, game, domesticTitle, intent, screenText, alternativeRoute);
        }
        String query = searchTerms(intent);
        for (String host : PUBLISHERS) {
            if (System.nanoTime() >= deadline) break;
            Map<String, Page> pages = new LinkedHashMap<>();
            String rootTitle = wikiRoot(host, game);
            trace.add("search_attempts", 1);
            try {
                String prefix = rootTitle + "/";
                String request = "action=query&list=allpages"
                        + "&apnamespace=0&aplimit=100&apprefix=" + encode(prefix);
                if (!query.isEmpty()) {
                    request = request.replace("list=allpages", "list=allpages%7Csearch")
                            + "&srnamespace=0&srwhat=text&srprop=&srlimit=16&srsearch="
                            + encode(query);
                }
                JSONObject result = api(host, request).optJSONObject("query");
                if (result != null) {
                    addPages(pages, result.optJSONArray("search"), host, game, alternativeRoute, 6);
                    addPages(pages, result.optJSONArray("allpages"), host, game, alternativeRoute, 0);
                }
            } catch (IOException | JSONException unavailable) {
                trace.add("search_unavailable", 1);
            }
            trace.add("search_candidates", pages.size());
            List<Page> ranked = new ArrayList<>(pages.values());
            ranked.sort(Comparator.comparingInt((Page page) -> page.rank(query)).reversed());
            int chapterLimit = MAX_PAGES_PER_PUBLISHER - 1;
            for (int i = 0; i < Math.min(ranked.size(), chapterLimit)
                    && System.nanoTime() < deadline; i++) {
                readCandidate(sources, host, "pageids=" + ranked.get(i).id, game, intent, screenText,
                        alternativeRoute);
            }
            if (!pages.containsKey(rootTitle) && System.nanoTime() < deadline) {
                readCandidate(sources, host, "titles=" + encode(rootTitle), game, intent,
                        screenText, alternativeRoute);
            }
        }
        if (!preferChinese && sources.isEmpty() && !chineseTitle.isEmpty()) {
            searchChinese(sources, game, domesticTitle, intent, screenText, alternativeRoute);
        }
        GuideAskSearch.rankEvidence(sources);
        if (sources.size() <= MAX_PASSAGES) return sources;
        return new ArrayList<>(sources.subList(0, MAX_PASSAGES));
    }

    private void searchChinese(List<GuideAskSearch.Source> sources, GuideWork game, String title,
            GuideAskIntent intent, String screenText, boolean alternativeRoute)
            throws InterruptedException {
        long cutoff = Math.min(deadline, System.nanoTime() + TimeUnit.SECONDS.toNanos(5));
        if (System.nanoTime() >= cutoff) return;
        trace.add("search_attempts", 1);
        trace.add("chinese_search_attempts", 1);
        try {
            String titleQuery = GuideAskSearch.bounded(GuideAskWebSources.words(title), 100);
            if (titleQuery.isEmpty()) return;
            String html = get(CHINESE_SEARCH + encode(titleQuery)
                    + "&type=hot&sort=des&post=0", false, cutoff);
            Map<String, String> links = chineseArticles(html, game, alternativeRoute);
            trace.add("search_candidates", links.size());
            trace.add("chinese_search_candidates", links.size());
            String keywords = GuideAskSearch.searchKeywords(intent.nativePrimary);
            List<Map.Entry<String, String>> ranked = new ArrayList<>(links.entrySet());
            ranked.sort(Comparator.comparingInt(
                    (Map.Entry<String, String> link) -> titleRelevance(link.getValue(), keywords))
                    .reversed());
            for (int i = 0; i < Math.min(ranked.size(), MAX_CHINESE_ARTICLES)
                    && System.nanoTime() < cutoff; i++) {
                try {
                    readChineseArticle(sources, ranked.get(i).getKey(), game, intent, screenText,
                            alternativeRoute, cutoff);
                } catch (IOException unavailable) {
                    trace.add("pages_unavailable", 1);
                }
            }
        } catch (IOException unavailable) {
            trace.add("search_unavailable", 1);
        }
    }

    private void readChineseArticle(List<GuideAskSearch.Source> sources, String url,
            GuideWork game, GuideAskIntent intent, String screenText, boolean alternativeRoute,
            long cutoff) throws IOException, InterruptedException {
        trace.add("fetch_attempts", 1);
        String html = IGNORED_HTML.matcher(get(url, false, cutoff)).replaceAll("");
        Matcher heading = ARTICLE_TITLE.matcher(html);
        if (!heading.find()) return;
        String title = plain(heading.group(1));
        if (!matchesChineseArticle(game, title, url, alternativeRoute)) return;
        String body = chineseArticleBody(html);
        if (body.isEmpty()) return;
        trace.add("chinese_pages_read", 1);
        int before = sources.size();
        addPassages(sources, title, url, body, game, intent, screenText, alternativeRoute);
        trace.add("chinese_passages", sources.size() - before);
    }

    private static boolean matchesChineseArticle(GuideWork game, String title, String url,
            boolean alternativeRoute) {
        return !INCOMPATIBLE_CHINESE_ARTICLE.matcher(title).find()
                && game.matchesPage(title, url)
                && GuideAskSearch.allowsRoute(game, title, alternativeRoute);
    }

    static Map<String, String> chineseArticles(String html, GuideWork game, boolean alternativeRoute) {
        Map<String, String> links = new LinkedHashMap<>();
        Matcher link = CHINESE_ARTICLE_LINK.matcher(html);
        while (links.size() < 12 && link.find()) {
            String rawUrl = link.group(2);
            String url = rawUrl.startsWith("//") ? "https:" + rawUrl : rawUrl;
            String title = plain(link.group(3));
            if (GuideAskWebSources.allowsShared(url)
                    && matchesChineseArticle(game, title, url, alternativeRoute)) {
                links.putIfAbsent(url, title);
            }
        }
        return links;
    }

    static String chineseArticleBody(String html) {
        Matcher container = ARTICLE_BODY.matcher(html);
        if (!container.find()) return "";
        Matcher tag = DIV_TAG.matcher(html).region(container.end(), html.length());
        int depth = 1;
        while (tag.find()) {
            depth += html.charAt(tag.start() + 1) == '/' ? -1 : 1;
            if (depth == 0) return plain(html.substring(container.end(), tag.start()));
        }
        return "";
    }

    private static int titleRelevance(String title, String keywords) {
        String text = GuideAskSearch.normalize(title);
        int match = 0;
        for (String word : keywords.split(" ")) {
            if (word.length() >= 2 && text.contains(word)) match += word.length();
        }
        return match;
    }

    private String wikiRoot(String host, GuideWork game) throws InterruptedException {
        trace.add("search_attempts", 1);
        try {
            JSONObject found = api(host, "action=query&list=search&srwhat=title&srnamespace=0"
                    + "&srprop=&srlimit=12&srsearch=" + encode(game.searchTitle)).optJSONObject("query");
            JSONArray rows = found == null ? null : found.optJSONArray("search");
            String alias = "";
            for (int i = 0; rows != null && i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row == null) continue;
                String root = row.optString("title").split("/", 2)[0];
                if (GuideWork.key(root).equals(GuideWork.key(game.searchTitle))) return root;
                if (alias.isEmpty() && game.matchesName(root)) alias = root;
            }
            if (!alias.isEmpty()) return alias;
        } catch (IOException | JSONException unavailable) {
            trace.add("search_unavailable", 1);
        }
        return game.searchTitle;
    }

    private void readCandidate(List<GuideAskSearch.Source> sources, String host, String page,
            GuideWork game, GuideAskIntent intent, String screenText, boolean alternativeRoute)
            throws InterruptedException {
        try {
            readWiki(sources, host, page, game, intent, screenText, alternativeRoute);
        } catch (IOException | JSONException unavailable) {
            trace.add("pages_unavailable", 1);
        }
    }

    private void readWiki(List<GuideAskSearch.Source> sources, String host, String page,
            GuideWork game, GuideAskIntent intent, String screenText, boolean alternativeRoute)
            throws IOException, JSONException, InterruptedException {
        trace.add("fetch_attempts", 1);
        JSONObject response = api(host, "action=query&" + page + "&prop=extracts"
                + "&redirects=1&explaintext=1");
        JSONObject query = response.optJSONObject("query");
        JSONArray pages = query == null ? null : query.optJSONArray("pages");
        JSONObject parsed = pages == null ? null : pages.optJSONObject(0);
        if (parsed == null) {
            trace.add("pages_unavailable", 1);
            return;
        }
        String title = parsed.optString("title");
        String url = wikiUrl(host, title);
        if (!allowsWikiPage(game, title, url, alternativeRoute)) return;
        String body = parsed.optString("extract");
        // TextExtracts omits some layout tables used by control and item pages.
        if (body.trim().length() < 120 && parsed.optInt("pageid") > 0) {
            JSONObject article = api(host, "action=parse&pageid=" + parsed.optInt("pageid")
                    + "&prop=text&disableeditsection=1&disabletoc=1").optJSONObject("parse");
            if (article != null) body = plain(article.optString("text"));
        }
        addPassages(sources, title, url, body, game, intent, screenText, alternativeRoute);
    }

    private void addPassages(List<GuideAskSearch.Source> sources, String title, String url,
            String body, GuideWork game, GuideAskIntent intent, String screenText,
            boolean alternativeRoute) throws InterruptedException {
        if (body.isEmpty() || !GuideAskSearch.allowsRoute(game, title, alternativeRoute)) return;
        trace.add("pages_read", 1);
        List<GuideAskSearch.Source> matches = GuideAskSearch.findWebPassages(title, body, url,
                intent.primary(), intent.context(), screenText, game);
        for (GuideAskSearch.Source match : matches) {
            boolean duplicate = false;
            for (GuideAskSearch.Source source : sources) {
                if (match.url.equals(source.url) && match.excerpt.equals(source.excerpt)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) sources.add(match);
        }
        trace.add("web_passages", matches.size());
    }

    private static String searchTerms(GuideAskIntent intent) {
        String focus = intent.englishPrimary.isEmpty() ? intent.englishContext : intent.englishPrimary;
        String keywords = GuideAskSearch.searchKeywords(focus);
        if (keywords.isEmpty()) return "";
        String[] words = keywords.split(" ");
        return String.join(" ", Arrays.copyOf(words, Math.min(5, words.length)));
    }

    private static void addPages(Map<String, Page> pages, JSONArray rows, String host,
            GuideWork game, boolean alternativeRoute, int priority) {
        for (int i = 0; rows != null && i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) continue;
            String title = row.optString("title");
            int id = row.optInt("pageid");
            if (id > 0 && allowsWikiPage(game, title, wikiUrl(host, title), alternativeRoute)) {
                pages.putIfAbsent(title, new Page(id, title, priority));
            }
        }
    }

    private static boolean allowsWikiPage(GuideWork game, String title, String url,
            boolean alternativeRoute) {
        return GuideAskWebSources.allowsShared(url) && game.matchesPage(title, url)
                && GuideAskSearch.allowsRoute(game, title, alternativeRoute);
    }

    private static String wikiUrl(String host, String title) {
        try {
            return new URI("https", host, "/wiki/" + title.replace(' ', '_'), null).toASCIIString();
        } catch (URISyntaxException invalid) {
            return "";
        }
    }

    private static String plain(String html) {
        String safe = IGNORED_HTML.matcher(html).replaceAll("");
        Matcher headings = HEADING_START.matcher(safe);
        StringBuffer marked = new StringBuffer();
        while (headings.find()) {
            int depth = Integer.parseInt(headings.group(1));
            headings.appendReplacement(marked, "<br>" + "######".substring(0, depth) + "&nbsp;");
        }
        headings.appendTail(marked);
        String separated = BREAKS.matcher(marked).replaceAll("<br>");
        separated = CELLS.matcher(separated).replaceAll("&nbsp;");
        String textOnly = OTHER_TAGS.matcher(separated).replaceAll("");
        return Html.fromHtml(textOnly, Html.FROM_HTML_MODE_LEGACY).toString()
                .replace('\u00a0', ' ').trim();
    }

    private JSONObject api(String host, String request)
            throws IOException, JSONException, InterruptedException {
        String body = get("https://" + host + "/w/api.php?format=json&formatversion=2&" + request,
                true);
        return new JSONObject(body);
    }

    private String get(String url, boolean json) throws IOException, InterruptedException {
        return get(url, json, deadline);
    }

    private String get(String url, boolean json, long cutoff) throws IOException, InterruptedException {
        GuideAskSearch.checkCancelled();
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(timeout(2500, cutoff));
            connection.setReadTimeout(timeout(3500, cutoff));
            connection.setRequestProperty("User-Agent", "Heimdall/0.2 (Android game guide)");
            connection.setRequestProperty("Accept", json ? "application/json" : "text/html");
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) throw new IOException();
            String type = connection.getContentType();
            if (type == null || !type.toLowerCase(Locale.ROOT)
                    .startsWith(json ? "application/json" : "text/html")
                    || connection.getContentLengthLong() > MAX_BYTES) throw new IOException();
            try (InputStream input = connection.getInputStream()) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                for (int read; (read = input.read(buffer)) != -1;) {
                    GuideAskSearch.checkCancelled();
                    timeout(3500, cutoff);
                    if (output.size() + read > MAX_BYTES) throw new IOException();
                    output.write(buffer, 0, read);
                }
                return new String(output.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static int timeout(int maximum, long cutoff) throws IOException {
        long millis = TimeUnit.NANOSECONDS.toMillis(cutoff - System.nanoTime());
        if (millis <= 0) throw new IOException();
        return (int) Math.min(maximum, millis);
    }

    private static String encode(String text) {
        try {
            return URLEncoder.encode(text, StandardCharsets.UTF_8.name());
        } catch (java.io.UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static final class Page {
        final int id;
        final String section;
        final int priority;

        Page(int id, String title, int priority) {
            this.id = id;
            int separator = title.indexOf('/');
            section = separator < 0 ? "" : GuideAskWebSources.words(title.substring(separator + 1))
                    .toLowerCase(Locale.ROOT);
            this.priority = priority;
        }

        int rank(String query) {
            int rank = priority;
            for (String word : query.toLowerCase(Locale.ROOT).split(" ")) {
                if (word.length() >= 3 && section.contains(word)) rank += 4;
            }
            if (section.contains("walkthrough") || section.contains("gameplay")) rank += 2;
            if (section.contains("table of contents") || section.contains("printable version")) rank -= 2;
            return rank;
        }
    }
}

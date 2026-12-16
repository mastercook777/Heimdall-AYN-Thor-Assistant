package com.mastercook777.heimdall;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

final class GuideGameCatalog {
    private static final String API = "https://www.wikidata.org/w/api.php?format=json&";
    private static final String GAMEFAQS_ID = "P4769";
    private static final int MAX_RESPONSE = 768 * 1024;
    private static final Pattern ID = Pattern.compile("Q[1-9][0-9]{0,11}");
    private static final Pattern KANA = Pattern.compile("[\\p{IsHiragana}\\p{IsKatakana}]");
    private static final Pattern HAN = Pattern.compile("\\p{IsHan}");
    private static final Pattern HANGUL = Pattern.compile("\\p{IsHangul}");
    private static final Pattern COMPACT_HAN_TITLE = Pattern.compile("\\p{IsHan}{4,18}");
    private static final Map<String, GuideWork> CACHE = new LinkedHashMap<>();

    private GuideGameCatalog() {}

    static GuideWork cached(GuideWork work) {
        GuideWork byName = CACHE.get(GuideAskSearch.normalize(work.title).trim());
        if (byName != null) return byName;
        GuideWork byAlias = CACHE.get(GuideAskSearch.normalize(work.searchTitle).trim());
        return byAlias == null ? work : byAlias.withObservedTitle(work.title);
    }

    // Called by the Guide worker only after consent to the network request.
    static GuideWork resolve(String title) throws InterruptedException {
        GuideWork literal = new GuideWork(title);
        String query = GuideWork.lookupTitle(title);
        String key = GuideWork.key(query);
        if (key.isEmpty()) return literal;
        String cacheKey = GuideAskSearch.normalize(title).trim();
        GuideWork cached = CACHE.get(cacheKey);
        if (cached != null) return cached;

        String language = KANA.matcher(query).find() ? "ja"
                : HAN.matcher(query).find() ? "zh-hans"
                : HANGUL.matcher(query).find() ? "ko" : "en";
        try {
            String exactWikiItem = "zh-hans".equals(language) ? chineseArticle(query) : "";
            Set<String> ids = exactWikiItem.isEmpty()
                    ? candidates(query, language) : new LinkedHashSet<>();
            if (!exactWikiItem.isEmpty()) ids.add(exactWikiItem);
            if (ids.isEmpty()) return literal;
            JSONObject items = fetch("action=wbgetentities&props=labels%7Caliases%7Cclaims%7Csitelinks"
                    + "&languages=en%7Czh%7Czh-hans%7Czh-hant%7Cja%7Cko"
                    + "&ids=" + encode(String.join("|", ids))).optJSONObject("entities");
            GuideWork selected = null;
            for (String id : ids) {
                JSONObject item = items == null ? null : items.optJSONObject(id);
                GuideWork candidate = fromItem(title, item, id.equals(exactWikiItem));
                if (candidate == null) continue;
                if (selected != null) return literal;
                selected = candidate;
            }
            if (selected == null) return literal;
            if (CACHE.size() >= 24) CACHE.remove(CACHE.keySet().iterator().next());
            CACHE.put(cacheKey, selected);
            return selected;
        } catch (IOException | org.json.JSONException failure) {
            return literal;
        }
    }

    private static String chineseArticle(String query) throws InterruptedException {
        try {
            String endpoint = "https://zh.wikipedia.org/w/api.php?format=json&formatversion=2"
                    + "&action=query&converttitles=1&redirects=1&prop=pageprops"
                    + "&ppprop=wikibase_item%7Cdisambiguation&titles="
                    + encode(chineseArticleTitles(query));
            JSONObject response = fetchUrl(endpoint).optJSONObject("query");
            return uniqueArticleId(response == null ? null : response.optJSONArray("pages"));
        } catch (IOException | org.json.JSONException unavailable) {
            return "";
        }
    }

    static String chineseArticleTitles(String query) {
        if (!COMPACT_HAN_TITLE.matcher(query).matches()) return query;
        StringBuilder titles = new StringBuilder(query);
        int length = query.codePointCount(0, query.length());
        // A compact ROM title may omit the single space separating title and subtitle.
        for (int split = 2; split <= length - 2; split++) {
            int offset = query.offsetByCodePoints(0, split);
            titles.append('|').append(query, 0, offset).append(' ')
                    .append(query, offset, query.length());
        }
        return titles.toString();
    }

    static String uniqueArticleId(JSONArray pages) {
        String selected = "";
        for (int i = 0; pages != null && i < pages.length(); i++) {
            JSONObject page = pages.optJSONObject(i);
            JSONObject props = page == null ? null : page.optJSONObject("pageprops");
            if (props == null || props.has("disambiguation")) continue;
            String id = props.optString("wikibase_item");
            if (!ID.matcher(id).matches()) continue;
            if (!selected.isEmpty() && !selected.equals(id)) return "";
            selected = id;
        }
        return selected;
    }

    private static Set<String> candidates(String query, String language)
            throws IOException, org.json.JSONException, InterruptedException {
        JSONArray rows = fetch("action=wbsearchentities&type=item&limit=8"
                + "&language=" + language + "&uselang=" + language
                + "&search=" + encode(query)).optJSONArray("search");
        Set<String> result = new LinkedHashSet<>();
        if (rows == null) return result;
        String key = GuideWork.key(query);
        for (int i = 0; i < rows.length() && result.size() < 4; i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) continue;
            String id = row.optString("id");
            JSONObject match = row.optJSONObject("match");
            if (ID.matcher(id).matches() && (key.equals(GuideWork.key(row.optString("label")))
                    || (match != null && key.equals(GuideWork.key(match.optString("text")))))) {
                result.add(id);
            }
        }
        return result;
    }

    static GuideWork fromItem(String title, JSONObject item, boolean exactArticle) {
        if (item == null || !ID.matcher(item.optString("id")).matches()) return null;
        JSONObject claims = item.optJSONObject("claims");
        if (claims == null || (!claims.has("P400") && !claims.has(GAMEFAQS_ID))) return null;
        Set<String> names = new LinkedHashSet<>();
        Map<String, String> localizedTitles = new LinkedHashMap<>();
        JSONObject labels = item.optJSONObject("labels");
        JSONObject aliases = item.optJSONObject("aliases");
        JSONObject links = item.optJSONObject("sitelinks");
        if (labels != null) {
            for (Iterator<String> it = labels.keys(); it.hasNext();) {
                String tag = it.next();
                JSONObject label = labels.optJSONObject(tag);
                if (label == null || label.optString("value").isEmpty()) continue;
                String localized = label.optString("value");
                names.add(localized);
                localizedTitles.put(tag, localized);
            }
        }
        if (aliases != null) {
            for (Iterator<String> it = aliases.keys(); it.hasNext();) {
                JSONArray list = aliases.optJSONArray(it.next());
                for (int j = 0; list != null && j < list.length(); j++) {
                    JSONObject alias = list.optJSONObject(j);
                    if (alias != null) names.add(alias.optString("value"));
                }
            }
        }
        if (links != null) {
            for (String wiki : new String[] {"zhwiki", "wuuwiki", "enwiki", "jawiki", "kowiki"}) {
                JSONObject link = links.optJSONObject(wiki);
                if (link == null || link.optString("title").isEmpty()) continue;
                String article = link.optString("title");
                names.add(article);
                if ("zhwiki".equals(wiki)) localizedTitles.putIfAbsent("zh", article);
            }
        }
        String key = GuideWork.key(title);
        if (!exactArticle && names.stream().noneMatch(
                name -> !name.isEmpty() && key.equals(GuideWork.key(name)))) {
            return null;
        }
        Set<String> faqIds = new LinkedHashSet<>();
        JSONArray identifiers = claims.optJSONArray(GAMEFAQS_ID);
        for (int i = 0; identifiers != null && i < identifiers.length(); i++) {
            JSONObject claim = identifiers.optJSONObject(i);
            if (claim == null || "deprecated".equals(claim.optString("rank"))) continue;
            JSONObject snak = claim.optJSONObject("mainsnak");
            JSONObject value = snak == null ? null : snak.optJSONObject("datavalue");
            String id = value == null ? "" : value.optString("value");
            if (id.matches("[1-9][0-9]{0,10}")) faqIds.add(id);
        }
        JSONObject english = labels == null ? null : labels.optJSONObject("en");
        String canonical = english == null ? "" : english.optString("value");
        return new GuideWork(title, item.optString("id"), canonical, names, faqIds,
                localizedTitles);
    }

    private static JSONObject fetch(String fields)
            throws IOException, org.json.JSONException, InterruptedException {
        return fetchUrl(API + fields);
    }

    private static JSONObject fetchUrl(String endpoint)
            throws IOException, org.json.JSONException, InterruptedException {
        GuideAskSearch.checkCancelled();
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(2200);
            connection.setReadTimeout(2300);
            connection.setRequestProperty("User-Agent",
                    "HeimdallGuide/0.1 (AYN Thor Android guide assistant)");
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) throw new IOException();
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                for (int count; (count = input.read(buffer)) != -1;) {
                    GuideAskSearch.checkCancelled();
                    if (output.size() + count > MAX_RESPONSE) throw new IOException();
                    output.write(buffer, 0, count);
                }
                return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
            }
        } finally {
            connection.disconnect();
        }
    }

    private static String encode(String value) throws IOException {
        return URLEncoder.encode(value, "UTF-8");
    }
}

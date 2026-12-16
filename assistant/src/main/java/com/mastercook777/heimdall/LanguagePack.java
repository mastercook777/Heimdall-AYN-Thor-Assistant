package com.mastercook777.heimdall;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class LanguagePack {
    static final int MAX_BYTES = 512 * 1024;
    static final int MAX_CATALOG_BYTES = 32 * 1024;

    static final class Entry {
        final String tag;
        final String label;
        final int revision;
        final int size;
        final String sha256;

        Entry(String tag, String label, int revision, int size, String sha256) {
            this.tag = tag;
            this.label = label;
            this.revision = revision;
            this.size = size;
            this.sha256 = sha256;
        }

        String path() {
            return "languages/" + tag + "/" + revision + ".json";
        }
    }

    final String tag;
    final String label;
    final int revision;
    final Map<String, String> strings;
    final Map<String, Map<String, String>> plurals;

    private LanguagePack(String tag, String label, int revision, Map<String, String> strings,
            Map<String, Map<String, String>> plurals) {
        this.tag = tag;
        this.label = label;
        this.revision = revision;
        this.strings = Collections.unmodifiableMap(strings);
        this.plurals = Collections.unmodifiableMap(plurals);
    }

    static List<Entry> parseCatalog(byte[] bytes, int appVersion) throws JSONException {
        JSONObject root = parseObject(bytes);
        JSONArray items = root.getJSONArray("languages");
        if (items.length() > 32) throw new JSONException("Too many languages");
        List<Entry> entries = new ArrayList<>();
        Set<String> tags = new HashSet<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            String tag = validTag(item);
            String label = text(item, "label", 60);
            int revision = item.getInt("revision");
            int size = item.getInt("size");
            String hash = item.getString("sha256");
            if (revision < 1 || size < 1 || size > MAX_BYTES || !hash.matches("[a-f0-9]{64}")) {
                throw new JSONException("Invalid language revision or integrity");
            }
            if (compatible(item, appVersion)) {
                if (!tags.add(tag)) throw new JSONException("Duplicate language");
                entries.add(new Entry(tag, label, revision, size, hash));
            }
        }
        return entries;
    }

    static LanguagePack parse(byte[] bytes, int appVersion) throws JSONException {
        JSONObject root = parseObject(bytes);
        if (!compatible(root, appVersion)) throw new JSONException("Incompatible language pack");
        String tag = validTag(root);
        String label = text(root, "label", 60);
        int revision = root.getInt("revision");
        if (revision < 1) throw new JSONException("Invalid language revision");
        Map<String, String> strings = parseStrings(root.getJSONObject("strings"), false);
        Map<String, Map<String, String>> plurals = new HashMap<>();
        JSONObject groups = root.getJSONObject("plurals");
        if (groups.length() > 400 || strings.isEmpty()) throw new JSONException("Empty or oversized pack");
        for (Iterator<String> keys = groups.keys(); keys.hasNext(); ) {
            String key = keys.next();
            validateKey(key);
            Map<String, String> forms = parseStrings(groups.getJSONObject(key), true);
            if (!forms.containsKey("other") || strings.containsKey(key)) {
                throw new JSONException("Invalid plural resource");
            }
            plurals.put(key, Collections.unmodifiableMap(forms));
        }
        return new LanguagePack(tag, label, revision, strings, plurals);
    }

    private static JSONObject parseObject(byte[] bytes) throws JSONException {
        JSONObject root = new JSONObject(OnlineDelivery.utf8(bytes));
        if (root.getInt("schema") != 1) throw new JSONException("Unsupported delivery schema");
        return root;
    }

    private static boolean compatible(JSONObject item, int version) throws JSONException {
        int min = item.getInt("minVersionCode");
        int max = item.getInt("maxVersionCode");
        if (min < 1 || max < min) throw new JSONException("Invalid language version range");
        return version >= min && version <= max;
    }

    private static Map<String, String> parseStrings(JSONObject input, boolean plural)
            throws JSONException {
        if (input.length() > (plural ? 6 : 3500)) throw new JSONException("Too many entries");
        Map<String, String> entries = new HashMap<>();
        for (Iterator<String> keys = input.keys(); keys.hasNext(); ) {
            String key = keys.next();
            if (plural) {
                if (!key.matches("zero|one|two|few|many|other")) throw new JSONException("Invalid plural");
            } else {
                validateKey(key);
            }
            entries.put(key, text(input, key, 4000));
        }
        return entries;
    }

    private static void validateKey(String key) throws JSONException {
        if (!key.matches("[a-z][a-z0-9_]{0,119}")) throw new JSONException("Invalid resource key");
    }

    private static String validTag(JSONObject item) throws JSONException {
        String tag = item.getString("tag");
        Locale locale = Locale.forLanguageTag(tag);
        if (locale.getLanguage().isEmpty() || !tag.equals(canonicalTag(locale))
                || tag.length() > 40 || !tag.matches("[A-Za-z0-9-]+")) {
            throw new JSONException("Invalid language tag");
        }
        return tag;
    }

    static String canonicalTag(Locale locale) {
        if ("zh".equals(locale.getLanguage())) {
            String script = locale.getScript();
            String country = locale.getCountry();
            boolean traditional = "Hant".equals(script)
                    || (!"Hans".equals(script) && ("TW".equals(country)
                            || "HK".equals(country) || "MO".equals(country)));
            return traditional ? "zh-TW" : "zh-CN";
        }
        return "en".equals(locale.getLanguage()) ? "en" : locale.stripExtensions().toLanguageTag();
    }

    private static String text(JSONObject item, String key, int maxLength) throws JSONException {
        Object value = item.get(key);
        if (!(value instanceof String)) throw new JSONException("Expected language text");
        String text = (String) value;
        if (text.trim().isEmpty() || text.length() > maxLength || text.indexOf('\0') >= 0) {
            throw new JSONException("Invalid language text");
        }
        return text;
    }
}

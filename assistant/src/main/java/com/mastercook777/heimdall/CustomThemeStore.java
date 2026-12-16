package com.mastercook777.heimdall;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** App-local theme recipes. Profiles reference their stable IDs. */
final class CustomThemeStore {
    private static final String PREFS = "heimdall_custom_themes";
    private static final int RECIPE_VERSION = 1;
    private static final String LOCAL_PREFIX = "local.";
    private static final String DELETED_PREFIX = "deleted.";
    private static final Pattern LOCAL_ID = Pattern.compile(
            "local\\.[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    static final int MAX_NAME_LENGTH = 48;

    private static Map<String, SavedTheme> cache;
    private static SharedPreferences cachedPreferences;

    private CustomThemeStore() {
    }

    static final class Recipe {
        final String baseId;
        final Integer background;
        final Integer surface;
        final Integer accent;
        final Integer border;
        final Integer text;
        final Integer touchSurface;
        final boolean matchAccentLighting;

        Recipe(String baseId, Integer background, Integer surface, Integer accent) {
            this(baseId, background, surface, accent, null, null, false);
        }

        Recipe(String baseId, Integer background, Integer surface, Integer accent,
                Integer border, Integer text, boolean matchAccentLighting) {
            this(baseId, background, surface, accent, border, text, null, matchAccentLighting);
        }

        Recipe(String baseId, Integer background, Integer surface, Integer accent,
                Integer border, Integer text, Integer touchSurface, boolean matchAccentLighting) {
            this.baseId = baseId;
            this.background = background;
            this.surface = surface;
            this.accent = accent;
            this.border = border;
            this.text = text;
            this.touchSurface = touchSurface;
            this.matchAccentLighting = matchAccentLighting;
        }

        boolean hasColors() {
            return background != null || surface != null || accent != null
                    || border != null || text != null || touchSurface != null || matchAccentLighting;
        }
    }

    static final class SavedTheme {
        final String id;
        final String name;
        final Recipe recipe;
        final ResolvedTheme theme;

        SavedTheme(String id, String name, Recipe recipe) {
            this.id = id;
            this.name = name;
            this.recipe = recipe;
            ResolvedTheme base = ThemeRegistry.resolve(recipe.baseId);
            ThemeDefinition generated = CustomThemeColors.generate(base, recipe).theme.definition;
            theme = new ResolvedTheme(new ThemeDefinition(id, new String[0], generated.family,
                    generated.hardwareAccent, generated.palette, generated.componentColors,
                    generated.semanticStates, generated.materials, generated.glassColors,
                    generated.cncColors, generated.displayNameRes));
        }
    }

    static boolean isLocalId(String id) {
        return id != null && LOCAL_ID.matcher(id).matches();
    }

    static synchronized SavedTheme find(Context context, String id) {
        return isLocalId(id) ? load(preferences(context)).get(id) : null;
    }

    static synchronized List<SavedTheme> list(Context context) {
        List<SavedTheme> themes = new ArrayList<>(load(preferences(context)).values());
        themes.sort(Comparator.comparing((SavedTheme theme) -> theme.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(theme -> theme.id));
        return themes;
    }

    static synchronized SavedTheme save(Context context, String title, Recipe recipe) {
        return recipe == null || !recipe.hasColors() ? null
                : write(context, LOCAL_PREFIX + UUID.randomUUID(), title, recipe);
    }

    static synchronized SavedTheme update(Context context, String id, String title, Recipe recipe) {
        return find(context, id) == null ? null : write(context, id, title, recipe);
    }

    static synchronized boolean delete(Context context, String id) {
        SavedTheme old = find(context, id);
        if (old == null) {
            return false;
        }
        SharedPreferences preferences = preferences(context);
        String encoded = preferences.getString(id, null);
        // Keep only the fallback ID so existing Profiles resolve after restart without rewriting them.
        String fallbackKey = DELETED_PREFIX + id;
        if (!preferences.edit().remove(id).putString(fallbackKey, old.recipe.baseId).commit()) {
            preferences.edit().putString(id, encoded).remove(fallbackKey).apply();
            return false;
        }
        cache.remove(id);
        return true;
    }

    static String deletedBaseId(Context context, String id) {
        if (!isLocalId(id)) {
            return "";
        }
        try {
            String base = preferences(context).getString(DELETED_PREFIX + id, "");
            return ThemeRegistry.isKnown(base) ? ThemeRegistry.canonicalId(base) : "";
        } catch (ClassCastException ignored) {
            return "";
        }
    }

    static synchronized String portableBaseId(Context context, String id) {
        SavedTheme theme = find(context, id);
        return theme == null ? deletedBaseId(context, id) : theme.recipe.baseId;
    }

    private static SavedTheme write(Context context, String id, String title, Recipe recipe) {
        String name = title == null ? "" : title.trim();
        if (!validName(name) || !validRecipe(recipe)) {
            return null;
        }
        SharedPreferences preferences = preferences(context);
        Map<String, SavedTheme> themes = load(preferences);
        String previous = preferences.getString(id, null);
        try {
            JSONObject stored = new JSONObject();
            stored.put("version", RECIPE_VERSION);
            stored.put("name", name);
            stored.put("base", recipe.baseId);
            stored.put("background", recipe.background);
            stored.put("surface", recipe.surface);
            stored.put("accent", recipe.accent);
            stored.put("border", recipe.border);
            stored.put("text", recipe.text);
            stored.put("touchSurface", recipe.touchSurface);
            if (recipe.matchAccentLighting) {
                stored.put("matchAccentLighting", true);
            }
            SavedTheme theme = new SavedTheme(id, name, recipe);
            if (!preferences.edit().putString(id, stored.toString()).commit()) {
                preferences.edit().putString(id, previous).apply();
                return null;
            }
            themes.put(id, theme);
            return theme;
        } catch (JSONException ignored) {
            return null;
        }
    }

    static boolean validName(String name) {
        return name != null && !name.isEmpty() && name.length() <= MAX_NAME_LENGTH;
    }

    private static Map<String, SavedTheme> load(SharedPreferences preferences) {
        if (cache != null && cachedPreferences == preferences) {
            return cache;
        }
        Map<String, SavedTheme> themes = new LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            if (!isLocalId(entry.getKey()) || !(entry.getValue() instanceof String)) {
                continue;
            }
            try {
                JSONObject stored = new JSONObject((String) entry.getValue());
                String name = stored.getString("name").trim();
                Recipe recipe = new Recipe(stored.getString("base"), readColor(stored, "background"),
                        readColor(stored, "surface"), readColor(stored, "accent"),
                        readColor(stored, "border"), readColor(stored, "text"),
                        readColor(stored, "touchSurface"),
                        stored.optBoolean("matchAccentLighting", false));
                if (stored.getInt("version") == RECIPE_VERSION && validName(name)
                        && validRecipe(recipe)) {
                    themes.put(entry.getKey(), new SavedTheme(entry.getKey(), name, recipe));
                }
            } catch (JSONException ignored) {
                // One damaged recipe must not hide the rest of the local library.
            }
        }
        cache = themes;
        cachedPreferences = preferences;
        return themes;
    }

    private static Integer readColor(JSONObject stored, String key) throws JSONException {
        if (!stored.has(key)) {
            return null;
        }
        Object value = stored.get(key);
        if (!(value instanceof Integer) || !validColor((Integer) value)) {
            throw new JSONException("Invalid color");
        }
        return (Integer) value;
    }

    private static boolean validRecipe(Recipe recipe) {
        return recipe != null && ThemeRegistry.isKnown(recipe.baseId)
                && recipe.baseId.equals(ThemeRegistry.canonicalId(recipe.baseId))
                && validColor(recipe.background) && validColor(recipe.surface) && validColor(recipe.accent)
                && validColor(recipe.border) && validColor(recipe.text) && validColor(recipe.touchSurface);
    }

    private static boolean validColor(Integer color) {
        return color == null || (color >>> 24) == 255;
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}

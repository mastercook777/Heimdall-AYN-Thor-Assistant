package com.mastercook777.heimdall;

import android.os.Bundle;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

/** Profile-scoped draft for macro placement and mapping protection. */
final class MacroSettingsDraft {
    private final String profileId;
    private final WidgetLayout modules;
    boolean protectMapping;
    String selectedItemId;

    MacroSettingsDraft(GameProfile profile) {
        profileId = profile.safeProfileId();
        modules = new WidgetLayout();
        for (WidgetLayout.Item item : profile.safeWidgetLayout().items) {
            if (WidgetLayout.TYPE_MACRO_GROUP.equals(item.type)) modules.items.add(item.copy());
        }
        protectMapping = profile.protectThorMappingDuringEnhancedTouch;
    }

    boolean belongsTo(GameProfile profile) {
        return profile != null && profileId.equals(profile.safeProfileId());
    }

    List<WidgetLayout.Item> modules() {
        return modules.items;
    }

    WidgetLayout.Item selected() {
        if (modules.items.isEmpty()) return null;
        WidgetLayout.Item item = modules.findItemById(selectedItemId);
        if (item == null) {
            item = modules.items.get(0);
            selectedItemId = item.itemId;
        }
        return item;
    }

    boolean hasChanges(GameProfile profile) {
        if (!belongsTo(profile)) return false;
        if (protectMapping != profile.protectThorMappingDuringEnhancedTouch) return true;
        WidgetLayout saved = profile.safeWidgetLayout();
        for (WidgetLayout.Item item : modules.items) {
            if (!sameSettings(item, saved.findItemById(item.itemId))) return true;
        }
        return false;
    }

    void reset() {
        protectMapping = true;
        int start = 0;
        for (WidgetLayout.Item item : modules.items) {
            item.macroStart = Math.min(23, start);
            item.macroCount = 4;
            item.macroColumns = 2;
            item.macroRows = 2;
            item.macroRightHandPriority = true;
            item.macroIconOnly = false;
            normalize(item);
            start += 4;
        }
    }

    boolean applyTo(GameProfile profile, WidgetLayout gridDraft) {
        if (!belongsTo(profile)) return false;
        WidgetLayout saved = profile.safeWidgetLayout();
        for (WidgetLayout.Item item : modules.items) {
            WidgetLayout.Item target = saved.findItemById(item.itemId);
            if (target == null || !WidgetLayout.TYPE_MACRO_GROUP.equals(target.type)) return false;
        }
        int required = profile.macroCount;
        for (WidgetLayout.Item item : modules.items) {
            WidgetLayout.Item target = saved.findItemById(item.itemId);
            if (sameSettings(item, target)) continue;
            WidgetLayout.Item pending = gridDraft == null ? null : gridDraft.findItemById(item.itemId);
            if (pending != null && WidgetLayout.TYPE_MACRO_GROUP.equals(pending.type)
                    && sameSettings(pending, target)) {
                copySettings(item, pending);
            }
            copySettings(item, target);
            required = Math.max(required, item.macroStart + item.macroCount);
        }
        if (required > profile.macroCount) profile.setMacroCount(required);
        profile.protectThorMappingDuringEnhancedTouch = protectMapping;
        return true;
    }

    Bundle instanceState() {
        Bundle bundle = new Bundle();
        bundle.putString("owner", profileId);
        bundle.putString("selected", selectedItemId);
        bundle.putBoolean("protect", protectMapping);
        try {
            bundle.putString("modules", modules.toJson().toString());
        } catch (JSONException invalid) {
            return null;
        }
        return bundle;
    }

    static MacroSettingsDraft restore(GameProfile profile, Bundle bundle) {
        if (profile == null || bundle == null
                || !profile.safeProfileId().equals(bundle.getString("owner"))) return null;
        String serialized = bundle.getString("modules");
        if (serialized == null) return null;
        try {
            WidgetLayout restored = WidgetLayout.fromJson(new JSONObject(serialized));
            MacroSettingsDraft draft = new MacroSettingsDraft(profile);
            for (WidgetLayout.Item item : draft.modules.items) {
                WidgetLayout.Item previous = restored.findItemById(item.itemId);
                if (previous != null && WidgetLayout.TYPE_MACRO_GROUP.equals(previous.type)) {
                    copySettings(previous, item);
                }
            }
            draft.selectedItemId = bundle.getString("selected");
            draft.protectMapping = bundle.getBoolean("protect", draft.protectMapping);
            return draft;
        } catch (JSONException invalid) {
            return null;
        }
    }

    static int columns(WidgetLayout.Item item) {
        return Math.min(item.macroColumns, item.macroCount);
    }

    static int rows(WidgetLayout.Item item) {
        return Math.max(item.macroRows, (item.macroCount + columns(item) - 1) / columns(item));
    }

    static void normalize(WidgetLayout.Item item) {
        item.macroCount = Math.max(1, Math.min(item.macroCount, 24 - item.macroStart));
        item.macroColumns = Math.max(columns(item), (item.macroCount + 5) / 6);
        item.macroRows = Math.min(6, rows(item));
    }

    private static boolean sameSettings(WidgetLayout.Item first, WidgetLayout.Item second) {
        return second != null && first.macroStart == second.macroStart
                && first.macroCount == second.macroCount && first.macroColumns == second.macroColumns
                && first.macroRows == second.macroRows
                && first.macroRightHandPriority == second.macroRightHandPriority
                && first.macroIconOnly == second.macroIconOnly;
    }

    private static void copySettings(WidgetLayout.Item source, WidgetLayout.Item target) {
        target.macroStart = source.macroStart;
        target.macroCount = source.macroCount;
        target.macroColumns = source.macroColumns;
        target.macroRows = source.macroRows;
        target.macroRightHandPriority = source.macroRightHandPriority;
        target.macroIconOnly = source.macroIconOnly;
        target.hasMacroConfig = true;
    }
}

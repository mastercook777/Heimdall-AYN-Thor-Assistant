package com.mastercook777.heimdall;

import android.os.Bundle;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A settings session owns one draft per saved Portal, keyed by its layout item ID. */
final class PortalSettingsDraft {
    static final int REGION = 1;
    static final int ZOOM = 1 << 1;
    static final int SHAPE = 1 << 2;
    static final int MODE = 1 << 3;
    static final int FPS = 1 << 4;

    private final String profileId;
    private final List<Entry> entries;
    private Entry selected;
    boolean displayOptionsExpanded;

    PortalSettingsDraft(GameProfile profile) {
        profileId = profile.safeProfileId();
        List<Entry> portals = new ArrayList<>();
        for (WidgetLayout.Item item : profile.safeWidgetLayout().findItems(WidgetLayout.TYPE_MAGNIFIER)) {
            portals.add(new Entry(item.copy()));
        }
        entries = Collections.unmodifiableList(portals);
        selected = entries.isEmpty() ? null : entries.get(0);
    }

    boolean belongsTo(GameProfile profile) {
        return profile != null && profileId.equals(profile.safeProfileId());
    }

    List<Entry> entries() {
        return entries;
    }

    Entry selected() {
        return selected;
    }

    void select(Entry entry) {
        if (entries.contains(entry)) selected = entry;
    }

    Entry find(String itemId) {
        for (Entry entry : entries) {
            if (entry.item.itemId.equals(itemId)) return entry;
        }
        return null;
    }

    WidgetLayout.Item savedItem(GameProfile profile, Entry entry) {
        if (!belongsTo(profile) || entry == null) return null;
        WidgetLayout.Item item = profile.safeWidgetLayout().findItemById(entry.item.itemId);
        return item != null && WidgetLayout.TYPE_MAGNIFIER.equals(item.type) ? item : null;
    }

    boolean hasChanges(GameProfile profile) {
        for (Entry entry : entries) {
            if (entry.dirtyMask(savedItem(profile, entry)) != 0) return true;
        }
        return false;
    }

    Bundle saveState() throws JSONException {
        Bundle state = new Bundle();
        state.putString("profile", profileId);
        state.putString("selected", selected == null ? null : selected.item.itemId);
        state.putBoolean("expanded", displayOptionsExpanded);
        ArrayList<Bundle> edits = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry.touched == 0) continue;
            Bundle edit = new Bundle();
            edit.putString("item", entry.item.toJson().toString());
            edit.putInt("fields", entry.touched);
            edits.add(edit);
        }
        state.putParcelableArrayList("edits", edits);
        return state;
    }

    static PortalSettingsDraft restore(GameProfile profile, Bundle state) throws JSONException {
        if (state == null || !profile.safeProfileId().equals(state.getString("profile"))) return null;
        PortalSettingsDraft draft = new PortalSettingsDraft(profile);
        ArrayList<Bundle> edits = state.getParcelableArrayList("edits");
        if (edits != null) {
            for (Bundle edit : edits) {
                draft.restoreEdit(WidgetLayout.Item.fromJson(new JSONObject(edit.getString("item"))),
                        edit.getInt("fields"));
            }
        }
        draft.select(draft.find(state.getString("selected")));
        draft.displayOptionsExpanded = state.getBoolean("expanded");
        return draft;
    }

    void restoreEdit(WidgetLayout.Item item, int fields) {
        Entry entry = find(item.itemId);
        if (entry == null || !WidgetLayout.TYPE_MAGNIFIER.equals(item.type)) return;
        new Entry(item).copyTo(entry.item, fields);
        entry.touched = fields;
    }

    static final class Entry {
        final WidgetLayout.Item item;
        int touched;

        Entry(WidgetLayout.Item item) {
            this.item = item;
        }

        void resetDisplayAndMode() {
            item.magnifierFps = 30;
            item.magnifierZoom = 1f;
            item.magnifierMode = WidgetLayout.MAGNIFIER_MODE_VIEW;
            item.magnifierShape = WidgetLayout.MAGNIFIER_SHAPE_RECTANGLE;
            touched |= FPS | ZOOM | MODE | SHAPE;
        }

        int dirtyMask(WidgetLayout.Item saved) {
            if (saved == null) return touched;
            int different = 0;
            if (WidgetLayout.normalizeMagnifierFps(saved.magnifierFps) != item.magnifierFps) {
                different |= FPS;
            }
            if (Math.abs(WidgetLayout.normalizeMagnifierZoom(saved.magnifierZoom)
                    - item.magnifierZoom) > 0.0001f) different |= ZOOM;
            if (!WidgetLayout.normalizeMagnifierShape(saved.magnifierShape).equals(item.magnifierShape)) {
                different |= SHAPE;
            }
            if (!WidgetLayout.normalizeMagnifierMode(saved.magnifierMode).equals(item.magnifierMode)) {
                different |= MODE;
            }
            if (Math.abs(saved.magnifierLeft - item.magnifierLeft) > 0.0001f
                    || Math.abs(saved.magnifierTop - item.magnifierTop) > 0.0001f
                    || Math.abs(saved.magnifierRight - item.magnifierRight) > 0.0001f
                    || Math.abs(saved.magnifierBottom - item.magnifierBottom) > 0.0001f
                    || Math.abs(saved.magnifierAspectRatio - item.magnifierAspectRatio) > 0.0001f) {
                different |= REGION;
            }
            return different & touched;
        }

        void copyTo(WidgetLayout.Item target, int fields) {
            if ((fields & FPS) != 0) target.magnifierFps = WidgetLayout.normalizeMagnifierFps(item.magnifierFps);
            if ((fields & ZOOM) != 0) target.magnifierZoom = WidgetLayout.normalizeMagnifierZoom(item.magnifierZoom);
            if ((fields & SHAPE) != 0) target.magnifierShape = WidgetLayout.normalizeMagnifierShape(item.magnifierShape);
            if ((fields & MODE) != 0) target.magnifierMode = WidgetLayout.normalizeMagnifierMode(item.magnifierMode);
            if ((fields & REGION) != 0) {
                target.magnifierLeft = item.magnifierLeft;
                target.magnifierTop = item.magnifierTop;
                target.magnifierRight = item.magnifierRight;
                target.magnifierBottom = item.magnifierBottom;
                target.magnifierAspectRatio = item.magnifierAspectRatio;
            }
        }
    }
}

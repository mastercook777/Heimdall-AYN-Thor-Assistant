package com.mastercook777.heimdall;

import java.util.List;

/** Opt-in schemes for the current Profile. Legacy defaults and imports use WidgetLayout. */
enum HomeLayoutPreset {
    STARTER("home_starter_v1", R.string.home_layout_starter, R.string.home_layout_starter_detail),
    ACTION("home_action_v1", R.string.home_layout_action, R.string.home_layout_action_detail),
    REFERENCE("home_reference_v1", R.string.home_layout_reference, R.string.home_layout_reference_detail);

    private final String key;
    final int title;
    final int detail;

    HomeLayoutPreset(String key, int title, int detail) {
        this.key = key;
        this.title = title;
        this.detail = detail;
    }

    WidgetLayout create(WidgetLayout current) {
        WidgetLayout layout = new WidgetLayout();
        layout.preset = key;
        switch (this) {
            case STARTER:
                layout.items.add(quickActions(0, 0, 4, 4, true));
                layout.items.add(macros(0, 4, 4, 4, 1, 2));
                layout.items.add(place(current, WidgetLayout.TYPE_TOUCHPAD, 4, 0, 8, 8));
                break;
            case ACTION:
                layout.items.add(place(current, WidgetLayout.TYPE_TOUCHPAD, 0, 0, 5, 8));
                layout.items.add(macros(5, 0, 7, 6, 2, 3));
                layout.items.add(quickActions(5, 6, 7, 2, false));
                break;
            case REFERENCE:
                layout.items.add(place(current, WidgetLayout.TYPE_CANVAS, 0, 0, 6, 8));
                layout.items.add(place(current, WidgetLayout.TYPE_TOUCHPAD, 6, 0, 6, 5));
                layout.items.add(quickActions(6, 5, 6, 3, true));
                break;
        }
        layout.sanitize();
        return layout;
    }

    private static WidgetLayout.Item place(WidgetLayout current, String type,
                                            int x, int y, int w, int h) {
        List<WidgetLayout.Item> matches = current.findItems(type);
        if (matches.size() != 1) return new WidgetLayout.Item(type, x, y, w, h);

        WidgetLayout.Item item = matches.get(0).copy();
        item.x = x;
        item.y = y;
        item.w = w;
        item.h = h;
        return item;
    }

    private static WidgetLayout.Item macros(int x, int y, int w, int h, int columns, int rows) {
        WidgetLayout.Item item = new WidgetLayout.Item(WidgetLayout.TYPE_MACRO_GROUP, x, y, w, h);
        item.macroStart = 0;
        item.macroCount = columns * rows;
        item.macroColumns = columns;
        item.macroRows = rows;
        item.macroRightHandPriority = true;
        return item;
    }

    private static WidgetLayout.Item quickActions(int x, int y, int w, int h, boolean volume) {
        WidgetLayout.Item item = new WidgetLayout.Item(WidgetLayout.TYPE_QUICK_ACTIONS, x, y, w, h);
        item.quickActions = QuickActionsConfig.legacyDefault();
        item.quickActions.mediaVolume = volume;
        return item;
    }
}

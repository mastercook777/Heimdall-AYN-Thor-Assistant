package com.mastercook777.heimdall;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Image-first Gallery surface. The Activity owns resource and save decisions. */
@SuppressLint("ViewConstructor")
final class GalleryMediaGrid extends FrameLayout {
    static final class Item {
        final Uri uri;
        final String title;
        final String detail;
        final CanvasConfig canvas;
        final boolean removable;

        Item(Uri uri, String title, String detail, CanvasConfig canvas, boolean removable) {
            this.uri = uri;
            this.title = title;
            this.detail = detail;
            this.canvas = canvas;
            this.removable = removable;
        }
    }

    private final List<Item> items = new ArrayList<>();
    private final GridView grid;
    private final TextView empty;
    private final BaseAdapter adapter;
    private final Consumer<Item> open;

    GalleryMediaGrid(Context context, Consumer<Item> open) {
        super(context);
        this.open = open;

        grid = new GridView(context);
        grid.setNumColumns(2);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(dp(12));
        grid.setVerticalSpacing(dp(10));
        grid.setPadding(0, dp(4), 0, dp(8));
        grid.setClipToPadding(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setSelector(android.R.color.transparent);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return items.size(); }
            @Override public Object getItem(int position) { return items.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View old, ViewGroup parent) {
                View card = old == null ? createTile() : old;
                bindTile((TileHolder) card.getTag(), items.get(position));
                return card;
            }
        };
        grid.setAdapter(adapter);
        addView(grid, new LayoutParams(-1, -1));

        empty = new TextView(context);
        empty.setGravity(Gravity.CENTER);
        empty.setTextSize(13);
        empty.setTextColor(HeimdallUi.mutedTextColor(context));
        empty.setPadding(dp(32), dp(24), dp(32), dp(24));
        LayoutParams emptyParams = new LayoutParams(-1, -2, Gravity.CENTER);
        emptyParams.setMargins(dp(8), 0, dp(8), 0);
        addView(empty, emptyParams);
        showMessage(UiText.string(context, R.string.gallery_loading));
    }

    void showMessage(String message) {
        items.clear();
        adapter.notifyDataSetChanged();
        empty.setText(message);
        empty.setVisibility(VISIBLE);
        grid.setVisibility(GONE);
    }

    void showItems(List<Item> incoming, String emptyMessage) {
        items.clear();
        if (incoming != null) items.addAll(incoming);
        adapter.notifyDataSetChanged();
        empty.setText(emptyMessage);
        empty.setVisibility(items.isEmpty() ? VISIBLE : GONE);
        grid.setVisibility(items.isEmpty() ? GONE : VISIBLE);
    }

    private static final class TileHolder {
        LinearLayout tile;
        ImageView image;
        TextView previewState;
        TextView title;
    }

    private View createTile() {
        Context context = getContext();
        TileHolder holder = new TileHolder();
        LinearLayout tile = new LinearLayout(context);
        holder.tile = tile;
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setForeground(LibraryPageUi.feedback(context));
        tile.setFocusable(true);
        tile.setLayoutParams(new AbsListView.LayoutParams(-1, dp(170)));

        FrameLayout preview = new FrameLayout(context);
        preview.setBackgroundColor(HeimdallUi.componentColors(context).fullscreenBackground);
        ImageView image = new ImageView(context);
        holder.image = image;
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.addView(image, new LayoutParams(-1, -1));
        TextView previewState = LibraryPageUi.label(context, "", HeimdallUi.TYPE_HELP, false);
        holder.previewState = previewState;
        previewState.setGravity(Gravity.CENTER);
        preview.addView(previewState, new LayoutParams(-1, -1));
        tile.addView(preview, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView title = LibraryPageUi.label(context, "", HeimdallUi.TYPE_BODY, false);
        holder.title = title;
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        title.setPadding(dp(2), 0, dp(2), 0);
        title.setMinHeight(dp(34));
        title.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        tile.addView(title, new LinearLayout.LayoutParams(-1, -2));
        tile.setTag(holder);
        return tile;
    }

    private void bindTile(TileHolder holder, Item item) {
        holder.title.setText(item.title);
        holder.tile.setOnClickListener(view -> open.accept(item));
        holder.tile.setContentDescription(item.detail.isEmpty() ? item.title
                : item.title + ", " + item.detail);
        UiText.setText(holder.previewState, R.string.gallery_loading_preview);
        holder.previewState.setVisibility(VISIBLE);
        GalleryThumbnailLoader.load(getContext(), item.uri, holder.image, available -> {
            holder.previewState.setVisibility(available ? GONE : VISIBLE);
            if (!available) UiText.setText(holder.previewState, R.string.gallery_image_unavailable);
        });
    }


    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

package com.mastercook777.heimdall;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.widget.Switch;

/** A full-width binary setting. Its host owns the draft and when it is saved. */
final class SettingsSwitch extends Switch {
    SettingsSwitch(Context context) {
        super(context);
        int accent = HeimdallUi.accent(context);
        int unchecked = HeimdallUi.componentColors(context).controlUnchecked;
        int onThumb = Color.luminance(accent) > 0.30f ? Color.BLACK : Color.WHITE;
        int thumbInset = HeimdallUi.dp(context, 3);
        int trackWidth = HeimdallUi.dp(context, 46);
        int trackHeight = HeimdallUi.dp(context, 26);
        int edge = HeimdallUi.dp(context, 1);
        int[][] states = {
                {-android.R.attr.state_enabled, android.R.attr.state_checked},
                {-android.R.attr.state_enabled},
                {android.R.attr.state_checked},
                {}
        };
        GradientDrawable track = new GradientDrawable() {
            @Override
            public boolean getPadding(Rect padding) {
                padding.set(thumbInset, 0, thumbInset, 0);
                return true;
            }
        };
        track.setColor(new ColorStateList(states, new int[]{
                withOpacity(accent, 0.32f), withOpacity(unchecked, 0.16f),
                accent, withOpacity(unchecked, 0.32f)
        }));
        track.setStroke(edge, new ColorStateList(states, new int[]{
                Color.TRANSPARENT, withOpacity(unchecked, 0.20f),
                Color.TRANSPARENT, withOpacity(unchecked, 0.58f)
        }));
        track.setSize(trackWidth, trackHeight);
        track.setCornerRadius(trackHeight / 2f);
        setTrackDrawable(track);
        setTrackTintList(null);

        GradientDrawable thumb = new GradientDrawable();
        thumb.setColor(new ColorStateList(states, new int[]{
                withOpacity(onThumb, 0.52f), withOpacity(Color.WHITE, 0.52f),
                onThumb, Color.WHITE
        }));
        thumb.setStroke(edge, new ColorStateList(states, new int[]{
                Color.TRANSPARENT, withOpacity(unchecked, 0.24f),
                Color.TRANSPARENT, withOpacity(unchecked, 0.48f)
        }));
        thumb.setShape(GradientDrawable.OVAL);
        int thumbSize = trackHeight - 2 * thumbInset;
        thumb.setSize(thumbSize, thumbSize);
        // Center the circle inside the switch bounds without shrinking the track's optical bounds.
        LayerDrawable thumbLayer = new LayerDrawable(new Drawable[]{thumb});
        thumbLayer.setLayerSize(0, thumbSize, thumbSize);
        thumbLayer.setLayerGravity(0, Gravity.CENTER);
        setThumbDrawable(thumbLayer);
        setThumbTintList(null);
        setShowText(false);
        setSplitTrack(false);
        setSwitchMinWidth(trackWidth);
        setSwitchPadding(HeimdallUi.dp(context, 12));
        setMinHeight(HeimdallUi.dp(context, 48));
        setPaddingRelative(HeimdallUi.dp(context, 2), HeimdallUi.dp(context, 4),
                HeimdallUi.dp(context, 2), HeimdallUi.dp(context, 4));
        setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        setTextSize(HeimdallUi.TYPE_BODY);
        setTypeface(HeimdallUi.typeface(false));
        setTextColor(new ColorStateList(
                new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{HeimdallUi.mutedTextColor(context), HeimdallUi.textColor(context)}));
        setBackground(LibraryPageUi.feedback(context));
    }

    private static int withOpacity(int color, float opacity) {
        return (color & 0x00ffffff) | (Math.round(Color.alpha(color) * opacity) << 24);
    }
}

package com.mastercook777.heimdall;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DateFormat;
import java.util.Date;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

final class GuideAskHistoryPanel extends LinearLayout {
    private final LinearLayout entries;
    private final Consumer<String> openSource;
    private final BiConsumer<String, Runnable> confirmDelete;
    private final Consumer<JSONObject> onDeleted;
    private final TextView feedback;
    private boolean deleting;

    GuideAskHistoryPanel(Context context, Consumer<String> openSource,
            BiConsumer<String, Runnable> confirmDelete, Consumer<JSONObject> onDeleted) {
        super(context);
        this.openSource = openSource;
        this.confirmDelete = confirmDelete;
        this.onDeleted = onDeleted;
        setOrientation(VERTICAL);
        feedback = label("", false);
        feedback.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        feedback.setVisibility(GONE);
        addView(feedback);
        ScrollView list = new ScrollView(context);
        entries = new LinearLayout(context);
        entries.setOrientation(VERTICAL);
        list.addView(entries, new ScrollView.LayoutParams(-1, -2));
        addView(list, new LayoutParams(-1, 0, 1));
        GuideAskArchive.readSaved(context, this::display);
    }

    private void display(JSONArray rows) {
        if (!isAttachedToWindow()) return;
        feedback.setVisibility(GONE);
        entries.removeAllViews();
        if (rows == null || rows.length() == 0) {
            entries.addView(label(getContext().getString(rows == null
                    ? R.string.guide_ask_history_failed : R.string.guide_ask_history_empty), false));
            return;
        }
        DateFormat date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) continue;
            if (entries.getChildCount() > 0) entries.addView(LibraryPageUi.divider(getContext()));
            String time = date.format(new Date(row.optLong("time")));
            String game = row.optString("game");
            String subtitle = game.isEmpty() ? time : game + "  \u00b7  " + time;
            LinearLayout details = new LinearLayout(getContext());
            details.setOrientation(VERTICAL);
            details.setPaddingRelative(dp(34), 0, dp(6), dp(5));
            details.setVisibility(GONE);
            entries.addView(LibraryPageUi.row(getContext(), R.drawable.ic_guide,
                    row.optString("question"), subtitle,
                    () -> details.setVisibility(details.getVisibility() == VISIBLE ? GONE : VISIBLE),
                    null));
            String answer = row.optString("answer");
            details.addView(label(answer.isEmpty()
                    ? getContext().getString(R.string.guide_ask_history_unanswered) : answer, false));
            JSONArray sources = row.optJSONArray("sources");
            if (sources != null && sources.length() > 0) {
                addSourceDisclosure(details, sources);
            } else if (!answer.isEmpty()) {
                details.addView(label(getContext().getString(R.string.guide_ask_unverified), false));
            }
            details.addView(deleteButton(row), new LayoutParams(-2, dp(44)));
            entries.addView(details, new LayoutParams(-1, -2));
        }
    }

    private Button deleteButton(JSONObject row) {
        Context context = getContext();
        String description = context.getString(R.string.guide_ask_history_delete);
        return LibraryPageUi.action(context, description, () -> {
            if (!deleting) confirmDelete.accept(row.optString("question"), () -> delete(row));
        });
    }

    private void delete(JSONObject row) {
        if (deleting || !isAttachedToWindow()) return;
        deleting = true;
        GuideAskArchive.deleteSaved(getContext(), row, updated -> {
            deleting = false;
            if (updated != null) {
                onDeleted.accept(row);
                display(updated);
            } else if (isAttachedToWindow()) {
                feedback.setText(R.string.guide_ask_history_delete_failed);
                feedback.setVisibility(VISIBLE);
            }
        });
    }

    private void addSourceDisclosure(LinearLayout details, JSONArray sources) {
        LinearLayout references = new LinearLayout(getContext());
        references.setOrientation(VERTICAL);
        references.setVisibility(GONE);
        Button disclose = LibraryPageUi.action(getContext(),
                getContext().getString(R.string.guide_ask_open_source),
                () -> references.setVisibility(references.getVisibility() == VISIBLE ? GONE : VISIBLE));
        details.addView(disclose, new LayoutParams(-2, dp(44)));
        details.addView(references, new LayoutParams(-1, -2));
        for (int j = 0; j < sources.length(); j++) {
                JSONObject source = sources.optJSONObject(j);
                if (source == null) continue;
                String url = GuideAskWebSources.profileUrl(source.optString("url"));
                String title = source.optString("title");
                if (url != null) {
                    Button link = HeimdallUi.baseButton(getContext(), title.isEmpty()
                            ? getContext().getString(R.string.guide_ask_open_source) : title,
                            () -> openSource.accept(url));
                    HeimdallUi.applySectionButton(getContext(), link, false);
                    link.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                    LayoutParams params = new LayoutParams(-1, dp(44));
                    params.bottomMargin = dp(6);
                    references.addView(link, params);
                } else if (!title.isEmpty()) {
                    TextView sourceLabel = label(title, false);
                    sourceLabel.setTextColor(HeimdallUi.mutedTextColor(getContext()));
                    references.addView(sourceLabel);
                }
        }
    }

    private TextView label(String text, boolean emphasized) {
        TextView label = new TextView(getContext());
        label.setText(text);
        label.setTextColor(HeimdallUi.textColor(getContext()));
        label.setTextSize(emphasized ? HeimdallUi.TYPE_SECTION_TITLE : HeimdallUi.TYPE_BODY);
        label.setTypeface(HeimdallUi.typeface(emphasized));
        label.setPadding(0, dp(4), 0, dp(6));
        return label;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

}

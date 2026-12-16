package com.mastercook777.heimdall;

import android.content.Context;
import android.icu.text.PluralRules;
import android.widget.TextView;

import java.util.IllegalFormatException;
import java.util.Locale;
import java.util.Map;

final class UiText {
    private UiText() {}

    static String string(Context context, int resource, Object... args) {
        LanguagePack pack = LanguagePacks.current(context);
        if (pack != null) {
            String key = context.getResources().getResourceEntryName(resource);
            String value = format(pack, pack.strings.get(key), args);
            if (value != null) return value;
        }
        return args.length == 0 ? context.getString(resource) : context.getString(resource, args);
    }

    static CharSequence text(Context context, int resource) {
        LanguagePack pack = LanguagePacks.current(context);
        if (pack != null) {
            String value = pack.strings.get(context.getResources().getResourceEntryName(resource));
            if (value != null) return value;
        }
        return context.getText(resource);
    }

    static void setText(TextView view, int resource) {
        view.setText(text(view.getContext(), resource));
    }

    static String quantity(Context context, int resource, int count, Object... args) {
        LanguagePack pack = LanguagePacks.current(context);
        if (pack != null) {
            Map<String, String> forms = pack.plurals.get(
                    context.getResources().getResourceEntryName(resource));
            if (forms != null) {
                String form = PluralRules.forLocale(Locale.forLanguageTag(pack.tag)).select(count);
                String value = format(pack, forms.getOrDefault(form, forms.get("other")), args);
                if (value != null) return value;
            }
        }
        return args.length == 0 ? context.getResources().getQuantityString(resource, count)
                : context.getResources().getQuantityString(resource, count, args);
    }

    private static String format(LanguagePack pack, String template, Object[] args) {
        if (template == null || args.length == 0) return template;
        try {
            return String.format(Locale.forLanguageTag(pack.tag), template, args);
        } catch (IllegalFormatException e) {
            return null;
        }
    }
}

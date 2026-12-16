package com.mastercook777.heimdall;

import android.content.Context;
import android.content.ContextWrapper;

/** Supplies a draft theme to the specimen views in the editor. */
final class ThemePreviewContext extends ContextWrapper {
    ResolvedTheme theme;

    ThemePreviewContext(Context context) {
        super(context);
    }
}

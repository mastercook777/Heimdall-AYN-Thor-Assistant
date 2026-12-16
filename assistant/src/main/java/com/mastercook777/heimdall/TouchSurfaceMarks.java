package com.mastercook777.heimdall;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

/** Shared touchpad markings for the runtime surface and its smaller theme specimen. */
final class TouchSurfaceMarks {
    private TouchSurfaceMarks() {}

    static float drawCncFrame(Context context, Canvas canvas, Paint paint, RectF rect,
            float outerRadius, float scale) {
        ThemeCncColors.TouchBorder border = HeimdallUi.cncColors(context).touchBorder;
        RectF shadow = new RectF(rect);
        shadow.inset(dp(context, 1, scale) / 2f, dp(context, 1, scale) / 2f);
        shadow.offset(0f, dp(context, 1, scale));
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(0x32000000);
        canvas.drawRoundRect(shadow, outerRadius, outerRadius, paint);

        RectF shell = new RectF(rect);
        float shellInset = dp(context, 3, scale) / 4f;
        shell.inset(shellInset, shellInset);
        float shellRadius = Math.max(0f, outerRadius - shellInset);
        paint.setShader(new LinearGradient(shell.left, shell.top, shell.right, shell.bottom,
                border.shell,
                new float[]{0f, 0.50f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(shell, shellRadius, shellRadius, paint);

        RectF rim = new RectF(shell);
        float rimInset = dp(context, 2, scale);
        rim.inset(rimInset, rimInset);
        float rimRadius = Math.max(0f, shellRadius - rimInset);
        paint.setShader(new LinearGradient(rim.left, rim.top, rim.right, rim.bottom,
                border.rim,
                new float[]{0f, 0.58f, 0.84f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rim, rimRadius, rimRadius, paint);

        RectF separator = new RectF(rim);
        float separatorInset = dp(context, 3, scale);
        separator.inset(separatorInset, separatorInset);
        float separatorRadius = Math.max(0f, rimRadius - separatorInset);
        paint.setShader(new LinearGradient(separator.left, separator.top,
                separator.right, separator.bottom,
                border.separator,
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(separator, separatorRadius, separatorRadius, paint);
        paint.setShader(null);

        rect.set(separator);
        float faceInset = dp(context, 3, scale) / 4f;
        rect.inset(faceInset, faceInset);
        return Math.max(0f, separatorRadius - faceInset);
    }

    static void drawCorners(Context context, Canvas canvas, Paint paint, RectF bounds,
            float press, float scale, int color) {
        float length = interpolate(dp(context, 28, scale), dp(context, 36, scale), press);
        float inset = dp(context, 12, scale);
        float left = bounds.left + inset;
        float top = bounds.top + inset;
        float right = bounds.right - inset;
        float bottom = bounds.bottom - inset;
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(interpolate(dp(context, 1, scale), dp(context, 2, scale), press));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(color);
        canvas.drawLine(left, top, left + length, top, paint);
        canvas.drawLine(left, top, left, top + length, paint);
        canvas.drawLine(right, top, right - length, top, paint);
        canvas.drawLine(right, top, right, top + length, paint);
        canvas.drawLine(left, bottom, left + length, bottom, paint);
        canvas.drawLine(left, bottom, left, bottom - length, paint);
        canvas.drawLine(right, bottom, right - length, bottom, paint);
        canvas.drawLine(right, bottom, right, bottom - length, paint);
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    static void drawCenter(Context context, Canvas canvas, Paint paint, RectF bounds, float scale) {
        float x = bounds.centerX();
        float y = bounds.centerY();
        ThemeComponentColors colors = HeimdallUi.componentColors(context);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(colors.inputCenterHalo);
        canvas.drawCircle(x, y, dp(context, 28, scale), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(context, 1, scale));
        paint.setColor(colors.inputCenterRing);
        canvas.drawCircle(x, y, dp(context, 20, scale), paint);
        paint.setColor(colors.inputCenterAccentRing);
        canvas.drawCircle(x, y, dp(context, 7, scale), paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(HeimdallUi.inputCenter(context));
        canvas.drawCircle(x, y, dp(context, 3, scale), paint);
    }

    private static float dp(Context context, int size, float scale) {
        return HeimdallUi.dp(context, size) * scale;
    }

    private static float interpolate(float from, float to, float fraction) {
        return from + (to - from) * fraction;
    }
}

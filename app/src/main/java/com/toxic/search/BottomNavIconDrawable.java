package com.toxic.search;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** The navigation glyphs share a 24-unit viewport with optically balanced widths. */
final class BottomNavIconDrawable extends Drawable {
    static final int SIZE_DP = 30;
    private static final float VIEWPORT = 24f;

    private final String icon;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape;

    BottomNavIconDrawable(String icon, int color, boolean selected) {
        this.icon = icon;
        shape = "heart".equals(icon) ? makeHeart() : "visuals".equals(icon) ? makeShirt() : null;
        paint.setColor(color);
        paint.setStrokeWidth("settings".equals(icon) ? 1.9f : 2f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStyle(selected && shape != null ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        float size = Math.min(bounds.width(), bounds.height());
        int saveCount = canvas.save();
        canvas.translate(bounds.exactCenterX() - size / 2f, bounds.exactCenterY() - size / 2f);
        canvas.scale(size / VIEWPORT, size / VIEWPORT);
        if (shape != null) {
            canvas.drawPath(shape, paint);
        } else if ("home".equals(icon)) {
            canvas.drawCircle(9.55f, 10.3f, 5.3f, paint);
            canvas.drawLine(13.6f, 13.8f, 19.6f, 19f, paint);
        } else {
            canvas.drawLine(5f, 5f, 19f, 5f, paint);
            canvas.drawLine(5f, 12f, 19f, 12f, paint);
            canvas.drawLine(5f, 19f, 19f, 19f, paint);
        }
        canvas.restoreToCount(saveCount);
    }

    private static Path makeHeart() {
        Path heart = new Path();
        heart.moveTo(12f, 19f);
        heart.cubicTo(1.30f, 12.27f, 2.91f, 5f, 7.72f, 5f);
        heart.cubicTo(10.40f, 5f, 12f, 7.15f, 12f, 8.5f);
        heart.cubicTo(12f, 7.15f, 13.60f, 5f, 16.28f, 5f);
        heart.cubicTo(21.09f, 5f, 22.70f, 12.27f, 12f, 19f);
        heart.close();
        return heart;
    }

    private static Path makeShirt() {
        Path shirt = new Path();
        shirt.moveTo(6.9f, 6.9f);
        shirt.lineTo(9.6f, 5f);
        shirt.quadTo(12f, 6.9f, 14.4f, 5f);
        shirt.lineTo(17.1f, 6.9f);
        shirt.lineTo(20f, 10.4f);
        shirt.lineTo(17.6f, 13.2f);
        shirt.lineTo(16.4f, 11.8f);
        shirt.lineTo(16.4f, 19f);
        shirt.lineTo(7.6f, 19f);
        shirt.lineTo(7.6f, 11.8f);
        shirt.lineTo(6.4f, 13.2f);
        shirt.lineTo(4f, 10.4f);
        shirt.close();
        return shirt;
    }

    @Override public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}

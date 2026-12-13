package com.toxic.search;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Small, resolution-independent icons shared by the app. */
final class ToxicIcons extends Drawable {
    private final String name;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    ToxicIcons(String name, int color) {
        this.name = name;
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.65f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        float size = Math.min(b.width(), b.height());
        int save = canvas.save();
        canvas.translate(b.left + (b.width() - size) / 2f, b.top + (b.height() - size) / 2f);
        canvas.scale(size / 24f, size / 24f);
        switch (name) {
            case "search":
                canvas.drawCircle(10.5f, 10.5f, 6.5f, paint);
                line(canvas, 15.3f, 15.3f, 20.5f, 20.5f); break;
            case "wifi_off":
                canvas.drawArc(new RectF(2, 4, 22, 24), 228, 84, false, paint);
                canvas.drawArc(new RectF(6, 10, 18, 22), 228, 84, false, paint);
                canvas.drawCircle(12, 19, .65f, paint);
                line(canvas, 3, 3, 21, 21); break;
            case "back":
                path(canvas, 14, 5, 7, 12, 14, 19);
                line(canvas, 7, 12, 21, 12); break;
            case "lock":
                canvas.drawRoundRect(5, 10, 19, 21, 2, 2, paint);
                canvas.drawArc(8, 3, 16, 15, 180, 180, false, paint);
                canvas.drawLine(12, 14, 12, 17, paint);
                break;
            case "unlock":
                canvas.drawRoundRect(5, 10, 19, 21, 2, 2, paint);
                canvas.drawArc(8, 3, 16, 11, 180, 180, false, paint);
                line(canvas, 8, 7, 8, 10);
                line(canvas, 12, 14, 12, 17);
                break;
            case "key":
                canvas.drawCircle(8, 8, 4, paint);
                path(canvas, 11, 11, 19, 19, 21, 17);
                line(canvas, 16, 16, 18, 14);
                break;
            case "member":
                canvas.drawCircle(12, 8, 3.5f, paint);
                Path member = new Path();
                member.moveTo(5, 20);
                member.cubicTo(5, 12, 19, 12, 19, 20);
                canvas.drawPath(member, paint);
                break;
            case "shield":
                Path shield = new Path();
                shield.moveTo(12, 2.5f);
                shield.quadTo(16, 5, 20, 5.5f);
                shield.cubicTo(20, 14, 19, 17.5f, 12, 21.5f);
                shield.cubicTo(5, 17.5f, 4, 14, 4, 5.5f);
                shield.quadTo(8, 5, 12, 2.5f);
                shield.close();
                canvas.drawPath(shield, paint);
                path(canvas, 8.5f, 11.5f, 11, 14, 15.8f, 9);
                break;
            case "crown":
                path(canvas, 3, 7, 8, 11, 12, 5, 16, 11, 21, 7, 18.5f, 17, 5.5f, 17, 3, 7);
                line(canvas, 6, 20, 18, 20);
                break;
            case "close":
                line(canvas, 6, 6, 18, 18); line(canvas, 18, 6, 6, 18); break;
            case "arrow":
                path(canvas, 9, 6, 15, 12, 9, 18); break;
            case "external":
                path(canvas, 13, 4, 20, 4, 20, 11);
                path(canvas, 20, 4, 10, 14);
                path(canvas, 10, 6, 4, 6, 4, 20, 18, 20, 18, 14); break;
            case "home":
                path(canvas, 3, 10, 12, 3, 21, 10, 21, 20, 15, 20, 15, 13, 9, 13, 9, 20, 3, 20, 3, 10); break;
            case "heart":
                Path heart = new Path();
                heart.moveTo(12, 20);
                heart.cubicTo(10, 18, 3, 13, 3, 8);
                heart.cubicTo(3, 2, 10, 2, 12, 7);
                heart.cubicTo(14, 2, 21, 2, 21, 8);
                heart.cubicTo(21, 13, 14, 18, 12, 20);
                heart.close();
                canvas.drawPath(heart, paint); break;
            case "visuals":
                path(canvas, 8, 3, 3, 6, 5, 11, 8, 10, 8, 21, 16, 21, 16, 10, 19, 11, 21, 6, 16, 3);
                canvas.drawArc(new RectF(8, 0, 16, 7), 0, 180, false, paint); break;
            case "settings":
            case "sliders":
                line(canvas, 4, 6, 20, 6); line(canvas, 4, 12, 20, 12); line(canvas, 4, 18, 20, 18);
                line(canvas, 9, 3, 9, 9); line(canvas, 15, 9, 15, 15); line(canvas, 8, 15, 8, 21); break;
            case "history":
                canvas.drawArc(new RectF(4, 4, 21, 21), 210, 305, false, paint);
                path(canvas, 3, 3, 3, 9, 8, 9);
                path(canvas, 12, 7, 12, 12, 16, 14); break;
            case "reconnect":
                RectF orbit = new RectF(4, 4, 20, 20);
                canvas.drawArc(orbit, 198, 151, false, paint);
                canvas.drawArc(orbit, 18, 151, false, paint);
                path(canvas, 20, 4.7f, 19.85f, 10.45f, 14.3f, 9.9f);
                path(canvas, 4, 19.3f, 4.15f, 13.55f, 9.7f, 14.1f);
                break;
            case "star":
                Path star = new Path();
                for (int i = 0; i < 10; i++) {
                    double angle = Math.PI * i / 5 - Math.PI / 2;
                    float radius = i % 2 == 0 ? 9 : 4.2f;
                    float x = 12 + (float) Math.cos(angle) * radius;
                    float y = 12 + (float) Math.sin(angle) * radius;
                    if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
                }
                star.close(); canvas.drawPath(star, paint); break;
            case "sun":
                canvas.drawCircle(12, 12, 4, paint);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4;
                    line(canvas, 12 + (float)Math.cos(a) * 7, 12 + (float)Math.sin(a) * 7,
                            12 + (float)Math.cos(a) * 9, 12 + (float)Math.sin(a) * 9);
                } break;
            case "moon":
                Path moon = new Path();
                moon.moveTo(18, 16);
                moon.cubicTo(7, 21, 2, 10, 11, 4);
                moon.cubicTo(8, 12, 13, 16, 18, 16);
                canvas.drawPath(moon, paint); break;
            case "check":
                path(canvas, 5, 12, 10, 17, 19, 7); break;
            case "news_bell":
                drawNewsBell(canvas);
                break;
            case "bell":
                canvas.drawArc(new RectF(6, 4, 18, 16), 180, 180, false, paint);
                path(canvas, 6, 10, 6, 15, 4, 18, 20, 18, 18, 15, 18, 10);
                canvas.drawArc(new RectF(9, 18, 15, 22), 0, 180, false, paint); break;
            case "shape":
                canvas.drawRoundRect(new RectF(4, 4, 20, 20), 5, 5, paint); break;
            case "cache":
                canvas.drawRoundRect(new RectF(4, 5, 20, 19), 2, 2, paint);
                line(canvas, 4, 10, 20, 10); line(canvas, 8, 15, 12, 15); break;
            case "save":
                path(canvas, 4, 3, 17, 3, 21, 7, 21, 21, 3, 21, 3, 3, 4, 3);
                canvas.drawRect(7, 3, 16, 9, paint);
                canvas.drawRect(7, 14, 17, 21, paint); break;
            case "folder":
                path(canvas, 3, 7, 3, 4, 10, 4, 12, 7, 21, 7, 21, 20, 3, 20, 3, 7, 21, 7); break;
            case "palette":
                canvas.drawCircle(12, 12, 9, paint);
                canvas.drawCircle(8, 9, 1, paint); canvas.drawCircle(13, 7, 1, paint);
                canvas.drawCircle(17, 11, 1, paint); canvas.drawCircle(7, 15, 1, paint); break;
            default:
                canvas.drawCircle(12, 12, 8, paint);
                line(canvas, 12, 10, 12, 16); canvas.drawCircle(12, 7, .5f, paint);
        }
        canvas.restoreToCount(save);
    }

    private static final class NewsPaths {
        static final Path edge = new Path();
        static final Path bell = new Path();
        static {
            // Ten rounded waves, with one crest centered at the top.
            for(int i=0;i<160;i++){
                double t=i*Math.PI/80;
                double radius=10.16+.58*Math.cos(10*t);
                float x=12+(float)(radius*Math.sin(t)), y=12-(float)(radius*Math.cos(t));
                if(i==0)edge.moveTo(x,y);else edge.lineTo(x,y);
            }
            edge.close();
            bell.moveTo(12,6.55f);
            bell.cubicTo(9.6f,6.55f,8.25f,8.3f,8.25f,10.65f);
            bell.cubicTo(8.25f,13.1f,7.05f,13.45f,7.05f,14.35f);
            bell.quadTo(7.05f,15.1f,8.15f,15.1f);
            bell.lineTo(15.85f,15.1f);
            bell.quadTo(16.95f,15.1f,16.95f,14.35f);
            bell.cubicTo(16.95f,13.45f,15.75f,13.1f,15.75f,10.65f);
            bell.cubicTo(15.75f,8.3f,14.4f,6.55f,12,6.55f);
            bell.close();
        }
    }

    private void drawNewsBell(Canvas canvas) {
        int alpha=paint.getAlpha();
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(alpha/6);
        canvas.drawPath(NewsPaths.edge,paint);
        paint.setAlpha(alpha);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.35f);
        canvas.drawPath(NewsPaths.edge,paint);
        paint.setStrokeWidth(1.65f);
        canvas.drawPath(NewsPaths.bell,paint);
        canvas.drawLine(12,5.7f,12,6.4f,paint);
        canvas.drawArc(10.55f,15.8f,13.45f,18.05f,20,140,false,paint);
    }

    private void line(Canvas canvas, float x1, float y1, float x2, float y2) {
        canvas.drawLine(x1, y1, x2, y2, paint);
    }
    private void path(Canvas canvas, float... points) {
        Path path = new Path(); path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i+1]);
        canvas.drawPath(path, paint);
    }
    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}

package com.toxic.search;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ProgressBar;
import java.util.function.BooleanSupplier;

final class OpeningProgressView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int trackColor;
    private final BooleanSupplier animationsEnabled;
    private LinearGradient logoGradient;
    private ValueAnimator fillAnimation;
    private int progress;
    private float drawnProgress;

    OpeningProgressView(Context context, boolean lightTheme, BooleanSupplier animationsEnabled) {
        super(context);
        this.animationsEnabled = animationsEnabled;
        trackColor = lightTheme ? 0x24906ecb : 0x35af9ccc;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    @Override public CharSequence getAccessibilityClassName() {
        return ProgressBar.class.getName();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        logoGradient = new LinearGradient(0f, 0f, Math.max(1, w), 0f,
                0xff967af4, 0xffe986a0, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas canvas) {
        paint.setShader(null);
        paint.setColor(trackColor);
        float radius = getHeight() / 2f;
        canvas.drawRoundRect(0f, 0f, getWidth(), getHeight(), radius, radius, paint);
        if (drawnProgress <= 0f) return;
        paint.setColor(0xffffffff);
        paint.setShader(logoGradient);
        canvas.drawRoundRect(0f, 0f, getWidth() * drawnProgress / 100f, getHeight(), radius, radius, paint);
    }

    void setProgress(int percent) {
        if (percent <= progress) return;
        progress = Math.min(100, percent);
        if (fillAnimation != null) fillAnimation.cancel();
        if (!isAttachedToWindow() || !animationsEnabled.getAsBoolean()) {
            drawnProgress = progress;
            invalidate();
            return;
        }
        fillAnimation = ValueAnimator.ofFloat(drawnProgress, progress);
        fillAnimation.setDuration(180L);
        fillAnimation.addUpdateListener(animation -> {
            drawnProgress = (float) animation.getAnimatedValue();
            invalidate();
        });
        fillAnimation.start();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0f, 100f, progress));
    }

    @Override protected void onDetachedFromWindow() {
        if (fillAnimation != null) fillAnimation.cancel();
        super.onDetachedFromWindow();
    }
}

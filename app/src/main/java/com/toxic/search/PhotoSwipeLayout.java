package com.toxic.search;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import java.util.function.BooleanSupplier;

/** Horizontal photo gestures; vertical movements remain available to the parent. */
final class PhotoSwipeLayout extends FrameLayout {
    interface Listener {
        boolean canSwipe(int direction);
        boolean onSwipe(int direction);
    }

    private Listener listener;
    private Runnable interaction;
    private final FrameLayout strip;
    private View previousPhoto, nextPhoto;
    private VelocityTracker velocity;
    private final int slop;
    private final float density;
    private final BooleanSupplier animationsEnabled;
    private float downX, downY;
    private boolean dragging, vertical, locked;

    PhotoSwipeLayout(Context context, BooleanSupplier animationsEnabled) {
        super(context);
        this.animationsEnabled = animationsEnabled;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        density = getResources().getDisplayMetrics().density;
        setClipChildren(false);
        strip = new FrameLayout(context);
        addView(strip, new FrameLayout.LayoutParams(-1, -1));
        setClickable(true);
    }

    void setListener(Listener value) { listener = value; }
    void setInteractionListener(Runnable value) { interaction = value; }
    void setPhotos(View previous, View current, View next) {
        for (int i = strip.getChildCount() - 1; i >= 0; i--) {
            View child = strip.getChildAt(i);
            if (child != previous && child != current && child != next) strip.removeViewAt(i);
        }
        previousPhoto = previous;
        nextPhoto = next;
        if (current.getParent() != strip) strip.addView(current, new FrameLayout.LayoutParams(-1, -1));
        attachNeighbor(previous, -getWidth());
        attachNeighbor(next, getWidth());
        current.setTranslationX(0f);
    }

    private void attachNeighbor(View neighbor, int x) {
        if (neighbor == null) return;
        if (neighbor.getParent() != strip) strip.addView(neighbor, new FrameLayout.LayoutParams(-1, -1));
        neighbor.setTranslationX(x);
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (previousPhoto != null) previousPhoto.setTranslationX(-width);
        if (nextPhoto != null) nextPhoto.setTranslationX(width);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        int save = canvas.save();
        canvas.clipRect(0, 0, getWidth(), getHeight());
        super.dispatchDraw(canvas);
        canvas.restoreToCount(save);
    }

    void setHintOffset(float x) { strip.setTranslationX(x); }

    void settlePage(int direction, Runnable finish) {
        locked = true;
        strip.animate().cancel();
        Runnable settle = () -> {
            try {
                finish.run();
            } finally {
                strip.setTranslationX(0f);
                locked = false;
            }
        };
        if (animationsEnabled.getAsBoolean()) {
            strip.animate().translationX(-direction * getWidth()).setDuration(250L)
                    .setInterpolator(new DecelerateInterpolator()).withEndAction(settle).start();
        } else settle.run();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && interaction != null) interaction.run();
        return super.dispatchTouchEvent(event);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                begin(event);
                return false;
            case MotionEvent.ACTION_MOVE:
                if (locked || vertical) return false;
                float dx = event.getX() - downX, dy = event.getY() - downY;
                if (Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx)) { vertical = true; return false; }
                if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                    dragging = true;
                    disallowParent(true);
                    return true;
                }
                return false;
            default: return dragging;
        }
    }

    private void begin(MotionEvent event) {
        downX = event.getX(); downY = event.getY();
        dragging = false; vertical = false;
        releaseVelocity();
        velocity = VelocityTracker.obtain();
        velocity.addMovement(event);
        if (!locked) {
            strip.animate().cancel();
            strip.setTranslationX(0f);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (locked) return true;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) { begin(event); return true; }
        if (velocity != null) velocity.addMovement(event);
        float dx = event.getX() - downX;
        if (action == MotionEvent.ACTION_MOVE && !vertical) {
            if (!dragging && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(event.getY() - downY) * 1.2f) dragging = true;
            if (dragging) {
                int direction = dx < 0 ? 1 : -1;
                View neighbor = direction > 0 ? nextPhoto : previousPhoto;
                float offset = neighbor != null ? Math.max(-getWidth(), Math.min(getWidth(), dx))
                        : Math.signum(dx) * (float)(48 * density * (1 - Math.exp(-Math.abs(dx) / (160 * density))));
                strip.setTranslationX(offset);
                disallowParent(true);
            }
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            float speed = 0;
            if (velocity != null) { velocity.computeCurrentVelocity(1000); speed = velocity.getXVelocity(); }
            int direction = dx < 0 ? 1 : -1;
            boolean completed = action == MotionEvent.ACTION_UP && dragging
                    && (Math.abs(dx) >= Math.max(40 * density, getWidth() * .18f)
                    || (Math.abs(dx) > slop * 2 && Math.abs(speed) > 650 * density && Math.signum(speed) == Math.signum(dx)))
                    && listener != null && listener.canSwipe(direction) && listener.onSwipe(direction);
            if (!completed) {
                if (animationsEnabled.getAsBoolean()) {
                    strip.animate().translationX(0).setDuration(250L)
                            .setInterpolator(new DecelerateInterpolator()).start();
                } else strip.setTranslationX(0f);
            }
            if (!dragging && action == MotionEvent.ACTION_UP) performClick();
            dragging = false;
            releaseVelocity();
            disallowParent(false);
            return true;
        }
        return true;
    }

    void bounce(int direction) {
        if (locked || !animationsEnabled.getAsBoolean()) return;
        strip.animate().cancel();
        strip.animate().translationX(-direction * 24 * density).setDuration(180).withEndAction(() -> {
            if (!locked) strip.animate().translationX(0).setDuration(430)
                    .setInterpolator(new OvershootInterpolator(.6f)).start();
        }).start();
    }

    @Override public boolean performClick() { super.performClick(); return true; }
    private void disallowParent(boolean value) { if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(value); }
    private void releaseVelocity() { if (velocity != null) { velocity.recycle(); velocity = null; } }
    @Override protected void onDetachedFromWindow() {
        strip.animate().cancel();
        releaseVelocity();
        super.onDetachedFromWindow();
    }
}

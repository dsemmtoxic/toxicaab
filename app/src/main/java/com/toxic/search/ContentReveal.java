package com.toxic.search;

import android.animation.ValueAnimator;
import android.graphics.Rect;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

final class ContentReveal {
    private static final long DURATION_MS = 440L;
    private static final PathInterpolator ENTER = new PathInterpolator(.36f, 0f, .22f, 1f);
    private final Map<View, Reveal> pending = new HashMap<>();
    private final Rect visibleBounds = new Rect();
    private boolean enabledByPreference = true;

    boolean enabledByPreference() {
        return enabledByPreference;
    }

    boolean enabled() {
        return enabledByPreference && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
    }

    void setEnabled(boolean enabled) {
        enabledByPreference = enabled;
        if (!enabled) {
            for (View view : new ArrayList<>(pending.keySet())) finish(view);
        }
    }

    void show(View content, float startAlpha, int distanceDp, long delayMs) {
        finish(content);
        if (!enabled()) return;
        Reveal reveal = new Reveal(content, startAlpha, distanceDp, delayMs);
        pending.put(content, reveal);
        content.addOnAttachStateChangeListener(reveal);
        if (content.isAttachedToWindow()) reveal.onViewAttachedToWindow(content);
    }

    void finish(View content) {
        Reveal reveal = pending.remove(content);
        if (reveal == null) return;
        reveal.stopObserving();
        content.removeOnAttachStateChangeListener(reveal);
        content.animate().cancel();
        content.setAlpha(1f);
        content.setTranslationY(0f);
    }

    private final class Reveal implements ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener {
        private final View content;
        private final float startAlpha, distance;
        private final long delayMs;
        private ViewTreeObserver observer;

        Reveal(View content, float startAlpha, int distanceDp, long delayMs) {
            this.content = content;
            this.startAlpha = startAlpha;
            this.distance = distanceDp * content.getResources().getDisplayMetrics().density;
            this.delayMs = delayMs;
        }

        @Override public void onViewAttachedToWindow(View view) {
            observer = view.getViewTreeObserver();
            observer.addOnPreDrawListener(this);
        }

        @Override public void onViewDetachedFromWindow(View view) {
            finish(view);
        }

        void stopObserving() {
            if (observer != null && observer.isAlive()) observer.removeOnPreDrawListener(this);
            observer = null;
        }

        @Override public boolean onPreDraw() {
            if (pending.get(content) != this) return true;
            if (!enabled()) {
                finish(content);
                return true;
            }
            // A section may load offscreen. Start its entrance when it is first visible.
            if (!content.isShown() || !content.getGlobalVisibleRect(visibleBounds)) return true;
            stopObserving();
            content.setAlpha(startAlpha);
            content.setTranslationY(distance);
            content.animate().alpha(1f).translationY(0f).setStartDelay(delayMs)
                    .setDuration(DURATION_MS).setInterpolator(ENTER)
                    .withEndAction(() -> finish(content)).start();
            return true;
        }
    }
}

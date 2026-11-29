package com.toxic.search;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import java.util.function.Consumer;

final class TutorialSpotlight extends FrameLayout {
    private static final long INPUT_DELAY_MS = 500L;
    private final View target;
    private final View card;
    private final ScrollView cardScroll;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shade = new Path();
    private final RectF highlight = new RectF();
    private final int accent;
    private final Consumer<TutorialSpotlight> anchorLost;
    private final ViewTreeObserver.OnPreDrawListener layoutCard = this::positionCard;
    private long inputReadyAt = Long.MAX_VALUE;

    TutorialSpotlight(Context context, View target, View card, int accent, Consumer<TutorialSpotlight> anchorLost) {
        super(context);
        this.target = target;
        this.card = card;
        this.accent = accent;
        this.anchorLost = anchorLost;
        setWillNotDraw(false);
        setElevation(dp(80));
        setFocusableInTouchMode(true);
        cardScroll = new ScrollView(context);
        cardScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        cardScroll.setVerticalScrollBarEnabled(false);
        cardScroll.setVisibility(INVISIBLE);
        cardScroll.addView(card, new ScrollView.LayoutParams(-1, -2));
        addView(cardScroll, new LayoutParams(1, 1, Gravity.TOP | Gravity.LEFT));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(layoutCard);
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(layoutCard);
        super.onDetachedFromWindow();
    }

    private boolean positionCard() {
        if (getWidth() <= 0 || getHeight() <= 0) return true;
        Rect targetBounds = visibleBounds(this, target);
        if (targetBounds == null) {
            setVisibility(INVISIBLE);
            post(() -> anchorLost.accept(this));
            return true;
        }
        int padding = dp(5);
        int left = Math.max(0, targetBounds.left - padding);
        int top = Math.max(0, targetBounds.top - padding);
        int right = Math.min(getWidth(), targetBounds.right + padding);
        int bottom = Math.min(getHeight(), targetBounds.bottom + padding);
        if (highlight.left != left || highlight.top != top || highlight.right != right || highlight.bottom != bottom) {
            highlight.set(left, top, right, bottom);
            invalidate();
        }
        int margin = dp(12);
        int width = Math.max(1, Math.min(dp(360), getWidth() - 2 * margin));
        if (card.isLayoutRequested() || width != card.getMeasuredWidth()) {
            card.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        }
        // ScrollView may measure its child differently from the available space on screen.
        int preferredHeight = card.getMeasuredHeight();
        CardPosition position = placeCard(getWidth(), getHeight(), width, preferredHeight,
                targetBounds.centerX(), (int) highlight.top, (int) highlight.bottom, margin, dp(10));
        LayoutParams params = (LayoutParams) cardScroll.getLayoutParams();
        if (params.width == width && params.height == position.height
                && params.leftMargin == position.x && params.topMargin == position.y
                && cardScroll.getVisibility() == VISIBLE) return true;
        params.width = width;
        params.height = position.height;
        params.leftMargin = position.x;
        params.topMargin = position.y;
        cardScroll.setLayoutParams(params);
        cardScroll.setVisibility(VISIBLE);
        invalidate();
        return false;
    }

    @Override protected void onDraw(Canvas canvas) {
        if (highlight.isEmpty()) return;
        if (inputReadyAt == Long.MAX_VALUE) inputReadyAt = SystemClock.uptimeMillis() + INPUT_DELAY_MS;
        float radius = dp(12);
        shade.rewind();
        shade.setFillType(Path.FillType.EVEN_ODD);
        shade.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        shade.addRoundRect(highlight, radius, radius, Path.Direction.CW);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xb0070910);
        canvas.drawPath(shade, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2));
        paint.setColor(accent);
        canvas.drawRoundRect(highlight, radius, radius, paint);
    }

    boolean acceptsActions() {
        return SystemClock.uptimeMillis() >= inputReadyAt;
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        // An early press remains ignored even if the finger is released after the delay.
        return event.getDownTime() < inputReadyAt || super.dispatchTouchEvent(event);
    }

    static Rect visibleBounds(View host, View target) {
        if (target == null || !host.isAttachedToWindow() || !target.isShown()
                || target.getRootView() != host.getRootView()) return null;
        Point origin = new Point();
        Rect viewport = new Rect();
        Rect visible = new Rect();
        if (!host.getGlobalVisibleRect(viewport, origin) || !target.getGlobalVisibleRect(visible)
                || !visible.intersect(viewport)
                || !visible.intersect(origin.x + host.getPaddingLeft(), origin.y + host.getPaddingTop(),
                        origin.x + host.getWidth() - host.getPaddingRight(),
                        origin.y + host.getHeight() - host.getPaddingBottom())) return null;
        visible.offset(-origin.x, -origin.y);
        return visible;
    }

    static boolean isTargetVisible(View host, View target) {
        Rect visible = visibleBounds(host, target);
        return visible != null && visible.width() >= target.getWidth() * .72f
                && visible.height() >= target.getHeight() * .72f;
    }

    static CardPosition placeCard(int width, int height, int cardWidth, int preferredHeight,
                                  int anchorX, int anchorTop, int anchorBottom, int margin, int gap) {
        int above = anchorTop - gap - margin;
        int below = height - margin - anchorBottom - gap;
        boolean under = below >= Math.min(preferredHeight, above);
        int cardHeight = Math.min(preferredHeight, Math.max(above, below));
        if (cardHeight <= 0) {
            return new CardPosition(margin, margin, Math.max(1, Math.min(preferredHeight, height - 2 * margin)));
        }
        int x = Math.max(margin, Math.min(anchorX - cardWidth / 2, width - margin - cardWidth));
        int y = under ? anchorBottom + gap : anchorTop - gap - cardHeight;
        return new CardPosition(x, y, cardHeight);
    }

    static final class CardPosition {
        final int x, y, height;

        CardPosition(int x, int y, int height) {
            this.x = x;
            this.y = y;
            this.height = height;
        }
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}

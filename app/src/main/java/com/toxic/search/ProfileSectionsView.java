package com.toxic.search;

import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.LinkedHashMap;

/** Stable section containers avoid rebuilding unrelated cards and carousels. */
final class ProfileSectionsView {
    interface Builder { void build(LinearLayout target); }
    private final LinearLayout root;
    private final ContentReveal motion;
    private final LinkedHashMap<String, Slot> slots = new LinkedHashMap<>();
    private boolean animateNewContent, progressive;
    private int revealedSections;

    private static final class Slot {
        final FrameLayout frame;
        final LinearLayout content;
        String signature;
        int itemCount;

        Slot(LinearLayout root, String key) {
            frame = new FrameLayout(root.getContext());
            frame.setTag("profile_section_" + key);
            frame.setClipChildren(false);
            frame.setVisibility(View.GONE);
            content = new LinearLayout(root.getContext());
            content.setOrientation(LinearLayout.VERTICAL);
            frame.addView(content, new FrameLayout.LayoutParams(-1, -2));
            root.addView(frame, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    ProfileSectionsView(LinearLayout root, ContentReveal motion) {
        this.root = root;
        this.motion = motion;
        root.removeAllViews();
        for (String key : new String[]{"header", "selected", "names", "mottos", "styles", "extras", "photos",
                "stats", "friends", "rooms", "groups", "badges"}) {
            slots.put(key, new Slot(root, key));
        }
    }

    boolean owns(LinearLayout view) { return root == view; }
    void beginUpdate(boolean animateNewContent, boolean progressive) {
        this.animateNewContent = animateNewContent;
        this.progressive = progressive;
        revealedSections = 0;
        if (Build.VERSION.SDK_INT >= 29) root.suppressLayout(true);
    }
    void endUpdate() { if (Build.VERSION.SDK_INT >= 29) root.suppressLayout(false); }

    static int pagerBottomOffset(int previousBottom, int pageHeight, int viewportTop, int viewportBottom) {
        int last = Math.max(viewportTop, viewportBottom);
        int first = Math.min(last, viewportTop + pageHeight);
        return Math.max(first, Math.min(last, previousBottom));
    }

    void render(String key, String signature, int itemCount, Builder builder) {
        Slot slot = slots.get(key);
        if (slot == null || signature.equals(slot.signature)) return;
        boolean wasVisible = slot.frame.getVisibility() == View.VISIBLE;
        int previousCount = slot.itemCount;
        slot.content.removeAllViews();
        builder.build(slot.content);
        boolean visible = slot.content.getChildCount() > 0;
        slot.frame.setVisibility(visible ? View.VISIBLE : View.GONE);
        slot.signature = signature;
        slot.itemCount = visible ? itemCount : 0;
        if (animateNewContent && shouldReveal(previousCount, slot.itemCount, progressive)) {
            // The frame stays fixed so the reveal does not affect the scroll anchor.
            long delay = Math.min(revealedSections++, 2) * 48L;
            motion.show(slot.content, wasVisible ? .14f : 0f, 18, delay);
        } else if (slot.itemCount == 0) {
            motion.finish(slot.content);
        }
    }

    static boolean shouldReveal(int previousCount, int itemCount, boolean progressive) {
        return itemCount > previousCount && (previousCount == 0 || progressive);
    }

    Anchor anchor(ScrollView scroll) {
        if (scroll == null || scroll.getScrollY() == 0) return null;
        int[] screen = new int[2], location = new int[2];
        scroll.getLocationOnScreen(screen);
        ArrayList<Position> positions = new ArrayList<>();
        for (Slot slot : slots.values()) {
            if (slot.frame.getVisibility() != View.VISIBLE) continue;
            slot.frame.getLocationOnScreen(location);
            if (location[1] + slot.frame.getHeight() > screen[1]) {
                positions.add(new Position(slot.frame, location[1] - screen[1]));
            }
        }
        return positions.isEmpty() ? null : new Anchor(positions, scroll.getScrollY());
    }

    private static final class Position {
        final View view;
        final int offset;
        Position(View view, int offset) {
            this.view = view;
            this.offset = offset;
        }
    }

    static final class Anchor {
        final ArrayList<Position> positions;
        final int originalScroll;
        Anchor(ArrayList<Position> positions, int originalScroll) {
            this.positions = positions;
            this.originalScroll = originalScroll;
        }
        void restore(ScrollView scroll) {
            if (!scroll.isAttachedToWindow()) return;
            scroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    scroll.getViewTreeObserver().removeOnPreDrawListener(this);
                    // A user scroll after the update takes precedence over the saved position.
                    if (scroll.getScrollY() != originalScroll) return true;
                    int[] parent = new int[2], current = new int[2];
                    scroll.getLocationOnScreen(parent);
                    for (Position position : positions) {
                        if (!position.view.isAttachedToWindow() || !position.view.isShown()) continue;
                        position.view.getLocationOnScreen(current);
                        int delta = current[1] - parent[1] - position.offset;
                        if (delta != 0) scroll.scrollBy(0, delta);
                        break;
                    }
                    return true;
                }
            });
        }
    }
}

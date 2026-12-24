package io.github.toruolenyeva.sysswitcher.ui;

import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.OverScroller;

/**
 * Zero-dependency horizontal swipe pager built on standard Android ViewGroup, OverScroller,
 * and VelocityTracker. Cooperates cleanly with vertical ScrollViews and EditTexts inside pages.
 */
public final class ModulePagerView extends ViewGroup {

    public interface OnPageChangeListener {
        void onPageScrolled(int position, float positionOffset);
        void onPageSelected(int position);
    }

    private final OverScroller scroller;
    private final int touchSlop;
    private final int minFlingVelocity;
    private final int maxFlingVelocity;

    private VelocityTracker velocityTracker;
    private float downX;
    private float downY;
    private float lastX;
    private boolean isDragging;
    private int currentPage;
    private boolean animEnabled = true;
    private OnPageChangeListener listener;

    public ModulePagerView(Context context) {
        super(context);
        this.scroller = new OverScroller(context, new DecelerateInterpolator(1.6f));
        ViewConfiguration vc = ViewConfiguration.get(context);
        this.touchSlop = vc.getScaledTouchSlop();
        this.minFlingVelocity = Math.max(vc.getScaledMinimumFlingVelocity(), 600);
        this.maxFlingVelocity = vc.getScaledMaximumFlingVelocity();
    }

    public void setAnimationsEnabled(boolean enabled) {
        this.animEnabled = enabled;
    }

    public void setOnPageChangeListener(OnPageChangeListener listener) {
        this.listener = listener;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int index, boolean smooth) {
        int count = getChildCount();
        if (count == 0) {
            currentPage = 0;
            scrollTo(0, 0);
            return;
        }
        int target = Math.max(0, Math.min(index, count - 1));
        boolean changed = target != currentPage;
        currentPage = target;
        int w = getWidth();
        if (w <= 0) {
            if (changed && listener != null) listener.onPageSelected(target);
            requestLayout();
            return;
        }
        int targetX = target * w;
        if (!scroller.isFinished()) scroller.abortAnimation();
        if (smooth && animEnabled) {
            int dx = targetX - getScrollX();
            int duration = Math.min(320, Math.max(180, Math.abs(dx) * 260 / Math.max(1, w)));
            scroller.startScroll(getScrollX(), 0, dx, 0, duration);
            postInvalidateOnAnimation();
        } else {
            scrollTo(targetX, 0);
            dispatchScrolled();
        }
        if (changed && listener != null) {
            listener.onPageSelected(target);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        setMeasuredDimension(width, height);

        int childWidthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY);
        int childHeightSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(childWidthSpec, childHeightSpec);
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l;
        int height = b - t;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            int childLeft = i * width;
            child.layout(childLeft, 0, childLeft + width, height);
        }
        if (width > 0) {
            int clamped = Math.max(0, Math.min(currentPage, Math.max(0, getChildCount() - 1)));
            currentPage = clamped;
            if (scroller.isFinished()) {
                scrollTo(clamped * width, 0);
            }
            dispatchScrolled();
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (getChildCount() <= 1) return false;
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = ev.getX();
            downY = ev.getY();
            lastX = downX;
            isDragging = false;
            if (!scroller.isFinished()) {
                scroller.abortAnimation();
                isDragging = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            obtainVelocityTracker();
            velocityTracker.addMovement(ev);
            return isDragging;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (velocityTracker != null) velocityTracker.addMovement(ev);
            float dx = ev.getX() - downX;
            float dy = ev.getY() - downY;
            if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                isDragging = true;
                lastX = ev.getX();
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            isDragging = false;
            recycleVelocityTracker();
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (getChildCount() <= 1) return super.onTouchEvent(ev);
        obtainVelocityTracker();
        velocityTracker.addMovement(ev);

        int action = ev.getActionMasked();
        int width = getWidth();
        int maxScroll = Math.max(0, (getChildCount() - 1) * width);

        if (action == MotionEvent.ACTION_DOWN) {
            downX = ev.getX();
            downY = ev.getY();
            lastX = downX;
            if (!scroller.isFinished()) scroller.abortAnimation();
            return true;
        }

        if (action == MotionEvent.ACTION_MOVE) {
            float x = ev.getX();
            float deltaX = lastX - x;
            if (!isDragging && Math.abs(x - downX) > touchSlop
                    && Math.abs(x - downX) > Math.abs(ev.getY() - downY) * 1.2f) {
                isDragging = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (isDragging) {
                lastX = x;
                int cur = getScrollX();
                int next;
                if ((cur < 0 && deltaX < 0) || (cur > maxScroll && deltaX > 0)) {
                    next = Math.round(cur + deltaX * 0.35f);
                } else {
                    next = Math.round(cur + deltaX);
                }
                int overLimit = Math.round(width * 0.25f);
                next = Math.max(-overLimit, Math.min(maxScroll + overLimit, next));
                scrollTo(next, 0);
                dispatchScrolled();
            }
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (isDragging && width > 0) {
                velocityTracker.computeCurrentVelocity(1000, maxFlingVelocity);
                float vx = velocityTracker.getXVelocity();
                int target = currentPage;
                if (action == MotionEvent.ACTION_UP) {
                    if (vx < -minFlingVelocity) {
                        target = currentPage + 1;
                    } else if (vx > minFlingVelocity) {
                        target = currentPage - 1;
                    } else {
                        float deltaPages = (getScrollX() - currentPage * (float) width) / width;
                        if (deltaPages > 0.3f) {
                            target = currentPage + 1;
                        } else if (deltaPages < -0.3f) {
                            target = currentPage - 1;
                        }
                    }
                }
                target = Math.max(0, Math.min(target, getChildCount() - 1));
                setCurrentPage(target, true);
            }
            isDragging = false;
            recycleVelocityTracker();
            return true;
        }
        return super.onTouchEvent(ev);
    }

    @Override
    public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollTo(scroller.getCurrX(), 0);
            dispatchScrolled();
            postInvalidateOnAnimation();
        }
    }

    private void dispatchScrolled() {
        int width = getWidth();
        if (listener == null || width <= 0 || getChildCount() == 0) return;
        float maxPage = Math.max(0, getChildCount() - 1);
        float exact = Math.max(0f, Math.min(maxPage, getScrollX() / (float) width));
        int pos = (int) Math.floor(exact);
        float offset = exact - pos;
        listener.onPageScrolled(pos, offset);
    }

    private void obtainVelocityTracker() {
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain();
        }
    }

    private void recycleVelocityTracker() {
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }
}

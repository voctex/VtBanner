package com.voctex.banner;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.ViewPager;

import com.voctex.banner.interfac.IBannerEntity;
import com.voctex.banner.interfac.IBannerIndicator;
import com.voctex.banner.interfac.OnBannerClickListener;
import com.voctex.banner.interfac.OnBannerImgShowListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Created by Voctex on 2016/8/14.
 * 广告轮播banner
 */
public class BannerLayout extends FrameLayout implements ViewPager.OnPageChangeListener {

    private BannerViewPager viewPager;
    private BannerPointLayout defaultIndicator;
    private IBannerIndicator activeIndicator;
    private ViewGroup indicatorContainer;
    private View placeholderView;
    private BannerAdapter bannerAdapter;
    private OnBannerClickListener clickListener;
    private SlidingPageListener slidingPageListener;
    @Nullable
    private ViewPager.PageTransformer pageTransformer;
    private int defaultIndicatorLeftMargin;
    private int defaultIndicatorTopMargin;
    private int defaultIndicatorRightMargin;
    private int defaultIndicatorBottomMargin;
    private int indicatorGravity;
    @Nullable
    private Integer indicatorLightColor;
    @Nullable
    private Integer indicatorDimColor;
    private boolean indicatorVisible = true;
    private int pageCount;
    private int selectedIndex = -1;
    private boolean attached;
    private boolean windowVisible;
    private boolean touching;
    private boolean scrolling;
    private long delay;
    private long period;
    private final Runnable advance = this::advancePage;

    public BannerLayout(Context context) {
        super(context);
        initView();
    }

    public BannerLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        initView();
    }

    public BannerLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initView();
    }

    /** 使用指定上下文、布局属性、默认样式属性和样式资源创建视图。 */
    public BannerLayout(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        initView();
    }


    /** 加载轮播视图，整个组件生命周期只注册一次页面监听。 */
    private void initView() {
        LayoutInflater.from(getContext()).inflate(R.layout.banner_view, this);
        placeholderView = findViewById(R.id.vt_banner_placeholder);
        viewPager = findViewById(R.id.vt_banner_id);
        defaultIndicator = findViewById(R.id.vt_banner_point);
        activeIndicator = defaultIndicator;
        indicatorContainer = (ViewGroup) defaultIndicator.getParent();
        LayoutParams defaultParams = (LayoutParams) defaultIndicator.getLayoutParams();
        indicatorGravity = defaultParams.gravity;
        defaultIndicatorLeftMargin = defaultParams.leftMargin;
        defaultIndicatorTopMargin = defaultParams.topMargin;
        defaultIndicatorRightMargin = defaultParams.rightMargin;
        defaultIndicatorBottomMargin = defaultParams.bottomMargin;
        viewPager.addOnPageChangeListener(this);
    }

    /** 绑定数据和图片加载回调，从第一张开始。传 null 或空列表清空轮播。 */
    public void setEntities(List<IBannerEntity> entities, OnBannerImgShowListener callBack) {
        int count = entities == null ? 0 : entities.size();
        if (count > 0 && callBack == null) {
            throw new IllegalStateException("请实现图片加载方法");
        }
        removeCallbacks(advance);
        bannerAdapter = null;
        viewPager.setAdapter(null);
        viewPager.setCanScroll(count > 1);
        pageCount = count;
        activeIndicator.onPageCountChanged(count);
        selectedIndex = -1;
        scrolling = false;
        if (placeholderView != null) {
            placeholderView.setVisibility(count == 0 ? VISIBLE : GONE);
        }
        if (count == 0) {
            return;
        }

        List<IBannerEntity> pages = new ArrayList<>(count + 2);
        if (count > 1) {
            pages.add(entities.get(count - 1));
        }
        pages.addAll(entities);
        if (count > 1) {
            pages.add(entities.get(0));
        }
        bannerAdapter = new BannerAdapter(getContext(), pages, callBack);
        bannerAdapter.setOnBannerClickListener(clickListener);
        viewPager.setAdapter(bannerAdapter);
        viewPager.setCurrentItem(count > 1 ? 1 : 0, false);
        onPageSelected(viewPager.getCurrentItem());
        restartCountdown(delay);
    }

    /** 将真实数据下标的滑动进度同步给当前指示器，滚动过程中不主动切页。 */
    @Override
    public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
        if (bannerAdapter != null && position >= 0 && position < bannerAdapter.getCount()) {
            activeIndicator.onPageScrolled(
                    bannerAdapter.dataIndex(position),
                    positionOffset,
                    positionOffsetPixels
            );
        }
    }

    /** 根据实际数据下标更新指示器，首尾无动画复位时不重复通知。 */
    @Override
    public void onPageSelected(int position) {
        if (bannerAdapter == null || position < 0 || position >= bannerAdapter.getCount()) {
            return;
        }
        int index = bannerAdapter.dataIndex(position);
        if (index != selectedIndex) {
            selectedIndex = index;
            activeIndicator.onPageSelected(index);
            if (slidingPageListener != null) {
                slidingPageListener.onPageIndex(index);
            }
        }
    }

    /** 滑动期间暂停计时，空闲后把首尾占位页无动画地切回对应的真实页。 */
    @Override
    public void onPageScrollStateChanged(int state) {
        boolean wasScrolling = scrolling;
        scrolling = state != ViewPager.SCROLL_STATE_IDLE;
        if (!scrolling && bannerAdapter != null && bannerAdapter.getCount() > 1) {
            int position = viewPager.getCurrentItem();
            if (position == 0 || position == bannerAdapter.getCount() - 1) {
                viewPager.setCurrentItem(bannerAdapter.dataIndex(position) + 1, false);
            }
        }
        // 重新挂载时，旧动画的空闲通知不应覆盖首次等待时间。
        if (scrolling || wasScrolling) {
            restartCountdown(period);
        }
    }

    /** 记录点击回调，重新绑定数据后继续使用，传 null 可移除。 */
    public void setOnBannerClickListener(OnBannerClickListener listener) {
        clickListener = listener;
        if (bannerAdapter != null) {
            bannerAdapter.setOnBannerClickListener(listener);
        }
    }

    /** 首次等待 2 秒，此后每页停留 4 秒。 */
    public void schedule() {
        schedule(2000, 4000);
    }

    /** 设置首次等待时间和每页停留时间（毫秒），重复调用会替换上次计时。 */
    public void schedule(long delay, long period) {
        if (delay < 0 || period <= 0) {
            throw new IllegalArgumentException("首次延迟不能为负，轮播间隔必须大于零");
        }
        this.delay = delay;
        this.period = period;
        restartCountdown(delay);
    }

    /** 停止自动轮播，直到再次调用 schedule。 */
    public void stop() {
        period = 0;
        removeCallbacks(advance);
    }

    /** 仅允许已挂载、可见且没有手势或动画的多图轮播自动翻页。 */
    private boolean canAdvance() {
        return period > 0 && attached && !touching && !scrolling
                && bannerAdapter != null && bannerAdapter.getCount() > 1
                && windowVisible && isShown();
    }

    /** 取消上次回调，满足条件时在指定毫秒数后触发一次翻页。 */
    private void restartCountdown(long millis) {
        removeCallbacks(advance);
        if (canAdvance()) {
            postDelayed(advance, millis);
        }
    }

    /** 在主线程前进一页，待滑动结束后再计时。 */
    private void advancePage() {
        if (canAdvance()) {
            viewPager.setCurrentItem(viewPager.getCurrentItem() + 1, true);
            restartCountdown(period);
        }
    }

    /** 触摸期间暂停自动轮播，抬手或取消后重新计时，保留子视图事件分发结果。 */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            touching = true;
            removeCallbacks(advance);
        }
        boolean handled = super.dispatchTouchEvent(event);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                || (action == MotionEvent.ACTION_DOWN && !handled)) {
            touching = false;
            restartCountdown(period);
        }
        return handled;
    }

    /** 挂载后按首次等待时间开始轮播。 */
    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        attached = true;
        windowVisible = getWindowVisibility() == VISIBLE;
        restartCountdown(delay);
    }

    /** 离开窗口时撤销任务，清除被中断的手势与滑动状态。 */
    @Override
    protected void onDetachedFromWindow() {
        attached = false;
        touching = false;
        scrolling = false;
        removeCallbacks(advance);
        super.onDetachedFromWindow();
    }

    /** 窗口进入后台时暂停，重新可见后恢复。 */
    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        windowVisible = visibility == VISIBLE;
        if (attached) {
            restartCountdown(delay);
        }
    }

    /** 自身或父视图可见性改变时重新判断是否需要轮播。 */
    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (attached) {
            restartCountdown(delay);
        }
    }
    /**
     * 设置指示器在轮播容器中的对齐位置。
     */
    public void setPointPotision(int gravity) {
        indicatorGravity = gravity;
        View indicatorView = activeIndicator.getIndicatorView();
        LayoutParams layoutParams = (LayoutParams) indicatorView.getLayoutParams();
        layoutParams.gravity = gravity;
        indicatorView.setLayoutParams(layoutParams);
    }

    /**
     * 设置指示器选中与未选中颜色，对默认圆点及实现 {@link IBannerIndicator#setIndicatorColor(int, int)} 的自定义指示器均生效。
     */
    public void setPointColor(int lightColor, int dimColor) {
        indicatorLightColor = lightColor;
        indicatorDimColor = dimColor;
        activeIndicator.setIndicatorColor(lightColor, dimColor);
    }

    /**
     * 替换指示器视图，传 {@code null} 恢复内置默认圆点指示器。
     * 若自定义视图已自带 {@link FrameLayout.LayoutParams} 则直接保留，否则沿用当前对齐位置与默认边距。
     */
    public void setIndicator(@Nullable IBannerIndicator indicator) {
        setIndicator(indicator, null);
    }

    /**
     * 替换指示器视图并指定布局参数，传 {@code null} 恢复内置默认圆点指示器。
     * 无论在 {@link #setEntities(List, OnBannerImgShowListener)} 前后调用，都会自动同步总数、当前下标与可见状态。
     */
    public void setIndicator(@Nullable IBannerIndicator indicator, @Nullable LayoutParams layoutParams) {
        IBannerIndicator target = indicator == null ? defaultIndicator : indicator;
        View targetView = Objects.requireNonNull(
                target.getIndicatorView(),
                "自定义指示器的 getIndicatorView() 不能返回 null"
        );

        LayoutParams resolvedParams = resolveIndicatorLayoutParams(targetView, layoutParams);
        if (resolvedParams.gravity != LayoutParams.UNSPECIFIED_GRAVITY) {
            indicatorGravity = resolvedParams.gravity;
        }

        if (target != activeIndicator) {
            View oldView = activeIndicator.getIndicatorView();
            if (oldView.getParent() == indicatorContainer) {
                indicatorContainer.removeView(oldView);
            }
            if (targetView.getParent() instanceof ViewGroup) {
                ((ViewGroup) targetView.getParent()).removeView(targetView);
            }
            indicatorContainer.addView(targetView, resolvedParams);
            activeIndicator = target;
        } else {
            if (targetView.getParent() != indicatorContainer) {
                if (targetView.getParent() instanceof ViewGroup) {
                    ((ViewGroup) targetView.getParent()).removeView(targetView);
                }
                indicatorContainer.addView(targetView, resolvedParams);
            } else if (layoutParams != null) {
                targetView.setLayoutParams(resolvedParams);
            }
        }

        targetView.setVisibility(indicatorVisible ? VISIBLE : GONE);
        if (indicatorLightColor != null && indicatorDimColor != null) {
            activeIndicator.setIndicatorColor(indicatorLightColor, indicatorDimColor);
        }
        activeIndicator.onPageCountChanged(pageCount);
        if (selectedIndex >= 0 && selectedIndex < pageCount) {
            activeIndicator.onPageSelected(selectedIndex);
        }
    }

    /** 返回当前生效的指示器实例（默认圆点或已替换的自定义指示器）。 */
    @NonNull
    public IBannerIndicator getIndicator() {
        return activeIndicator;
    }

    /** 控制当前指示器是否可见，替换指示器后会继续保持该可见状态。 */
    public void setIndicatorVisible(boolean visible) {
        indicatorVisible = visible;
        activeIndicator.getIndicatorView().setVisibility(visible ? VISIBLE : GONE);
    }

    /** 计算新指示器加入容器时应使用的布局参数。 */
    private LayoutParams resolveIndicatorLayoutParams(View targetView, @Nullable LayoutParams explicitParams) {
        if (explicitParams != null) {
            return explicitParams;
        }
        ViewGroup.LayoutParams existing = targetView.getLayoutParams();
        if (existing instanceof LayoutParams) {
            return (LayoutParams) existing;
        }
        LayoutParams params = new LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                indicatorGravity
        );
        params.setMargins(
                defaultIndicatorLeftMargin,
                defaultIndicatorTopMargin,
                defaultIndicatorRightMargin,
                defaultIndicatorBottomMargin
        );
        return params;
    }


    public interface SlidingPageListener {
        /** 选中页变化时返回从零开始的数据下标，不包含首尾占位页。 */
        void onPageIndex(int index);
    }

    /** 设置选中页监听器，传 null 可移除。 */
    public void setSlidingPageListener(SlidingPageListener slidingPageListener) {
        this.slidingPageListener = slidingPageListener;
    }

    /** 使用内置预设设置轮播切换动画，传 null 或 {@link BannerTransition#DEFAULT} 恢复默认平移。 */
    public void setPageTransition(@Nullable BannerTransition transition) {
        if (transition == null || transition == BannerTransition.DEFAULT) {
            setPageTransformer(false, null);
            return;
        }
        setPageTransformer(transition.isReverseDrawingOrder(), transition.createTransformer());
    }

    /** 设置自定义页面切换动画，默认按正序绘制，传 null 恢复默认平移。 */
    public void setPageTransformer(@Nullable ViewPager.PageTransformer transformer) {
        setPageTransformer(false, transformer);
    }

    /**
     * 设置自定义页面切换动画与绘制顺序，传 null 恢复默认平移。
     * 切换动画时会自动重置已有页面的残留变换属性，避免视觉错位。
     */
    public void setPageTransformer(boolean reverseDrawingOrder,
                                   @Nullable ViewPager.PageTransformer transformer) {
        this.pageTransformer = transformer;
        resetPageTransforms();
        viewPager.setPageTransformer(reverseDrawingOrder, transformer);
        if (viewPager.getChildCount() > 0) {
            viewPager.requestLayout();
        }
    }

    /** 返回当前生效的页面切换动画，默认平移时返回 null。 */
    @Nullable
    public ViewPager.PageTransformer getPageTransformer() {
        return pageTransformer;
    }

    /** 清理 ViewPager 子页面上残留的透明度、缩放、位移和旋转属性。 */
    private void resetPageTransforms() {
        int count = viewPager.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = viewPager.getChildAt(i);
            child.setAlpha(1f);
            child.setScaleX(1f);
            child.setScaleY(1f);
            child.setTranslationX(0f);
            child.setTranslationY(0f);
            child.setRotation(0f);
            child.setRotationX(0f);
            child.setRotationY(0f);
            child.setPivotX(child.getWidth() * 0.5f);
            child.setPivotY(child.getHeight() * 0.5f);
        }
    }


}

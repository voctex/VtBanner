package com.voctex.banner;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.viewpager.widget.ViewPager;

/**
 * Created by Voctex on 2016/10/26.
 * 适用于banner广告的viewpager
 */
public class BannerViewPager extends ViewPager {

    public BannerViewPager(Context context) {
        super(context);
    }

    public BannerViewPager(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    /**
     * 默认是打开的，可以滑动
     */
    private boolean canScroll = true;

    // 设置viewpager是否可以滑动
    public void setCanScroll(boolean canScroll) {
        this.canScroll = canScroll;
    }


    /** 仅在允许滑动时将触摸事件交给 ViewPager，返回是否消费事件。 */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return canScroll && super.onTouchEvent(event);
    }

    /** 单图时不拦截子视图手势，多图时由 ViewPager 判断是否拦截。 */
    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        return canScroll && super.onInterceptTouchEvent(event);
    }
}

package com.voctex.banner.interfac;

import android.view.View;

import androidx.annotation.NonNull;

/**
 * 轮播指示器接口，实现后可通过 {@link com.voctex.banner.BannerLayout#setIndicator(IBannerIndicator)} 替换默认圆点视图。
 */
public interface IBannerIndicator {

    /** 返回需要展示在轮播容器内的指示器视图。 */
    @NonNull
    View getIndicatorView();

    /** 数据总数变化时回调；清空数据时为 0，单图时为 1。 */
    void onPageCountChanged(int count);

    /** 当前选中页变化时回调，position 为从零开始的真实数据下标（不包含首尾占位页）。 */
    void onPageSelected(int position);

    /** 页面滑动进度回调，position 为真实数据下标，便于实现跟随手势的指示器动效（可选实现）。 */
    default void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
    }

    /** 设置选中与未选中状态颜色，配合 {@link com.voctex.banner.BannerLayout#setPointColor(int, int)} 使用（可选实现）。 */
    default void setIndicatorColor(int lightColor, int dimColor) {
    }
}

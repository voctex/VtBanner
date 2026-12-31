package com.voctex.banner;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.voctex.banner.interfac.IBannerIndicator;

/**
 * Created by Voctex on 2016/8/27.
 * 默认圆点指示器视图组
 */
public class BannerPointLayout extends LinearLayout implements IBannerIndicator {
    public BannerPointLayout(Context context) {
        super(context);
        initView();
    }

    public BannerPointLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        initView();
    }

    public BannerPointLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initView();
    }

    /** 使用指定上下文、布局属性、默认样式属性和样式资源创建视图。 */
    public BannerPointLayout(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        initView();
    }

    private int pointCount = 0;
    private Integer lightColor;
    private int dimColor;
    private int currentIndex;

    private int pointRadius = 3;
    private int pointViewWidth = 12;

    private void initView() {

    }

    /**
     * 按半径和内边距（dp）调整指示点大小，保留选中状态
     */
    void setPointSize(int pointRadius, int pointPadding) {
        this.pointRadius = pointRadius;
        this.pointViewWidth = pointRadius * 2 + pointPadding * 2;
        if (getChildCount() > 0) {
            for (int i = 0; i < this.pointCount; i++) {
                BannerPoint bannerPoint = (BannerPoint) getChildAt(i);
                LayoutParams params = (LayoutParams) bannerPoint.getLayoutParams();
                params.width = dip2px(pointViewWidth);
                params.height = dip2px(pointViewWidth);
                bannerPoint.setLayoutParams(params);
                bannerPoint.setPoint(i == currentIndex, dip2px(pointRadius));

            }
        }
    }

    /** 重建指定数量的指示点，清空旧选择并恢复自定义颜色。 */
    void setPointCount(int pointCount) {
        removeAllViews();
        this.pointCount = pointCount;
        currentIndex = 0;
        int size = dip2px(pointViewWidth);
        for (int i = 0; i < pointCount; i++) {
            BannerPoint point = new BannerPoint(getContext());
            point.setPoint(i == 0, dip2px(pointRadius));
            if (lightColor != null) {
                point.setPointColor(lightColor, dimColor);
            }
            addView(point, new LayoutParams(size, size));
        }
    }

    /** 切换到指定数据下标，忽略重复选择和越界回调。 */
    void setPosition(int position) {
        if (position < 0 || position >= pointCount || position == currentIndex) {
            return;
        }
        ((BannerPoint) getChildAt(currentIndex)).setSelect(false);
        currentIndex = position;
        ((BannerPoint) getChildAt(position)).setSelect(true);
    }

    /** 保存并应用选中和未选中颜色，允许先设置颜色再绑定数据。 */
    void setPointColor(int lightColor, int dimColor) {
        this.lightColor = lightColor;
        this.dimColor = dimColor;
        for (int i = 0; i < pointCount; i++) {
            ((BannerPoint) getChildAt(i)).setPointColor(lightColor, dimColor);
        }
    }

    @NonNull
    @Override
    public View getIndicatorView() {
        return this;
    }

    @Override
    public void onPageCountChanged(int count) {
        setPointCount(count);
    }

    @Override
    public void onPageSelected(int position) {
        setPosition(position);
    }

    @Override
    public void setIndicatorColor(int lightColor, int dimColor) {
        setPointColor(lightColor, dimColor);
    }
    /**
     * 将dip或dp值转换为px值，保证尺寸大小不变
     *
     * @param dipValue scale
     *                 （DisplayMetrics类中属性density）
     * @return
     */
    private int dip2px(float dipValue) {
        final float scale = getContext().getResources().getDisplayMetrics().density;
        return (int) (dipValue * scale + 0.5f);
    }
}

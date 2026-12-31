package com.voctex.banner;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.ViewPager;

/**
 * 内置轮播页面切换动画预设，配合 {@link BannerLayout#setPageTransition(BannerTransition)} 使用。
 */
public enum BannerTransition {

    /** 默认水平滑动。 */
    DEFAULT(false),

    /** 原地淡入淡出。 */
    FADE(false),

    /** 景深层叠，新页面从底层缩放浮现。 */
    DEPTH(true),

    /** 缩放渐隐，切换过程中缩小并降低透明度。 */
    ZOOM_OUT(false),

    /** 中心缩放，两侧页面平滑缩小。 */
    SCALE(false),

    /** 3D 立方体透视翻转。 */
    CUBE(false);

    private static final float DEPTH_MIN_SCALE = 0.75f;
    private static final float ZOOM_MIN_SCALE = 0.85f;
    private static final float ZOOM_MIN_ALPHA = 0.5f;
    private static final float SCALE_MIN_SCALE = 0.88f;
    private static final float SCALE_MIN_ALPHA = 0.7f;
    private static final float CUBE_MAX_ROTATION = 45f;
    private static final float CUBE_CAMERA_DISTANCE_DP = 8000f;

    private final boolean reverseDrawingOrder;

    BannerTransition(boolean reverseDrawingOrder) {
        this.reverseDrawingOrder = reverseDrawingOrder;
    }

    /** 返回该动画是否需要反转 ViewPager 子视图绘制顺序。 */
    public boolean isReverseDrawingOrder() {
        return reverseDrawingOrder;
    }

    /** 创建对应的 {@link ViewPager.PageTransformer}，默认平移返回 {@code null}。 */
    @Nullable
    public ViewPager.PageTransformer createTransformer() {
        return switch (this) {
            case FADE -> BannerTransition::transformFade;
            case DEPTH -> BannerTransition::transformDepth;
            case ZOOM_OUT -> BannerTransition::transformZoomOut;
            case SCALE -> BannerTransition::transformScale;
            case CUBE -> BannerTransition::transformCube;
            case DEFAULT -> null;
        };
    }

    private static void transformFade(@NonNull View page, float position) {
        if (position <= -1f || position >= 1f) {
            page.setAlpha(0f);
            page.setTranslationX(0f);
            return;
        }
        page.setTranslationX(-page.getWidth() * position);
        page.setAlpha(1f - Math.abs(position));
    }

    private static void transformDepth(@NonNull View page, float position) {
        if (position <= -1f || position >= 1f) {
            page.setAlpha(0f);
            page.setTranslationX(0f);
            page.setScaleX(1f);
            page.setScaleY(1f);
        } else if (position <= 0f) {
            page.setAlpha(1f);
            page.setTranslationX(0f);
            page.setScaleX(1f);
            page.setScaleY(1f);
        } else {
            page.setAlpha(1f - position);
            page.setTranslationX(page.getWidth() * -position);
            float scale = DEPTH_MIN_SCALE + (1f - DEPTH_MIN_SCALE) * (1f - position);
            page.setScaleX(scale);
            page.setScaleY(scale);
        }
    }

    private static void transformZoomOut(@NonNull View page, float position) {
        if (position <= -1f || position >= 1f) {
            page.setAlpha(0f);
            page.setTranslationX(0f);
            page.setScaleX(1f);
            page.setScaleY(1f);
            return;
        }
        float scale = Math.max(ZOOM_MIN_SCALE, 1f - Math.abs(position));
        float vertMargin = page.getHeight() * (1f - scale) / 2f;
        float horzMargin = page.getWidth() * (1f - scale) / 2f;
        if (position < 0f) {
            page.setTranslationX(horzMargin - vertMargin / 2f);
        } else {
            page.setTranslationX(-horzMargin + vertMargin / 2f);
        }
        page.setScaleX(scale);
        page.setScaleY(scale);
        page.setAlpha(ZOOM_MIN_ALPHA
                + (scale - ZOOM_MIN_SCALE) / (1f - ZOOM_MIN_SCALE) * (1f - ZOOM_MIN_ALPHA));
    }

    private static void transformScale(@NonNull View page, float position) {
        if (position <= -1f || position >= 1f) {
            page.setScaleX(SCALE_MIN_SCALE);
            page.setScaleY(SCALE_MIN_SCALE);
            page.setAlpha(SCALE_MIN_ALPHA);
            return;
        }
        float factor = 1f - Math.abs(position);
        float scale = SCALE_MIN_SCALE + (1f - SCALE_MIN_SCALE) * factor;
        page.setScaleX(scale);
        page.setScaleY(scale);
        page.setAlpha(SCALE_MIN_ALPHA + (1f - SCALE_MIN_ALPHA) * factor);
    }

    private static void transformCube(@NonNull View page, float position) {
        float density = page.getResources().getDisplayMetrics().density;
        page.setCameraDistance(density * CUBE_CAMERA_DISTANCE_DP);
        float halfHeight = page.getHeight() * 0.5f;
        if (position <= -1f || position >= 1f) {
            page.setPivotX(page.getWidth() * 0.5f);
            page.setPivotY(halfHeight);
            page.setRotationY(0f);
            page.setAlpha(0f);
        } else if (position < 0f) {
            page.setPivotX(page.getWidth());
            page.setPivotY(halfHeight);
            page.setRotationY(CUBE_MAX_ROTATION * position);
            page.setAlpha(1f + position * 0.35f);
        } else if (position > 0f) {
            page.setPivotX(0f);
            page.setPivotY(halfHeight);
            page.setRotationY(CUBE_MAX_ROTATION * position);
            page.setAlpha(1f - position * 0.35f);
        } else {
            page.setPivotX(page.getWidth() * 0.5f);
            page.setPivotY(halfHeight);
            page.setRotationY(0f);
            page.setAlpha(1f);
        }
    }
}

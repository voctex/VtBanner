package com.voctex.banner;

import android.app.Activity;
import android.graphics.Color;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.viewpager.widget.ViewPager;

import com.voctex.banner.interfac.IBannerEntity;
import com.voctex.banner.interfac.IBannerIndicator;
import com.voctex.banner.interfac.OnBannerImgShowListener;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class BannerLayoutTest {
    private final List<IBannerEntity> items = Arrays.asList(() -> "A", () -> "B", () -> "C");
    private final List<String> loaded = new ArrayList<>();
    private final OnBannerImgShowListener loader = (url, image) -> loaded.add(url);
    private BannerLayout banner;
    private ViewPager pager;
    private BannerPointLayout points;

    /** 将轮播放入可见窗口，使用真实布局和主线程消息队列。 */
    @Before
    public void setUp() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        banner = new BannerLayout(activity);
        activity.setContentView(banner);
        pager = banner.findViewById(R.id.vt_banner_id);
        points = banner.findViewById(R.id.vt_banner_point);
        waitMillis(50);
        banner.dispatchWindowVisibilityChanged(View.VISIBLE);
    }

    /** 推进主线程虚拟时钟指定毫秒数，执行到期的动画和任务。 */
    private void waitMillis(long millis) {
        while (millis > 0) {
            long step = Math.min(millis, 16);
            shadowOf(Looper.getMainLooper()).idleFor(step, TimeUnit.MILLISECONDS);
            if (pager.isAttachedToWindow()) {
                pager.computeScroll();
            }
            millis -= step;
        }
    }

    /** 验证只加载可见页与相邻页，重绑单图和清空时不会遗留旧页面，占位底图按空状态切换。 */
    @Test
    public void rebindAndClear() {
        View placeholder = banner.findViewById(R.id.vt_banner_placeholder);
        assertEquals(View.VISIBLE, placeholder.getVisibility());

        banner.setEntities(items, loader);
        waitMillis(50);
        assertEquals(View.GONE, placeholder.getVisibility());
        assertEquals(3, loaded.size());
        assertEquals(3, points.getChildCount());
        pager.setCurrentItem(3, false);
        banner.setEntities(Collections.singletonList(items.get(0)), loader);
        banner.schedule(0, 100);
        waitMillis(500);
        assertEquals(1, pager.getAdapter().getCount());
        assertEquals(0, pager.getCurrentItem());
        assertEquals(1, points.getChildCount());
        banner.setEntities(null, null);
        assertEquals(View.VISIBLE, placeholder.getVisibility());
        assertNull(pager.getAdapter());
        assertEquals(0, points.getChildCount());
        assertEquals(0, pager.getChildCount());
    }

    /** 验证首尾跳转、占位页点击和选中回调都使用真实下标。 */
    @Test
    public void wrapsBothDirectionsWithoutDuplicateCallbacks() {
        List<Integer> selected = new ArrayList<>();
        List<Integer> clicks = new ArrayList<>();
        banner.setSlidingPageListener(selected::add);
        banner.setOnBannerClickListener((index, item) -> {
            assertSame(items.get(index), item);
            clicks.add(index);
        });
        banner.setEntities(items, loader);
        waitMillis(50);

        pager.setCurrentItem(0, true);
        waitMillis(900);
        assertEquals(3, pager.getCurrentItem());
        pager.setCurrentItem(4, true);
        waitMillis(900);
        assertEquals(1, pager.getCurrentItem());
        assertEquals(Arrays.asList(0, 2, 0), selected);
        for (int i = 0; i < pager.getChildCount(); i++) {
            pager.getChildAt(i).performClick();
        }
        Collections.sort(clicks);
        assertEquals(Arrays.asList(0, 1, 2), clicks);
    }

    /** 验证翻页中途清空再绑定，不会被旧动画或旧数据覆盖。 */
    @Test
    public void replaceDataDuringAnimation() {
        banner.setEntities(items, loader);
        waitMillis(50);
        pager.setCurrentItem(2, true);
        waitMillis(50);
        banner.setEntities(Collections.emptyList(), null);
        banner.setEntities(items.subList(0, 2), loader);
        waitMillis(900);
        assertEquals(1, pager.getCurrentItem());
        assertEquals(2, points.getChildCount());
        assertEquals(pager.getWidth(), pager.getScrollX());
    }

    /** 验证重复启动只保留最新计时，主动停止后不再翻页。 */
    @Test
    public void rescheduleAndStop() {
        banner.schedule(100, 1000);
        banner.setEntities(items, loader);
        banner.schedule(500, 1000);
        waitMillis(400);
        assertEquals(1, pager.getCurrentItem());
        waitMillis(150);
        assertEquals(2, pager.getCurrentItem());
        banner.stop();
        waitMillis(3000);
        assertEquals(2, pager.getCurrentItem());
    }

    /** 验证隐藏和移除期间暂停，重新挂载后恢复。 */
    @Test
    public void visibilityAndAttachment() {
        banner.setEntities(items, loader);
        banner.schedule(500, 2000);
        banner.setVisibility(View.GONE);
        waitMillis(800);
        assertEquals(1, pager.getCurrentItem());
        banner.setVisibility(View.VISIBLE);
        waitMillis(600);
        assertEquals(2, pager.getCurrentItem());
        ViewGroup parent = (ViewGroup) banner.getParent();
        parent.removeView(banner);
        waitMillis(3000);
        assertEquals(2, pager.getCurrentItem());
        parent.addView(banner);
        banner.dispatchWindowVisibilityChanged(View.VISIBLE);
        waitMillis(600);
        assertEquals(3, pager.getCurrentItem());
    }

    /** 验证按住时不会自动翻页，手势取消后等待完整间隔再翻页。 */
    @Test
    public void touchPausesPlayback() {
        banner.setEntities(items, loader);
        banner.schedule(500, 1000);
        waitMillis(100);
        sendTouch(MotionEvent.ACTION_DOWN);
        waitMillis(700);
        assertEquals(1, pager.getCurrentItem());
        sendTouch(MotionEvent.ACTION_CANCEL);
        waitMillis(900);
        assertEquals(1, pager.getCurrentItem());
        waitMillis(150);
        assertEquals(2, pager.getCurrentItem());
    }

    /** 验证窗口隐藏时不翻页，恢复后能自动跨越最后一页。 */
    @Test
    public void autoplayWrapsAfterWindowResumes() {
        List<Integer> selected = new ArrayList<>();
        banner.setSlidingPageListener(selected::add);
        banner.setEntities(items, loader);
        banner.schedule(300, 1000);
        banner.dispatchWindowVisibilityChanged(View.GONE);
        waitMillis(3000);
        assertEquals(Collections.singletonList(0), selected);
        banner.dispatchWindowVisibilityChanged(View.VISIBLE);
        for (int i = 0; i < 60 && selected.size() < 4; i++) {
            waitMillis(100);
        }
        waitMillis(700);
        assertEquals(Arrays.asList(0, 1, 2, 0), selected);
        assertEquals(1, pager.getCurrentItem());
    }

    /** 验证自定义页面切换动画会被触发、重绑数据后保留，清除后恢复页面默认变换属性。 */
    @Test
    public void customPageTransformerAndReset() {
        List<Float> positions = new ArrayList<>();
        ViewPager.PageTransformer custom = (page, position) -> {
            positions.add(position);
            page.setAlpha(0.5f);
            page.setScaleX(0.8f);
            page.setScaleY(0.8f);
            page.setRotationY(15f);
        };

        banner.setPageTransformer(custom);
        assertSame(custom, banner.getPageTransformer());

        banner.setEntities(items, loader);
        waitMillis(50);
        pager.setCurrentItem(2, true);
        waitMillis(500);
        assertFalse(positions.isEmpty());

        // 重绑数据后仍保留当前自定义动画
        positions.clear();
        banner.setEntities(items.subList(0, 2), loader);
        waitMillis(50);
        assertSame(custom, banner.getPageTransformer());
        pager.setCurrentItem(2, true);
        waitMillis(500);
        assertFalse(positions.isEmpty());

        // 清除动画时应自动重置子视图残留的透明度、缩放和旋转
        banner.setPageTransformer(null);
        assertNull(banner.getPageTransformer());
        assertTrue(pager.getChildCount() > 0);
        for (int i = 0; i < pager.getChildCount(); i++) {
            View child = pager.getChildAt(i);
            assertEquals(1f, child.getAlpha(), 0.001f);
            assertEquals(1f, child.getScaleX(), 0.001f);
            assertEquals(1f, child.getScaleY(), 0.001f);
            assertEquals(0f, child.getTranslationX(), 0.001f);
            assertEquals(0f, child.getRotationY(), 0.001f);
        }
    }

    /** 验证所有内置切换动画预设在静止位置保持原状，离屏位置不重叠拦截点击，且可切回默认平移。 */
    @Test
    public void builtInTransitionsTransformAndClear() {
        assertNull(BannerTransition.DEFAULT.createTransformer());
        assertTrue(BannerTransition.DEPTH.isReverseDrawingOrder());
        assertFalse(BannerTransition.FADE.isReverseDrawingOrder());

        View page = new View(banner.getContext());
        page.layout(0, 0, 400, 200);

        for (BannerTransition transition : BannerTransition.values()) {
            banner.setPageTransition(transition);
            ViewPager.PageTransformer transformer = banner.getPageTransformer();
            if (transition == BannerTransition.DEFAULT) {
                assertNull(transformer);
                continue;
            }
            assertNotNull(transformer);

            // 先重置视图到干净初始态，模拟切换到新动画后的真实运行环境
            page.setAlpha(1f);
            page.setScaleX(1f);
            page.setScaleY(1f);
            page.setTranslationX(0f);
            page.setRotationY(0f);

            // 中间过渡位置不应产生 NaN 或异常值
            transformer.transformPage(page, -0.5f);
            assertFalse(Float.isNaN(page.getAlpha()));
            assertFalse(Float.isNaN(page.getScaleX()));
            transformer.transformPage(page, 0.5f);
            assertFalse(Float.isNaN(page.getAlpha()));
            assertFalse(Float.isNaN(page.getScaleX()));

            // 回到静止居中页 (position = 0) 时必须完全复原该动画修改过的所有属性
            transformer.transformPage(page, 0f);
            assertEquals(transition.name(), 1f, page.getAlpha(), 0.001f);
            assertEquals(transition.name(), 1f, page.getScaleX(), 0.001f);
            assertEquals(transition.name(), 1f, page.getScaleY(), 0.001f);
            assertEquals(transition.name(), 0f, page.getTranslationX(), 0.001f);
            assertEquals(transition.name(), 0f, page.getRotationY(), 0.001f);

            // 离屏页 (±1) 必须归零 translationX，避免透明重叠拦截点击
            transformer.transformPage(page, -1f);
            assertEquals(transition.name(), 0f, page.getTranslationX(), 0.001f);
            transformer.transformPage(page, 1f);
            assertEquals(transition.name(), 0f, page.getTranslationX(), 0.001f);
        }

        banner.setPageTransition(null);
        assertNull(banner.getPageTransformer());
    }

    /** 验证可通过 IBannerIndicator 替换默认指示器，自动同步总数/选中页/颜色/位置/可见性，且传 null 可恢复默认圆点。 */
    @Test
    public void customIndicatorReplaceSyncAndRestore() {
        List<Integer> counts = new ArrayList<>();
        List<Integer> selections = new ArrayList<>();
        List<Integer> scrolledPositions = new ArrayList<>();
        int[] colors = new int[2];
        View customView = new View(banner.getContext());

        IBannerIndicator customIndicator = new IBannerIndicator() {
            @NonNull
            @Override
            public View getIndicatorView() {
                return customView;
            }

            @Override
            public void onPageCountChanged(int count) {
                counts.add(count);
            }

            @Override
            public void onPageSelected(int position) {
                selections.add(position);
            }

            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
                scrolledPositions.add(position);
            }

            @Override
            public void setIndicatorColor(int lightColor, int dimColor) {
                colors[0] = lightColor;
                colors[1] = dimColor;
            }
        };

        // 先绑定数据、设置颜色与位置并翻到第 2 页（下标 1）
        banner.setPointColor(Color.CYAN, Color.GRAY);
        banner.setPointPotision(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        banner.setEntities(items, loader);
        waitMillis(50);
        pager.setCurrentItem(2, false);
        waitMillis(50);

        // 动态替换指示器：应卸载默认圆点、挂载自定义视图，并立即同步总数、当前下标、颜色与对齐方式
        banner.setIndicator(customIndicator);
        assertSame(customIndicator, banner.getIndicator());
        assertNull(points.getParent());
        assertNotNull(customView.getParent());
        assertEquals(Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                ((FrameLayout.LayoutParams) customView.getLayoutParams()).gravity);
        assertEquals(Color.CYAN, colors[0]);
        assertEquals(Color.GRAY, colors[1]);
        assertEquals(Collections.singletonList(3), counts);
        assertEquals(Collections.singletonList(1), selections);

        // 翻页跨越末尾时应向自定义指示器传递真实数据下标
        pager.setCurrentItem(4, true);
        waitMillis(900);
        assertEquals(Integer.valueOf(0), selections.get(selections.size() - 1));
        assertFalse(scrolledPositions.isEmpty());
        for (int pos : scrolledPositions) {
            assertTrue(pos >= 0 && pos < items.size());
        }

        // 支持显式传 LayoutParams 并保留可见性状态
        banner.setIndicatorVisible(false);
        assertEquals(View.GONE, customView.getVisibility());
        FrameLayout.LayoutParams explicitParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.START
        );
        banner.setIndicator(customIndicator, explicitParams);
        assertEquals(Gravity.BOTTOM | Gravity.START,
                ((FrameLayout.LayoutParams) customView.getLayoutParams()).gravity);
        assertEquals(View.GONE, customView.getVisibility());

        // 传 null 恢复默认圆点指示器并同步当前状态
        banner.setIndicatorVisible(true);
        banner.setIndicator(null);
        assertSame(points, banner.getIndicator());
        assertNull(customView.getParent());
        assertNotNull(points.getParent());
        assertEquals(View.VISIBLE, points.getVisibility());
        assertEquals(items.size(), points.getChildCount());
    }

    /** 向轮播中心发送指定触摸动作并回收事件。 */
    private void sendTouch(int action) {
        MotionEvent event = MotionEvent.obtain(0, 0, action, banner.getWidth() / 2f,
                banner.getHeight() / 2f, 0);
        banner.dispatchTouchEvent(event);
        event.recycle();
    }
}

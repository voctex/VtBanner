package com.voctex.banner;

import android.app.Activity;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.viewpager.widget.ViewPager;

import com.voctex.banner.interfac.IBannerEntity;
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

    /** 向轮播中心发送指定触摸动作并回收事件。 */
    private void sendTouch(int action) {
        MotionEvent event = MotionEvent.obtain(0, 0, action, banner.getWidth() / 2f,
                banner.getHeight() / 2f, 0);
        banner.dispatchTouchEvent(event);
        event.recycle();
    }
}

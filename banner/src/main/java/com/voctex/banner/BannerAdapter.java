package com.voctex.banner;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.viewpager.widget.PagerAdapter;

import com.voctex.banner.interfac.IBannerEntity;
import com.voctex.banner.interfac.OnBannerClickListener;
import com.voctex.banner.interfac.OnBannerImgShowListener;

import java.util.ArrayList;
import java.util.List;

/** 只为 ViewPager 当前需要的页面创建图片视图。 */
public class BannerAdapter extends PagerAdapter {
    private final Context context;
    private final List<IBannerEntity> pages;
    private final OnBannerImgShowListener loader;
    private OnBannerClickListener clickListener;

    /** 保存视图上下文、页面快照（多图包含首尾占位页）和图片加载回调。 */
    public BannerAdapter(Context context, List<IBannerEntity> pages, OnBannerImgShowListener loader) {
        this.context = context;
        this.pages = new ArrayList<>(pages);
        this.loader = loader;
    }

    /** 将含占位页的位置换算为从零开始的数据下标，单图没有占位页。 */
    int dataIndex(int position) {
        if (pages.size() <= 2) {
            return position;
        }
        if (position == 0) {
            return pages.size() - 3;
        }
        return position == pages.size() - 1 ? 0 : position - 1;
    }

    /** 从容器移除已离开缓存范围的页面，释放点击监听。 */
    @Override
    public void destroyItem(ViewGroup container, int position, Object object) {
        View page = (View) object;
        page.setOnClickListener(null);
        container.removeView(page);
    }

    /** 创建指定位置的图片页，绑定真实数据下标并返回加入容器的视图。 */
    @Override
    public Object instantiateItem(ViewGroup container, int position) {
        IBannerEntity entity = pages.get(position);
        ImageView image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setOnClickListener(view -> {
            if (clickListener != null) {
                clickListener.onBannerClick(dataIndex(position), entity);
            }
        });
        if (loader != null) {
            loader.onBannerShow(entity.getBannerImgUrlStr(), image);
        }
        container.addView(image);
        return image;
    }

    /** 返回包含占位页的总页数。 */
    @Override
    public int getCount() {
        return pages.size();
    }

    /** 判断视图是否为指定的页面对象。 */
    @Override
    public boolean isViewFromObject(View view, Object object) {
        return view == object;
    }

    /** 更新所有页面共用的点击回调，传 null 可移除。 */
    void setOnBannerClickListener(OnBannerClickListener listener) {
        clickListener = listener;
    }
}

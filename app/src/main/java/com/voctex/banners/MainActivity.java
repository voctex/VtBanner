package com.voctex.banners;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.graphics.Color;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.Priority;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.voctex.banner.BannerLayout;
import com.voctex.banner.BannerTransition;
import com.voctex.banner.interfac.IBannerEntity;
import com.voctex.banner.interfac.OnBannerClickListener;
import com.voctex.banner.interfac.OnBannerImgShowListener;
import com.voctex.banners.bean.BannerEntity;
import com.voctex.banners.indicator.NumericBadgeIndicator;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity
        implements OnBannerClickListener, OnBannerImgShowListener {

    private static final long SPLASH_HOLD_MILLIS = 350L;
    private static final long SPLASH_EXIT_MILLIS = 280L;

    private static final int[] DEMO_IMAGES = {
            R.drawable.banner_demo_1,
            R.drawable.banner_demo_2,
            R.drawable.banner_demo_3,
            R.drawable.banner_demo_4
    };

    private static final int[] DEMO_TITLES = {
            R.string.banner_title_1,
            R.string.banner_title_2,
            R.string.banner_title_3,
            R.string.banner_title_4
    };

    private static final BannerTransition[] TRANSITIONS = {
            BannerTransition.DEFAULT,
            BannerTransition.FADE,
            BannerTransition.DEPTH,
            BannerTransition.ZOOM_OUT,
            BannerTransition.SCALE,
            BannerTransition.CUBE
    };

    private static final int[] TRANSITION_LABELS = {
            R.string.transition_default,
            R.string.transition_fade,
            R.string.transition_depth,
            R.string.transition_zoom_out,
            R.string.transition_scale,
            R.string.transition_cube
    };

    private boolean emptyBannerLoaded = false;
    private int selectedTransitionIndex = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        setupSplashTransition(splashScreen);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        applyWindowInsets();
        initView();
    }

    /** 保持短暂品牌展示并以平滑缩放淡出动画过渡到主界面。 */
    private void setupSplashTransition(SplashScreen splashScreen) {
        long startTime = SystemClock.uptimeMillis();
        splashScreen.setKeepOnScreenCondition(
                () -> SystemClock.uptimeMillis() - startTime < SPLASH_HOLD_MILLIS
        );
        splashScreen.setOnExitAnimationListener(splashScreenViewProvider -> {
            View splashView = splashScreenViewProvider.getView();
            View iconView = splashScreenViewProvider.getIconView();

            ObjectAnimator fadeOut = ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f);
            ObjectAnimator scaleX = ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.12f);
            ObjectAnimator scaleY = ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.12f);
            AnimatorSet animatorSet = new AnimatorSet();
            animatorSet.playTogether(fadeOut, scaleX, scaleY);
            animatorSet.setDuration(SPLASH_EXIT_MILLIS);
            animatorSet.setInterpolator(new DecelerateInterpolator());
            animatorSet.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    splashScreenViewProvider.remove();
                }
            });
            animatorSet.start();
        });
    }

    /** 适配全面屏与 Android 15+ 边到边系统栏内边距，避免顶部与底部被遮挡。 */
    private void applyWindowInsets() {
        View content = findViewById(R.id.main_content);
        int baseStart = content.getPaddingStart();
        int baseTop = content.getPaddingTop();
        int baseEnd = content.getPaddingEnd();
        int baseBottom = content.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activity_main), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            content.setPaddingRelative(
                    baseStart + bars.left,
                    baseTop + bars.top,
                    baseEnd + bars.right,
                    baseBottom + bars.bottom
            );
            return insets;
        });
    }

    /** 绑定手动轮播、自动循环轮播与无资源占位底图演示。 */
    private void initView() {
        int brandBlue = ContextCompat.getColor(this, R.color.colorPrimary);
        int brandMint = ContextCompat.getColor(this, R.color.colorAccent);
        int indicatorDim = ContextCompat.getColor(this, R.color.indicator_dim);

        List<IBannerEntity> demoEntities = buildDemoEntities(0);

        BannerLayout manualBanner = findViewById(R.id.main_bannerlayout);
        manualBanner.setClipToOutline(true);
        int badgeMargin = Math.round(12 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END
        );
        badgeParams.setMargins(badgeMargin, badgeMargin, badgeMargin, badgeMargin);
        manualBanner.setIndicator(new NumericBadgeIndicator(this), badgeParams);
        manualBanner.setEntities(demoEntities, this);
        manualBanner.setOnBannerClickListener(this);

        BannerLayout autoBanner = findViewById(R.id.main_bannerlayout1);
        autoBanner.setClipToOutline(true);
        autoBanner.setPointColor(brandMint, indicatorDim);
        autoBanner.setPointPotision(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        autoBanner.setPageTransition(TRANSITIONS[selectedTransitionIndex]);
        autoBanner.setEntities(buildDemoEntities(1), this);
        autoBanner.schedule(2000, 3000);
        autoBanner.setOnBannerClickListener(this);
        initTransitionChips(autoBanner);

        BannerLayout emptyBanner = findViewById(R.id.main_bannerlayout_empty);
        emptyBanner.setClipToOutline(true);
        emptyBanner.setPointColor(brandBlue, indicatorDim);
        emptyBanner.setEntities(null, null);
        emptyBanner.setOnBannerClickListener(this);

        TextView toggleButton = findViewById(R.id.btn_toggle_empty);
        toggleButton.setOnClickListener(view -> {
            emptyBannerLoaded = !emptyBannerLoaded;
            if (emptyBannerLoaded) {
                emptyBanner.setEntities(buildDemoEntities(2), this);
                toggleButton.setText(R.string.action_clear_demo);
            } else {
                emptyBanner.setEntities(null, null);
                toggleButton.setText(R.string.action_load_demo);
            }
        });
    }

    /** 初始化自动轮播卡片底部的动画预设切换标签。 */
    private void initTransitionChips(BannerLayout targetBanner) {
        LinearLayout chipGroup = findViewById(R.id.transition_chip_group);
        chipGroup.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int padH = Math.round(12 * density);
        int padV = Math.round(6 * density);
        int marginEnd = Math.round(8 * density);
        int primaryColor = ContextCompat.getColor(this, R.color.colorPrimary);

        List<TextView> chips = new ArrayList<>(TRANSITIONS.length);
        for (int i = 0; i < TRANSITIONS.length; i++) {
            final int index = i;
            TextView chip = new TextView(this);
            chip.setText(TRANSITION_LABELS[i]);
            chip.setTextSize(12f);
            chip.setPadding(padH, padV, padH, padV);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            if (i < TRANSITIONS.length - 1) {
                params.setMarginEnd(marginEnd);
            }
            chip.setLayoutParams(params);
            chip.setOnClickListener(v -> {
                selectedTransitionIndex = index;
                targetBanner.setPageTransition(TRANSITIONS[index]);
                updateChipStyles(chips, selectedTransitionIndex, primaryColor);
            });
            chips.add(chip);
            chipGroup.addView(chip);
        }
        updateChipStyles(chips, selectedTransitionIndex, primaryColor);
    }

    private void updateChipStyles(List<TextView> chips, int selectedIndex, int primaryColor) {
        for (int i = 0; i < chips.size(); i++) {
            TextView chip = chips.get(i);
            boolean selected = i == selectedIndex;
            chip.setBackgroundResource(selected
                    ? R.drawable.bg_action_chip_selected
                    : R.drawable.bg_action_chip);
            chip.setTextColor(selected ? Color.WHITE : primaryColor);
        }
    }

    /** 构造本地示例轮播实体列表，支持指定起始偏移展示不同首图。 */
    private List<IBannerEntity> buildDemoEntities(int startOffset) {
        String resourceBase = "android.resource://" + getPackageName() + "/";
        List<IBannerEntity> entities = new ArrayList<>(DEMO_IMAGES.length);
        for (int i = 0; i < DEMO_IMAGES.length; i++) {
            int idx = (i + startOffset) % DEMO_IMAGES.length;
            BannerEntity entity = new BannerEntity();
            entity.setAdResId(DEMO_IMAGES[idx]);
            entity.setAdImg(resourceBase + DEMO_IMAGES[idx]);
            entity.setAdTitle(getString(DEMO_TITLES[idx]));
            entities.add(entity);
        }
        return entities;
    }

    @Override
    public void onBannerClick(int position, IBannerEntity bean) {
        String title = bean instanceof BannerEntity ? ((BannerEntity) bean).getAdTitle() : "";
        String message = getString(R.string.banner_click_toast, position + 1, title);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    /** 将 url 指向的图片加载到轮播视图 imgView，加载中或失败时显示品牌占位底图。 */
    @Override
    public void onBannerShow(String url, ImageView imgView) {
        Glide.with(this)
                .load(url)
                .centerCrop()
                .priority(Priority.HIGH)
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .placeholder(com.voctex.banner.R.mipmap.pic_banner_load)
                .error(com.voctex.banner.R.mipmap.pic_banner_load)
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(imgView);
    }
}

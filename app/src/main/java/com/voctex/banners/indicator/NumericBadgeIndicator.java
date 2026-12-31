package com.voctex.banners.indicator;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.voctex.banner.interfac.IBannerIndicator;

import java.util.Locale;

/**
 * 示例自定义指示器：以半透明胶囊角标形式显示 "当前页 / 总页数"。
 */
public class NumericBadgeIndicator implements IBannerIndicator {

    private final TextView badgeView;
    private int totalCount;

    public NumericBadgeIndicator(@NonNull Context context) {
        badgeView = new TextView(context);
        float density = context.getResources().getDisplayMetrics().density;
        int padH = Math.round(10 * density);
        int padV = Math.round(4 * density);
        badgeView.setPadding(padH, padV, padH, padV);
        badgeView.setTextColor(Color.WHITE);
        badgeView.setTextSize(11f);

        GradientDrawable background = new GradientDrawable();
        background.setColor(0x99161B2E);
        background.setCornerRadius(999f);
        badgeView.setBackground(background);
        badgeView.setVisibility(View.GONE);
    }

    @NonNull
    @Override
    public View getIndicatorView() {
        return badgeView;
    }

    @Override
    public void onPageCountChanged(int count) {
        totalCount = count;
        if (count <= 0) {
            badgeView.setVisibility(View.GONE);
            badgeView.setText("");
        } else {
            badgeView.setVisibility(View.VISIBLE);
            badgeView.setText(String.format(Locale.US, "1 / %d", count));
        }
    }

    @Override
    public void onPageSelected(int position) {
        if (totalCount > 0) {
            badgeView.setText(String.format(Locale.US, "%d / %d", position + 1, totalCount));
        }
    }
}

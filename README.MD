<p align="center">
  <img src="docs/vtbanner.png" width="152" alt="VtBanner">
</p>

<h1 align="center">VtBanner</h1>

[![Maven Central](https://img.shields.io/maven-central/v/io.github.voctex/banner?label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.voctex/banner)

Android 图片轮播控件，支持手势滑动、首尾循环和自动翻页。图片按需加载，可接入 Glide 或项目现有的图片加载器。

[快速接入](#快速接入-androidx) · [常用 API](#常用-api) · [示例应用](app/src/main/java/com/voctex/banners/MainActivity.java) · [构建与发布](docs/publishing.md)

<details>
<summary>查看轮播效果</summary>

![VtBanner 手动滑动与自动轮播演示](gif/banners.gif)

</details>

## 选择版本

| 项目使用的组件库 | 版本 | Gradle 依赖 |
| --- | --- | --- |
| AndroidX | **最新 2.1.0（从 2.0.0 起）** | `implementation 'io.github.voctex:banner:2.1.0'` |
| Android Support Library | **最终版 1.0.7** | `implementation 'com.voctex.banner:banner:1.0.7'` |

1.0.7 原发布于 JCenter，需要已有的仓库镜像或本地缓存。迁移到 AndroidX 后，请**替换旧依赖**，不要同时引入两个版本。Java 包名和 XML 控件类名保持不变。

## 快速接入 AndroidX

2.0.0 起要求 `minSdk >= 24`（Android 7.0）和 `compileSdk >= 37`。

### 1. 添加依赖

在 `settings.gradle` 的依赖仓库中启用 `google()` 和 `mavenCentral()`，然后在应用模块的 `build.gradle` 中添加依赖。

```gradle
dependencies {
    implementation 'io.github.voctex:banner:2.1.0'
}
```

### 2. 添加轮播控件

将以下控件放入页面布局。

```xml
<com.voctex.banner.BannerLayout
    android:id="@+id/banner"
    android:layout_width="match_parent"
    android:layout_height="180dp" />
```

### 3. 绑定图片并启动轮播

将两张图片命名为 `banner_1.jpg` 和 `banner_2.jpg`，放入应用的 `res/drawable/`。在 Activity 中导入以下类。

```java
import android.net.Uri;
import com.voctex.banner.BannerLayout;
import com.voctex.banner.interfac.IBannerEntity;
import java.util.Arrays;
import java.util.List;
```

在 `setContentView(...)` 之后绑定图片。这个示例直接读取本地资源，无需网络或额外依赖。

```java
BannerLayout banner = findViewById(R.id.banner);
String base = "android.resource://" + getPackageName() + "/";
List<IBannerEntity> items = Arrays.asList(
        () -> base + R.drawable.banner_1,
        () -> base + R.drawable.banner_2
);

banner.setEntities(items, (url, image) -> image.setImageURI(Uri.parse(url)));
banner.schedule(2000, 3000);
```

打开页面后，第一张图片停留 2 秒，之后每次翻页完成后停留 3 秒。按住图片可暂停轮播，松手后重新计时。

**加载网络图片**时，让业务实体实现 [IBannerEntity](banner/src/main/java/com/voctex/banner/interfac/IBannerEntity.java)，通过 `getBannerImgUrlStr()` 返回图片 URL。已使用 Glide 的项目可导入 `com.bumptech.glide.Glide`，将上面的 `setEntities` 调用替换为以下代码。

```java
banner.setEntities(items, (url, image) ->
        Glide.with(image).load(url).centerCrop().into(image));
```

## 常用 API

| 方法 | 行为 |
| --- | --- |
| `schedule()` | 首次等待 2 秒，每次翻页后停留 4 秒 |
| `schedule(delay, period)` | 自定义首次等待时间和每页停留时间，单位为毫秒。重复调用会替换上次计时 |
| `stop()` | 停止自动翻页，调用 `schedule()` 可重新启动 |
| `setPointColor(lightColor, dimColor)` | 设置指示器的选中和未选中颜色 |
| `setPointPotision(gravity)` | 设置指示器位置，例如底部居中可传入 `Gravity.BOTTOM \| Gravity.CENTER_HORIZONTAL` |
| `setIndicator(indicator)` | 实现 [IBannerIndicator](banner/src/main/java/com/voctex/banner/interfac/IBannerIndicator.java) 替换默认圆点视图（支持 `setIndicator(indicator, layoutParams)` 重载），传 `null` 恢复默认圆点 |
| `getIndicator()` | 返回当前生效的指示器实例 |
| `setIndicatorVisible(visible)` | 控制当前指示器是否显示 |
| `setOnBannerClickListener(listener)` | 点击时返回从 0 开始的下标和对应实体 |
| `setSlidingPageListener(listener)` | 首次选中或选中页变化时返回从 0 开始的下标 |
| `setPageTransition(transition)` | 使用内置预设切换翻页动画（`DEFAULT` / `FADE` / `DEPTH` / `ZOOM_OUT` / `SCALE` / `CUBE`），传 `null` 恢复默认平移 |
| `setPageTransformer(transformer)` | 传入自定义 `ViewPager.PageTransformer`（支持重载 `setPageTransformer(reverseDrawingOrder, transformer)`），传 `null` 恢复默认平移 |
| `getPageTransformer()` | 返回当前生效的页面切换动画，默认平移时返回 `null` |
| `setEntities(null, null)` | 清空图片和指示点 |

单张图片不会自动轮播。重新绑定数据会回到第一张，并保留监听器和指示点样式。已启动的轮播会在窗口隐藏或控件移除时暂停，恢复显示后重新等待首次延迟。

### 自定义切换动画示例

```java
// 1. 直接使用内置切换动画预设
banner.setPageTransition(BannerTransition.DEPTH);

// 2. 或传入自定义 ViewPager.PageTransformer
banner.setPageTransformer((page, position) -> {
    float scale = Math.max(0.9f, 1f - Math.abs(position) * 0.1f);
    page.setScaleX(scale);
    page.setScaleY(scale);
    page.setAlpha(Math.max(0.6f, 1f - Math.abs(position) * 0.4f));
});
```

### 自定义指示器视图示例

实现 [IBannerIndicator](banner/src/main/java/com/voctex/banner/interfac/IBannerIndicator.java) 即可将默认圆点替换为任意自定义视图（如数字角标、胶囊条等），支持按需监听 `onPageScrolled` 实现手势跟随效果：

```java
banner.setIndicator(new IBannerIndicator() {
    private final TextView badge = new TextView(context);
    private int total;

    @NonNull
    @Override
    public View getIndicatorView() {
        return badge;
    }

    @Override
    public void onPageCountChanged(int count) {
        total = count;
        badge.setText(count > 0 ? "1 / " + count : "");
    }

    @Override
    public void onPageSelected(int position) {
        if (total > 0) {
            badge.setText((position + 1) + " / " + total);
        }
    }
});
```

<details>
<summary>版本记录</summary>

| 版本 | 主要变化 |
| --- | --- |
| 2.1.0 | 新增内置翻页动画预设与自定义 `PageTransformer` 接口，支持通过 `IBannerIndicator` 替换指示器视图 |
| 2.0.1 | 替换内置无资源占位底图并支持空状态默认展示，更新示例应用图标、启动页与展示图 |
| 2.0.0 | 迁移到 AndroidX 和 Maven Central，改进按需加载、手势暂停和首尾切换 |
| 1.0.7 | 最后一个 Support 版本，支持通过 `IBannerEntity` 接入自定义数据 |
| 1.0.5 | 优化 `OnBannerImgShowListener` 图片加载回调 |
| 1.0.1 | 移除内置 Glide 依赖，由应用选择图片加载器 |
| 1.0.0 | 首次发布 |

</details>

## 许可证

[MIT](https://opensource.org/licenses/MIT) · [发布配置](banner/build.gradle)

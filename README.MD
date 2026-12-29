# VtBanner
实现广告无限轮播效果，滑动畅顺，还解决了一些嵌套的问题

## 版本选择与接入

### Android Support Library（最终版 1.0.7）

**1.0.7 是最后一个基于 Android Support Library 的版本**，原发布仓库为 JCenter。仍使用 Support 的旧项目可沿用以下依赖，前提是所用仓库或本地缓存中仍有该版本。

```gradle
implementation 'com.voctex.banner:banner:1.0.7'
```

### AndroidX（从 2.0.0 开始）

**从 2.0.0 起，VtBanner 使用 AndroidX，groupId 改为 `io.github.voctex`**。在 `settings.gradle` 的依赖仓库中配置 `google()` 和 `mavenCentral()`，然后在模块的 `build.gradle` 中添加以下依赖。

```gradle
implementation 'io.github.voctex:banner:2.0.0'
```

从 Support 版升级时，请先将项目迁移到 AndroidX，再用新依赖替换旧依赖。不要同时引入两个版本。Java 包名仍为 `com.voctex.banner`，无需修改 VtBanner 的导入语句或 XML 控件类名。

#### 本地构建

使用 JDK 17 和 Android SDK 37。项目自带 Gradle 9.9.4，使用 Android Gradle 插件 9.5.3。
在 Android Studio 中配置 SDK 路径，或设置环境变量 `ANDROID_HOME`。

```powershell
.\gradlew.bat build
```

macOS 和 Linux 使用 `./gradlew build`。示例应用和轮播库均使用 AndroidX，最低支持 Android 7.0（API 24）。接入轮播库的项目需使用 compileSdk 37 或更高版本。

本仓库的示例应用直接使用 `implementation project(':banner')`。

本地验证可运行 `./gradlew :banner:publishToMavenLocal`。使用方临时添加 `mavenLocal()` 即可测试本地版本。默认版本由 `banner/build.gradle` 指定，可用 `-PreleaseVersion=2.0.1` 覆盖。本地验证无需发布凭据。

#### 首次配置自动发布

1. 登录 [Central Portal](https://central.sonatype.com/)，在 [Namespaces](https://central.sonatype.com/publishing/namespaces) 确认发布账号有权使用 `io.github.voctex` 命名空间。
2. 在 [User Tokens](https://central.sonatype.com/usertoken) 生成发布令牌，保存生成的用户名和密码。
3. 准备受密码保护的专用 GPG 签名密钥，并按 [Central 的 GPG 指南](https://central.sonatype.org/publish/requirements/gpg/) 发布公钥。可用 `gpg --full-generate-key` 创建密钥，运行 `gpg --list-secret-keys --keyid-format LONG` 查看指纹。只将公钥上传到密钥服务器。
4. 在 [GitHub Actions Secrets](https://github.com/voctex/VtBanner/settings/secrets/actions) 添加以下四项仓库密钥。不要把私钥、密码或令牌存入仓库、构建日志或聊天记录。

| Secret | 内容 |
| --- | --- |
| `MAVEN_CENTRAL_USERNAME` | Central Portal 令牌的用户名 |
| `MAVEN_CENTRAL_PASSWORD` | Central Portal 令牌的密码 |
| `SIGNING_KEY` | `gpg --armor --export-secret-keys <指纹>` 导出的完整多行私钥，保留首尾标记 |
| `SIGNING_PASSWORD` | GPG 私钥的解锁密码 |

建议在仓库的 Rulesets 中限制 `v*` 标签的创建、修改和删除权限，仅允许受信任的维护者发版。

#### 推送标签发布

确认 [发布工作流](.github/workflows/publish.yml) 和待发布代码已提交并推送，且目标版本尚未发布。在待发布的提交上执行以下命令会触发正式发布。

```bash
git tag -a v2.0.1 -m "Release VtBanner 2.0.1"
git push origin v2.0.1
```

仅接受 `v主版本.次版本.修订号` 格式的稳定版标签。工作流去掉开头的 `v` 作为 Maven 版本，无需每次修改 Gradle 文件。构建、测试和 Lint 通过后，工作流只签名并发布 `:banner`，等待 Central 返回已发布状态。普通分支推送不会触发发布。

在 [Actions](https://github.com/voctex/VtBanner/actions/workflows/publish.yml) 和 [Central Deployments](https://central.sonatype.com/publishing/deployments) 查看结果。若工作流超时，先检查 Central 的状态，避免重复上传。已发布版本无法覆盖，修复后请使用新标签。

先看看下面的示意图：

![Image text](./gif/banners.gif?raw=true)

可直接放置在xml布局文件中
```
            <com.voctex.banner.BannerLayout
                android:id="@+id/main_bannerlayout"
                android:layout_width="match_parent"
                android:layout_height="180dp">
            </com.voctex.banner.BannerLayout>
```

##### 有以下功能：

1、可手动滑动；

2、可自己设置定时滑动；

3、实现真正的无限轮播；

4、可改变点的位置以及颜色；

5、可设置资源图片，然后显示；(可自己设置显示)

6、移除底层用Glide框架加载图片，可自己选择图片加载框架；

7、自定义bean类，实现IBannerEntity接口即可；



##### 自定义javabean类：（注意注释的地方）
```
public class BannerEntity implements Serializable,IBannerEntity {

    private int adType;//banner的类型
    private String adImg;//图片的下载链接
    private String adTitle;//标题
    private String adUrl;//触发的链接
    private int adResId;

    public void setAdResId(int adResId) {
        this.adResId = adResId;
    }

    public int getAdResId() {
        return adResId;
    }

    public int getAdType() {
        return adType;
    }

    public void setAdType(int adType) {
        this.adType = adType;
    }

    public String getAdImg() {
        return adImg;
    }

    public void setAdImg(String adImg) {
        this.adImg = adImg;
    }

    public String getAdTitle() {
        return adTitle;
    }

    public void setAdTitle(String adTitle) {
        this.adTitle = adTitle;
    }

    public String getAdUrl() {
        return adUrl;
    }

    public void setAdUrl(String adUrl) {
        this.adUrl = adUrl;
    }

    @Override
    public String getBannerImgUrlStr() {
        //主要是返回图片的url字符串数据，才可显示
        return adImg;
    }
}
```

##### 设置数据代码如下：

```
        BannerLayout bannerLayout1 = (BannerLayout) findViewById(R.id.main_bannerlayout1);

        List<BannerEntity> mList1 = new ArrayList<>();
        for (int i = 0; i < imgs.length; i++) {
            BannerEntity bannerEntity = new BannerEntity();
            bannerEntity.setAdImg(imgs[i]);
            mList1.add(bannerEntity);
        }

        bannerLayout1.setEntities(mList1,this);
        //指示点颜色和位置也可以在绑定数据前设置
        bannerLayout1.setPointColor(Color.BLUE, Color.RED);
        bannerLayout1.setPointPotision(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        //设置无限轮播的起始停顿时间和轮播的间隔时间
        bannerLayout1.schedule(2000, 3000);
        //设置轮播的点击事件
        bannerLayout1.setOnBannerClickListener(this);
```

#### 轮播控制

- `schedule(delay, period)` 的参数单位为毫秒。首次等待 `delay`，翻页动画结束后停留 `period`。重复调用会替换原有计时。
- 按住或拖动时暂停，松手后重新计时。窗口隐藏或控件移除时暂停，恢复显示后重新等待 `delay`。调用 `stop()` 后需再次调用 `schedule()` 才会启动。
- `setEntities(null, null)` 清空图片和指示点。单图不轮播。重新绑定数据会回到第一张，并保留监听器和指示点样式。
- 点击和选中回调均使用从 0 开始的真实下标。`SlidingPageListener` 在首次选中或选中页变化时触发，滚动过程中不再逐帧触发。

#### 总结
已解决库里面依赖的javabean类，通过抽象成接口的形式，使用者自定义bean类，实现IBannerEntity接口，
实现方法getBannerImgUrlStr()，返回显示图片的url字符串数据即可显示.


#### v2.0.0

首个 AndroidX 版本，迁移至 Maven Central，最低支持 Android 7.0（API 24）。

#### v1.0.7
抽象库里面的bean类，使其成为接口的形式让使用者自定义bean类

#### v1.0.5
对OnBannerImgShowListener的回调进行优化

#### v1.0.1
移除底层用Glide加载图片框架，改为用接口回调到最上层，由调用者自己选择图片加载框架自己配置

#### v1.0.0
首次更新，后期会根据情况慢慢优化

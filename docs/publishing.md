# VtBanner 构建与发布

[返回接入指南](../README.MD) · [发布工作流](../.github/workflows/publish.yml)

## 本地构建

在仓库根目录使用 JDK 17 和 Android SDK 37 构建。项目使用 Gradle Wrapper 9.9.4 和 Android Gradle 插件 9.5.3。
在 Android Studio 中配置 SDK 路径，或设置环境变量 `ANDROID_HOME`。

```powershell
.\gradlew.bat build
```

macOS 和 Linux 使用 `./gradlew build`。示例应用和轮播库均使用 AndroidX，最低支持 Android 7.0（API 24）。接入轮播库的项目需使用 compileSdk 37 或更高版本。

构建成功后，终端显示 `BUILD SUCCESSFUL`。示例应用通过 `implementation project(':banner')` 引用本地源码。

| 产物 | 路径 |
| --- | --- |
| 示例 APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Release AAR | `banner/build/outputs/aar/banner-release.aar` |
| 轮播测试报告 | `banner/build/reports/tests/testDebugUnitTest/index.html` |

## 本地验证发布包

本地验证可运行 `./gradlew :banner:publishToMavenLocal`。使用方临时添加 `mavenLocal()` 即可测试本地版本。默认版本由 `banner/build.gradle` 指定，可用 `-PreleaseVersion=2.1.0` 覆盖。本地验证无需发布凭据。

## 首次配置 Maven Central 发布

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

## 发布新版本

确认 [发布工作流](../.github/workflows/publish.yml) 和待发布代码已提交并推送，且目标版本尚未发布。在待发布的提交上执行以下命令会触发正式发布。

```bash
git tag -a v2.1.0 -m "Release VtBanner 2.1.0"
git push origin v2.1.0
```

仅接受 `v主版本.次版本.修订号` 格式的稳定版标签。工作流去掉开头的 `v` 作为 Maven 版本，无需每次修改 Gradle 文件。构建、测试和 Lint 通过后，工作流只签名并发布 `:banner`，等待 Central 返回已发布状态。普通分支推送不会触发发布。

在 [Actions](https://github.com/voctex/VtBanner/actions/workflows/publish.yml) 和 [Central Deployments](https://central.sonatype.com/publishing/deployments) 查看结果。若工作流超时，先检查 Central 的状态，避免重复上传。已发布版本无法覆盖，修复后请使用新标签。

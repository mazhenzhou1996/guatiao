# 瓜条（guatiao）· 平板社区 App

基于 Jetpack Compose 的 Android 平板社区应用，横屏 / 平板大屏优先适配。

## 下载安装包

- **安卓安装包 v1.0.1（约 17MB）**：[瓜条-v1.0.1.apk](https://github.com/mazhenzhou1996/guatiao/releases/download/v1.0.1/guatiao-v1.0.1.apk)
- 全部版本：[GitHub Releases](https://github.com/mazhenzhou1996/guatiao/releases)
- 在线网页版（横屏）：[https://mazhenzhou1996.github.io/guatiao/](https://mazhenzhou1996.github.io/guatiao/)

安装说明：下载 APK 后允许「安装未知来源应用」即可安装；包名为 `com.tablet.community.debug`，可与正式包共存。

## 当前功能

- 顶栏四频道：`关注 / 发现 / 社区 / 问答`，右侧搜索框。
- 发现：二级标签 `推荐 / 热点 / 吃瓜 / 资源`，3:4 封面等大卡片网格，上滑收起二级标签。
- 社区：左侧「社区关注 + 小组关注」两栏（各带搜索框），右侧社区主页（搜索社区、社区轮播卡片、热帖推荐）；进入社区为贴吧式单列帖列表，上滑时社区头部整体滚出、下滑回顶恢复。
- 问答：暂未开放，仅显示禁止通行标志。
- 帖子详情：全屏铺满，左图右文，作者关注、正文、话题、猜你想搜、评论列表与吸底操作栏。
- 底部导航：`首页 / 集市 / + / 消息 / 我`。

## 网页版（横屏）

- 在线地址：**[https://mazhenzhou1996.github.io/guatiao/](https://mazhenzhou1996.github.io/guatiao/)**
- 纯静态实现，无外部依赖，源码位于 [`docs/`](docs/)（`index.html` / `styles.css` / `app.js`），由 GitHub Pages 发布。
- 与 App 同步：四频道顶栏、社区两栏与社区内页、问答占位、全屏详情页。

## 技术栈

- Kotlin + Jetpack Compose（Material 3）
- Android Gradle Plugin 8.7.3 / Gradle 8.10.2 / JDK 17
- 本地离线可用的单元测试（`CommunityEngineTest`）

## 目录

- `app/src/main/java/com/tablet/community/ui/`：顶栏、首页、社区、问答、详情等 Compose UI
- `app/src/main/java/com/tablet/community/core/`：数据模型、种子数据与社区引擎
- `app/src/test/java/com/tablet/community/core/`：单元测试
- `docs/`：横屏网页版静态资源（GitHub Pages 发布目录）

## 构建

```powershell
$env:JAVA_HOME = '<你的 JDK 17 路径>'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

本工程未包含 `gradlew` 脚本时，可直接使用本机 Gradle 8.10.2 执行：

```powershell
gradle.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

安装包产物：`app/build/outputs/apk/debug/瓜条-v1.0.1.apk`。版本号在 `app/build.gradle.kts` 的 `appVersionName` 统一维护，文件名随版本号自动生成，不带 debug 字样。

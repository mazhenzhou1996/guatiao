### 🌐 [点击进入在线网页版（横屏）：https://mazhenzhou1996.github.io/tablet-community/](https://mazhenzhou1996.github.io/tablet-community/)

# 小米平板横屏社区首页（tablet-community）

Jetpack Compose 编写的 Android 平板横屏社区 App，当前版本聚焦改造后的首页，其余底部入口仅保留空白占位，供后续逐步开发。

## 网页版（横屏）

- 在线地址：**[https://mazhenzhou1996.github.io/tablet-community/](https://mazhenzhou1996.github.io/tablet-community/)**
- 纯静态网页实现，无任何外部依赖，源码位于 [`docs/`](docs/)（`index.html` / `styles.css` / `app.js`），由 GitHub Pages 发布。
- 与 App 首页一致：白色顶栏与底栏、居中的 `关注 / 发现 / 视频`、二级标签 `推荐 / 热点 / 吃瓜 / 资源`、四列 3:4 封面瀑布流、上滑收起二级标签、无灰色点击高亮、白色空白占位页。
- 网页版额外支持：卡片详情弹层、详情内点赞与卡片点赞同步、搜索过滤（如输入 `Compose`）、点击 `集市 / + / 消息 / 我` 进入空白占位页。

## 当前首页效果

- 纯白状态栏与白色顶栏：`关注 / 发现 / 视频` 整组水平居中，右侧圆角搜索框。
- 顶栏下方细线分隔，二级标签 `推荐 / 热点 / 吃瓜 / 资源` 靠左排列；当前项加粗放大，其余常规字重。
- 列表上滑时二级标签自动收起，回到顶部重新显示。
- 瀑布流为全宽四列，纯白背景，卡片无白色外框，间距紧凑。
- 卡片封面为竖屏手机拍照比例（3:4），圆角紧贴照片；标题统一预留两行，所有卡片尺寸一致。
- 白色固定底栏：`首页 / 集市 / 圆形红底 + / 消息 / 我`，选中项加粗放大，与顶栏标签一致；点击无灰色涟漪高亮。
- 首页卡片点击弹出详情弹层，支持返回、点赞与发布菜单入口。
- `集市 / + / 消息 / 我` 页面内容已清空为空白页，后续可按需逐步开发。

## 技术栈

- Kotlin + Jetpack Compose（Material 3）
- Android Gradle Plugin 8.x / Gradle 8.10.2 / JDK 17
- 本地离线可用的单元测试（`CommunityEngineTest`）

## 目录

- `app/src/main/java/com/tablet/community/ui/`：首页、顶栏、底栏、卡片、详情弹层等 Compose UI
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

调试包产物位于 `app/build/outputs/apk/debug/app-debug.apk`，GitHub Releases 中同步提供 `tablet-home-debug.apk`。

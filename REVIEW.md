# 瓜条（guatiao）源码审核说明

> 注意：本文档描述的是 v1.0.1 离线版（无后端、无登录），已过期。v2.1.0 联网版的现状与修复内容见 [修复与发布说明](修复与发布说明.md) 与 [server/README.md](server/README.md)。

本包是当前 Android 工程的可审阅源码快照（不含构建产物），用于代码审核与二次开发。

## 1. 项目概览

- 名称：瓜条（应用内名 `瓜条 v1.0.1`），Android 平板社区类 App。
- 包名：正式 `com.tablet.community`，debug 为 `com.tablet.community.debug`（后缀由 `applicationIdSuffix` 生成，可与正式包共存）。
- 形态：Jetpack Compose + Material 3，单 Activity（`MainActivity`），全部界面为 Compose。
- 屏幕方向：`AndroidManifest.xml` 中 `android:screenOrientation="portrait"`，竖屏优先；横屏布局代码仍在（详情页左图右文），便于后续恢复。
- 数据：纯本地，无后端。`SeedData` 生成种子数据，`CommunityStore` 用 Gson 把整个 `AppState` 序列化进 SharedPreferences（键 `app_state_json`），每次状态变更同步落盘。

## 2. 技术栈与环境

- Kotlin 2.x + Compose BOM 2024.12.01，Material 3。
- AGP 8.7.3 / Gradle 8.10.2 / JDK 17，compileSdk 35、minSdk 26、targetSdk 35。
- Gson 2.10.1 负责序列化；JUnit4 用于本地单元测试（`app/src/test/.../CommunityEngineTest`）。
- 工程不含 `gradlew`/wrapper 与 `local.properties`（本机路径相关），需自行配置 SDK 后用本机 Gradle 构建。

## 3. 目录结构

```
app/src/main/java/com/tablet/community/
├─ MainActivity.kt            单 Activity 入口
├─ CommunityViewModel.kt      全局状态机（导航、草稿、举报、通知等）
├─ core/
│  ├─ Models.kt               数据模型：Post / Comment / Community / UserProfile / AppState、HomeTab、DiscoverTab 等
│  ├─ SeedData.kt             种子数据（含 baselineCommunities / baselineWoolPosts）
│  ├─ CommunityEngine.kt      业务规则：发帖校验、互动、悬赏结算、资源交付、钱包
│  ├─ SearchIndex.kt          本地搜索索引
│  ├─ Actions.kt / CaseStructures.kt / PaymentReadiness.kt  结果类型与业务辅助
├─ data/
│  └─ CommunityStore.kt       SharedPreferences 持久化 + 旧数据迁移（社区收敛、id 游标）
└─ ui/
   ├─ CommunityApp.kt         根布局、底栏、详情/举报/社区浮层、返回层级
   ├─ TopBars.kt              顶栏（关注 / 发现 / 社区 + 搜索）与二级标签
   ├─ HomeFeed.kt             首页瀑布流、社区频道（关注社区 + 社区热帖）、社区内页、帖子行
   ├─ HomeScreens.kt          关注流 / 各频道内容 / 空态
   ├─ RightPanel.kt           帖子详情面板（作者条、图片、正文、猜你想搜、评论、吸底操作栏）
   ├─ DetailFlows.kt          原创资源、吃瓜悬赏等独立详情流程
   ├─ PublishScreen.kt        三步发布（写文字 → 选封面 → 补充信息）
   ├─ CommunityPage.kt        从详情页社区卡片进入的社区浮层
   ├─ ReportPage.kt           举报页（帖子 / 评论）
   ├─ MarketScreen.kt / MessagesScreen.kt / ProfileScreen.kt  集市 / 消息 / 我
   ├─ Components.kt / Cards.kt / Theme.kt / NoRipple.kt / LayoutUtils.kt  组件、卡片、配色、工具
```

## 4. 当前已实现的关键行为

1. 顶栏三频道 `关注 / 发现 / 社区`；「问答」入口与页面已整体删除（`HomeTab` 只剩三项）。
2. 发现页二级标签 `推荐 / 热点 / 吃瓜 / 资源 / 羊毛`；竖屏两列瀑布流（`isPortraitScreen()` 决定列数），上滑收起标签行。
3. 社区只剩三个：`吃瓜(c_gossip)` / `资源(c_resource)` / `羊毛(c_wool)`；旧数据经 `CommunityStore.migrateCommunities` 收敛，旧社区内容统一并入资源社区，并补齐羊毛种子帖。
4. 社区频道页面结构：顶栏下方依次为「关注社区」卡片区（两列）→ 灰色分割线 →「社区热帖」（按热度取前 12 条）。无左侧关注栏、无小组、无社区推荐。
5. 社区内部：`精华 / 帖子 / 集市` 三个标签；贴吧式单列帖列表；右下角红色圆形 FAB 发帖。
6. 帖子行版式（`ForumPostRow`）：头像 + 网名 + 发布时间 + IP（统一 `POST_IP = "河南"`），最右三点弹出「举报」；下面是标题与最多三行正文；底部左侧为点赞、回复图标及数字（收藏已去掉）。
7. 帖子详情（竖屏）：作者横条（随页滚动）→ 3:4 照片 → 标题 / 正文 / 标签 / 猜你想搜 + 社区卡片 / 评论 → 吸底操作栏；整页白底；已移除「这是一条吃瓜悬赏帖」引导卡片。
8. 返回层级（`CommunityApp` 的 BackHandler）：社区内部 → 社区主页 → 发现页；点顶栏「社区」始终回到社区主页（`openCommunityHome()`）。
9. 发布：仅「写文字」一条流程，封面每行 8 字、每页 5 行、文字居中；社区默认第一项；组件为「文件 / 网盘链接」。

## 5. 已知限制 / 待处理

- 集市、消息、我 为占位页（`CommunityApp` 中注释标明内容已清空）。
- 发布页在竖屏仍是「左封面 + 右步骤」左右分栏，未改为上下堆叠；发布页按 BACK 会直接退出 App（无 BackHandler）。
- IP 归属地为固定值展示，非真实定位；评论的 IP 仍按 id 哈希从省份池取。
- 未接入网络、登录、真实上传；资源「测试支付」为本地模拟。

## 6. 构建

```powershell
$env:JAVA_HOME = '<JDK 17 路径>'
$env:ANDROID_HOME = '<Android SDK 路径>'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
gradle.bat :app:testDebugUnitTest :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`，`assembleDebug` 结束后自动复制为 `瓜条-v<版本号>.apk`（版本号集中在 `app/build.gradle.kts` 的 `appVersionName`）。

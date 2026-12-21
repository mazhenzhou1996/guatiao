package com.tablet.community.core

import java.time.LocalDate

/**
 * 首次启动或重置时写入的持久化内测数据。
 * 所有种子内容都带 isSeed / isTestData 标识，界面统一展示「内测样本」。
 */
object SeedData {

    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    /** 社区的完整定义：种子数据与旧数据迁移共用，保证只有瓜条社区 / 吃瓜 / 资源 / 羊毛。 */
    fun baselineCommunities(): List<Community> = listOf(
        Community(
            id = "c_all",
            name = "瓜条社区",
            slogan = "所有帖子都在这里",
            description = "瓜条社区汇总全部帖子，吃瓜、资源、羊毛的内容都会出现在这里。",
            memberCount = 4200,
            palette = 0,
            iconKey = "all",
            tags = listOf("全部", "综合")
        ),
        Community(
            id = "c_gossip",
            name = "吃瓜",
            slogan = "只聊公开信息，悬赏有据可查",
            description = "吃瓜悬赏专属社区。发布悬赏需冻结瓜子，采纳投稿后自动结算。",
            memberCount = 1503,
            palette = 3,
            iconKey = "gossip",
            tags = listOf("悬赏", "核实", "资讯")
        ),
        Community(
            id = "c_resource",
            name = "资源",
            slogan = "模板、源码、工具都在这里",
            description = "分享笔记模板、场景参数、源码包与工具清单的资源社区。",
            memberCount = 1720,
            palette = 2,
            iconKey = "code",
            tags = listOf("模板", "源码", "工具")
        ),
        Community(
            id = "c_wool",
            name = "羊毛",
            slogan = "优惠、补贴、低价都在这",
            description = "分享官方优惠、活动补贴与低价入口的羊毛社区，只发可核实的公开信息。",
            memberCount = 860,
            palette = 1,
            iconKey = "bolt",
            tags = listOf("优惠", "补贴", "低价")
        ),
        Community(
            id = "c_zhihu",
            name = "知乎",
            slogan = "问答与长文分享",
            description = "知乎社区：只读浏览问答与长文，普通用户仅可关注，发帖需站长邀请。",
            memberCount = 2680,
            palette = 4,
            iconKey = "zhihu",
            tags = listOf("问答", "长文")
        )
    )

    /** 羊毛社区的种子帖，首次初始化与旧数据补齐共用。 */
    fun baselineWoolPosts(now: Long): List<Post> = listOf(
        Post(
            id = "p_3101",
            kind = PostKind.IMAGE_TEXT,
            communityId = "c_wool",
            authorId = "u_azhao",
            authorName = "阿照不加糖",
            title = "本周可叠加的三张券，先领再买",
            content = "整理了一下这周能叠加使用的优惠：平台券、店铺券和支付立减，下单前按顺序领一遍，同类商品普遍能再低一档。\n\n注意看清有效期和使用门槛，过期就自动作废了。",
            tags = listOf("羊毛", "优惠券", "叠加"),
            createdAt = now - 3 * HOUR,
            media = listOf(PostMedia(palette = 3, label = "内测配图 · 优惠叠加顺序")),
            likes = 128,
            favorites = 96
        ),
        Post(
            id = "p_3102",
            kind = PostKind.IMAGE_TEXT,
            communityId = "c_wool",
            authorId = "u_xia",
            authorName = "夏木同学",
            title = "配件清仓价，我买了这三样",
            content = "平板支架、保护套、触控笔这三样最近都在清仓，价格比平时低不少。\n\n支架选可调角度的更稳，保护套优先看磁吸是否牢固，笔记得确认兼容型号。",
            tags = listOf("羊毛", "配件", "清仓"),
            createdAt = now - 8 * HOUR,
            likes = 74,
            favorites = 52
        ),
        Post(
            id = "p_3103",
            kind = PostKind.IMAGE_TEXT,
            communityId = "c_wool",
            authorId = "u_lin",
            authorName = "林檎同学",
            title = "会员年卡半价，值不值得囤",
            content = "年卡打五折，折算下来每月比按月订阅便宜一半。如果确定会用满一年可以囤，用不满的话按月更划算。",
            tags = listOf("羊毛", "会员", "年卡"),
            createdAt = now - 1 * DAY,
            likes = 61,
            favorites = 44
        )
    )

    /** 清理后唯一保留的帖子。 */
    const val SURVIVING_POST_ID = "p_u_785e6092dd_4001_f6f9986abc"
    const val SURVIVING_POST_TITLE = "如何办理移动大流量卡？"

    /** 全应用只保留这一条帖子：如何办理移动大流量卡。 */
    fun survivingPost(now: Long, isSeed: Boolean = true): Post = Post(
        id = SURVIVING_POST_ID,
        kind = PostKind.IMAGE_TEXT,
        communityId = "c_all",
        authorId = "u_785e6092dd",
        authorName = "silence",
        title = SURVIVING_POST_TITLE,
        content = SURVIVING_POST_TITLE,
        tags = emptyList(),
        createdAt = now - HOUR,
        media = listOf(PostMedia(palette = 3, label = "如何办理移\n动大流量卡？")),
        likes = 1,
        views = 0,
        favorites = 0,
        isSeed = isSeed,
        isTestData = false
    )

    /** 删除除「如何办理移动大流量卡」以外的全部帖子（含测试帖、静态演示帖）及关联资源/悬赏/订单/评价。 */
    fun retainOnlySurvivingPost(state: AppState, now: Long): AppState {
        val deletedIds = state.deletedPostIds.toSet()
        val survivingDeleted = SURVIVING_POST_ID in deletedIds
        val existing = if (survivingDeleted) null else state.posts.firstOrNull {
            it.id == SURVIVING_POST_ID || it.title == SURVIVING_POST_TITLE
        }
        val kept = when {
            survivingDeleted -> null
            existing != null -> existing
            else -> survivingPost(now)
        }
        val keptPosts = if (kept == null) emptyList() else listOf(kept)
        val keptIds = keptPosts.map { it.id }.toSet()
        val resourceIds = state.resources.filter { it.postId in keptIds }.map { it.id }.toSet()
        val needsAuthor = kept != null && (existing == null || state.users.none { it.id == kept.authorId })
        val users = if (needsAuthor && kept != null && kept.authorId !in state.users.map { it.id }) {
            state.users + UserProfile(
                id = kept.authorId,
                name = kept.authorName,
                handle = "@silence",
                bio = "瓜条社区用户",
                badge = "社区成员",
                palette = 2
            )
        } else state.users
        return state.copy(
            users = users,
            posts = keptPosts,
            bounties = state.bounties.filter { it.postId in keptIds },
            resources = state.resources.filter { it.postId in keptIds },
            purchases = state.purchases.filter { it.resourceId in resourceIds },
            reviews = state.reviews.filter { it.resourceId in resourceIds }
        )
    }

    fun seed(now: Long, today: LocalDate): AppState {
        val yesterday = today.minusDays(1)

        val communities = baselineCommunities()

        val users = listOf(
            UserProfile(
                id = ME_ID,
                name = "橙子机友",
                handle = "@orange_pad",
                bio = "内测体验官 · 记录横屏效率与影像，所有互动均为本地测试。",
                badge = "内测体验官",
                followers = 36,
                following = 18,
                palette = 0,
                isTestData = true
            ),
            UserProfile(
                id = "u_lin",
                name = "林檎同学",
                handle = "@lin_pad",
                bio = "数码评测爱好者，专注安卓平板体验。内测创作者。",
                badge = "内测创作者",
                followers = 2300,
                following = 86,
                palette = 1
            ),
            UserProfile(
                id = "u_azhao",
                name = "阿照不加糖",
                handle = "@azhao_photo",
                bio = "影像创作者 · 用平板记录光与颜色。",
                badge = "内测创作者",
                followers = 1840,
                following = 112,
                palette = 2
            ),
            UserProfile(
                id = "u_momo",
                name = "莫莫的效率桌",
                handle = "@momo_desk",
                bio = "效率模板作者 · 研究一屏完成一天的方法。",
                badge = "原创作者",
                followers = 980,
                following = 64,
                palette = 3
            ),
            UserProfile(
                id = "u_keke",
                name = "可可写代码",
                handle = "@keke_dev",
                bio = "Compose 开发者 · 喜欢把界面拆成可测试的小块。",
                badge = "内测创作者",
                followers = 1320,
                following = 48,
                palette = 4
            ),
            UserProfile(
                id = "u_gua",
                name = "瓜田观察员",
                handle = "@gua_observer",
                bio = "吃瓜情报局管理员 · 只认公开来源与可核实证据。",
                badge = "社群管理员",
                followers = 760,
                following = 20,
                palette = 5
            ),
            UserProfile(
                id = "u_xia",
                name = "夏木同学",
                handle = "@xiamu",
                bio = "学生党 · 手写笔记与复习方法分享。",
                badge = "内测机友",
                followers = 420,
                following = 73,
                palette = 6
            ),
            UserProfile(
                id = "u_xiaoyu",
                name = "小宇不吃香菜",
                handle = "@xiaoyu",
                bio = "内测机友 · 正在摸索平板学习工作流。",
                badge = "内测机友",
                followers = 128,
                following = 36,
                palette = 3
            )
        )

        val posts = mutableListOf(
            Post(
                id = "p_1001",
                kind = PostKind.IMAGE_TEXT,
                communityId = "c_resource",
                authorId = "u_lin",
                authorName = "林檎同学",
                title = "小米平板横屏桌面这样排，效率真的会翻倍",
                content = "把平板当主力学习设备用了一个月，最后固定成这套横屏桌面：\n\n1. 左侧放日程和待办小组件，抬眼就能看到今天最重要的三件事；\n2. 中间留给浏览器和笔记，分屏比例 1:1 最适合边看边记；\n3. 右侧只放两个高频应用，减少在桌面来回找图标的时间。\n\n这套布局在 12.4 英寸平板上刚刚好，横屏旋转后图标也不会乱。大家有更顺手的排列方式吗？",
                tags = listOf("横屏效率", "桌面布局", "小米平板"),
                createdAt = now - 2 * HOUR,
                media = listOf(
                    PostMedia(palette = 0, label = "内测配图 · 横屏三栏桌面"),
                    PostMedia(palette = 5, label = "内测配图 · 小组件细节")
                ),
                likes = 86,
                favorites = 34,
                comments = listOf(
                    Comment(
                        id = "c_1001_1",
                        authorId = "u_momo",
                        authorName = "莫莫的效率桌",
                        content = "这个三栏比例很舒服，左窄右宽在平板上看文档刚好。",
                        createdAt = now - 90 * MINUTE,
                        likes = 12
                    ),
                    Comment(
                        id = "r_1001_1a",
                        authorId = "u_azhao",
                        authorName = "阿照不加糖",
                        content = "同感，我把中栏再放宽一点，边看 PDF 边记笔记更顺。",
                        createdAt = now - 80 * MINUTE,
                        likes = 5,
                        replyToAuthor = "莫莫的效率桌",
                        parentId = "c_1001_1"
                    ),
                    Comment(
                        id = "r_1001_1a_1",
                        authorId = "u_momo",
                        authorName = "莫莫的效率桌",
                        content = "中栏放宽之后浏览器会不会挤？我一般留 1:1。",
                        createdAt = now - 66 * MINUTE,
                        likes = 2,
                        replyToAuthor = "阿照不加糖",
                        parentId = "r_1001_1a"
                    ),
                    Comment(
                        id = "r_1001_1a_2",
                        authorId = "u_xia",
                        authorName = "夏木同学",
                        content = "我试过 1.2 比 1，横屏看文档也不挤。",
                        createdAt = now - 52 * MINUTE,
                        likes = 1,
                        replyToAuthor = "阿照不加糖",
                        parentId = "r_1001_1a"
                    ),
                    Comment(
                        id = "r_1001_1a_3",
                        authorId = "u_xiaoyu",
                        authorName = "小宇不吃香菜",
                        content = "收藏了，回去照着调一版。",
                        createdAt = now - 34 * MINUTE,
                        likes = 3,
                        replyToAuthor = "阿照不加糖",
                        parentId = "r_1001_1a"
                    ),
                    Comment(
                        id = "r_1001_1b",
                        authorId = "u_lin",
                        authorName = "林檎同学",
                        content = "平板上左侧放日程确实好用，抬眼看一眼就够。",
                        createdAt = now - 45 * MINUTE,
                        likes = 4,
                        replyToAuthor = "莫莫的效率桌",
                        parentId = "c_1001_1"
                    ),
                    Comment(
                        id = "c_1001_2",
                        authorId = "u_lin",
                        authorName = "林檎同学",
                        content = "壁纸用的是系统自带的低饱和系列，图标包叫「留白」，都是平板自带主题商店里的。",
                        createdAt = now - 70 * MINUTE,
                        likes = 6,
                        replyToAuthor = "夏木同学"
                    ),
                    Comment(
                        id = "c_1001_3",
                        authorId = "u_azhao",
                        authorName = "阿照不加糖",
                        content = "横屏状态栏收纳做得好，学习一下。",
                        createdAt = now - 40 * MINUTE,
                        likes = 6
                    )
                )
            ),
            Post(
                id = "p_1002",
                kind = PostKind.IMAGE_TEXT,
                communityId = "c_resource",
                authorId = "u_azhao",
                authorName = "阿照不加糖",
                title = "周末扫街：用平板直接修图的 3 个参数",
                content = "这组照片没有进电脑，全程在平板上完成。分享三个我最近常用的调整方向：\n\n• 高光压低 20 左右，保留天空层次；\n• 色温往暖调偏 5 到 8，阴影不要跟着发黄；\n• 饱和度整体减 10，再单独把橙色和青色提一点。\n\n平板屏幕够大，看曲线和局部细节比手机舒服很多。大家可以拿自己的照片试试，欢迎在评论区交作业。",
                tags = listOf("平板修图", "扫街", "调色思路"),
                createdAt = now - 5 * HOUR,
                media = listOf(
                    PostMedia(palette = 1, label = "内测配图 · 午后街角"),
                    PostMedia(palette = 6, label = "内测配图 · 玻璃反光")
                ),
                likes = 52,
                favorites = 21,
                comments = listOf(
                    Comment(
                        id = "c_1002_1",
                        authorId = "u_lin",
                        authorName = "林檎同学",
                        content = "第二张的暖调很克制，参数记下了。",
                        createdAt = now - 4 * HOUR,
                        likes = 5
                    ),
                    Comment(
                        id = "c_1002_2",
                        authorId = "u_xia",
                        authorName = "夏木同学",
                        content = "原来平板修图也能这么细，蹲一个预设。",
                        createdAt = now - 3 * HOUR,
                        likes = 3
                    )
                )
            ),
            Post(
                id = "p_1003",
                kind = PostKind.QUESTION,
                communityId = "c_resource",
                authorId = "u_momo",
                authorName = "莫莫的效率桌",
                title = "提问：分屏记笔记时，手写延迟怎么降到最低？",
                content = "最近上网课经常一边看讲义一边手写，分屏之后总感觉笔迹比全屏慢半拍。\n\n目前用的是官方手写笔，笔记应用开了低延迟模式，系统也是最新内测版。想问问大家：类纸膜、刷新率设置、后台清理这几项里，哪一项对延迟影响最大？有没有实测过的朋友分享一下设置方案？",
                tags = listOf("手写笔记", "分屏", "求助"),
                createdAt = now - 8 * HOUR,
                likes = 18,
                favorites = 6,
                comments = listOf(
                    Comment(
                        id = "c_1003_1",
                        authorId = "u_keke",
                        authorName = "可可写代码",
                        content = "先检查笔记应用是否开启低延迟手写模式，再关掉后台省电限制。",
                        createdAt = now - 7 * HOUR,
                        likes = 9
                    ),
                    Comment(
                        id = "c_1003_2",
                        authorId = "u_lin",
                        authorName = "林檎同学",
                        content = "类纸膜会提升手感但会增加一点视差，建议线下试一下。",
                        createdAt = now - 6 * HOUR,
                        likes = 6
                    ),
                    Comment(
                        id = "c_1003_3",
                        authorId = "u_momo",
                        authorName = "莫莫的效率桌",
                        content = "收到，今晚按这两步排查一下。",
                        createdAt = now - 5 * HOUR,
                        likes = 2,
                        replyToAuthor = "可可写代码"
                    )
                )
            ),
            Post(
                id = "p_1004",
                kind = PostKind.IMAGE_TEXT,
                communityId = "c_resource",
                authorId = "u_keke",
                authorName = "可可写代码",
                title = "平板实测短片：三窗口同时开文档、浏览器和画板",
                content = "录了一段两分钟的测试短片，看看平板同时打开文档、浏览器和画板时的表现。\n\n测试场景：左侧浏览器查资料，中间文档记要点，右侧画板随手画结构图。全程没有插电，亮度固定 60%，后台只保留这三个应用。整体切换很跟手，画板在放大到 200% 时也很少掉帧。\n\n内测版视频为播放入口占位，不含真实媒体文件。",
                tags = listOf("视频实测", "多任务", "生产力"),
                createdAt = now - 1 * DAY,
                media = listOf(PostMedia(palette = 3, label = "内测视频封面 · 三窗口实测")),
                video = VideoAttachment(title = "三窗口实测：文档 / 浏览器 / 画板", duration = "02:18"),
                likes = 124,
                favorites = 67,
                comments = listOf(
                    Comment(
                        id = "c_1004_1",
                        authorId = "u_momo",
                        authorName = "莫莫的效率桌",
                        content = "三窗口同时开真的不卡吗？想看你出详细测试。",
                        createdAt = now - 20 * HOUR,
                        likes = 7
                    ),
                    Comment(
                        id = "c_1004_2",
                        authorId = "u_keke",
                        authorName = "可可写代码",
                        content = "测试机是 8GB 版本，后台只留了这三个应用，整体很稳。",
                        createdAt = now - 18 * HOUR,
                        likes = 5,
                        replyToAuthor = "莫莫的效率桌"
                    )
                )
            ),
            Post(
                id = "p_1005",
                kind = PostKind.IMAGE_TEXT,
                communityId = "c_resource",
                authorId = "u_azhao",
                authorName = "阿照不加糖",
                title = "一镜到底：平板拍延时摄影的桌面布置",
                content = "把平板固定在窗边，用延时模式记录了一下午的云。分享我的桌面布置：\n\n平板横放并开启网格线，曝光锁定在天空高光；充电线从支架后方走线，避免画面里出现晃动；每 3 秒拍一张，最后在平板里直接合成。\n\n视频为内测占位内容，完整拍摄参数整理在评论区。",
                tags = listOf("延时摄影", "视频", "桌面布置"),
                createdAt = now - 2 * DAY,
                media = listOf(PostMedia(palette = 6, label = "内测视频封面 · 窗外流云")),
                video = VideoAttachment(title = "一下午的云：平板延时记录", duration = "00:42"),
                likes = 77,
                favorites = 33,
                comments = listOf(
                    Comment(
                        id = "c_1005_1",
                        authorId = "u_lin",
                        authorName = "林檎同学",
                        content = "延时那段云层流动很治愈，求拍摄间隔。",
                        createdAt = now - 1 * DAY,
                        likes = 4
                    )
                )
            ),
            Post(
                id = "p_1006",
                kind = PostKind.QUESTION,
                communityId = "c_resource",
                authorId = "u_xia",
                authorName = "夏木同学",
                title = "提问：预算 300 内，平板键盘选原装还是第三方？",
                content = "平时主要用来写课程论文和整理笔记，偶尔需要带回图书馆。\n\n原装键盘磁吸一体，但价格超预算；第三方蓝牙键盘选择多，又担心延迟和断连。想听听大家长期使用后的真实感受，尤其是打字手感和携带重量这两点。",
                tags = listOf("配件", "键盘", "选购"),
                createdAt = now - 10 * HOUR,
                likes = 12,
                favorites = 4,
                comments = listOf(
                    Comment(
                        id = "c_1006_1",
                        authorId = "u_lin",
                        authorName = "林檎同学",
                        content = "第三方键盘更轻，但原装磁吸和触控板体验更完整，预算够还是原装。",
                        createdAt = now - 9 * HOUR,
                        likes = 5
                    ),
                    Comment(
                        id = "c_1006_2",
                        authorId = "u_momo",
                        authorName = "莫莫的效率桌",
                        content = "建议先去店里试打一段长文，键程和配列很影响长时间输入。",
                        createdAt = now - 8 * HOUR,
                        likes = 3
                    )
                )
            ),
            Post(
                id = "p_1007",
                kind = PostKind.IMAGE_TEXT,
                communityId = "c_resource",
                authorId = "u_azhao",
                authorName = "阿照不加糖",
                title = "平板绘画延时：从线稿到成图的三小时",
                content = "把三小时的绘画过程压成了一分半的延时。线稿阶段用了两支护眼笔刷，铺色主要靠大色块，最后十分钟才加细节。\n\n内测版视频仅展示播放入口，不代表真实视频文件已上传。",
                tags = listOf("绘画", "延时", "视频"),
                createdAt = now - 3 * DAY,
                media = listOf(PostMedia(palette = 2, label = "内测视频封面 · 线稿到成图")),
                video = VideoAttachment(title = "三小时绘画延时", duration = "01:36"),
                likes = 63,
                favorites = 28,
                comments = listOf(
                    Comment(
                        id = "c_1007_1",
                        authorId = "u_xia",
                        authorName = "夏木同学",
                        content = "颜色过渡好柔和，想看笔刷设置。",
                        createdAt = now - 2 * DAY,
                        likes = 3
                    )
                )
            ),
            Post(
                id = "p_2001",
                kind = PostKind.BOUNTY,
                communityId = "c_gossip",
                authorId = "u_gua",
                authorName = "瓜田观察员",
                title = "求核实：某品牌平板新品发布会时间网传版本",
                content = "网上流传两个发布日期版本，我想确认官方渠道是否有明确信息。悬赏已冻结 30 瓜子，欢迎贴出可核实的公开来源，采纳后自动结算。",
                tags = listOf("悬赏核实", "平板新品"),
                createdAt = now - 3 * HOUR,
                likes = 5,
                favorites = 2,
                refId = "b_2001"
            ),
            Post(
                id = "p_2002",
                kind = PostKind.BOUNTY,
                communityId = "c_gossip",
                authorId = "u_gua",
                authorName = "瓜田观察员",
                title = "征集：本周平板圈三个可靠新品动向",
                content = "只收官方公告或可查证的公开信息，拒绝无来源猜测。悬赏 25 瓜子已冻结，欢迎投稿补充来源与证据说明。",
                tags = listOf("悬赏征集", "新品动向"),
                createdAt = now - 6 * HOUR,
                likes = 9,
                favorites = 3,
                refId = "b_2002",
                comments = listOf(
                    Comment(
                        id = "c_2002_1",
                        authorId = "u_azhao",
                        authorName = "阿照不加糖",
                        content = "蹲一个后续，有投稿了记得踢我。",
                        createdAt = now - 5 * HOUR,
                        likes = 2
                    )
                )
            ),
            Post(
                id = "p_2003",
                kind = PostKind.BOUNTY,
                communityId = "c_gossip",
                authorId = "u_lin",
                authorName = "林檎同学",
                title = "已采纳样例：平板手写笔延迟实测数据",
                content = "这是一个已结算的悬赏样本，用于展示采纳后的状态与投稿记录。冻结的 20 瓜子已结算给投稿人。",
                tags = listOf("悬赏样例", "已结算"),
                createdAt = now - 2 * DAY,
                likes = 16,
                favorites = 5,
                refId = "b_2003",
                comments = listOf(
                    Comment(
                        id = "c_2003_1",
                        authorId = "u_keke",
                        authorName = "可可写代码",
                        content = "采纳速度很快，投稿人整理的数据很扎实。",
                        createdAt = now - 1 * DAY,
                        likes = 4
                    )
                )
            ),
            Post(
                id = "p_2004",
                kind = PostKind.BOUNTY,
                communityId = "c_gossip",
                authorId = "u_momo",
                authorName = "莫莫的效率桌",
                title = "已撤回样例：求一份某型号平板参数表",
                content = "这是一个已撤回的悬赏样本，冻结瓜子已原路退回发布者余额。",
                tags = listOf("悬赏样例", "已退回"),
                createdAt = now - 3 * DAY,
                likes = 4,
                favorites = 1,
                refId = "b_2004"
            ),
            Post(
                id = "p_3001",
                kind = PostKind.RESOURCE,
                communityId = "c_resource",
                authorId = "u_momo",
                authorName = "莫莫的效率桌",
                title = "平板横屏效率模板包：日程 / 项目 / 复盘",
                content = "一套为 3:2 横屏平板设计的三栏工作台模板。原创资源，支持预览，测试支付后立即交付，已购可评价。",
                tags = listOf("原创资源", "效率模板", "横屏"),
                createdAt = now - 4 * DAY,
                likes = 45,
                favorites = 38,
                refId = "r_3001"
            ),
            Post(
                id = "p_3002",
                kind = PostKind.RESOURCE,
                communityId = "c_resource",
                authorId = "u_azhao",
                authorName = "阿照不加糖",
                title = "胶片感调色预设 · 平板修图测试包",
                content = "12 组暖调胶片参数，为平板端修图软件整理的测试预设与思路说明。原创资源，支持预览，测试支付后立即交付，已购可评价。",
                tags = listOf("原创资源", "调色预设", "修图"),
                createdAt = now - 5 * DAY,
                likes = 28,
                favorites = 19,
                refId = "r_3002"
            ),
            Post(
                id = "p_3003",
                kind = PostKind.RESOURCE,
                communityId = "c_resource",
                authorId = "u_xia",
                authorName = "夏木同学",
                title = "期末复习手写笔记模板（免费测试版）",
                content = "康奈尔笔记、错题归因、背诵清单三套横屏手写模板。免费原创资源，领取后立即交付，已购可评价。",
                tags = listOf("原创资源", "学习笔记", "免费"),
                createdAt = now - 3 * DAY,
                likes = 35,
                favorites = 42,
                refId = "r_3003",
                comments = listOf(
                    Comment(
                        id = "c_3003_1",
                        authorId = "u_xia",
                        authorName = "夏木同学",
                        content = "免费领取后可以在右侧直接评价，欢迎提建议。",
                        createdAt = now - 2 * DAY,
                        likes = 5
                    )
                )
            ),
            Post(
                id = "p_3004",
                kind = PostKind.RESOURCE,
                communityId = "c_resource",
                authorId = "u_keke",
                authorName = "可可写代码",
                title = "Compose 平板三栏布局拆解（内测源码包）",
                content = "从 BoxWithConstraints 到状态提升，一份可对照的横屏三栏布局拆解笔记。原创资源，支持预览，测试支付后立即交付，已购可评价。",
                tags = listOf("原创资源", "Compose", "平板布局"),
                createdAt = now - 2 * DAY,
                likes = 22,
                favorites = 17,
                refId = "r_3004"
            ),
            Post(
                id = "p_3005",
                kind = PostKind.RESOURCE,
                communityId = "c_resource",
                authorId = "u_momo",
                authorName = "莫莫的效率桌",
                title = "周计划手账模板 · 极简版",
                content = "一页纸周计划：左列重点、右侧七日时间轴、底部复盘。你已通过测试支付购买该资源，可在右侧查看交付凭证并完成评价。",
                tags = listOf("原创资源", "周计划", "手账"),
                createdAt = now - 7 * DAY,
                likes = 41,
                favorites = 30,
                refId = "r_3005"
            ),
        )
        // 每个社区生成 10 条带回复的帖子（统一由下方批量生成，避免羊毛社区额外叠加旧样本）

        // 为每个社区补充一批内测样本帖，保证社区内列表有足够内容浏览与滚动。
        run {
            val authors = listOf(
                "u_lin" to "林檎同学",
                "u_azhao" to "阿照不加糖",
                "u_momo" to "莫莫的效率桌",
                "u_xia" to "夏木同学",
                "u_keke" to "可可写代码"
            )
            val commentAuthors = listOf(
                "u_lin" to "林檎同学",
                "u_xia" to "夏木同学",
                "u_keke" to "可可写代码",
                "u_azhao" to "阿照不加糖"
            )
            val topics = listOf(
                Triple("横屏办公的第一周：我的分屏摆放顺序", "把窗口按「资料—编辑器—输出」从左到右摆，眼睛走位最省力。分享一下我的尺寸比例和窗口宽度设置。", listOf("分屏", "办公")),
                Triple("手写笔记延迟实测：三款应用对比", "同一段两百字，在三款应用里各抄一遍，延迟差异比想象中明显。结论和测试条件都写在正文里。", listOf("手写", "实测")),
                Triple("平板上的日程模板：一页看完一周", "左边放本周重点，右边一周七天时间轴，底部留复盘区。用了一个月，节奏清楚很多。", listOf("模板", "日程")),
                Triple("夜间阅读的色温设置，眼睛舒服很多", "把色温往暖调推一点，亮度跟着环境光走，晚上连续看两小时基本不酸。", listOf("护眼", "设置")),
                Triple("外接键盘的快捷键，我常用的八个", "截图、切应用、分屏、搜索这几个几乎每天都在用，整理成一张速查表放在桌面上。", listOf("快捷键", "效率")),
                Triple("把平板当副屏用，桌面清爽了一个月", "主屏只放当前任务，参考资料全部挪到平板上，来回切窗口的次数少了一半。", listOf("副屏", "工作流")),
                Triple("周末整理相册：三个月素材一次清完", "按拍摄地点分组，先删重复，再挑九张做月度小结，比想象中快很多。", listOf("相册", "整理")),
                Triple("询问：有没有更顺手的截图标注方式", "现在的流程是截图、打开编辑器、手动画箭头，有点绕。大家平时都怎么标注的？", listOf("提问", "截图")),
                Triple("一套极简待办法：每天只留三件事", "每天只写三件必须完成的事，其余都放收集箱。坚持两周，完成率反而更高。", listOf("待办", "方法")),
                Triple("横屏看文档比竖屏舒服，说说排版细节", "双栏阅读时把行宽控制在四十字左右，眼神回扫的距离最短。", listOf("阅读", "排版")),
                Triple("常用模板做成一套，随取随用", "会议记录、周报、复盘三套模板，结构固定，填内容很快，也不用每次从空白开始。", listOf("模板", "整理")),
                Triple("分享一个安静的专注时段设置", "关掉所有通知，只留计时器和白噪音，一次四十五分钟，中间不碰别的应用。", listOf("专注", "习惯"))
            )
            val replyTexts = listOf(
                "这个思路不错，我也试试看。",
                "细节能再展开说说吗？尤其是参数部分。",
                "跟着做了一遍，确实省时间。",
                "收藏了，周末照着配一下。",
                "同感，之前一直没找到合适的办法。",
                "讲得很清楚，新手也能看懂。",
                "补充一点：我这边调整后效果更明显。",
                "已经转给朋友了，正好用得上。"
            )
            val questions = listOf(
                "询问：分屏记笔记时，手写延迟怎么降到最低？" to "一边看讲义一边手写，分屏之后总感觉笔迹比全屏慢半拍，有没有实际测过的参数可以抄作业？",
                "询问：预算三百内，平板键盘选原装还是第三方？" to "平时主要写课程论文和整理笔记，偶尔要带回图书馆，更看重手感还是便携？",
                "询问：有没有更顺手的截图标注方式？" to "现在的流程是截图、打开编辑器、手动画箭头，有点绕。大家平时都怎么标注的？",
                "询问：长时间看文档，字体和行距怎么设更舒服？" to "连续看两小时眼睛会酸，想问问大家字号、行距和页边距都用什么值。",
                "询问：平板上的文件管理，大家都怎么归类？" to "资料、截图、临时文件越来越多，想整理一套能长期维持的目录结构。",
                "询问：手写笔的电量消耗快，是正常现象吗？" to "每天写两小时左右，差不多两三天就要充电，感觉比预期快，想对比一下。",
                "询问：横屏看 PDF 双页显示字太小，怎么解决？" to "专业书大多是双栏排版，双页显示可读性差，单页又要频繁翻页。",
                "询问：多设备之间同步笔记，用哪个方案最稳？" to "平板写、手机看、偶尔电脑改，希望同步延迟低、冲突少。",
                "询问：外接显示器后窗口位置总被打乱，有解吗？" to "每次插拔显示器，窗口都回到左上角，重新排一遍很烦。",
                "询问：平板支架选可调节角度还是固定角度？" to "主要用来写字和看视频，可调节的会不会用久了松动？"
            )
            communities.forEachIndexed { ci, community ->
                topics.take(10).forEachIndexed { k, topic ->
                    var (postTitle, postContent, postTags) = topic
                    val author = authors[(ci + k) % authors.size]
                    val kind = when {
                        k == 7 -> PostKind.QUESTION
                        k % 5 == 4 -> PostKind.RESOURCE
                        else -> PostKind.IMAGE_TEXT
                    }
                    if (kind == PostKind.QUESTION) {
                        val q = questions[(ci * 2 + k) % questions.size]
                        postTitle = q.first
                        postContent = q.second
                    }
                    val replyCount = 2 + (k % 3)
                    val comments = (0 until replyCount).map { c ->
                        val ca = commentAuthors[(ci + k + c) % commentAuthors.size]
                        Comment(
                            id = "c_extra_${community.id}_${k}_$c",
                            authorId = ca.first,
                            authorName = ca.second,
                            content = replyTexts[(k + c) % replyTexts.size],
                            createdAt = now - (10 + k * 5 + c) * HOUR,
                            likes = 2 + c + k % 4
                        )
                    }
                    posts += Post(
                        id = "p_extra_${community.id}_$k",
                        kind = kind,
                        communityId = community.id,
                        authorId = author.first,
                        authorName = author.second,
                        title = postTitle,
                        content = postContent,
                        tags = postTags,
                        createdAt = now - (6 + k * 7) * HOUR,
                        media = if (kind == PostKind.IMAGE_TEXT && k % 2 == 0) {
                            listOf(
                                PostMedia(
                                    palette = (k % 8) + 1,
                                    label = "内测配图 · ${community.name}"
                                )
                            )
                        } else {
                            emptyList()
                        },
                        likes = 6 + k * 3 + ci,
                        favorites = 2 + k,
                        comments = comments
                    )
                }
            }
        }

        val bounties = listOf(
            Bounty(
                id = "b_2001",
                postId = "p_2001",
                publisherId = "u_gua",
                publisherName = "瓜田观察员",
                communityId = "c_gossip",
                title = "求核实：某品牌平板新品发布会时间网传版本",
                description = "网上流传两个发布日期版本，我想确认官方渠道是否有明确信息。悬赏已冻结 30 瓜子，欢迎贴出可核实的公开来源，采纳后自动结算。",
                reward = 30,
                status = BountyStatus.OPEN,
                createdAt = now - 3 * HOUR,
                submissions = listOf(
                    BountySubmission(
                        id = "s_2001_1",
                        bountyId = "b_2001",
                        authorId = "u_gua",
                        authorName = "瓜田观察员",
                        content = "我核对了品牌官网与官方微博，截至今天 18:00 仅显示「新品即将到来」，没有公布具体发布会日期。网传的两个日期均未找到官方出处。",
                        evidence = "官网新闻列表页文字摘录（测试证据占位）",
                        createdAt = now - 1 * HOUR,
                        updatedAt = now - 1 * HOUR,
                        status = SubmissionStatus.SUBMITTED
                    ),
                    BountySubmission(
                        id = "s_2001_2",
                        bountyId = "b_2001",
                        authorId = "u_lin",
                        authorName = "林檎同学",
                        content = "某电商平台预约页曾短暂出现「12 月 25 日开启预约」字样，但页面未标注发布会时间，不能直接当作发布会日期。建议以官方预热海报为准。",
                        evidence = "电商预约页快照描述（测试证据占位）",
                        createdAt = now - 40 * MINUTE,
                        updatedAt = now - 40 * MINUTE,
                        status = SubmissionStatus.SUBMITTED
                    )
                )
            ),
            Bounty(
                id = "b_2002",
                postId = "p_2002",
                publisherId = "u_gua",
                publisherName = "瓜田观察员",
                communityId = "c_gossip",
                title = "征集：本周平板圈三个可靠新品动向",
                description = "只收官方公告或可查证的公开信息，拒绝无来源猜测。悬赏 25 瓜子已冻结，欢迎投稿补充来源与证据说明。",
                reward = 25,
                status = BountyStatus.OPEN,
                createdAt = now - 6 * HOUR,
                submissions = listOf(
                    BountySubmission(
                        id = "s_2002_1",
                        bountyId = "b_2002",
                        authorId = "u_lin",
                        authorName = "林檎同学",
                        content = "动向一：品牌官网上线了平板新品预热页；动向二：系统更新日志出现新设备代号；动向三：官方商城开启配件预约调查。",
                        evidence = "官网预热页与更新日志摘录（测试证据占位）",
                        createdAt = now - 3 * HOUR,
                        updatedAt = now - 3 * HOUR,
                        status = SubmissionStatus.SUBMITTED
                    )
                )
            ),
            Bounty(
                id = "b_2003",
                postId = "p_2003",
                publisherId = "u_lin",
                publisherName = "林檎同学",
                communityId = "c_gossip",
                title = "已采纳样例：平板手写笔延迟实测数据",
                description = "这是一个已结算的悬赏样本，用于展示采纳后的状态与投稿记录。",
                reward = 20,
                status = BountyStatus.ADOPTED,
                createdAt = now - 2 * DAY,
                adoptedSubmissionId = "s_2003_1",
                submissions = listOf(
                    BountySubmission(
                        id = "s_2003_1",
                        bountyId = "b_2003",
                        authorId = "u_azhao",
                        authorName = "阿照不加糖",
                        content = "我用同一支手写笔在三台平板上各测了 20 次慢速画线，取中位数：A 机型 18ms，B 机型 24ms，C 机型 31ms。测试条件为 60Hz 刷新率、关闭省电模式。",
                        evidence = "测试记录表截图（测试证据占位）",
                        createdAt = now - 2 * DAY + HOUR,
                        updatedAt = now - 2 * DAY + 3 * HOUR,
                        status = SubmissionStatus.ADOPTED
                    )
                )
            ),
            Bounty(
                id = "b_2004",
                postId = "p_2004",
                publisherId = "u_momo",
                publisherName = "莫莫的效率桌",
                communityId = "c_gossip",
                title = "已撤回样例：求一份某型号平板参数表",
                description = "这是一个已撤回的悬赏样本，冻结瓜子已原路退回发布者余额。",
                reward = 15,
                status = BountyStatus.WITHDRAWN,
                createdAt = now - 3 * DAY,
                withdrawnAt = now - 2 * DAY - 6 * HOUR,
                submissions = emptyList()
            )
        )

        val resources = listOf(
            ResourceItem(
                id = "r_3001",
                postId = "p_3001",
                authorId = "u_momo",
                authorName = "莫莫的效率桌",
                communityId = "c_resource",
                title = "平板横屏效率模板包：日程 / 项目 / 复盘",
                category = "效率模板",
                price = 39,
                summary = "一套为 3:2 横屏平板设计的三栏工作台模板，适合晨间规划和晚间复盘。",
                description = "由 6 个可编辑页面组成：今日重点、周项目看板、习惯打卡、复盘九宫格、阅读清单和收集箱。所有页面按横屏 2560×1600 画布设计，并附带配色说明。内测版以预览要点与测试交付凭证展示。",
                previewHighlights = listOf(
                    "预览 01｜晨间三栏：左侧今日重点，中间项目看板，右侧收集箱，一屏进入专注。",
                    "预览 02｜周复盘九宫格：用 9 个问题完成一周收束，附 12 套低饱和配色标注。",
                    "交付清单｜6 份可编辑模板（测试占位）+ 1 份上手说明 + 版本更新记录。"
                ),
                deliveryNote = "含 6 份可编辑模板（测试占位）+ 上手说明 + 更新记录",
                deliveryContent = "【测试交付 · r_3001】\n交付包：pad-layout-kit-v1.4（测试占位，不含真实附件）\n测试提取码：TEST-KIT-1401\n使用说明：打开任意笔记或表格应用，按预览中的三栏结构新建页面。\n更新记录：v1.4 增补复盘九宫格与深色模式配色。",
                version = "v1.4",
                fileSize = "18.6 MB · 测试占位",
                palette = 0,
                coverLabel = "横屏工作台",
                salesCount = 12,
                ratingSum = 14,
                ratingCount = 3,
                createdAt = now - 4 * DAY
            ),
            ResourceItem(
                id = "r_3002",
                postId = "p_3002",
                authorId = "u_azhao",
                authorName = "阿照不加糖",
                communityId = "c_resource",
                title = "胶片感调色预设 · 平板修图测试包",
                category = "设计素材",
                price = 29,
                summary = "12 组暖调胶片参数，为平板端修图软件整理的测试预设与思路说明。",
                description = "按日常、街景、人像三类场景整理了 12 组调色方向。每组包含色温、色调、曲线与高光压制的文字说明，适合在平板修图软件中手动复现。内测版不提供真实预设文件。",
                previewHighlights = listOf(
                    "预览 01｜3 组主色倾向：暖黄日常、青绿街景、低饱和人像，附色温 / 色调区间。",
                    "预览 02｜每组曲线思路与高光压制方式，用文字参数展示。",
                    "交付清单｜12 组预设说明 + 1 份对比示例索引 + 调色记录表。"
                ),
                deliveryNote = "12 组预设说明 + 对比示例索引 + 调色记录表（测试占位）",
                deliveryContent = "【测试交付 · r_3002】\n交付包：film-tone-presets-v2.0（测试占位，不含真实预设文件）\n测试提取码：TEST-FILM-0202\n使用说明：按说明在平板修图软件中手动输入参数，即可复现预览色调。",
                version = "v2.0",
                fileSize = "42 MB · 测试占位",
                palette = 1,
                coverLabel = "胶片调色",
                salesCount = 8,
                ratingSum = 10,
                ratingCount = 2,
                createdAt = now - 5 * DAY
            ),
            ResourceItem(
                id = "r_3003",
                postId = "p_3003",
                authorId = "u_xia",
                authorName = "夏木同学",
                communityId = "c_resource",
                title = "期末复习手写笔记模板（免费测试版）",
                category = "学习笔记",
                price = 0,
                summary = "康奈尔笔记、错题归因、背诵清单三套横屏手写模板。",
                description = "针对期末复习场景设计的三套横屏手写页面结构。免费领取，领取后立即展示测试交付内容，并可以完成已购评价。",
                previewHighlights = listOf(
                    "预览 01｜康奈尔分区：右侧笔记区、左侧线索区、底部总结区，适配横屏手写。",
                    "预览 02｜错题归因表：按「知识点 / 错因 / 正解 / 再练日期」四列整理。",
                    "交付清单｜3 套页面结构说明 + 1 份 7 天复习计划示例（测试占位）。"
                ),
                deliveryNote = "3 套页面结构说明 + 7 天复习计划示例（测试占位）",
                deliveryContent = "【测试交付 · r_3003】\n交付包：cornell-notes-free-v1.1（测试占位，不含真实附件）\n测试提取码：TEST-NOTE-1103\n使用说明：在笔记应用中按三套结构各建一页即可开始使用。",
                version = "v1.1",
                fileSize = "9.4 MB · 测试占位",
                palette = 2,
                coverLabel = "手写笔记",
                salesCount = 36,
                ratingSum = 13,
                ratingCount = 3,
                createdAt = now - 3 * DAY
            ),
            ResourceItem(
                id = "r_3004",
                postId = "p_3004",
                authorId = "u_keke",
                authorName = "可可写代码",
                communityId = "c_resource",
                title = "Compose 平板三栏布局拆解（内测源码包）",
                category = "开发源码",
                price = 59,
                summary = "从 BoxWithConstraints 到状态提升，一份可对照的横屏三栏布局拆解笔记。",
                description = "围绕横屏平板应用的三栏布局，拆解尺寸策略、状态提升和测试方式。交付物为拆解文档与关键代码片段的测试占位内容。",
                previewHighlights = listOf(
                    "预览 01｜三栏尺寸策略：导航固定宽度 + 内容权重 + 详情自适应宽度。",
                    "预览 02｜状态流：单一 AppState + 纯函数 Engine，让每次交互可测试、可回放。",
                    "交付清单｜布局拆解文档 + 关键代码片段 + 测试用例清单（测试占位）。"
                ),
                deliveryNote = "布局拆解文档 + 关键代码片段 + 测试用例清单（测试占位）",
                deliveryContent = "【测试交付 · r_3004】\n交付包：compose-three-pane-notes-v1.0（测试占位，不含真实源码压缩包）\n测试提取码：TEST-PANE-0104\n使用说明：对照文档中的三栏约束逐步搭建，可结合本应用界面理解结构。",
                version = "v1.0",
                fileSize = "126 MB · 测试占位",
                palette = 3,
                coverLabel = "三栏布局",
                salesCount = 5,
                ratingSum = 15,
                ratingCount = 3,
                createdAt = now - 2 * DAY
            ),
            ResourceItem(
                id = "r_3005",
                postId = "p_3005",
                authorId = "u_momo",
                authorName = "莫莫的效率桌",
                communityId = "c_resource",
                title = "周计划手账模板 · 极简版",
                category = "效率模板",
                price = 19,
                summary = "一页纸周计划：左列重点、右侧七日时间轴、底部复盘。",
                description = "用一页横屏画布管理一周：左列写三件本周大事，右侧是周一到周日的时间轴，底部用三个问题完成复盘。上手门槛低，适合第一次尝试电子手账的机友。",
                previewHighlights = listOf(
                    "预览 01｜单页周计划：左侧三件本周大事，右侧周一到周日时间轴。",
                    "预览 02｜底部三问复盘：完成了什么、卡在哪里、下周第一步。",
                    "交付清单｜周计划页面结构 + 配色建议 + 手写版说明（测试占位）。"
                ),
                deliveryNote = "周计划页面结构 + 配色建议 + 手写版说明（测试占位）",
                deliveryContent = "【测试交付 · r_3005】\n交付包：weekly-planner-mini-v1.0（测试占位，不含真实附件）\n测试提取码：TEST-PLAN-0505\n使用说明：按预览结构新建一页横屏画布，复制七日时间轴即可使用。",
                version = "v1.0",
                fileSize = "7.2 MB · 测试占位",
                palette = 4,
                coverLabel = "周计划手账",
                salesCount = 21,
                ratingSum = 9,
                ratingCount = 2,
                createdAt = now - 7 * DAY
            )
        )

        val reviews = listOf(
            Review(
                id = "rev_3001_1", resourceId = "r_3001", userId = "u_xia", userName = "夏木同学",
                rating = 5, content = "三栏布局在平板上刚好一屏，晨间规划终于不用来回切应用了。",
                createdAt = now - 3 * DAY
            ),
            Review(
                id = "rev_3001_2", resourceId = "r_3001", userId = "u_lin", userName = "林檎同学",
                rating = 4, content = "模板结构清晰，如果能再补一份深色模式截图就更完整。",
                createdAt = now - 2 * DAY - 4 * HOUR
            ),
            Review(
                id = "rev_3001_3", resourceId = "r_3001", userId = "u_keke", userName = "可可写代码",
                rating = 5, content = "直接照着页面结构搭了一套，复盘页很好用。",
                createdAt = now - 1 * DAY - 2 * HOUR
            ),
            Review(
                id = "rev_3002_1", resourceId = "r_3002", userId = "u_xia", userName = "夏木同学",
                rating = 5, content = "参数写得很细，街景那组青绿色很耐看。",
                createdAt = now - 4 * DAY
            ),
            Review(
                id = "rev_3002_2", resourceId = "r_3002", userId = "u_momo", userName = "莫莫的效率桌",
                rating = 5, content = "说明文档清楚，跟着调就能出效果。",
                createdAt = now - 2 * DAY
            ),
            Review(
                id = "rev_3003_1", resourceId = "r_3003", userId = "u_lin", userName = "林檎同学",
                rating = 4, content = "免费版够用，康奈尔分区对复习很友好。",
                createdAt = now - 2 * DAY - 8 * HOUR
            ),
            Review(
                id = "rev_3003_2", resourceId = "r_3003", userId = "u_momo", userName = "莫莫的效率桌",
                rating = 5, content = "错题归因表很实用，已经推荐给同学。",
                createdAt = now - 1 * DAY - 5 * HOUR
            ),
            Review(
                id = "rev_3003_3", resourceId = "r_3003", userId = "u_keke", userName = "可可写代码",
                rating = 4, content = "结构合理，期待后续增加周计划页。",
                createdAt = now - 20 * HOUR
            ),
            Review(
                id = "rev_3004_1", resourceId = "r_3004", userId = "u_momo", userName = "莫莫的效率桌",
                rating = 5, content = "把三栏布局的取舍讲明白了，适合做平板应用前先读一遍。",
                createdAt = now - 1 * DAY - 12 * HOUR
            ),
            Review(
                id = "rev_3004_2", resourceId = "r_3004", userId = "u_lin", userName = "林檎同学",
                rating = 5, content = "状态提升部分讲得清楚，测试思路也值得参考。",
                createdAt = now - 1 * DAY
            ),
            Review(
                id = "rev_3004_3", resourceId = "r_3004", userId = "u_xia", userName = "夏木同学",
                rating = 5, content = "虽然是测试占位交付，但文档大纲很有帮助。",
                createdAt = now - 12 * HOUR
            ),
            Review(
                id = "rev_3005_1", resourceId = "r_3005", userId = "u_xia", userName = "夏木同学",
                rating = 5, content = "一周一页很清爽，底部三问让复盘不再空泛。",
                createdAt = now - 6 * DAY
            ),
            Review(
                id = "rev_3005_2", resourceId = "r_3005", userId = "u_azhao", userName = "阿照不加糖",
                rating = 4, content = "配色舒服，手写版本很适合平板。",
                createdAt = now - 5 * DAY
            )
        )

        val purchases = listOf(
            Purchase(
                id = "pur_3005",
                resourceId = "r_3005",
                buyerId = ME_ID,
                orderNo = "TEST-ORD-3005",
                pricePaid = 19,
                purchasedAt = now - 3 * DAY,
                deliveryToken = "TEST-DL-3005",
                testMode = true
            )
        )

        // 账本按时间从新到旧展示；余额与冻结额逐笔可核对。
        val ledger = listOf(
            LedgerEntry(
                id = "l_1006", type = LedgerType.BOUNTY_FREEZE, title = "发布悬赏 · 冻结瓜子",
                note = "「求核实：某品牌平板新品发布会时间网传版本」冻结 30 瓜子",
                amount = -30, frozenDelta = 30, balanceAfter = 311, frozenAfter = 30,
                createdAt = now - 3 * HOUR, relatedId = "b_2001"
            ),
            LedgerEntry(
                id = "l_1005", type = LedgerType.ACTIVITY_REWARD, title = "昨日每日活跃奖励",
                note = "连续活跃第 3 天（内测样本）",
                amount = DAILY_REWARD, frozenDelta = 0, balanceAfter = 341, frozenAfter = 0,
                createdAt = now - DAY
            ),
            LedgerEntry(
                id = "l_1004", type = LedgerType.ACTIVITY_REWARD, title = "每日活跃奖励",
                note = "连续活跃第 2 天（内测样本）",
                amount = DAILY_REWARD, frozenDelta = 0, balanceAfter = 321, frozenAfter = 0,
                createdAt = now - 2 * DAY
            ),
            LedgerEntry(
                id = "l_1003", type = LedgerType.RESOURCE_BUY, title = "购买原创资源 · 测试支付",
                note = "周计划手账模板 · 极简版（测试订单 TEST-ORD-3005）",
                amount = -19, frozenDelta = 0, balanceAfter = 301, frozenAfter = 0,
                createdAt = now - 3 * DAY, relatedId = "r_3005", orderNo = "TEST-ORD-3005"
            ),
            LedgerEntry(
                id = "l_1002", type = LedgerType.ACTIVITY_REWARD, title = "每日活跃奖励",
                note = "连续活跃第 1 天（内测样本）",
                amount = DAILY_REWARD, frozenDelta = 0, balanceAfter = 320, frozenAfter = 0,
                createdAt = now - 4 * DAY
            ),
            LedgerEntry(
                id = "l_1001", type = LedgerType.RECHARGE, title = "测试充值 · 30 元档",
                note = "模拟支付 30 元，到账 300 瓜子（未发生真实扣款）",
                amount = 300, frozenDelta = 0, balanceAfter = 300, frozenAfter = 0,
                createdAt = now - 6 * DAY, orderNo = "TEST-RCH-1001"
            )
        )

        val messages = listOf(
            AppMessage(
                id = "m_1003", type = MessageType.BOUNTY, title = "你的悬赏收到新投稿",
                body = "「求核实：某品牌平板新品发布会时间网传版本」收到 2 份投稿，30 瓜子冻结托管中。进入悬赏详情可采纳或退回。",
                createdAt = now - 1 * HOUR, read = false,
                targetType = TargetType.BOUNTY, targetId = "b_2001"
            ),
            AppMessage(
                id = "m_1006", type = MessageType.INTERACTION, title = "莫莫的效率桌 关注了你",
                body = "对方成为了你的内测粉丝（测试互动消息）。",
                createdAt = now - 2 * HOUR, read = false
            ),
            AppMessage(
                id = "m_1002", type = MessageType.INTERACTION, title = "你的动态收到新的赞",
                body = "本周你在小米平板内测圈发布的测试动态获得了新的赞，继续保持分享。",
                createdAt = now - 5 * HOUR, read = false
            ),
            AppMessage(
                id = "m_1005", type = MessageType.WALLET, title = "每日活跃奖励已到账",
                body = "昨日活跃奖励 +20 瓜子已计入测试账本，连续活跃第 3 天。",
                createdAt = now - DAY, read = true
            ),
            AppMessage(
                id = "m_1004", type = MessageType.RESOURCE, title = "交付完成：周计划手账模板 · 极简版",
                body = "测试订单 TEST-ORD-3005 已交付，可在资源详情查看交付凭证，并完成已购评价。",
                createdAt = now - 3 * DAY, read = true,
                targetType = TargetType.RESOURCE, targetId = "r_3005"
            ),
            AppMessage(
                id = "m_1001", type = MessageType.SYSTEM, title = "欢迎来到平板社区内测版",
                body = "当前为本地内测环境：帖子、资源、瓜子与悬赏均为持久化测试数据，重启后保留；充值、支付与悬赏结算均为模拟，不会产生真实资金往来。",
                createdAt = now - 6 * DAY, read = true
            )
        ).sortedByDescending { it.createdAt }

        val surviving = survivingPost(now, isSeed = true)
        val seededUsers = if (users.any { it.id == surviving.authorId }) users else {
            users + UserProfile(
                id = surviving.authorId,
                name = surviving.authorName,
                handle = "@silence",
                bio = "瓜条社区用户",
                badge = "社区成员",
                palette = 2
            )
        }
        return AppState(
            schemaVersion = SCHEMA_VERSION,
            communities = communities,
            users = seededUsers,
            posts = listOf(surviving),
            bounties = emptyList(),
            resources = emptyList(),
            purchases = emptyList(),
            reviews = emptyList(),
            wallet = Wallet(
                balance = 311,
                frozen = 30,
                lastRewardDate = yesterday.toString(),
                streak = 3
            ),
            ledger = ledger,
            messages = messages,
            followedUserIds = setOf("u_lin", "u_azhao", "u_momo"),
            joinedCommunityIds = setOf("c_all", "c_gossip", "c_resource", "c_wool", "c_zhihu"),
            // 自增游标：必须高于种子数据里出现过的全部 id 序号（p_3001 等），否则新内容会撞 id。
            nextSeq = 4000L,
            isTestData = true
        )
    }
}

package com.tablet.community.core

/**
 * 平板社区 V1 内测版的数据模型。
 *
 * 说明：
 * - 所有内容均保存在本机 SharedPreferences 中，属于持久化测试数据。
 * - 真实现金、真实支付、真实文件下载均不在本版本范围内。
 */
/** 当前登录用户 id（联网版登录后由会话切换；未登录时沿用本地内测账号）。 */
@Volatile
var ME_ID: String = "u_me"
const val SCHEMA_VERSION = 4
const val DAILY_REWARD = 20
const val MIN_BOUNTY_REWARD = 10
const val MAX_RESOURCE_PRICE = 999
const val TEST_ENV_BANNER = "内测环境 · 本地测试数据 · 支付均为模拟"

enum class PostKind(val label: String) {
    IMAGE_TEXT("图文"),
    QUESTION("提问"),
    BOUNTY("悬赏"),
    RESOURCE("资源")
}

enum class HomeTab(val label: String) {
    FOLLOW("关注"),
    DISCOVER("发现"),
    COMMUNITY("社区")
}

enum class DiscoverTab(val label: String) {
    RECOMMEND("推荐"),
    GOSSIP("吃瓜"),
    RESOURCE("资源"),
    ZHIHU("知乎")
}

enum class AppDestination(val label: String) {
    HOME("首页"),
    MARKET("商店"),
    PUBLISH("发布"),
    MESSAGES("消息"),
    PROFILE("我的"),
    SETTINGS("设置")
}

enum class TargetType {
    POST,
    RESOURCE,
    BOUNTY
}

data class DetailTarget(
    val type: TargetType,
    val id: String,
    /** 可选：打开帖子详情后自动定位到某条评论/回复。 */
    val commentId: String? = null
)

enum class BountyStatus(val label: String) {
    OPEN("征集中"),
    ADOPTED("已采纳结算"),
    WITHDRAWN("已撤回退回")
}

enum class SubmissionStatus(val label: String) {
    SUBMITTED("待处理"),
    ADOPTED("已采纳"),
    RETURNED("已退回可重投"),
    NOT_SELECTED("未采纳")
}

enum class LedgerType(val label: String) {
    ACTIVITY_REWARD("每日活跃奖励"),
    RECHARGE("测试充值"),
    RESOURCE_BUY("资源测试支付"),
    BOUNTY_FREEZE("悬赏冻结"),
    BOUNTY_ADOPT("悬赏结算"),
    BOUNTY_INCOME("悬赏收入"),
    BOUNTY_REFUND("悬赏退回")
}

enum class MessageType(val label: String) {
    SYSTEM("系统"),
    INTERACTION("互动"),
    BOUNTY("悬赏"),
    RESOURCE("资源"),
    WALLET("瓜子")
}

data class Community(
    val id: String = "",
    val name: String = "",
    val slogan: String = "",
    val description: String = "",
    val memberCount: Int = 0,
    val palette: Int = 0,
    val iconKey: String = "tablet",
    val tags: List<String> = emptyList(),
    val isTestData: Boolean = true
)

data class UserProfile(
    val id: String = "",
    val name: String = "",
    val handle: String = "",
    val bio: String = "",
    val badge: String = "",
    val followers: Int = 0,
    val following: Int = 0,
    val palette: Int = 0,
    val isTestData: Boolean = true
)

data class VideoAttachment(
    val title: String = "",
    val duration: String = "",
    val testClipId: String = "local-test-video",
    val isTestPlaceholder: Boolean = true
)

data class PostMedia(
    val palette: Int = 0,
    val label: String = "",
    val testPlaceholder: Boolean = true,
    val imageUrl: String? = null
)

/** 展开说说正文里的图文块：文字与插入的图片按输入顺序保存在帖子正文中，不属于封面图集。 */
data class PostInlineBlock(
    val text: String = "",
    val imageUrl: String? = null
)

data class Comment(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val content: String = "",
    val createdAt: Long = 0L,
    val likes: Int = 0,
    val likedByMe: Boolean = false,
    val replyToAuthor: String? = null,
    val parentId: String? = null,
    val isTestData: Boolean = true
)

data class Post(
    val id: String = "",
    val kind: PostKind = PostKind.IMAGE_TEXT,
    val communityId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val content: String = "",
    /** 展开说说正文内的图文顺序（仅正文区域展示，不进入封面轮播）。 */
    val inlineBlocks: List<PostInlineBlock> = emptyList(),
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val media: List<PostMedia> = emptyList(),
    val video: VideoAttachment? = null,
    val likes: Int = 0,
    val views: Int = 0,
    val likedByMe: Boolean = false,
    val favorites: Int = 0,
    val favoritedByMe: Boolean = false,
    val comments: List<Comment> = emptyList(),
    /** 帖子作者置顶的评论 id；为空表示没有置顶评论。 */
    val pinnedCommentId: String? = null,
    /** 知乎问题下的回答列表（与评论区分开存储，可为空时走默认回答）。 */
    val answers: List<Comment>? = null,
    /** 知乎每条回答各自的评论：key 为回答 id，value 为该回答下的评论列表。 */
    val answerComments: Map<String, List<Comment>>? = null,
    val refId: String? = null,
    val isSeed: Boolean = true,
    val isTestData: Boolean = true
) {
    /** 种子帖沿用展示数据并叠加每次点击增加的浏览数；用户新发布的帖子浏览量从 0 开始。 */
    val viewTotal: Int
        get() = (if (isSeed) likes * 150 + 520 else 0) + views

    /** 热度仅用于本地排序，不涉及任何线上推荐服务。 */
    val hotScore: Int
        get() = likes * 2 + favorites * 3 + comments.size * 6 +
            (if (video != null) 18 else 0) + (if (kind == PostKind.QUESTION) 5 else 0)
}

data class BountySubmission(
    val id: String = "",
    val bountyId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val content: String = "",
    val evidence: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val status: SubmissionStatus = SubmissionStatus.SUBMITTED,
    val isSeed: Boolean = true
)

data class Bounty(
    val id: String = "",
    val postId: String = "",
    val publisherId: String = "",
    val publisherName: String = "",
    val communityId: String = "",
    val title: String = "",
    val description: String = "",
    val reward: Int = 0,
    val status: BountyStatus = BountyStatus.OPEN,
    val createdAt: Long = 0L,
    val adoptedSubmissionId: String? = null,
    val withdrawnAt: Long? = null,
    val submissions: List<BountySubmission> = emptyList(),
    val isSeed: Boolean = true
)

data class ResourceItem(
    val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val communityId: String = "",
    val title: String = "",
    val category: String = "效率模板",
    val price: Int = 0,
    val summary: String = "",
    val description: String = "",
    val previewHighlights: List<String> = emptyList(),
    val deliveryNote: String = "",
    val deliveryContent: String = "",
    val version: String = "v1.0",
    val fileSize: String = "测试占位",
    val palette: Int = 0,
    val coverLabel: String = "原创资源",
    val salesCount: Int = 0,
    val ratingSum: Int = 0,
    val ratingCount: Int = 0,
    val createdAt: Long = 0L,
    val isSeed: Boolean = true
) {
    val isFree: Boolean get() = price == 0
    val ratingAverage: Double get() = if (ratingCount == 0) 0.0 else ratingSum.toDouble() / ratingCount
}

data class Purchase(
    val id: String = "",
    val resourceId: String = "",
    val buyerId: String = "",
    val orderNo: String = "",
    val pricePaid: Int = 0,
    val purchasedAt: Long = 0L,
    val deliveryToken: String = "",
    val testMode: Boolean = true
)

data class Review(
    val id: String = "",
    val resourceId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 0,
    val content: String = "",
    val createdAt: Long = 0L,
    val isSeed: Boolean = true
)

data class Wallet(
    val balance: Int = 0,
    val frozen: Int = 0,
    val lastRewardDate: String? = null,
    val streak: Int = 0
) {
    val total: Int get() = balance + frozen
}

data class LedgerEntry(
    val id: String = "",
    val type: LedgerType = LedgerType.ACTIVITY_REWARD,
    val title: String = "",
    val note: String = "",
    val amount: Int = 0,
    val frozenDelta: Int = 0,
    val balanceAfter: Int = 0,
    val frozenAfter: Int = 0,
    val createdAt: Long = 0L,
    val relatedId: String? = null,
    val orderNo: String? = null,
    val testMode: Boolean = true
)

data class AppMessage(
    val id: String = "",
    val type: MessageType = MessageType.SYSTEM,
    val title: String = "",
    val body: String = "",
    val createdAt: Long = 0L,
    val read: Boolean = false,
    val targetType: TargetType? = null,
    val targetId: String? = null,
    val isTestData: Boolean = true
)

data class AppState(
    val schemaVersion: Int = SCHEMA_VERSION,
    val communities: List<Community> = emptyList(),
    val users: List<UserProfile> = emptyList(),
    val posts: List<Post> = emptyList(),
    val bounties: List<Bounty> = emptyList(),
    val resources: List<ResourceItem> = emptyList(),
    val purchases: List<Purchase> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val wallet: Wallet = Wallet(),
    val ledger: List<LedgerEntry> = emptyList(),
    val messages: List<AppMessage> = emptyList(),
    val followedUserIds: Set<String> = emptySet(),
    val joinedCommunityIds: Set<String> = emptySet(),
    val nextSeq: Long = 1000L,
    val isTestData: Boolean = true,
    /** 已删除帖子的墓碑 id，用于同步时通知服务端永久删除并防止旧缓存回传复活。 */
    val deletedPostIds: List<String> = emptyList(),
    /** 已删除评论（含被连带删除的子回复）的墓碑 id，用于同步与本地过滤旧快照。 */
    val deletedCommentIds: List<String> = emptyList()
) {
    fun user(id: String): UserProfile? = users.firstOrNull { it.id == id }
    fun community(id: String): Community? = communities.firstOrNull { it.id == id }
    fun post(id: String): Post? = posts.firstOrNull { it.id == id }
    fun bounty(id: String): Bounty? = bounties.firstOrNull { it.id == id }
    fun resource(id: String): ResourceItem? = resources.firstOrNull { it.id == id }
    fun bountyByPost(postId: String): Bounty? = bounties.firstOrNull { it.postId == postId }
    fun resourceByPost(postId: String): ResourceItem? = resources.firstOrNull { it.postId == postId }
    fun currentUser(): UserProfile = user(ME_ID) ?: UserProfile(
        id = ME_ID,
        name = "内测用户",
        handle = "@tester",
        bio = "本地内测账号",
        badge = "内测体验官"
    )
    fun isJoined(communityId: String): Boolean = communityId in joinedCommunityIds
    fun isFollowing(userId: String): Boolean = userId in followedUserIds

    /** 帖子的「最后回复时间」：没人回复时取发帖时间。 */
    fun lastReplyAt(post: Post): Long =
        maxOf(post.createdAt, post.comments.maxOfOrNull { it.createdAt } ?: 0L)
    fun purchaseFor(resourceId: String, userId: String = ME_ID): Purchase? =
        purchases.firstOrNull { it.resourceId == resourceId && it.buyerId == userId }
    fun reviewFor(resourceId: String, userId: String = ME_ID): Review? =
        reviews.firstOrNull { it.resourceId == resourceId && it.userId == userId }
    fun reviewsOf(resourceId: String): List<Review> =
        reviews.filter { it.resourceId == resourceId }.sortedByDescending { it.createdAt }
    fun ledgerNewestFirst(): List<LedgerEntry> = ledger.sortedByDescending { it.createdAt }
    fun unreadMessageCount(): Int = messages.count { !it.read }

    /** 返回帖子对应的详情目标：悬赏与资源进入各自独立流程，其余进入普通帖子详情。 */
    fun targetOf(post: Post): DetailTarget = when (post.kind) {
        PostKind.BOUNTY -> DetailTarget(TargetType.BOUNTY, post.refId ?: post.id)
        PostKind.RESOURCE -> DetailTarget(TargetType.RESOURCE, post.refId ?: post.id)
        else -> DetailTarget(TargetType.POST, post.id)
    }
}

data class EngineResult(
    val state: AppState,
    val ok: Boolean,
    val message: String,
    val detail: DetailTarget? = null
)

data class RechargePackage(
    val id: String,
    val seeds: Int,
    val priceYuan: Int,
    val tag: String
)

/** 测试充值档位：仅增加本地测试瓜子，不调用任何真实支付渠道。 */
object WalletCatalog {
    val rechargePackages: List<RechargePackage> = listOf(
        RechargePackage("pack_6", 60, 6, "尝鲜"),
        RechargePackage("pack_30", 300, 30, "常用"),
        RechargePackage("pack_68", 680, 68, "超值"),
        RechargePackage("pack_128", 1280, 128, "加量")
    )

    fun packageById(id: String): RechargePackage? = rechargePackages.firstOrNull { it.id == id }
}

val RESOURCE_CATEGORIES: List<String> = listOf("效率模板", "学习笔记", "设计素材", "开发源码", "其他原创")

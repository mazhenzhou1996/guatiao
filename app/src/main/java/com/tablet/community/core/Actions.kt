package com.tablet.community.core

/** 发布草稿：只允许 图文（可带测试视频）/ 提问 / 悬赏 / 资源 四种。 */
data class PublishDraft(
    val kind: PostKind = PostKind.IMAGE_TEXT,
    val communityId: String = "",
    val title: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    val videoTitle: String = "",
    val videoDuration: String = "02:18",
    val coverPalette: Int = 0,
    val coverLabel: String = "本机测试配图",
    /** 文字卡片分页：每页已完成“每行 8 字、每页 5 行”的排版，按顺序作为封面各页。 */
    val coverPages: List<String> = emptyList(),
    /** 展开说说里插入并已保存到本机的图片绝对路径列表。 */
    val inlineImagePaths: List<String> = emptyList(),
    /** 展开说说正文的图文顺序（文字与已保存图片交错），用于帖子正文内展示。 */
    val inlineBlocks: List<PostInlineBlock> = emptyList(),
    // 悬赏字段（仅 kind == BOUNTY 使用）
    val bountyReward: Int = 30,
    // 资源字段（仅 kind == RESOURCE 使用）
    val resourcePrice: Int = 0,
    val resourceCategory: String = RESOURCE_CATEGORIES.first(),
    val resourceSummary: String = "",
    val resourcePreview: String = "",
    val resourceDelivery: String = ""
)

sealed interface CommunityAction {
    data class ToggleCommunityJoin(val communityId: String) : CommunityAction
    data class ToggleFollow(val userId: String) : CommunityAction
    data class ToggleLike(val postId: String) : CommunityAction
    data class IncreaseView(val postId: String) : CommunityAction
    data class ToggleFavorite(val postId: String) : CommunityAction
    data class AddComment(
        val postId: String,
        val content: String,
        val replyToAuthor: String? = null,
        val parentId: String? = null
    ) : CommunityAction

    data class ToggleCommentLike(val postId: String, val commentId: String) : CommunityAction
    data class AddZhihuAnswer(val postId: String, val content: String) : CommunityAction
    data class Publish(val draft: PublishDraft) : CommunityAction
    data class PushToZhihu(val postId: String) : CommunityAction
    data class DeletePost(val postId: String) : CommunityAction
    data class DeleteComment(val postId: String, val commentId: String) : CommunityAction
    data class PinComment(val postId: String, val commentId: String) : CommunityAction

    data class SubmitBounty(
        val bountyId: String,
        val content: String,
        val evidence: String
    ) : CommunityAction

    data class AdoptSubmission(val bountyId: String, val submissionId: String) : CommunityAction
    data class ReturnSubmission(val bountyId: String, val submissionId: String) : CommunityAction
    data class WithdrawBounty(val bountyId: String) : CommunityAction

    data object ClaimDailyReward : CommunityAction
    data class TestRecharge(val packageId: String) : CommunityAction
    data class PurchaseResource(val resourceId: String) : CommunityAction
    data class SubmitReview(
        val resourceId: String,
        val rating: Int,
        val content: String
    ) : CommunityAction

    data class MarkMessageRead(val messageId: String) : CommunityAction
    data object MarkAllMessagesRead : CommunityAction
    /** 仅供本地单元测试；联网版 UI/ViewModel 不得暴露此动作，服务端也会拒绝重置共享状态。 */
    data object ResetTestData : CommunityAction
}

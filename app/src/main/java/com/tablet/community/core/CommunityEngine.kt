package com.tablet.community.core

import java.time.LocalDate

/**
 * V1 内测版核心业务引擎：纯 Kotlin、无 Android 依赖，可被 JVM 单元测试直接驱动。
 *
 * 约定：
 * - 每次 dispatch 返回全新的 AppState，不修改入参。
 * - 所有资金变动（瓜子余额 / 冻结额）与账本流水在同一次状态变更内完成。
 * - 所有“支付 / 充值 / 悬赏结算”均为测试语义，不接触真实资金。
 */
class CommunityEngine {

    companion object {
        /** 文字卡片最多生成多少页封面（每页 8 字 × 5 行 = 40 字）。 */
        const val MAX_COVER_PAGES = 8
    }

    fun dispatch(
        state: AppState,
        action: CommunityAction,
        now: Long,
        today: LocalDate = LocalDate.now()
    ): EngineResult = when (action) {
        is CommunityAction.ToggleCommunityJoin -> toggleCommunityJoin(state, action)
        is CommunityAction.ToggleFollow -> toggleFollow(state, action)
        is CommunityAction.ToggleLike -> toggleLike(state, action)
        is CommunityAction.IncreaseView -> increaseView(state, action)
        is CommunityAction.ToggleFavorite -> toggleFavorite(state, action)
        is CommunityAction.AddComment -> addComment(state, action, now)
        is CommunityAction.AddZhihuAnswer -> addZhihuAnswer(state, action, now)
        is CommunityAction.ToggleCommentLike -> toggleCommentLike(state, action)
        is CommunityAction.Publish -> publish(state, action.draft, now)
        is CommunityAction.PushToZhihu -> pushToZhihu(state, action, now)
        is CommunityAction.DeletePost -> deletePost(state, action)
        is CommunityAction.DeleteComment -> deleteComment(state, action)
        is CommunityAction.PinComment -> pinComment(state, action)
        is CommunityAction.SubmitBounty -> submitBounty(state, action, now)
        is CommunityAction.AdoptSubmission -> adoptSubmission(state, action, now)
        is CommunityAction.ReturnSubmission -> returnSubmission(state, action, now)
        is CommunityAction.WithdrawBounty -> withdrawBounty(state, action, now)
        is CommunityAction.ClaimDailyReward -> claimDailyReward(state, now, today)
        is CommunityAction.TestRecharge -> testRecharge(state, action, now)
        is CommunityAction.PurchaseResource -> purchaseResource(state, action, now)
        is CommunityAction.SubmitReview -> submitReview(state, action, now)
        is CommunityAction.MarkMessageRead -> markMessageRead(state, action)
        is CommunityAction.MarkAllMessagesRead -> markAllMessagesRead(state)
        is CommunityAction.ResetTestData -> {
            val fresh = SeedData.seed(now, today)
            EngineResult(fresh, ok = true, message = "已恢复内测初始数据")
        }
    }

    // ---------------------------------------------------------------------
    // 社群 / 关注 / 帖子互动
    // ---------------------------------------------------------------------

    private fun toggleCommunityJoin(state: AppState, action: CommunityAction.ToggleCommunityJoin): EngineResult {
        val community = state.community(action.communityId)
            ?: return fail(state, "社群不存在")
        val wasJoined = state.isJoined(community.id)
        val joined = if (wasJoined) state.joinedCommunityIds - community.id else state.joinedCommunityIds + community.id
        val memberDelta = if (wasJoined) -1 else 1
        val updatedCommunity = community.copy(
            memberCount = (community.memberCount + memberDelta).coerceAtLeast(0)
        )
        val newState = state.copy(
            communities = state.communities.map { if (it.id == community.id) updatedCommunity else it },
            joinedCommunityIds = joined
        )
        val message = if (wasJoined) "已退出「${community.name}」" else "已加入「${community.name}」"
        return success(newState, message)
    }

    private fun toggleFollow(state: AppState, action: CommunityAction.ToggleFollow): EngineResult {
        if (action.userId == ME_ID) return fail(state, "不能关注自己")
        val target = state.user(action.userId) ?: return fail(state, "用户不存在")
        val wasFollowing = state.isFollowing(target.id)
        val newFollowIds = if (wasFollowing) {
            state.followedUserIds - target.id
        } else {
            state.followedUserIds + target.id
        }
        val delta = if (wasFollowing) -1 else 1
        val newUsers = state.users.map { user ->
            when (user.id) {
                target.id -> user.copy(followers = (user.followers + delta).coerceAtLeast(0))
                ME_ID -> user.copy(following = (user.following + delta).coerceAtLeast(0))
                else -> user
            }
        }
        val newState = state.copy(followedUserIds = newFollowIds, users = newUsers)
        return success(newState, if (wasFollowing) "已取消关注 ${target.name}" else "已关注 ${target.name}")
    }

    /** 每次点击进入帖子详情，阅读量 +1。 */
    private fun increaseView(state: AppState, action: CommunityAction.IncreaseView): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "帖子不存在")
        val updated = post.copy(views = post.views + 1)
        val newState = state.copy(posts = state.posts.map { if (it.id == post.id) updated else it })
        return success(newState, "")
    }

    private fun toggleLike(state: AppState, action: CommunityAction.ToggleLike): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "帖子不存在")
        val liked = !post.likedByMe
        val updated = post.copy(
            likedByMe = liked,
            likes = (post.likes + if (liked) 1 else -1).coerceAtLeast(0)
        )
        val newState = state.copy(posts = state.posts.map { if (it.id == post.id) updated else it })
        return success(newState, if (liked) "已点赞" else "已取消点赞")
    }

    private fun toggleFavorite(state: AppState, action: CommunityAction.ToggleFavorite): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "帖子不存在")
        val favorited = !post.favoritedByMe
        val updated = post.copy(
            favoritedByMe = favorited,
            favorites = (post.favorites + if (favorited) 1 else -1).coerceAtLeast(0)
        )
        val newState = state.copy(posts = state.posts.map { if (it.id == post.id) updated else it })
        return success(newState, if (favorited) "已收藏" else "已取消收藏")
    }

    private fun addComment(state: AppState, action: CommunityAction.AddComment, now: Long): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "帖子不存在")
        val content = action.content.trim()
        if (content.length < 2) return fail(state, "评论至少需要 2 个字")
        if (content.length > 300) return fail(state, "评论不能超过 300 个字")

        val gen = IdGen(state.nextSeq)
        val me = state.currentUser()
        val comment = Comment(
            id = gen.next("c"),
            authorId = ME_ID,
            authorName = me.name,
            content = content,
            createdAt = now,
            likes = 0,
            likedByMe = false,
            replyToAuthor = action.replyToAuthor?.trim()?.takeIf { it.isNotEmpty() },
            parentId = action.parentId?.trim()?.takeIf { it.isNotEmpty() },
            isTestData = true
        )

        val updatedPost = post.copy(comments = post.comments + comment)
        val newState = state.copy(
            posts = state.posts.map { if (it.id == post.id) updatedPost else it },
            nextSeq = gen.seq
        )
        return success(newState, "评论已发布（本地测试）")
    }

    private fun addZhihuAnswer(state: AppState, action: CommunityAction.AddZhihuAnswer, now: Long): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "问题不存在")
        val content = action.content.trim()
        if (content.length < 2) return fail(state, "回答至少需要 2 个字")
        if (content.length > 3000) return fail(state, "回答不能超过 3000 个字")
        val gen = IdGen(state.nextSeq)
        val me = state.currentUser()
        val answer = Comment(
            id = gen.next("ans"),
            authorId = ME_ID,
            authorName = me.name,
            content = content,
            createdAt = now,
            likes = 0,
            likedByMe = false,
            replyToAuthor = null,
            parentId = null,
            isTestData = true
        )
        val updatedPost = post.copy(answers = (post.answers ?: emptyList()) + answer)
        val newState = state.copy(
            posts = state.posts.map { if (it.id == post.id) updatedPost else it },
            nextSeq = gen.seq
        )
        return success(newState, "回答已发布")
    }

    private fun toggleCommentLike(state: AppState, action: CommunityAction.ToggleCommentLike): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "帖子不存在")
        val comment = post.comments.firstOrNull { it.id == action.commentId }
            ?: return fail(state, "评论不存在")
        val liked = !comment.likedByMe
        val updatedComment = comment.copy(
            likedByMe = liked,
            likes = (comment.likes + if (liked) 1 else -1).coerceAtLeast(0)
        )
        val updatedPost = post.copy(
            comments = post.comments.map { if (it.id == comment.id) updatedComment else it }
        )
        val newState = state.copy(posts = state.posts.map { if (it.id == post.id) updatedPost else it })
        return success(newState, if (liked) "已赞这条评论" else "已取消评论点赞")
    }

    /** 删除帖子及其关联悬赏/资源/订单/评价/消息，并记录墓碑 id 供服务端同步永久删除。 */
    private fun deletePost(state: AppState, action: CommunityAction.DeletePost): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "帖子不存在")
        val removedResourceIds = state.resources.filter { it.postId == post.id }.map { it.id }.toSet()
        val removedBountyIds = state.bounties.filter { it.postId == post.id }.map { it.id }
        val newDeletedIds = (state.deletedPostIds + post.id + removedBountyIds + removedResourceIds).distinct()
        val newState = state.copy(
            posts = state.posts.filterNot { it.id == post.id },
            bounties = state.bounties.filterNot { it.postId == post.id },
            resources = state.resources.filterNot { it.postId == post.id },
            purchases = state.purchases.filterNot { it.resourceId in removedResourceIds },
            reviews = state.reviews.filterNot { it.resourceId in removedResourceIds },
            messages = state.messages.filterNot {
                it.targetType == TargetType.POST && it.targetId == post.id
            },
            deletedPostIds = newDeletedIds
        )
        return success(newState, "帖子已删除")
    }

    /** 删除自己的评论及该评论下所有子回复，记录墓碑 id 防止旧快照回传复活。 */
    private fun deleteComment(state: AppState, action: CommunityAction.DeleteComment): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "帖子不存在")
        val target = post.comments.firstOrNull { it.id == action.commentId }
            ?: return fail(state, "评论不存在")
        if (target.authorId != ME_ID) return fail(state, "只能删除自己的评论")
        val removed = mutableSetOf(target.id)
        var changed = true
        while (changed) {
            changed = false
            for (c in post.comments) {
                val parent = c.parentId
                if (!removed.contains(c.id) && parent != null && removed.contains(parent)) {
                    removed.add(c.id)
                    changed = true
                }
            }
        }
        val updatedPost = post.copy(
            comments = post.comments.filterNot { it.id in removed },
            pinnedCommentId = post.pinnedCommentId?.takeUnless { it in removed }
        )
        val newState = state.copy(
            posts = state.posts.map { if (it.id == post.id) updatedPost else it },
            deletedCommentIds = (state.deletedCommentIds + removed).distinct()
        )
        return success(newState, "评论已删除")
    }

    /** 帖子作者置顶 / 取消置顶一条评论（含回复）。 */
    private fun pinComment(state: AppState, action: CommunityAction.PinComment): EngineResult {
        val post = state.post(action.postId) ?: return fail(state, "帖子不存在")
        if (post.authorId != ME_ID) return fail(state, "只有帖子作者可以置顶评论")
        val target = post.comments.firstOrNull { it.id == action.commentId }
            ?: return fail(state, "评论不存在")
        val pinning = post.pinnedCommentId != target.id
        val updatedPost = post.copy(pinnedCommentId = if (pinning) target.id else null)
        val newState = state.copy(posts = state.posts.map { if (it.id == post.id) updatedPost else it })
        return success(newState, if (pinning) "评论已置顶" else "已取消置顶")
    }

    // ---------------------------------------------------------------------
    // 统一发布：图文（可带测试视频）/ 提问 / 悬赏 / 资源
    // ---------------------------------------------------------------------

    private fun publish(state: AppState, rawDraft: PublishDraft, now: Long): EngineResult {
        val title = rawDraft.title.trim()
        val content = rawDraft.content.trim()
        if (title.isEmpty()) return fail(state, "请输入标题")
        if (content.isEmpty()) return fail(state, "请输入正文")

        // 先规范化（去空白、去 #、截取 12 字）再去重计数，避免重复标签占用 4 个名额。
        val tags = rawDraft.tags
            .map { it.trim().removePrefix("#").trim() }
            .filter { it.isNotEmpty() }
            .map { it.take(12) }
            .distinct()
        if (tags.size > 4) return fail(state, "最多添加 4 个标签")

        // 悬赏为“吃瓜情报局”专属流程，其余类型发布到所选社群。
        val effectiveCommunityId = if (rawDraft.kind == PostKind.BOUNTY) "c_gossip" else rawDraft.communityId
        val community = state.community(effectiveCommunityId)
            ?: return fail(state, "请选择要发布到的社群")

        // 先完成各类型的业务校验，任何失败都不产生半成品数据或资金变动。
        val resourcePrice = rawDraft.resourcePrice
        if (rawDraft.kind == PostKind.RESOURCE) {
            if (resourcePrice !in 0..MAX_RESOURCE_PRICE) {
                return fail(state, "资源价格需在 0-${MAX_RESOURCE_PRICE} 瓜子之间（0 为免费）")
            }
            if (rawDraft.resourceCategory !in RESOURCE_CATEGORIES) {
                return fail(state, "请选择有效的资源分类")
            }
            if (rawDraft.resourcePreview.trim().length < 10) {
                return fail(state, "请填写至少 10 个字的资源预览要点")
            }
            if (rawDraft.resourceDelivery.trim().length < 4) {
                return fail(state, "请填写交付内容或测试提取码说明")
            }
        }
        if (rawDraft.kind == PostKind.BOUNTY) {
            if (rawDraft.bountyReward < MIN_BOUNTY_REWARD) {
                return fail(state, "悬赏瓜子不能少于 $MIN_BOUNTY_REWARD")
            }
            if (rawDraft.bountyReward > state.wallet.balance) {
                return fail(
                    state,
                    "可用瓜子不足，无法冻结悬赏（需要 ${rawDraft.bountyReward}，当前可用 ${state.wallet.balance}）"
                )
            }
        }

        val gen = IdGen(state.nextSeq)
        val me = state.currentUser()
        // 双保险：即使历史数据的自增游标落后于已有 id，也不会生成重复帖子 id（重复 key 会导致列表崩溃）。
        val existingPostIds = state.posts.mapTo(HashSet()) { it.id }
        var postId = gen.next("p")
        while (postId in existingPostIds) {
            postId = gen.next("p")
        }

        // 统一社群加入与发帖：向未加入的社群发帖时自动加入。
        val autoJoined = !state.isJoined(community.id)
        val newJoinedIds = if (autoJoined) state.joinedCommunityIds + community.id else state.joinedCommunityIds
        val newCommunities = if (autoJoined) {
            state.communities.map {
                if (it.id == community.id) it.copy(memberCount = it.memberCount + 1) else it
            }
        } else {
            state.communities
        }

        var newState = state.copy(communities = newCommunities, joinedCommunityIds = newJoinedIds)

        val video: VideoAttachment? = if (rawDraft.kind == PostKind.IMAGE_TEXT && rawDraft.videoTitle.isNotBlank()) {
            val duration = if (Regex("^\\d{2}:\\d{2}$").matches(rawDraft.videoDuration.trim())) {
                rawDraft.videoDuration.trim()
            } else {
                "02:18"
            }
            VideoAttachment(
                title = rawDraft.videoTitle.trim().take(40),
                duration = duration,
                testClipId = "local-test-clip-${postId.substringAfterLast('_')}",
                isTestPlaceholder = true
            )
        } else {
            null
        }

        val media = when (rawDraft.kind) {
            PostKind.IMAGE_TEXT -> {
                // 文字卡片：正文按“每行 8 字、每页 5 行”切好页后逐页生成，详情页可以用条点左右翻页看完全部文字。
                val pages = rawDraft.coverPages
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .take(MAX_COVER_PAGES)
                val textMedias = if (pages.isEmpty()) {
                    listOf(
                        PostMedia(
                            palette = rawDraft.coverPalette.coerceIn(0, 7),
                            label = rawDraft.coverLabel.trim().ifBlank { "本机测试配图" }.take(24),
                            testPlaceholder = true
                        )
                    )
                } else {
                    pages.map { page ->
                        PostMedia(
                            palette = rawDraft.coverPalette.coerceIn(0, 7),
                            label = page.take(120),
                            testPlaceholder = true
                        )
                    }
                }
                // 插入的图片只在展开说说正文区域展示，不放进封面图集。
                textMedias
            }
            else -> emptyList()
        }

        val refId: String? = when (rawDraft.kind) {
            PostKind.BOUNTY -> {
                val bountyId = gen.next("b")
                val reward = rawDraft.bountyReward
                val balanceAfter = newState.wallet.balance - reward
                val frozenAfter = newState.wallet.frozen + reward
                val bounty = Bounty(
                    id = bountyId,
                    postId = postId,
                    publisherId = ME_ID,
                    publisherName = me.name,
                    communityId = community.id,
                    title = title,
                    description = content,
                    reward = reward,
                    status = BountyStatus.OPEN,
                    createdAt = now,
                    adoptedSubmissionId = null,
                    withdrawnAt = null,
                    submissions = emptyList(),
                    isSeed = false
                )
                val ledger = LedgerEntry(
                    id = gen.next("l"),
                    type = LedgerType.BOUNTY_FREEZE,
                    title = "发布悬赏 · 冻结瓜子",
                    note = "「$title」冻结 $reward 瓜子，等待投稿",
                    amount = -reward,
                    frozenDelta = reward,
                    balanceAfter = balanceAfter,
                    frozenAfter = frozenAfter,
                    createdAt = now,
                    relatedId = bountyId,
                    testMode = true
                )
                newState = newState.copy(
                    wallet = newState.wallet.copy(balance = balanceAfter, frozen = frozenAfter),
                    ledger = listOf(ledger) + newState.ledger,
                    bounties = listOf(bounty) + newState.bounties
                )
                bountyId
            }

            PostKind.RESOURCE -> {
                val resourceId = gen.next("r")
                val summary = rawDraft.resourceSummary.trim().ifBlank { content.take(60) }
                val highlights = rawDraft.resourcePreview.lines()
                    .map { it.trim().trimStart('-', '•', ' ').trim() }
                    .filter { it.isNotEmpty() }
                    .take(6)
                val resource = ResourceItem(
                    id = resourceId,
                    postId = postId,
                    authorId = ME_ID,
                    authorName = me.name,
                    communityId = community.id,
                    title = title,
                    category = rawDraft.resourceCategory,
                    price = resourcePrice,
                    summary = summary.take(120),
                    description = content,
                    previewHighlights = highlights.ifEmpty { listOf(summary) },
                    deliveryNote = "完整交付内容 + 使用说明（测试占位交付）",
                    deliveryContent = rawDraft.resourceDelivery.trim(),
                    version = "v1.0",
                    fileSize = "本机测试交付 · 占位",
                    palette = rawDraft.coverPalette.coerceIn(0, 7),
                    coverLabel = rawDraft.resourceCategory.take(8),
                    salesCount = 0,
                    ratingSum = 0,
                    ratingCount = 0,
                    createdAt = now,
                    isSeed = false
                )
                newState = newState.copy(resources = listOf(resource) + newState.resources)
                resourceId
            }

            else -> null
        }

        val post = Post(
            id = postId,
            kind = rawDraft.kind,
            communityId = community.id,
            authorId = ME_ID,
            authorName = me.name,
            title = title,
            content = content,
            inlineBlocks = rawDraft.inlineBlocks,
            tags = tags,
            createdAt = now,
            media = media,
            video = video,
            likes = 0,
            views = 0,
            likedByMe = false,
            favorites = 0,
            favoritedByMe = false,
            comments = emptyList(),
            refId = refId,
            isSeed = false,
            isTestData = true
        )

        newState = newState.copy(posts = listOf(post) + newState.posts, nextSeq = gen.seq)
        val target = newState.targetOf(post)
        val joinedHint = if (autoJoined) "，并已自动加入「${community.name}」" else ""
        val publishMessage = when (rawDraft.kind) {
            PostKind.BOUNTY -> "悬赏已发布，已冻结 ${rawDraft.bountyReward} 瓜子$joinedHint"
            PostKind.RESOURCE -> {
                val priceLabel = if (resourcePrice == 0) "免费资源" else "$resourcePrice 瓜子"
                "原创资源已发布（$priceLabel）$joinedHint"
            }
            else -> "已发布到「${community.name}」$joinedHint"
        }
        return EngineResult(newState, ok = true, message = publishMessage, detail = target)
    }

    /** 仅悟空账号可用：把帖子标题作为知乎问题、帖子详情作为问题详情、帖子图片作为问题图片发布到知乎。 */
    private fun pushToZhihu(state: AppState, action: CommunityAction.PushToZhihu, now: Long): EngineResult {
        val me = state.currentUser()
        val canPush = ME_ID == "u_c23d06393b" || me.name.trim() == "悟空"
        if (!canPush) return fail(state, "仅悟空账号可以推送知乎")
        val source = state.post(action.postId) ?: return fail(state, "帖子不存在")
        val title = source.title.trim().take(60)
        val content = source.content.trim()
        if (title.isBlank()) return fail(state, "帖子标题为空，无法推送到知乎")

        val gen = IdGen(state.nextSeq)
        val existingIds = state.posts.mapTo(HashSet()) { it.id }
        var postId = gen.next("p")
        while (postId in existingIds) postId = gen.next("p")

        val question = Post(
            id = postId,
            kind = PostKind.QUESTION,
            communityId = "c_zhihu",
            authorId = ME_ID,
            authorName = me.name,
            title = title,
            content = content,
            tags = source.tags.take(4),
            createdAt = now,
            media = source.media.map { it.copy() },
            video = null,
            likes = 0,
            views = 0,
            likedByMe = false,
            favorites = 0,
            favoritedByMe = false,
            comments = emptyList(),
            refId = null,
            isSeed = false,
            isTestData = true
        )
        val newState = state.copy(
            posts = listOf(question) + state.posts,
            nextSeq = gen.seq
        )
        return EngineResult(newState, ok = true, message = "已推送到知乎")
    }

    // ---------------------------------------------------------------------
    // 吃瓜悬赏：冻结 / 投稿 / 采纳 / 退回 / 撤回退回
    // ---------------------------------------------------------------------

    private fun submitBounty(state: AppState, action: CommunityAction.SubmitBounty, now: Long): EngineResult {
        val bounty = state.bounty(action.bountyId) ?: return fail(state, "悬赏不存在")
        if (bounty.status != BountyStatus.OPEN) {
            return fail(state, "悬赏已结束（${bounty.status.label}），无法继续投稿")
        }
        if (bounty.publisherId == ME_ID) {
            return fail(state, "不能给自己的悬赏投稿，请等待其他机友投稿")
        }
        val content = action.content.trim()
        val evidence = action.evidence.trim()
        if (content.length < 10) return fail(state, "投稿内容至少需要 10 个字")
        if (content.length > 1000) return fail(state, "投稿内容不能超过 1000 个字")
        if (evidence.length < 2) return fail(state, "请补充来源或证据说明（至少 2 个字）")
        if (evidence.length > 300) return fail(state, "证据说明不能超过 300 个字")
        val existing = bounty.submissions.firstOrNull { it.authorId == ME_ID && it.status == SubmissionStatus.SUBMITTED }
        if (existing != null) {
            return fail(state, "你已有一份待处理的投稿，请等待发布者采纳或退回")
        }

        val gen = IdGen(state.nextSeq)
        val me = state.currentUser()
        val submission = BountySubmission(
            id = gen.next("s"),
            bountyId = bounty.id,
            authorId = ME_ID,
            authorName = me.name,
            content = content,
            evidence = evidence,
            createdAt = now,
            updatedAt = now,
            status = SubmissionStatus.SUBMITTED,
            isSeed = false
        )
        val updatedBounty = bounty.copy(submissions = bounty.submissions + submission)
        val message = newMessage(
            gen = gen,
            type = MessageType.BOUNTY,
            title = "投稿已提交",
            body = "你的投稿已提交至悬赏「${bounty.title}」，冻结的 ${bounty.reward} 瓜子将在发布者采纳后结算给投稿人。",
            now = now,
            target = DetailTarget(TargetType.BOUNTY, bounty.id)
        )
        val newState = state.copy(
            bounties = state.bounties.map { if (it.id == bounty.id) updatedBounty else it },
            messages = listOf(message) + state.messages,
            nextSeq = gen.seq
        )
        return success(newState, "投稿成功，等待发布者处理", DetailTarget(TargetType.BOUNTY, bounty.id))
    }

    private fun adoptSubmission(state: AppState, action: CommunityAction.AdoptSubmission, now: Long): EngineResult {
        val bounty = state.bounty(action.bountyId) ?: return fail(state, "悬赏不存在")
        if (bounty.publisherId != ME_ID) return fail(state, "只有悬赏发布者可以采纳投稿")
        if (bounty.status != BountyStatus.OPEN) return fail(state, "悬赏当前状态不可采纳")
        val submission = bounty.submissions.firstOrNull { it.id == action.submissionId }
            ?: return fail(state, "投稿不存在")
        if (submission.status != SubmissionStatus.SUBMITTED) {
            return fail(state, "该投稿已处理（${submission.status.label}），无法采纳")
        }
        if (state.wallet.frozen < bounty.reward) {
            return fail(state, "冻结瓜子账目异常，无法结算，请联系管理员")
        }

        val gen = IdGen(state.nextSeq)
        val newFrozen = state.wallet.frozen - bounty.reward
        val updatedSubmissions = bounty.submissions.map { sub ->
            when {
                sub.id == submission.id -> sub.copy(status = SubmissionStatus.ADOPTED, updatedAt = now)
                sub.status == SubmissionStatus.SUBMITTED -> sub.copy(status = SubmissionStatus.NOT_SELECTED, updatedAt = now)
                else -> sub
            }
        }
        val updatedBounty = bounty.copy(
            status = BountyStatus.ADOPTED,
            adoptedSubmissionId = submission.id,
            submissions = updatedSubmissions
        )
        val ledger = LedgerEntry(
            id = gen.next("l"),
            type = LedgerType.BOUNTY_ADOPT,
            title = "悬赏采纳 · 冻结结算",
            note = "「${bounty.title}」已采纳 ${submission.authorName} 的投稿，冻结的 ${bounty.reward} 瓜子结算给投稿人（模拟）",
            amount = 0,
            frozenDelta = -bounty.reward,
            balanceAfter = state.wallet.balance,
            frozenAfter = newFrozen,
            createdAt = now,
            relatedId = bounty.id,
            testMode = true
        )
        val message = newMessage(
            gen = gen,
            type = MessageType.BOUNTY,
            title = "悬赏已采纳并完成结算",
            body = "已采纳 ${submission.authorName} 的投稿，冻结的 ${bounty.reward} 瓜子已结算给投稿人（内测模拟）。",
            now = now,
            target = DetailTarget(TargetType.BOUNTY, bounty.id)
        )
        val newState = state.copy(
            bounties = state.bounties.map { if (it.id == bounty.id) updatedBounty else it },
            wallet = state.wallet.copy(frozen = newFrozen),
            ledger = listOf(ledger) + state.ledger,
            messages = listOf(message) + state.messages,
            nextSeq = gen.seq
        )
        return success(
            newState,
            "已采纳投稿，冻结的 ${bounty.reward} 瓜子已结算（测试）",
            DetailTarget(TargetType.BOUNTY, bounty.id)
        )
    }

    private fun returnSubmission(state: AppState, action: CommunityAction.ReturnSubmission, now: Long): EngineResult {
        val bounty = state.bounty(action.bountyId) ?: return fail(state, "悬赏不存在")
        if (bounty.publisherId != ME_ID) return fail(state, "只有悬赏发布者可以退回投稿")
        if (bounty.status != BountyStatus.OPEN) return fail(state, "悬赏当前状态不可退回投稿")
        val submission = bounty.submissions.firstOrNull { it.id == action.submissionId }
            ?: return fail(state, "投稿不存在")
        if (submission.status != SubmissionStatus.SUBMITTED) {
            return fail(state, "仅待处理的投稿可以退回")
        }

        val gen = IdGen(state.nextSeq)
        val updatedBounty = bounty.copy(
            submissions = bounty.submissions.map {
                if (it.id == submission.id) {
                    it.copy(status = SubmissionStatus.RETURNED, updatedAt = now)
                } else {
                    it
                }
            }
        )
        val message = newMessage(
            gen = gen,
            type = MessageType.BOUNTY,
            title = "投稿已退回",
            body = "悬赏「${bounty.title}」中的一份投稿已退回。投稿人可补充内容后重新投稿，悬赏瓜子仍保持冻结。",
            now = now,
            target = DetailTarget(TargetType.BOUNTY, bounty.id)
        )
        val newState = state.copy(
            bounties = state.bounties.map { if (it.id == bounty.id) updatedBounty else it },
            messages = listOf(message) + state.messages,
            nextSeq = gen.seq
        )
        return success(
            newState,
            "投稿已退回，对方可修改后重新投稿（不影响冻结）",
            DetailTarget(TargetType.BOUNTY, bounty.id)
        )
    }

    private fun withdrawBounty(state: AppState, action: CommunityAction.WithdrawBounty, now: Long): EngineResult {
        val bounty = state.bounty(action.bountyId) ?: return fail(state, "悬赏不存在")
        if (bounty.publisherId != ME_ID) return fail(state, "只有悬赏发布者可以撤回悬赏")
        if (bounty.status != BountyStatus.OPEN) return fail(state, "仅征集中的悬赏可以撤回退回")
        if (state.wallet.frozen < bounty.reward) {
            return fail(state, "冻结瓜子账目异常，无法退回，请联系管理员")
        }

        val gen = IdGen(state.nextSeq)
        val newBalance = state.wallet.balance + bounty.reward
        val newFrozen = state.wallet.frozen - bounty.reward
        val updatedBounty = bounty.copy(
            status = BountyStatus.WITHDRAWN,
            withdrawnAt = now,
            submissions = bounty.submissions.map {
                if (it.status == SubmissionStatus.SUBMITTED) {
                    it.copy(status = SubmissionStatus.NOT_SELECTED, updatedAt = now)
                } else {
                    it
                }
            }
        )
        val ledger = LedgerEntry(
            id = gen.next("l"),
            type = LedgerType.BOUNTY_REFUND,
            title = "撤回悬赏 · 冻结退回",
            note = "「${bounty.title}」已撤回，冻结的 ${bounty.reward} 瓜子退回可用余额",
            amount = bounty.reward,
            frozenDelta = -bounty.reward,
            balanceAfter = newBalance,
            frozenAfter = newFrozen,
            createdAt = now,
            relatedId = bounty.id,
            testMode = true
        )
        val message = newMessage(
            gen = gen,
            type = MessageType.BOUNTY,
            title = "悬赏已撤回，冻结瓜子已退回",
            body = "「${bounty.title}」已撤回，${bounty.reward} 瓜子已从冻结退回可用余额。",
            now = now,
            target = DetailTarget(TargetType.BOUNTY, bounty.id)
        )
        val newState = state.copy(
            bounties = state.bounties.map { if (it.id == bounty.id) updatedBounty else it },
            wallet = state.wallet.copy(balance = newBalance, frozen = newFrozen),
            ledger = listOf(ledger) + state.ledger,
            messages = listOf(message) + state.messages,
            nextSeq = gen.seq
        )
        return success(
            newState,
            "悬赏已撤回，${bounty.reward} 瓜子已退回余额",
            DetailTarget(TargetType.BOUNTY, bounty.id)
        )
    }

    // ---------------------------------------------------------------------
    // 瓜子：每日活跃奖励 / 测试充值 / 账本
    // ---------------------------------------------------------------------

    private fun claimDailyReward(state: AppState, now: Long, today: LocalDate): EngineResult {
        val todayText = today.toString()
        if (state.wallet.lastRewardDate == todayText) {
            return fail(state, "今日活跃奖励已领取，明天再来")
        }
        val yesterdayText = today.minusDays(1).toString()
        val newStreak = if (state.wallet.lastRewardDate == yesterdayText) state.wallet.streak + 1 else 1
        val gen = IdGen(state.nextSeq)
        val newBalance = state.wallet.balance + DAILY_REWARD
        val ledger = LedgerEntry(
            id = gen.next("l"),
            type = LedgerType.ACTIVITY_REWARD,
            title = "每日活跃奖励",
            note = "连续活跃第 $newStreak 天 · 内测奖励",
            amount = DAILY_REWARD,
            frozenDelta = 0,
            balanceAfter = newBalance,
            frozenAfter = state.wallet.frozen,
            createdAt = now,
            testMode = true
        )
        val message = newMessage(
            gen = gen,
            type = MessageType.WALLET,
            title = "每日活跃奖励已到账",
            body = "今日活跃奖励 +$DAILY_REWARD 瓜子已到账，连续活跃第 $newStreak 天（测试数据）。",
            now = now
        )
        val newState = state.copy(
            wallet = state.wallet.copy(
                balance = newBalance,
                lastRewardDate = todayText,
                streak = newStreak
            ),
            ledger = listOf(ledger) + state.ledger,
            messages = listOf(message) + state.messages,
            nextSeq = gen.seq
        )
        return success(newState, "已领取每日活跃奖励 +$DAILY_REWARD 瓜子")
    }

    private fun testRecharge(state: AppState, action: CommunityAction.TestRecharge, now: Long): EngineResult {
        val pack = WalletCatalog.packageById(action.packageId) ?: return fail(state, "充值档位不存在")
        val gen = IdGen(state.nextSeq)
        val orderSuffix = gen.next("ord").substringAfterLast('_')
        val orderNo = "TEST-RCH-$orderSuffix"
        val newBalance = state.wallet.balance + pack.seeds
        val ledger = LedgerEntry(
            id = gen.next("l"),
            type = LedgerType.RECHARGE,
            title = "测试充值 · ${pack.priceYuan} 元档",
            note = "模拟支付 ${pack.priceYuan} 元，到账 ${pack.seeds} 瓜子（未发生真实扣款）",
            amount = pack.seeds,
            frozenDelta = 0,
            balanceAfter = newBalance,
            frozenAfter = state.wallet.frozen,
            createdAt = now,
            orderNo = orderNo,
            testMode = true
        )
        val message = newMessage(
            gen = gen,
            type = MessageType.WALLET,
            title = "测试充值到账",
            body = "模拟支付 ¥${pack.priceYuan}，到账 ${pack.seeds} 瓜子（测试订单 $orderNo）。未接入真实支付，无真实扣款。",
            now = now
        )
        val newState = state.copy(
            wallet = state.wallet.copy(balance = newBalance),
            ledger = listOf(ledger) + state.ledger,
            messages = listOf(message) + state.messages,
            nextSeq = gen.seq
        )
        return success(newState, "测试充值成功：+${pack.seeds} 瓜子（模拟支付，无真实扣款）")
    }

    // ---------------------------------------------------------------------
    // 原创资源：预览免费 / 测试支付或领取 / 交付 / 已购评价
    // ---------------------------------------------------------------------

    private fun purchaseResource(state: AppState, action: CommunityAction.PurchaseResource, now: Long): EngineResult {
        val resource = state.resource(action.resourceId) ?: return fail(state, "资源不存在")
        if (resource.authorId == ME_ID) {
            return fail(state, "这是你发布的原创资源，无需购买，可在详情查看交付说明")
        }
        if (state.purchaseFor(resource.id) != null) {
            return fail(state, "你已获取该资源，可直接查看交付内容")
        }
        if (resource.price > state.wallet.balance) {
            return fail(
                state,
                "可用瓜子不足（需要 ${resource.price}，当前可用 ${state.wallet.balance}），可先到「我的」测试充值"
            )
        }

        val gen = IdGen(state.nextSeq)
        val orderSuffix = gen.next("ord").substringAfterLast('_')
        val orderNo = "TEST-ORD-$orderSuffix"
        val purchaseId = gen.next("pur")
        val newBalance = state.wallet.balance - resource.price
        val purchase = Purchase(
            id = purchaseId,
            resourceId = resource.id,
            buyerId = ME_ID,
            orderNo = orderNo,
            pricePaid = resource.price,
            purchasedAt = now,
            deliveryToken = "TEST-DL-$orderSuffix",
            testMode = true
        )
        val ledger = LedgerEntry(
            id = gen.next("l"),
            type = LedgerType.RESOURCE_BUY,
            title = if (resource.price == 0) "领取免费原创资源" else "购买原创资源 · 测试支付",
            note = "「${resource.title}」测试订单 $orderNo" +
                if (resource.price == 0) "（0 瓜子领取）" else "（模拟扣款，无真实支付）",
            amount = -resource.price,
            frozenDelta = 0,
            balanceAfter = newBalance,
            frozenAfter = state.wallet.frozen,
            createdAt = now,
            relatedId = resource.id,
            orderNo = orderNo,
            testMode = true
        )
        val message = newMessage(
            gen = gen,
            type = MessageType.RESOURCE,
            title = "交付完成：${resource.title}",
            body = "测试订单 $orderNo 已交付，可在资源详情查看交付凭证，并完成已购评价。",
            now = now,
            target = DetailTarget(TargetType.RESOURCE, resource.id)
        )
        val updatedResource = resource.copy(salesCount = resource.salesCount + 1)
        val newState = state.copy(
            wallet = state.wallet.copy(balance = newBalance),
            purchases = listOf(purchase) + state.purchases,
            resources = state.resources.map { if (it.id == resource.id) updatedResource else it },
            ledger = listOf(ledger) + state.ledger,
            messages = listOf(message) + state.messages,
            nextSeq = gen.seq
        )
        val okMessage = if (resource.price == 0) {
            "领取成功，已交付测试资源"
        } else {
            "测试支付成功，已扣除 ${resource.price} 瓜子并完成交付"
        }
        return success(newState, okMessage, DetailTarget(TargetType.RESOURCE, resource.id))
    }

    private fun submitReview(state: AppState, action: CommunityAction.SubmitReview, now: Long): EngineResult {
        val resource = state.resource(action.resourceId) ?: return fail(state, "资源不存在")
        if (action.rating !in 1..5) return fail(state, "请选择 1-5 星评分")
        val content = action.content.trim()
        if (content.length < 2) return fail(state, "请填写至少 2 个字的评价内容")
        if (content.length > 500) return fail(state, "评价内容不能超过 500 个字")
        if (state.purchaseFor(resource.id) == null) {
            return fail(state, "仅已购用户可以评价，请先完成测试支付或免费领取")
        }
        if (state.reviewFor(resource.id) != null) {
            return fail(state, "你已评价过该资源，每位已购用户限评一次")
        }

        val gen = IdGen(state.nextSeq)
        val me = state.currentUser()
        val review = Review(
            id = gen.next("rev"),
            resourceId = resource.id,
            userId = ME_ID,
            userName = me.name,
            rating = action.rating,
            content = content,
            createdAt = now,
            isSeed = false
        )
        val updatedResource = resource.copy(
            ratingSum = resource.ratingSum + action.rating,
            ratingCount = resource.ratingCount + 1
        )
        val newState = state.copy(
            reviews = listOf(review) + state.reviews,
            resources = state.resources.map { if (it.id == resource.id) updatedResource else it },
            nextSeq = gen.seq
        )
        return success(newState, "评价已发布，感谢你的反馈", DetailTarget(TargetType.RESOURCE, resource.id))
    }

    // ---------------------------------------------------------------------
    // 消息
    // ---------------------------------------------------------------------

    private fun markMessageRead(state: AppState, action: CommunityAction.MarkMessageRead): EngineResult {
        val message = state.messages.firstOrNull { it.id == action.messageId }
            ?: return fail(state, "消息不存在")
        val target = if (message.targetType != null && message.targetId != null) {
            DetailTarget(message.targetType, message.targetId)
        } else {
            null
        }
        if (message.read) {
            return EngineResult(state, ok = true, message = "", detail = target)
        }
        val newState = state.copy(
            messages = state.messages.map { if (it.id == message.id) it.copy(read = true) else it }
        )
        return EngineResult(newState, ok = true, message = "", detail = target)
    }

    private fun markAllMessagesRead(state: AppState): EngineResult {
        if (state.messages.none { !it.read }) {
            return success(state, "没有未读消息")
        }
        val newState = state.copy(messages = state.messages.map { it.copy(read = true) })
        return success(newState, "全部消息已标为已读")
    }

    // ---------------------------------------------------------------------
    // 工具
    // ---------------------------------------------------------------------

    private fun newMessage(
        gen: IdGen,
        type: MessageType,
        title: String,
        body: String,
        now: Long,
        target: DetailTarget? = null
    ): AppMessage = AppMessage(
        id = gen.next("m"),
        type = type,
        title = title,
        body = body,
        createdAt = now,
        read = false,
        targetType = target?.type,
        targetId = target?.id,
        isTestData = true
    )

    private fun fail(state: AppState, message: String): EngineResult =
        EngineResult(state, ok = false, message = message, detail = null)

    private fun success(state: AppState, message: String, detail: DetailTarget? = null): EngineResult =
        EngineResult(state, ok = true, message = message, detail = detail)

    private class IdGen(start: Long) {
        var seq: Long = start
            private set

        fun next(prefix: String): String {
            seq += 1
            // 带上用户 ID 与随机段，避免多用户/多设备用同一 nextSeq 时撞 ID。
            val random = java.util.UUID.randomUUID().toString().replace("-", "").take(10)
            return "${prefix}_${ME_ID}_${seq}_$random"
        }
    }
}

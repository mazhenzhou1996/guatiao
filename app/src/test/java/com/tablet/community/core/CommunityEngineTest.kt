package com.tablet.community.core

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class CommunityEngineTest {

    private val engine = CommunityEngine()
    private val today: LocalDate = LocalDate.of(2026, 12, 18)
    private val now: Long = 1_800_000_000_000L

    private lateinit var seed: AppState

    @Before
    fun setUp() {
        seed = SeedData.seed(now, today)
    }

    private fun run(state: AppState, action: CommunityAction, at: Long = now, date: LocalDate = today): EngineResult =
        engine.dispatch(state, action, at, date)

    private fun validDraft(
        kind: PostKind = PostKind.IMAGE_TEXT,
        communityId: String = "c_efficiency",
        title: String = "内测发布：一条完整的测试内容",
        content: String = "这是一段超过十个字的正文内容，用来验证发布校验与列表回流。",
        tags: List<String> = listOf("内测发布", "测试"),
        videoTitle: String = "",
        bountyReward: Int = 30,
        resourcePrice: Int = 0,
        resourceCategory: String = "效率模板",
        resourcePreview: String = "预览一：这是资源的第一条公开预览要点。\n预览二：这是资源的第二条公开预览要点。",
        resourceDelivery: String = "TEST-DELIVERY-CODE-001"
    ) = PublishDraft(
        kind = kind,
        communityId = communityId,
        title = title,
        content = content,
        tags = tags,
        videoTitle = videoTitle,
        bountyReward = bountyReward,
        resourcePrice = resourcePrice,
        resourceCategory = resourceCategory,
        resourceSummary = "这是资源摘要，用于列表卡片展示。",
        resourcePreview = resourcePreview,
        resourceDelivery = resourceDelivery
    )

    private fun assertWalletSnapshot(state: AppState) {
        assertTrue("余额不能为负", state.wallet.balance >= 0)
        assertTrue("冻结额不能为负", state.wallet.frozen >= 0)
        val latest = state.ledger.first()
        assertEquals("最新账本余额应与钱包一致", state.wallet.balance, latest.balanceAfter)
        assertEquals("最新账本冻结额应与钱包一致", state.wallet.frozen, latest.frozenAfter)
    }

    // ------------------------------------------------------------------
    // 种子数据与持久化
    // ------------------------------------------------------------------

    @Test
    fun seedData_isMarkedAsTestAndInternallyConsistent() {
        assertTrue(seed.isTestData)
        assertTrue(seed.posts.all { it.isTestData && it.isSeed })
        assertTrue(seed.communities.all { it.isTestData })
        assertTrue(seed.resources.all { it.isSeed })
        assertTrue(seed.bounties.all { it.isSeed })
        assertTrue(seed.ledger.all { it.testMode })

        assertEquals(311, seed.wallet.balance)
        assertEquals(30, seed.wallet.frozen)
        assertEquals(3, seed.wallet.streak)
        assertEquals("2026-12-17", seed.wallet.lastRewardDate)
        assertWalletSnapshot(seed)
        assertEquals(341, seed.wallet.total)

        // 每笔 OPEN 悬赏的冻结额 = 发布者冻结的瓜子；当前只有我发布的 b_2001 占用冻结额。
        val openFrozen = seed.bounties.filter { it.publisherId == ME_ID && it.status == BountyStatus.OPEN }.sumOf { it.reward }
        assertEquals(seed.wallet.frozen, openFrozen)

        // 引用完整性：悬赏 / 资源帖子必须能定位到独立流程对象。
        seed.posts.filter { it.kind == PostKind.BOUNTY }.forEach { post ->
            assertNotNull("悬赏引用缺失: ${post.id}", seed.bountyByPost(post.id))
        }
        seed.posts.filter { it.kind == PostKind.RESOURCE }.forEach { post ->
            assertNotNull("资源引用缺失: ${post.id}", seed.resourceByPost(post.id))
        }
        // 种子中我的已购资源尚未评价，方便首次进入即可体验“已购评价”。
        assertNotNull(seed.purchaseFor("r_3005"))
        assertNull(seed.reviewFor("r_3005"))
        assertEquals(3, seed.unreadMessageCount())
        assertTrue(seed.isJoined("c_pad"))
        assertFalse(seed.isJoined("c_efficiency"))
    }

    @Test
    fun gsonRoundTrip_preservesStateAndEngineKeepsWorking() {
        val gson = Gson()
        val json = gson.toJson(seed)
        val restored = gson.fromJson(json, AppState::class.java)

        assertEquals(seed, restored)
        assertEquals(seed.followedUserIds, restored.followedUserIds)
        assertEquals(seed.joinedCommunityIds, restored.joinedCommunityIds)
        assertEquals(seed.posts[0].comments, restored.posts[0].comments)

        val result = run(restored, CommunityAction.ClaimDailyReward)
        assertTrue(result.ok)
        assertEquals(331, result.state.wallet.balance)
        val jsonAgain = gson.toJson(result.state)
        assertEquals(result.state, gson.fromJson(jsonAgain, AppState::class.java))
    }

    @Test
    fun resetTestData_restoresFreshSeed() {
        val changed = run(seed, CommunityAction.ClaimDailyReward).state
        val reset = run(changed, CommunityAction.ResetTestData)
        assertTrue(reset.ok)
        assertEquals(seed, reset.state)
    }

    // ------------------------------------------------------------------
    // 社群加入 / 关注 / 互动
    // ------------------------------------------------------------------

    @Test
    fun communityJoinAndLeave_updatesMembershipAndCount() {
        val before = seed.community("c_efficiency")!!.memberCount
        val joined = run(seed, CommunityAction.ToggleCommunityJoin("c_efficiency"))
        assertTrue(joined.ok)
        assertTrue(joined.state.isJoined("c_efficiency"))
        assertEquals(before + 1, joined.state.community("c_efficiency")!!.memberCount)

        val left = run(joined.state, CommunityAction.ToggleCommunityJoin("c_efficiency"))
        assertTrue(left.ok)
        assertFalse(left.state.isJoined("c_efficiency"))
        assertEquals(before, left.state.community("c_efficiency")!!.memberCount)

        assertFalse(run(seed, CommunityAction.ToggleCommunityJoin("missing")).ok)
    }

    @Test
    fun followToggle_updatesFollowSetsAndCounters() {
        assertFalse(seed.isFollowing("u_keke"))
        val followed = run(seed, CommunityAction.ToggleFollow("u_keke"))
        assertTrue(followed.ok)
        assertTrue(followed.state.isFollowing("u_keke"))
        assertEquals(seed.user("u_keke")!!.followers + 1, followed.state.user("u_keke")!!.followers)
        assertEquals(seed.currentUser().following + 1, followed.state.currentUser().following)

        val unfollowed = run(followed.state, CommunityAction.ToggleFollow("u_keke"))
        assertTrue(unfollowed.ok)
        assertFalse(unfollowed.state.isFollowing("u_keke"))
        assertEquals(seed.user("u_keke")!!.followers, unfollowed.state.user("u_keke")!!.followers)

        assertFalse(run(seed, CommunityAction.ToggleFollow(ME_ID)).ok)
        assertFalse(run(seed, CommunityAction.ToggleFollow("missing")).ok)
    }

    @Test
    fun likeFavoriteCommentAndCommentLike_updatePostCorrectly() {
        val post = seed.post("p_1001")!!
        val liked = run(seed, CommunityAction.ToggleLike(post.id))
        assertTrue(liked.ok)
        assertTrue(liked.state.post(post.id)!!.likedByMe)
        assertEquals(post.likes + 1, liked.state.post(post.id)!!.likes)
        val unliked = run(liked.state, CommunityAction.ToggleLike(post.id))
        assertEquals(post.likes, unliked.state.post(post.id)!!.likes)

        val fav = run(seed, CommunityAction.ToggleFavorite(post.id))
        assertTrue(fav.state.post(post.id)!!.favoritedByMe)
        assertEquals(post.favorites + 1, fav.state.post(post.id)!!.favorites)

        val beforeComments = seed.post("p_1003")!!.comments.size
        val added = run(seed, CommunityAction.AddComment("p_1003", "  我也遇到过，关掉省电限制后好很多。  ", "莫莫的效率桌"))
        assertTrue(added.ok)
        val comments = added.state.post("p_1003")!!.comments
        assertEquals(beforeComments + 1, comments.size)
        val mine = comments.last()
        assertEquals(ME_ID, mine.authorId)
        assertEquals("我也遇到过，关掉省电限制后好很多。", mine.content)
        assertEquals("莫莫的效率桌", mine.replyToAuthor)
        assertTrue(mine.isTestData)
        assertTrue(mine.id.startsWith("c_"))

        val tooShort = run(seed, CommunityAction.AddComment("p_1003", "好"))
        assertFalse(tooShort.ok)
        assertEquals(seed, tooShort.state)
        assertFalse(run(seed, CommunityAction.AddComment("missing", "这是一条合法评论")).ok)
        assertFalse(run(seed, CommunityAction.AddComment("p_1003", "字".repeat(301))).ok)

        val commentId = "c_1003_1"
        val likedComment = run(seed, CommunityAction.ToggleCommentLike("p_1003", commentId))
        assertTrue(likedComment.ok)
        val updated = likedComment.state.post("p_1003")!!.comments.first { it.id == commentId }
        assertTrue(updated.likedByMe)
        assertEquals(seed.post("p_1003")!!.comments.first { it.id == commentId }.likes + 1, updated.likes)
    }

    // ------------------------------------------------------------------
    // 统一发布
    // ------------------------------------------------------------------

    @Test
    fun publishImageTextWithTestVideo_autoJoinsCommunityAndReturnsDetailTarget() {
        val before = seed.community("c_efficiency")!!.memberCount
        val result = run(
            seed,
            CommunityAction.Publish(
                validDraft(
                    kind = PostKind.IMAGE_TEXT,
                    communityId = "c_efficiency",
                    videoTitle = "内测视频：横屏三窗口实测",
                    tags = listOf("#内测发布", " 测试 ", "内测发布", "", "标签三", "标签四")
                )
            )
        )
        assertTrue(result.message, result.ok)
        val state = result.state
        assertTrue(state.isJoined("c_efficiency"))
        assertEquals(before + 1, state.community("c_efficiency")!!.memberCount)

        val post = state.posts.first()
        assertEquals(PostKind.IMAGE_TEXT, post.kind)
        assertEquals("c_efficiency", post.communityId)
        assertEquals(ME_ID, post.authorId)
        assertEquals(now, post.createdAt)
        assertFalse(post.isSeed)
        assertTrue(post.isTestData)
        assertEquals(listOf("内测发布", "测试", "标签三", "标签四"), post.tags)
        assertEquals(1, post.media.size)
        assertNotNull(post.video)
        assertTrue(post.video!!.isTestPlaceholder)
        assertEquals("内测视频：横屏三窗口实测", post.video!!.title)
        assertEquals("02:18", post.video!!.duration)
        assertEquals(DetailTarget(TargetType.POST, post.id), result.detail)
        assertTrue(post.id.startsWith("p_"))
        // 发布不改变瓜子余额。
        assertEquals(seed.wallet, state.wallet)
        assertEquals(seed.ledger, state.ledger)
    }

    @Test
    fun publishQuestion_hasNoVideoEvenIfProvided() {
        val result = run(
            seed,
            CommunityAction.Publish(
                validDraft(kind = PostKind.QUESTION, communityId = "c_pad", videoTitle = "不应该出现的视频")
            )
        )
        assertTrue(result.ok)
        val post = result.state.posts.first()
        assertEquals(PostKind.QUESTION, post.kind)
        assertNull(post.video)
        assertTrue(post.media.isEmpty())
        assertEquals(DetailTarget(TargetType.POST, post.id), result.detail)
    }

    @Test
    fun publishValidation_failuresDoNotMutateStateOrSpendSeeds() {
        val badTitle = run(seed, CommunityAction.Publish(validDraft(title = "太短")))
        assertFalse(badTitle.ok)
        assertEquals(seed, badTitle.state)

        val badContent = run(seed, CommunityAction.Publish(validDraft(content = "太短了")))
        assertFalse(badContent.ok)
        assertEquals(seed, badContent.state)

        val noCommunity = run(seed, CommunityAction.Publish(validDraft(communityId = "")))
        assertFalse(noCommunity.ok)
        assertEquals(seed, noCommunity.state)
        assertFalse(noCommunity.state.isJoined("c_efficiency"))

        val tooManyTags = run(seed, CommunityAction.Publish(validDraft(tags = listOf("a", "b", "c", "d", "e"))))
        assertFalse(tooManyTags.ok)
        assertEquals(seed, tooManyTags.state)

        // 悬赏校验失败不能冻结瓜子，也不能创建悬赏帖。
        val rewardTooLow = run(seed, CommunityAction.Publish(validDraft(kind = PostKind.BOUNTY, bountyReward = 5)))
        assertFalse(rewardTooLow.ok)
        assertEquals(seed, rewardTooLow.state)

        val insufficient = run(seed, CommunityAction.Publish(validDraft(kind = PostKind.BOUNTY, bountyReward = 9999)))
        assertFalse(insufficient.ok)
        assertEquals(seed, insufficient.state)
        assertEquals(seed.wallet, insufficient.state.wallet)
    }

    @Test
    fun publishResource_validatesPreviewDeliveryPriceAndCategory() {
        assertFalse(run(seed, CommunityAction.Publish(validDraft(kind = PostKind.RESOURCE, resourcePreview = "太短"))).ok)
        assertFalse(run(seed, CommunityAction.Publish(validDraft(kind = PostKind.RESOURCE, resourceDelivery = " "))).ok)
        assertFalse(run(seed, CommunityAction.Publish(validDraft(kind = PostKind.RESOURCE, resourcePrice = -1))).ok)
        assertFalse(run(seed, CommunityAction.Publish(validDraft(kind = PostKind.RESOURCE, resourcePrice = 1000))).ok)
        assertFalse(run(seed, CommunityAction.Publish(validDraft(kind = PostKind.RESOURCE, resourceCategory = "不存在"))).ok)

        val result = run(
            seed,
            CommunityAction.Publish(
                validDraft(
                    kind = PostKind.RESOURCE,
                    communityId = "c_efficiency",
                    title = "内测原创资源：一套可预览的横屏模板",
                    resourcePrice = 25,
                    resourceCategory = "效率模板"
                )
            )
        )
        assertTrue(result.message, result.ok)
        val resource = result.state.resources.first()
        assertFalse(resource.isSeed)
        assertEquals(ME_ID, resource.authorId)
        assertEquals(25, resource.price)
        assertEquals(0, resource.salesCount)
        assertEquals(0, resource.ratingCount)
        assertTrue(resource.previewHighlights.size >= 2)
        assertTrue(resource.deliveryContent.contains("TEST-DELIVERY-CODE-001"))
        assertEquals(2, resource.previewHighlights.size)
        assertEquals(DetailTarget(TargetType.RESOURCE, resource.id), result.detail)
        assertEquals(resource.id, result.state.posts.first().refId)
        // 发布资源本身不扣瓜子。
        assertEquals(seed.wallet, result.state.wallet)
    }

    // ------------------------------------------------------------------
    // 独立吃瓜悬赏：冻结 / 投稿 / 采纳 / 退回 / 撤回退回
    // ------------------------------------------------------------------

    @Test
    fun publishBounty_freezesSeedsAndAutoJoinsGossipCommunity() {
        // 先退出吃瓜情报局，验证发布悬赏时会自动加入。
        val leftGossip = run(seed, CommunityAction.ToggleCommunityJoin("c_gossip")).state
        assertFalse(leftGossip.isJoined("c_gossip"))
        val result = run(
            leftGossip,
            CommunityAction.Publish(validDraft(kind = PostKind.BOUNTY, communityId = "c_efficiency", bountyReward = 45))
        )
        assertTrue(result.message, result.ok)
        val state = result.state
        assertTrue(state.isJoined("c_gossip"))
        assertEquals(seed.wallet.balance - 45, state.wallet.balance)
        assertEquals(seed.wallet.frozen + 45, state.wallet.frozen)

        val bounty = state.bounties.first()
        assertEquals("c_gossip", bounty.communityId)
        assertEquals(BountyStatus.OPEN, bounty.status)
        assertEquals(45, bounty.reward)
        assertEquals(ME_ID, bounty.publisherId)
        assertFalse(bounty.isSeed)
        assertEquals(DetailTarget(TargetType.BOUNTY, bounty.id), result.detail)

        val top = state.ledger.first()
        assertEquals(LedgerType.BOUNTY_FREEZE, top.type)
        assertEquals(-45, top.amount)
        assertEquals(45, top.frozenDelta)
        assertEquals(state.wallet.balance, top.balanceAfter)
        assertEquals(state.wallet.frozen, top.frozenAfter)
        assertWalletSnapshot(state)

        // 冻结额等于我所有 OPEN 悬赏的奖励之和。
        val openSum = state.bounties.filter { it.publisherId == ME_ID && it.status == BountyStatus.OPEN }.sumOf { it.reward }
        assertEquals(state.wallet.frozen, openSum)
    }

    @Test
    fun bountySubmission_rulesAndResubmissionAfterReturn() {
        // 不能给自己的悬赏投稿。
        val own = run(
            seed,
            CommunityAction.SubmitBounty("b_2001", "这是一段足够长度的投稿内容，用来测试规则。", "公开来源说明")
        )
        assertFalse(own.ok)
        assertEquals(seed, own.state)

        // 可以向其他人的悬赏投稿。
        val submitted = run(
            seed,
            CommunityAction.SubmitBounty("b_2002", "我补充一条可核实的公开动向，并附上来源说明。", "官网公告与更新日志（测试证据）")
        )
        assertTrue(submitted.message, submitted.ok)
        val bounty = submitted.state.bounty("b_2002")!!
        val mine = bounty.submissions.last()
        assertEquals(ME_ID, mine.authorId)
        assertEquals(SubmissionStatus.SUBMITTED, mine.status)
        assertFalse(mine.isSeed)
        assertEquals(DetailTarget(TargetType.BOUNTY, "b_2002"), submitted.detail)
        assertWalletSnapshot(submitted.state)
        // 投稿不冻扣投稿人瓜子。
        assertEquals(seed.wallet, submitted.state.wallet)

        // 同一悬赏不能重复保留两份待处理投稿。
        val duplicate = run(
            submitted.state,
            CommunityAction.SubmitBounty("b_2002", "我再提交一份重复的待处理投稿内容。", "另一份证据")
        )
        assertFalse(duplicate.ok)
        assertEquals(submitted.state, duplicate.state)

        // 内容与证据校验。
        assertFalse(run(seed, CommunityAction.SubmitBounty("b_2002", "太短", "证据")).ok)
        assertFalse(run(seed, CommunityAction.SubmitBounty("b_2002", "这是一段足够长度的投稿内容。", "")).ok)

        // 已结束 / 已撤回悬赏不可投稿。
        assertFalse(run(seed, CommunityAction.SubmitBounty("b_2003", "这是一段足够长度的投稿内容。", "来源")).ok)
        assertFalse(run(seed, CommunityAction.SubmitBounty("b_2004", "这是一段足够长度的投稿内容。", "来源")).ok)
        assertFalse(run(seed, CommunityAction.SubmitBounty("missing", "这是一段足够长度的投稿内容。", "来源")).ok)

        // 发布者退回后，同一用户可重新投稿；退回不影响冻结额与悬赏状态。
        val returned = run(seed, CommunityAction.ReturnSubmission("b_2001", "s_2001_1"))
        assertTrue(returned.ok)
        val returnedBounty = returned.state.bounty("b_2001")!!
        assertEquals(SubmissionStatus.RETURNED, returnedBounty.submissions.first { it.id == "s_2001_1" }.status)
        assertEquals(BountyStatus.OPEN, returnedBounty.status)
        assertEquals(seed.wallet, returned.state.wallet)
        assertWalletSnapshot(returned.state)
        // 已被退回的投稿不能再次采纳或再次退回。
        assertFalse(run(returned.state, CommunityAction.AdoptSubmission("b_2001", "s_2001_1")).ok)
        assertFalse(run(returned.state, CommunityAction.ReturnSubmission("b_2001", "s_2001_1")).ok)
        // 非发布者不能采纳或退回。
        assertFalse(run(seed, CommunityAction.AdoptSubmission("b_2002", "s_2002_1")).ok)
        assertFalse(run(seed, CommunityAction.ReturnSubmission("b_2002", "s_2002_1")).ok)
    }

    @Test
    fun adoptSubmission_settlesFrozenSeedsAndClosesOtherSubmissions() {
        val result = run(seed, CommunityAction.AdoptSubmission("b_2001", "s_2001_1"))
        assertTrue(result.message, result.ok)
        val state = result.state
        val bounty = state.bounty("b_2001")!!
        assertEquals(BountyStatus.ADOPTED, bounty.status)
        assertEquals("s_2001_1", bounty.adoptedSubmissionId)
        assertEquals(SubmissionStatus.ADOPTED, bounty.submissions.first { it.id == "s_2001_1" }.status)
        assertEquals(SubmissionStatus.NOT_SELECTED, bounty.submissions.first { it.id == "s_2001_2" }.status)

        // 采纳时可用余额不变，只解冻并结算给投稿人。
        assertEquals(seed.wallet.balance, state.wallet.balance)
        assertEquals(seed.wallet.frozen - 30, state.wallet.frozen)
        assertEquals(0, state.wallet.frozen)
        assertWalletSnapshot(state)

        val top = state.ledger.first()
        assertEquals(LedgerType.BOUNTY_ADOPT, top.type)
        assertEquals(0, top.amount)
        assertEquals(-30, top.frozenDelta)
        assertEquals(state.wallet.frozen, top.frozenAfter)
        assertTrue(top.testMode)

        // 已采纳悬赏不可再次采纳、退回、撤回或投稿。
        assertFalse(run(state, CommunityAction.AdoptSubmission("b_2001", "s_2001_2")).ok)
        assertFalse(run(state, CommunityAction.ReturnSubmission("b_2001", "s_2001_2")).ok)
        assertFalse(run(state, CommunityAction.WithdrawBounty("b_2001")).ok)
        assertFalse(run(state, CommunityAction.SubmitBounty("b_2001", "这是一段足够长度的投稿内容。", "来源")).ok)
        // 未采纳的投稿不能再被采纳。
        assertFalse(run(state, CommunityAction.AdoptSubmission("b_2001", "s_2001_2")).ok)

        // 退回一份投稿后，仍可采纳另一份待处理投稿。
        val returned = run(seed, CommunityAction.ReturnSubmission("b_2001", "s_2001_1")).state
        val adoptedOther = run(returned, CommunityAction.AdoptSubmission("b_2001", "s_2001_2"))
        assertTrue(adoptedOther.ok)
        assertEquals("s_2001_2", adoptedOther.state.bounty("b_2001")!!.adoptedSubmissionId)
        assertEquals(SubmissionStatus.RETURNED, adoptedOther.state.bounty("b_2001")!!.submissions.first { it.id == "s_2001_1" }.status)
        assertEquals(0, adoptedOther.state.wallet.frozen)
        assertWalletSnapshot(adoptedOther.state)
    }

    @Test
    fun withdrawBounty_refundsFrozenSeedsAndCancelsPendingSubmissions() {
        val result = run(seed, CommunityAction.WithdrawBounty("b_2001"))
        assertTrue(result.message, result.ok)
        val state = result.state
        val bounty = state.bounty("b_2001")!!
        assertEquals(BountyStatus.WITHDRAWN, bounty.status)
        assertEquals(now, bounty.withdrawnAt)
        assertTrue(bounty.submissions.all { it.status == SubmissionStatus.NOT_SELECTED })

        assertEquals(seed.wallet.balance + 30, state.wallet.balance)
        assertEquals(seed.wallet.frozen - 30, state.wallet.frozen)
        assertEquals(0, state.wallet.frozen)
        assertWalletSnapshot(state)
        val top = state.ledger.first()
        assertEquals(LedgerType.BOUNTY_REFUND, top.type)
        assertEquals(30, top.amount)
        assertEquals(-30, top.frozenDelta)
        assertTrue(top.testMode)

        assertFalse(run(state, CommunityAction.WithdrawBounty("b_2001")).ok)
        assertFalse(run(state, CommunityAction.AdoptSubmission("b_2001", "s_2001_1")).ok)
        assertFalse(run(seed, CommunityAction.WithdrawBounty("b_2002")).ok) // 非发布者
    }

    @Test
    fun publishThenWithdrawBounty_returnsToOriginalBalance() {
        val published = run(
            seed,
            CommunityAction.Publish(validDraft(kind = PostKind.BOUNTY, title = "内测悬赏：验证撤回后的冻结退回", bountyReward = 40))
        )
        assertTrue(published.ok)
        val bountyId = published.state.bounties.first().id
        assertEquals(seed.wallet.balance - 40, published.state.wallet.balance)
        assertEquals(seed.wallet.frozen + 40, published.state.wallet.frozen)

        val withdrawn = run(published.state, CommunityAction.WithdrawBounty(bountyId))
        assertTrue(withdrawn.ok)
        assertEquals(seed.wallet.balance, withdrawn.state.wallet.balance)
        assertEquals(seed.wallet.frozen, withdrawn.state.wallet.frozen)
        assertEquals(BountyStatus.WITHDRAWN, withdrawn.state.bounty(bountyId)!!.status)
        assertEquals(LedgerType.BOUNTY_REFUND, withdrawn.state.ledger.first().type)
        assertWalletSnapshot(withdrawn.state)
    }

    // ------------------------------------------------------------------
    // 瓜子：每日奖励 / 测试充值 / 账本
    // ------------------------------------------------------------------

    @Test
    fun dailyReward_oncePerDayWithStreakAndLedger() {
        val first = run(seed, CommunityAction.ClaimDailyReward)
        assertTrue(first.message, first.ok)
        assertEquals(seed.wallet.balance + DAILY_REWARD, first.state.wallet.balance)
        assertEquals(seed.wallet.frozen, first.state.wallet.frozen)
        assertEquals(4, first.state.wallet.streak)
        assertEquals("2026-12-18", first.state.wallet.lastRewardDate)
        val ledger = first.state.ledger.first()
        assertEquals(LedgerType.ACTIVITY_REWARD, ledger.type)
        assertEquals(DAILY_REWARD, ledger.amount)
        assertEquals(0, ledger.frozenDelta)
        assertEquals(first.state.wallet.balance, ledger.balanceAfter)
        assertWalletSnapshot(first.state)
        assertEquals(MessageType.WALLET, first.state.messages.first().type)
        assertFalse(first.state.messages.first().read)

        // 当日第二次领取失败且状态不变。
        val second = run(first.state, CommunityAction.ClaimDailyReward, at = now + 3_600_000L)
        assertFalse(second.ok)
        assertEquals(first.state, second.state)

        // 次日可再次领取，连续天数 +1。
        val tomorrow = today.plusDays(1)
        val nextDay = run(first.state, CommunityAction.ClaimDailyReward, at = now + 86_400_000L, date = tomorrow)
        assertTrue(nextDay.ok)
        assertEquals(5, nextDay.state.wallet.streak)
        assertEquals(first.state.wallet.balance + DAILY_REWARD, nextDay.state.wallet.balance)
        assertEquals(tomorrow.toString(), nextDay.state.wallet.lastRewardDate)

        // 断签后连续天数从 1 重新开始。
        val afterGap = run(nextDay.state, CommunityAction.ClaimDailyReward, at = now + 3 * 86_400_000L, date = today.plusDays(3))
        assertTrue(afterGap.ok)
        assertEquals(1, afterGap.state.wallet.streak)
        assertEquals(nextDay.state.wallet.balance + DAILY_REWARD, afterGap.state.wallet.balance)
        assertWalletSnapshot(afterGap.state)
    }

    @Test
    fun testRecharge_addsSeedsWithTestOrderAndLedger() {
        val result = run(seed, CommunityAction.TestRecharge("pack_30"))
        assertTrue(result.message, result.ok)
        val state = result.state
        assertEquals(seed.wallet.balance + 300, state.wallet.balance)
        assertEquals(seed.wallet.frozen, state.wallet.frozen)
        val top = state.ledger.first()
        assertEquals(LedgerType.RECHARGE, top.type)
        assertEquals(300, top.amount)
        assertNotNull(top.orderNo)
        assertTrue(top.orderNo!!.startsWith("TEST-RCH-"))
        assertTrue(top.testMode)
        assertTrue(top.note.contains("未发生真实扣款"))
        assertWalletSnapshot(state)
        assertFalse(state.messages.first().read)
        assertEquals(MessageType.WALLET, state.messages.first().type)

        val bad = run(seed, CommunityAction.TestRecharge("pack_missing"))
        assertFalse(bad.ok)
        assertEquals(seed, bad.state)

        // 档位与测试标识检查。
        assertEquals(4, WalletCatalog.rechargePackages.size)
        assertTrue(WalletCatalog.rechargePackages.all { it.seeds == it.priceYuan * 10 && it.seeds > 0 })
        assertFalse(PaymentReadiness.REAL_PAYMENT_ENABLED)
        assertTrue(PaymentReadiness.missingMerchantParams.isNotEmpty())
    }

    // ------------------------------------------------------------------
    // 原创资源：预览 / 测试支付 / 交付 / 已购评价
    // ------------------------------------------------------------------

    @Test
    fun resourcePurchase_deliversAndAllowsSingleReview() {
        val resource = seed.resource("r_3001")!!
        assertEquals(39, resource.price)
        assertTrue(resource.previewHighlights.isNotEmpty())
        assertTrue(resource.deliveryContent.isNotBlank())

        // 未购买不能评价。
        val reviewTooEarly = run(seed, CommunityAction.SubmitReview("r_3001", 5, "还没买就评价"))
        assertFalse(reviewTooEarly.ok)
        assertEquals(seed, reviewTooEarly.state)

        // 测试支付：扣瓜子、写账本、生成测试订单与交付凭证、销量 +1。
        val bought = run(seed, CommunityAction.PurchaseResource("r_3001"))
        assertTrue(bought.message, bought.ok)
        val state = bought.state
        assertEquals(seed.wallet.balance - 39, state.wallet.balance)
        assertEquals(seed.wallet.frozen, state.wallet.frozen)
        val purchase = state.purchaseFor("r_3001")!!
        assertEquals(39, purchase.pricePaid)
        assertTrue(purchase.testMode)
        assertTrue(purchase.orderNo.startsWith("TEST-ORD-"))
        assertTrue(purchase.deliveryToken.startsWith("TEST-DL-"))
        assertEquals(now, purchase.purchasedAt)
        assertEquals(ME_ID, purchase.buyerId)
        assertEquals(DetailTarget(TargetType.RESOURCE, "r_3001"), bought.detail)

        val top = state.ledger.first()
        assertEquals(LedgerType.RESOURCE_BUY, top.type)
        assertEquals(-39, top.amount)
        assertEquals(purchase.orderNo, top.orderNo)
        assertTrue(top.testMode)
        assertEquals(state.wallet.balance, top.balanceAfter)
        assertWalletSnapshot(state)
        assertEquals(seed.resource("r_3001")!!.salesCount + 1, state.resource("r_3001")!!.salesCount)
        assertEquals(MessageType.RESOURCE, state.messages.first().type)
        assertEquals("r_3001", state.messages.first().targetId)

        // 重复购买被拒绝，不重复扣款。
        val again = run(state, CommunityAction.PurchaseResource("r_3001"))
        assertFalse(again.ok)
        assertEquals(state, again.state)

        // 已购评价：评分与文字校验、更新聚合评分、限评一次。
        assertFalse(run(state, CommunityAction.SubmitReview("r_3001", 0, "评分越界")).ok)
        assertFalse(run(state, CommunityAction.SubmitReview("r_3001", 6, "评分越界")).ok)
        assertFalse(run(state, CommunityAction.SubmitReview("r_3001", 5, " ")).ok)

        val reviewed = run(state, CommunityAction.SubmitReview("r_3001", 5, "  模板很实用，横屏分栏逻辑清晰。  "))
        assertTrue(reviewed.message, reviewed.ok)
        val reviewedState = reviewed.state
        val myReview = reviewedState.reviewFor("r_3001")!!
        assertEquals(5, myReview.rating)
        assertEquals("模板很实用，横屏分栏逻辑清晰。", myReview.content)
        assertEquals(ME_ID, myReview.userId)
        assertFalse(myReview.isSeed)
        assertTrue(myReview.id.startsWith("rev_"))
        val updatedResource = reviewedState.resource("r_3001")!!
        assertEquals(resource.ratingSum + 5, updatedResource.ratingSum)
        assertEquals(resource.ratingCount + 1, updatedResource.ratingCount)
        // 评价不改变余额。
        assertEquals(state.wallet, reviewedState.wallet)
        assertEquals(state.ledger, reviewedState.ledger)

        val duplicateReview = run(reviewedState, CommunityAction.SubmitReview("r_3001", 4, "再评一次"))
        assertFalse(duplicateReview.ok)
        assertEquals(reviewedState, duplicateReview.state)
    }

    @Test
    fun freeResource_canBeClaimedWithoutBalanceChangeAndReviewed() {
        val result = run(seed, CommunityAction.PurchaseResource("r_3003"))
        assertTrue(result.message, result.ok)
        val state = result.state
        assertEquals(0, state.resource("r_3003")!!.price)
        assertEquals(seed.wallet, state.wallet)
        val purchase = state.purchaseFor("r_3003")!!
        assertEquals(0, purchase.pricePaid)
        assertTrue(purchase.testMode)
        val top = state.ledger.first()
        assertEquals(LedgerType.RESOURCE_BUY, top.type)
        assertEquals(0, top.amount)
        assertTrue(top.orderNo!!.startsWith("TEST-ORD-"))
        assertWalletSnapshot(state)

        val reviewed = run(state, CommunityAction.SubmitReview("r_3003", 4, "免费版结构很清楚，适合复习。"))
        assertTrue(reviewed.ok)
        assertEquals(4, reviewed.state.reviewFor("r_3003")!!.rating)
    }

    @Test
    fun purchasedSeedResource_allowsReviewImmediately() {
        val result = run(seed, CommunityAction.SubmitReview("r_3005", 5, "周计划页面很清爽，已经用起来了。"))
        assertTrue(result.ok)
        assertEquals(5, result.state.reviewFor("r_3005")!!.rating)
        assertEquals(seed.resource("r_3005")!!.ratingCount + 1, result.state.resource("r_3005")!!.ratingCount)
    }

    @Test
    fun resourcePurchase_insufficientBalanceAndOwnResourceAreRejected() {
        val poor = seed.copy(wallet = seed.wallet.copy(balance = 10))
        val failed = run(poor, CommunityAction.PurchaseResource("r_3004"))
        assertFalse(failed.ok)
        assertTrue(failed.message.contains("可用瓜子不足"))
        assertEquals(poor, failed.state)
        assertNull(failed.state.purchaseFor("r_3004"))

        // 发布自己的资源后不能也不需购买自己的资源。
        val published = run(
            seed,
            CommunityAction.Publish(validDraft(kind = PostKind.RESOURCE, title = "内测原创资源：自己的资源不能自购", resourcePrice = 5))
        )
        assertTrue(published.ok)
        val ownId = published.state.resources.first().id
        val buyOwn = run(published.state, CommunityAction.PurchaseResource(ownId))
        assertFalse(buyOwn.ok)
        assertEquals(published.state, buyOwn.state)
    }

    // ------------------------------------------------------------------
    // 消息
    // ------------------------------------------------------------------

    @Test
    fun messages_markReadAndMarkAllRead() {
        val first = run(seed, CommunityAction.MarkMessageRead("m_1003"))
        assertTrue(first.ok)
        assertEquals(2, first.state.unreadMessageCount())
        assertEquals(DetailTarget(TargetType.BOUNTY, "b_2001"), first.detail)
        // 重复已读保持幂等，并仍返回关联目标。
        val again = run(first.state, CommunityAction.MarkMessageRead("m_1003"))
        assertTrue(again.ok)
        assertEquals(first.state, again.state)
        assertEquals(DetailTarget(TargetType.BOUNTY, "b_2001"), again.detail)

        val all = run(first.state, CommunityAction.MarkAllMessagesRead)
        assertTrue(all.ok)
        assertEquals(0, all.state.unreadMessageCount())
        assertTrue(all.state.messages.all { it.read })

        val noneLeft = run(all.state, CommunityAction.MarkAllMessagesRead)
        assertTrue(noneLeft.ok)
        assertEquals(all.state, noneLeft.state)

        assertFalse(run(seed, CommunityAction.MarkMessageRead("missing")).ok)
    }

    // ------------------------------------------------------------------
    // 预留结构边界
    // ------------------------------------------------------------------

    @Test
    fun caseStructures_areReservedOnlyAndJuryAiAreDisabled() {
        assertFalse(CaseStructureReservation.OPERATIONAL)
        val template = CaseStructureReservation.template(now)
        assertTrue(template.structureOnly)
        assertEquals(CaseStage.RESERVED, template.stage)
        assertFalse(template.jury.enabled)
        assertTrue(template.jury.assignedJurorIds.isEmpty())
        assertFalse(template.aiReview.enabled)
        assertNull(template.aiReview.modelId)
        assertNull(template.aiReview.verdict)
        assertEquals(0, template.evidence.size)
        assertTrue(template.parties.isEmpty())

        // 案件结构不进入 AppState，也没有任何 Action 可以创建或流转案件。
        val actionNames = CommunityAction::class.java.declaredClasses.map { it.simpleName }
        assertFalse(actionNames.any { it.contains("Case") || it.contains("Jury") || it.contains("Ai") })
    }
}

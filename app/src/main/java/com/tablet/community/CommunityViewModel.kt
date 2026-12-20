package com.tablet.community

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.tablet.community.core.AppDestination
import com.tablet.community.core.Comment
import com.tablet.community.core.AppState
import com.tablet.community.core.CommunityAction
import com.tablet.community.core.CommunityEngine
import com.tablet.community.core.DetailTarget
import com.tablet.community.core.DiscoverTab
import com.tablet.community.core.EngineResult
import com.tablet.community.core.HomeTab
import com.tablet.community.core.PostKind
import com.tablet.community.core.PublishDraft
import com.tablet.community.core.SeedData
import com.tablet.community.core.TargetType
import com.tablet.community.core.UserProfile
import com.tablet.community.data.ApiException
import com.tablet.community.data.CommunityStore
import com.tablet.community.data.OnlineApi
import com.tablet.community.data.PushHelper
import com.tablet.community.data.RemoteNotification
import com.tablet.community.data.Session
import com.tablet.community.data.SessionStore
import com.tablet.community.core.ME_ID
import java.time.Clock
import java.time.LocalDate

/**
 * 单 Activity 的状态持有者：
 * - 持久化状态只经 [CommunityEngine] 纯函数变更，并立即写入 SharedPreferences。
 * - 导航、搜索词与详情选择属于会话级 UI 状态，不写入持久化数据。
 */
class CommunityViewModel(application: Application) : AndroidViewModel(application) {

    private val store = CommunityStore(application)
    private val engine = CommunityEngine()
    private val clock: Clock = Clock.systemDefaultZone()
    private val sessionStore = SessionStore(application)
    private val savedSession: Session? = sessionStore.load()

    /** 登录会话（null 表示未登录）。 */
    var currentSession: Session? by mutableStateOf(savedSession)
        private set

    var needLogin: Boolean by mutableStateOf(savedSession == null)
        private set

    var authBusy: Boolean by mutableStateOf(false)
        private set

    var authError: String? by mutableStateOf(null)
        private set

    init {
        savedSession?.let { ME_ID = it.userId }
    }

    var state: AppState by mutableStateOf(loadInitialState())
        private set

    private val syncLock = Any()
    private var syncRunning = false

    init {
        if (savedSession != null) {
            refreshFromServer()
            primePush(savedSession)
            startPolling()
        }
    }

    /** 首次登录时把已有通知记为已读基线，只推送之后新产生的消息。 */
    private fun primePush(session: Session) {
        OnlineApi.background({
            try {
                val items = OnlineApi.fetchNotifications(session.token)
                PushHelper.setLastSeenId(getApplication(), items.maxOfOrNull { it.id } ?: 0L)
            } catch (_: Exception) {
            }
        })
    }

    /** 拉取未读通知：新消息弹出系统通知栏提醒。 */
    private fun pollPush(session: Session) {
        val ctx = getApplication<Application>()
        try {
            val items = OnlineApi.fetchNotifications(session.token)
            val maxId = items.maxOfOrNull { it.id } ?: 0L
            val last = PushHelper.lastSeenId(ctx)
            if (last < 0L) {
                PushHelper.setLastSeenId(ctx, maxId)
                return
            }
            val fresh = items.filter { it.id > last && !it.read }.sortedBy { it.id }
            if (fresh.isNotEmpty()) {
                OnlineApi.postMain {
                    if (currentSession?.token == session.token) {
                        fresh.take(3).forEach { PushHelper.show(ctx, it) }
                    }
                }
                PushHelper.setLastSeenId(ctx, fresh.maxOf { it.id })
            } else if (maxId > last) {
                PushHelper.setLastSeenId(ctx, maxId)
            }
        } catch (_: Exception) {
        }
    }

    private fun refreshFromServer() {
        val session = currentSession ?: return
        OnlineApi.background({
            try {
                val remote = OnlineApi.fetchState(session.token)
                if (remote != null) {
                    OnlineApi.postMain {
                        if (currentSession?.token == session.token) {
                            state = remote
                            store.save(remote)
                        }
                    }
                }
            } catch (_: Exception) {
            }
        })
    }

    private fun startPolling() {
        Thread {
            while (true) {
                try {
                    Thread.sleep(8000)
                    val session = currentSession ?: continue
                    val busy = synchronized(syncLock) { syncRunning }
                    if (busy) continue
                    val remote = OnlineApi.fetchState(session.token)
                    if (remote != null) {
                        OnlineApi.postMain {
                            val stillBusy = synchronized(syncLock) { syncRunning }
                            if (currentSession?.token == session.token && !stillBusy) {
                                state = remote
                                store.save(remote)
                            }
                        }
                    }
                    pollPush(session)
                } catch (_: Exception) {
                }
            }
        }.apply { isDaemon = true; name = "guatiao-poll" }.start()
    }

    /** 每次本地状态变更后延迟上传到服务器（合并并发请求）。 */
    private fun schedulePush() {
        val session = currentSession ?: return
        val snapshot = state
        OnlineApi.background({
            try {
                Thread.sleep(700)
                synchronized(syncLock) {
                    if (syncRunning) return@background
                    syncRunning = true
                }
                try {
                    val merged = OnlineApi.pushState(session.token, snapshot)
                    if (merged != null) store.save(merged)
                } finally {
                    synchronized(syncLock) { syncRunning = false }
                }
            } catch (_: Exception) {
                synchronized(syncLock) { syncRunning = false }
            }
        })
    }

    // ------------------------------------------------------------------
    // 账号：邀请码注册 / 账号密码登录
    // ------------------------------------------------------------------

    fun register(inviteCode: String, username: String, password: String, displayName: String) {
        if (authBusy) return
        authBusy = true
        authError = null
        OnlineApi.background({
            try {
                val session = OnlineApi.register(inviteCode, username, password, displayName)
                val profile = UserProfile(
                    id = session.userId,
                    name = session.displayName,
                    handle = "@${session.username}",
                    bio = "瓜条社区用户",
                    badge = "社区成员",
                    followers = 0,
                    following = 0,
                    palette = (session.userId.hashCode() and 0x7FFFFFFF) % 8,
                    isTestData = false
                )
                val local = state
                val seeded = local.copy(
                    users = local.users.filter { it.id != session.userId } + profile,
                    joinedCommunityIds = local.communities.map { it.id }.toSet()
                )
                val remote = OnlineApi.fetchState(session.token)
                val chosen = when {
                    remote != null -> remote
                    else -> OnlineApi.pushState(session.token, seeded) ?: seeded
                }
                OnlineApi.postMain { finishLogin(session, chosen) }
            } catch (e: ApiException) {
                OnlineApi.postMain { authBusy = false; authError = e.message }
            } catch (e: Exception) {
                OnlineApi.postMain { authBusy = false; authError = "注册失败，请稍后再试" }
            }
        })
    }

    fun login(username: String, password: String) {
        if (authBusy) return
        authBusy = true
        authError = null
        OnlineApi.background({
            try {
                val session = OnlineApi.login(username, password)
                val remote = OnlineApi.fetchState(session.token)
                val profile = UserProfile(
                    id = session.userId,
                    name = session.displayName,
                    handle = "@${session.username}",
                    bio = "瓜条社区用户",
                    badge = "社区成员",
                    followers = 0,
                    following = 0,
                    palette = (session.userId.hashCode() and 0x7FFFFFFF) % 8,
                    isTestData = false
                )
                val local = state
                val chosen = remote ?: OnlineApi.pushState(
                    session.token,
                    local.copy(
                        users = local.users.filter { it.id != session.userId } + profile,
                        joinedCommunityIds = local.communities.map { it.id }.toSet()
                    )
                ) ?: local
                OnlineApi.postMain { finishLogin(session, chosen) }
            } catch (e: ApiException) {
                OnlineApi.postMain { authBusy = false; authError = e.message }
            } catch (e: Exception) {
                OnlineApi.postMain { authBusy = false; authError = "登录失败，请稍后再试" }
            }
        })
    }

    private fun finishLogin(session: Session, remote: AppState) {
        ME_ID = session.userId
        sessionStore.save(session)
        currentSession = session
        state = remote
        store.save(remote)
        authBusy = false
        authError = null
        needLogin = false
        destination = AppDestination.HOME
        homeTab = HomeTab.DISCOVER
        discoverTab = DiscoverTab.RECOMMEND
        selectedDetail = null
        openedCommunityId = null
        channelCommunityId = null
        primePush(session)
        startPolling()
    }

    fun logout() {
        sessionStore.clear()
        currentSession = null
        ME_ID = "u_me"
        needLogin = true
        authError = null
        destination = AppDestination.HOME
        selectedDetail = null
    }

    fun clearAuthError() {
        authError = null
    }

    var destination: AppDestination by mutableStateOf(AppDestination.HOME)
        private set

    var homeTab: HomeTab by mutableStateOf(HomeTab.DISCOVER)
        private set

    var discoverTab: DiscoverTab by mutableStateOf(DiscoverTab.RECOMMEND)
        private set

    var selectedDetail: DetailTarget? by mutableStateOf(null)
        private set

    var searchQuery: String by mutableStateOf("")
        private set

    var publishDraft: PublishDraft by mutableStateOf(defaultDraft())
        private set

    var toastMessage: String? by mutableStateOf(null)
        private set

    var toastNonce: Int by mutableIntStateOf(0)
        private set

    private fun loadInitialState(): AppState {
        val loaded = store.load()
        if (loaded != null) return loaded
        val fresh = SeedData.seed(clock.millis(), LocalDate.now(clock))
        store.save(fresh)
        return fresh
    }

    private fun defaultDraft(kind: PostKind = PostKind.IMAGE_TEXT): PublishDraft {
        val preferredCommunity = if (kind == PostKind.BOUNTY) {
            "c_gossip"
        } else {
            state.communities.firstOrNull { it.id in state.joinedCommunityIds }?.id ?: "c_resource"
        }
        return PublishDraft(
            kind = kind,
            communityId = preferredCommunity,
            title = "",
            content = "",
            tags = emptyList(),
            videoTitle = "",
            videoDuration = "02:18",
            coverPalette = 0,
            coverLabel = "本机测试配图",
            bountyReward = 30,
            resourcePrice = 0,
            resourceCategory = "效率模板",
            resourceSummary = "",
            resourcePreview = "",
            resourceDelivery = ""
        )
    }

    private fun notify(message: String) {
        if (message.isBlank()) return
        toastMessage = message
        toastNonce += 1
    }

    /** 执行核心动作，统一落盘、提示与详情联动。 */
    fun execute(action: CommunityAction, silentSuccess: Boolean = false): EngineResult {
        val result = engine.dispatch(state, action, clock.millis(), LocalDate.now(clock))
        if (result.state != state) {
            state = result.state
            store.save(state)
            schedulePush()
        }
        if (!silentSuccess || !result.ok) {
            notify(result.message)
        }
        return result
    }

    // ------------------------------------------------------------------
    // 导航 / 搜索 / 详情
    // ------------------------------------------------------------------

    fun navigateTo(target: AppDestination) {
        // 详情改为按需弹层，切换底部导航时始终关闭。
        selectedDetail = null
        if (destination == target) {
            searchQuery = ""
            return
        }
        destination = target
        searchQuery = ""
    }

    fun openDetail(target: DetailTarget) {
        selectedDetail = target
    }

    fun closeDetail() {
        selectedDetail = null
    }

    // ------------------------------------------------------------------
    // 社区页 / 举报评论
    // ------------------------------------------------------------------

    var openedCommunityId: String? by mutableStateOf(null)
        private set

    /** 知乎问题详情页对应的帖子 id，知乎信息流与知乎社区共用。 */
    var zhihuDetailPostId: String? by mutableStateOf(null)

    fun openCommunity(communityId: String) {
        selectedDetail = null
        openedCommunityId = communityId
    }

    fun closeCommunity() {
        openedCommunityId = null
    }

    /** 社区频道内当前打开的社区，供首页卡片 / 详情页社区卡直接跳转。 */
    var channelCommunityId: String? by mutableStateOf(null)
        private set

    fun selectChannelCommunity(communityId: String?) {
        channelCommunityId = communityId
    }

    /** 任何位置点击社区名：切到社区频道并直接打开该社区。 */
    fun openCommunityChannel(communityId: String) {
        selectedDetail = null
        openedCommunityId = null
        destination = AppDestination.HOME
        homeTab = HomeTab.COMMUNITY
        searchQuery = ""
        channelCommunityId = communityId
    }

    var reportedComment: Comment? by mutableStateOf(null)
        private set

    var reportedCommentPostId: String? by mutableStateOf(null)
        private set

    var reportedPostId: String? by mutableStateOf(null)
        private set

    /** 举报页是否打开（帖子或评论二选一）。 */
    val reportVisible: Boolean
        get() = reportedPostId != null || reportedComment != null

    fun openCommentReport(postId: String, commentId: String) {
        val comment = state.post(postId)?.comments?.firstOrNull { it.id == commentId } ?: return
        reportedCommentPostId = postId
        reportedComment = comment
    }

    fun openPostReport(postId: String) {
        reportedPostId = postId
    }

    fun closeReport() {
        reportedComment = null
        reportedCommentPostId = null
        reportedPostId = null
    }

    fun submitCommentReport(reason: String) {
        val comment = reportedComment ?: return
        closeReport()
        val session = currentSession
        if (session != null) {
            OnlineApi.background(task = { runCatching { OnlineApi.report(session.token, "comment", comment.id, reason) } })
        }
        notify("已提交对「${comment.authorName}」评论的举报：$reason")
    }

    fun submitPostReport(reason: String) {
        val postId = reportedPostId
        val post = postId?.let { state.post(it) }
        closeReport()
        val session = currentSession
        if (session != null && postId != null) {
            OnlineApi.background(task = { runCatching { OnlineApi.report(session.token, "post", postId, reason) } })
        }
        notify("已提交对《${post?.title ?: "这条内容"}》的举报：$reason")
    }

    fun selectHomeTab(tab: HomeTab) {
        homeTab = tab
        searchQuery = ""
        // 再点一次「社区」回到关注社区列表，社区内部不再保留返回箭头。
        if (tab == HomeTab.COMMUNITY) channelCommunityId = null
    }

    /** 点顶部「社区」：始终回到社区主页（关注社区 + 社区热帖），不进入某个具体社区。 */
    fun openCommunityHome() {
        selectedDetail = null
        openedCommunityId = null
        destination = AppDestination.HOME
        homeTab = HomeTab.COMMUNITY
        searchQuery = ""
        channelCommunityId = null
    }

    fun selectDiscoverTab(tab: DiscoverTab) {
        discoverTab = tab
    }

    fun updateSearchQuery(value: String) {
        searchQuery = value.take(40)
    }

    fun clearSearch() {
        searchQuery = ""
    }

    fun useSearchSuggestion(suggestion: String) {
        searchQuery = suggestion
    }

    /** 从吃瓜 / 资源等入口进入发布页并预置类型。 */
    fun startCompose(kind: PostKind = PostKind.IMAGE_TEXT) {
        publishDraft = defaultDraft(kind)
        destination = AppDestination.PUBLISH
        searchQuery = ""
        selectedDetail = null
    }

    /** 从社群管理弹窗直接进入发布页，并预选目标社群。 */
    fun composeInCommunity(communityId: String) {
        val base = defaultDraft(if (publishDraft.kind == PostKind.BOUNTY) PostKind.IMAGE_TEXT else publishDraft.kind)
        publishDraft = base.copy(communityId = communityId)
        destination = AppDestination.PUBLISH
        searchQuery = ""
        selectedDetail = null
    }

    fun updateDraft(draft: PublishDraft) {
        publishDraft = draft
    }

    /** 退出发布页，回到首页。 */
    fun closePublish() {
        destination = AppDestination.HOME
    }

    /** 本机草稿：只在内存里留一份，下次进发布页自动带上。 */
    var savedDraftTitle: String by mutableStateOf("")
        private set

    var savedDraftBody: String by mutableStateOf("")
        private set

    fun saveLocalDraft(title: String, body: String) {
        savedDraftTitle = title
        savedDraftBody = body
        toastMessage = "草稿已存到本机"
        destination = AppDestination.HOME
    }

    fun clearLocalDraft() {
        savedDraftTitle = ""
        savedDraftBody = ""
    }

    /** 发布页顶部的类型切换：保留已填内容，悬赏自动切换到吃瓜情报局。 */
    fun changePublishKind(kind: PostKind) {
        val draft = publishDraft
        val newCommunity = when {
            kind == PostKind.BOUNTY -> "c_gossip"
            draft.communityId == "c_gossip" && draft.kind == PostKind.BOUNTY ->
                state.communities.firstOrNull { it.id in state.joinedCommunityIds && it.id != "c_gossip" }?.id ?: "c_resource"
            else -> draft.communityId
        }
        publishDraft = draft.copy(
            kind = kind,
            communityId = newCommunity,
            videoTitle = if (kind == PostKind.IMAGE_TEXT) draft.videoTitle else ""
        )
    }

    fun publish() {
        val draft = publishDraft
        val result = execute(CommunityAction.Publish(draft))
        if (!result.ok) return
        destination = AppDestination.HOME
        homeTab = HomeTab.DISCOVER
        searchQuery = ""
        selectedDetail = result.detail
        when (draft.kind) {
            PostKind.BOUNTY -> discoverTab = DiscoverTab.GOSSIP
            PostKind.RESOURCE -> discoverTab = DiscoverTab.RESOURCE
            else -> discoverTab = DiscoverTab.RECOMMEND
        }
        publishDraft = defaultDraft()
    }

    // ------------------------------------------------------------------
    // 互动快捷方法
    // ------------------------------------------------------------------

    fun toggleLike(postId: String) = execute(CommunityAction.ToggleLike(postId), silentSuccess = true)

    fun toggleFavorite(postId: String) = execute(CommunityAction.ToggleFavorite(postId), silentSuccess = true)

    fun toggleCommentLike(postId: String, commentId: String) =
        execute(CommunityAction.ToggleCommentLike(postId, commentId), silentSuccess = true)

    fun toggleFollow(userId: String) = execute(CommunityAction.ToggleFollow(userId), silentSuccess = true)

    fun toggleCommunityJoin(communityId: String) = execute(CommunityAction.ToggleCommunityJoin(communityId))

    fun addComment(postId: String, content: String, replyToAuthor: String? = null) =
        execute(CommunityAction.AddComment(postId, content, replyToAuthor))

    // ------------------------------------------------------------------
    // 悬赏 / 资源 / 瓜子 / 消息 / 重置
    // ------------------------------------------------------------------

    fun submitBounty(bountyId: String, content: String, evidence: String) {
        val result = execute(CommunityAction.SubmitBounty(bountyId, content, evidence))
        if (result.ok) result.detail?.let { selectedDetail = it }
    }

    fun adoptSubmission(bountyId: String, submissionId: String) {
        val result = execute(CommunityAction.AdoptSubmission(bountyId, submissionId))
        if (result.ok) result.detail?.let { selectedDetail = it }
    }

    fun returnSubmission(bountyId: String, submissionId: String) {
        val result = execute(CommunityAction.ReturnSubmission(bountyId, submissionId))
        if (result.ok) result.detail?.let { selectedDetail = it }
    }

    fun withdrawBounty(bountyId: String) {
        val result = execute(CommunityAction.WithdrawBounty(bountyId))
        if (result.ok) result.detail?.let { selectedDetail = it }
    }

    fun purchaseResource(resourceId: String) {
        val result = execute(CommunityAction.PurchaseResource(resourceId))
        if (result.ok) result.detail?.let { selectedDetail = it }
    }

    fun submitReview(resourceId: String, rating: Int, content: String): EngineResult =
        execute(CommunityAction.SubmitReview(resourceId, rating, content))

    fun claimDailyReward() = execute(CommunityAction.ClaimDailyReward)

    fun testRecharge(packageId: String) = execute(CommunityAction.TestRecharge(packageId))

    fun markAllMessagesRead() = execute(CommunityAction.MarkAllMessagesRead, silentSuccess = false)

    fun openMessage(messageId: String) {
        val result = execute(CommunityAction.MarkMessageRead(messageId), silentSuccess = true)
        if (!result.ok) return
        val target = result.detail ?: return
        selectedDetail = target
        searchQuery = ""
        when (target.type) {
            TargetType.BOUNTY -> {
                destination = AppDestination.HOME
                homeTab = HomeTab.DISCOVER
                discoverTab = DiscoverTab.GOSSIP
            }
            TargetType.RESOURCE -> {
                destination = AppDestination.MARKET
            }
            TargetType.POST -> {
                destination = AppDestination.HOME
                homeTab = HomeTab.DISCOVER
                discoverTab = DiscoverTab.RECOMMEND
            }
        }
    }

    fun resetTestData() {
        val result = execute(CommunityAction.ResetTestData)
        if (!result.ok) return
        destination = AppDestination.HOME
        homeTab = HomeTab.DISCOVER
        discoverTab = DiscoverTab.RECOMMEND
        selectedDetail = null
        searchQuery = ""
        publishDraft = defaultDraft()
    }
}

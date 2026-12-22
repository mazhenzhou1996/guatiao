package com.tablet.community

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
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
import com.tablet.community.data.AppUpdateInfo
import com.tablet.community.data.CommunityStore
import com.tablet.community.data.OnlineApi
import com.tablet.community.data.PushHelper
import com.tablet.community.data.RemoteNotification
import com.tablet.community.data.Session
import com.tablet.community.data.SessionStore
import com.tablet.community.data.StateConflictException
import com.tablet.community.data.StateSnapshot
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

    /** 最新版本信息与更新提示红点状态。 */
    var latestAppVersion: AppUpdateInfo? by mutableStateOf(null)
        private set

    var updateAvailable: Boolean by mutableStateOf(false)
        private set

    var checkingUpdate: Boolean by mutableStateOf(false)
        private set

    var updateDialogVisible: Boolean by mutableStateOf(false)
        private set

    /** 服务端下发的赞、收藏、评论提醒，用于「收到的赞和收藏」页面。 */
    var remoteNotifications: List<RemoteNotification> by mutableStateOf(emptyList())
        private set

    /** 「收到的赞和收藏」二级页面打开时隐藏底部导航。 */
    var messageSubpageOpen: Boolean by mutableStateOf(false)

    init {
        savedSession?.let { ME_ID = it.userId }
    }

    var state: AppState by mutableStateOf(loadInitialState())
        private set

    private val syncLock = Any()
    /** 服务端状态版本号（乐观锁）；上传时作为 baseVersion 回传。 */
    private var stateVersion: Long = 0L
    /** 本地有尚未成功上传的变更；为 true 时轮询不得用服务器旧状态覆盖本地。 */
    private var syncDirty = false
    private var pendingSnapshot: AppState? = null
    private var syncWorkerRunning = false
    private var syncFailureNotified = false
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    /** 轮询代次：退出登录/切换账号时递增，旧轮询线程自动退出。 */
    private var pollGeneration = 0
    private var pollingToken: String? = null

    init {
        if (savedSession != null) {
            state = normalizeOwnState(state, savedSession)
            refreshFromServer()
            primePush(savedSession)
            startPolling(savedSession)
            observeNetwork()
        }
        checkForUpdate(silent = true)
    }

    /** 本地浏览数覆盖：线上状态接口暂不保留浏览数，刷新后仍恢复本机累计的点击阅读数。 */
    private fun postViewPrefs() =
        getApplication<Application>().getSharedPreferences("guatiao_post_views_v1", Context.MODE_PRIVATE)

    /** 确保当前登录账号的资料存在且名称与服务端一致，避免新账号发帖时作者名不匹配而同步失败。 */
    private fun normalizeOwnState(input: AppState, session: Session): AppState {
        val existing = input.user(session.userId)
        val profile = existing?.copy(
            name = session.displayName,
            handle = "@${session.username}",
            isTestData = false
        ) ?: UserProfile(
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
        val users = when {
            existing == null -> input.users + profile
            existing == profile -> input.users
            else -> input.users.map { if (it.id == session.userId) profile else it }
        }
        val deletedComments = input.deletedCommentIds.toSet()
        val savedViews = postViewPrefs().all
        val posts = input.posts.map { post ->
            val renamed = if (post.authorId == session.userId && !post.isSeed && post.authorName != session.displayName) {
                post.copy(authorName = session.displayName)
            } else {
                post
            }
            val withComments = if (deletedComments.isEmpty()) renamed
            else renamed.copy(comments = renamed.comments.filterNot { it.id in deletedComments })
            val localViews = (savedViews[withComments.id] as? Int) ?: 0
            withComments.copy(views = maxOf(withComments.views, localViews))
        }
        return input.copy(users = users, posts = posts)
    }

    /** 网络恢复时立即重试未同步变更，不必等下一轮 15 秒轮询。 */
    private fun observeNetwork() {
        if (networkCallback != null) return
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                retryPendingPush()
            }
        }
        networkCallback = callback
        runCatching { cm.registerDefaultNetworkCallback(callback) }
    }

    private fun stopNetworkObserver() {
        val callback = networkCallback ?: return
        networkCallback = null
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        runCatching { cm?.unregisterNetworkCallback(callback) }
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
            OnlineApi.postMain {
                if (currentSession?.token == session.token) {
                    remoteNotifications = items
                }
            }
            if (fresh.isNotEmpty()) {
                // 评论、点赞、收藏只更新消息页角和「评论和@ / 赞和收藏」，不弹系统通知栏提醒。
                val popupItems = fresh.filter {
                    it.type != "comment" && it.type != "like" &&
                        it.type != "favorite" && it.type != "comment_like"
                }
                if (popupItems.isNotEmpty()) {
                    OnlineApi.postMain {
                        if (currentSession?.token == session.token) {
                            popupItems.take(3).forEach { PushHelper.show(ctx, it) }
                        }
                    }
                }
                PushHelper.setLastSeenId(ctx, fresh.maxOf { it.id })
            } else if (maxId > last) {
                PushHelper.setLastSeenId(ctx, maxId)
            }
        } catch (_: Exception) {
        }
    }

    private fun applyServerSnapshot(session: Session, snapshot: StateSnapshot) {
        val remoteRaw = snapshot.state ?: return
        val remote = normalizeOwnState(remoteRaw, session)
        OnlineApi.postMain {
            val dirty = synchronized(syncLock) { syncDirty }
            if (currentSession?.token == session.token && !dirty) {
                val local = normalizeOwnState(state, session)
                val remoteIds = remote.posts.mapTo(HashSet()) { it.id }
                // 若上次发布因旧版本同步失败只留在本地，刷新时保留并自动补传，避免帖子消失。
                val localOnly = local.posts.filter {
                    it.authorId == session.userId && !it.isSeed && it.id !in remoteIds
                }
                if (localOnly.isNotEmpty()) {
                    val mergedLocal = remote.copy(posts = localOnly + remote.posts)
                    state = mergedLocal
                    store.save(mergedLocal)
                    synchronized(syncLock) {
                        stateVersion = snapshot.version
                        pendingSnapshot = mergedLocal
                        syncDirty = true
                        syncFailureNotified = false
                    }
                    startSyncWorker(session)
                    notify("检测到上次未同步的发布，正在自动重试")
                } else {
                    state = remote
                    synchronized(syncLock) { stateVersion = snapshot.version }
                    store.save(remote)
                }
            }
        }
    }

    private fun refreshFromServer() {
        val session = currentSession ?: return
        OnlineApi.background({
            try {
                applyServerSnapshot(session, OnlineApi.fetchState(session.token))
            } catch (_: Exception) {
            }
        })
    }

    private fun startPolling(session: Session) {
        val generation = synchronized(syncLock) {
            if (pollingToken == session.token) return
            pollingToken = session.token
            pollGeneration += 1
            pollGeneration
        }
        Thread {
            var running = true
            while (running) {
                try {
                    Thread.sleep(15000)
                    val stillCurrent = synchronized(syncLock) {
                        generation == pollGeneration && pollingToken == session.token
                    }
                    if (!stillCurrent || currentSession?.token != session.token) {
                        running = false
                        break
                    }
                    val dirty = synchronized(syncLock) { syncDirty }
                    if (dirty) {
                        // 有未同步变更时先重试上传，绝不用服务器状态覆盖本地。
                        retryPendingPush()
                    } else {
                        val snapshot = OnlineApi.fetchState(session.token)
                        val knownVersion = synchronized(syncLock) { stateVersion }
                        if (snapshot.version != knownVersion) {
                            applyServerSnapshot(session, snapshot)
                        }
                    }
                    pollPush(session)
                } catch (_: Exception) {
                }
            }
        }.apply { isDaemon = true; name = "guatiao-poll" }.start()
    }

    private fun stopPolling() {
        synchronized(syncLock) {
            pollGeneration += 1
            pollingToken = null
        }
    }

    override fun onCleared() {
        stopPolling()
        stopNetworkObserver()
        super.onCleared()
    }

    /** 每次本地状态变更后延迟上传；并发变更只保留最新快照，绝不丢弃。 */
    private fun schedulePush() {
        val session = currentSession ?: return
        synchronized(syncLock) {
            pendingSnapshot = state
            syncDirty = true
            syncFailureNotified = false
        }
        startSyncWorker(session)
    }

    private fun retryPendingPush() {
        val session = currentSession ?: return
        val hasPending = synchronized(syncLock) { syncDirty && pendingSnapshot != null }
        if (hasPending) startSyncWorker(session)
    }

    private fun startSyncWorker(session: Session) {
        synchronized(syncLock) {
            if (syncWorkerRunning) return
            syncWorkerRunning = true
        }
        OnlineApi.background({
            var lastAttempted: AppState? = null
            try {
                Thread.sleep(700)
                while (true) {
                    if (currentSession?.token != session.token) return@background
                    val work = synchronized(syncLock) {
                        val pending = pendingSnapshot
                        if (!syncDirty || pending == null) null else pending to stateVersion
                    } ?: return@background
                    val snapshot = work.first
                    lastAttempted = snapshot
                    val baseVersion = work.second
                    var attempt = 0
                    var pushed = false
                    while (!pushed) {
                        try {
                            val merged = OnlineApi.pushState(session.token, snapshot, baseVersion)
                            synchronized(syncLock) {
                                stateVersion = merged.version
                                if (pendingSnapshot == snapshot) {
                                    pendingSnapshot = null
                                    syncDirty = false
                                    syncFailureNotified = false
                                }
                            }
                            val mergedState = merged.state
                            if (mergedState != null) {
                                val cleaned = normalizeOwnState(mergedState, session)
                                store.save(cleaned)
                                OnlineApi.postMain {
                                    val dirty = synchronized(syncLock) { syncDirty }
                                    if (currentSession?.token == session.token && !dirty) {
                                        state = cleaned
                                    }
                                }
                            }
                            pushed = true
                        } catch (e: StateConflictException) {
                            synchronized(syncLock) {
                                pendingSnapshot = null
                                syncDirty = false
                                stateVersion = e.snapshot.version
                            }
                            val serverState = e.snapshot.state
                            if (serverState != null) {
                                val cleaned = normalizeOwnState(serverState, session)
                                store.save(cleaned)
                                OnlineApi.postMain {
                                    if (currentSession?.token == session.token) {
                                        state = cleaned
                                        notify("社区数据已被其他设备更新，刚才的操作未同步，请重试")
                                    }
                                }
                            }
                            return@background
                        } catch (e: Exception) {
                            attempt += 1
                            if (attempt >= 3) {
                                val shouldNotify = synchronized(syncLock) {
                                    if (syncFailureNotified) false else {
                                        syncFailureNotified = true
                                        true
                                    }
                                }
                                if (shouldNotify) {
                                    OnlineApi.postMain {
                                        if (currentSession?.token == session.token) {
                                            notify("同步失败，联网后会自动重试")
                                        }
                                    }
                                }
                                return@background
                            }
                            Thread.sleep(2000L * attempt)
                        }
                    }
                    // 若上传期间又有新变更，继续上传最新快照。
                    val more = synchronized(syncLock) { syncDirty && pendingSnapshot != null }
                    if (!more) return@background
                }
            } catch (_: Exception) {
            } finally {
                val restart = synchronized(syncLock) {
                    syncWorkerRunning = false
                    syncDirty && pendingSnapshot != null &&
                        pendingSnapshot != lastAttempted &&
                        currentSession?.token == session.token
                }
                if (restart) startSyncWorker(session)
            }
        })
    }

    // ------------------------------------------------------------------
    // 账号：邀请码注册 / 账号密码登录
    // ------------------------------------------------------------------

    fun register(inviteCode: String, username: String, password: String, displayName: String) {
        if (authBusy) return
        if (password.length < 8) {
            authError = "密码至少 8 位"
            return
        }
        authBusy = true
        authError = null
        OnlineApi.background({
            try {
                val session = OnlineApi.register(inviteCode, username, password, displayName)
                val local = state
                val seeded = normalizeOwnState(local, session).copy(
                    joinedCommunityIds = local.communities.map { it.id }.toSet()
                )
                val remote = OnlineApi.fetchState(session.token)
                val chosen = if (remote.state != null) {
                    remote
                } else {
                    try {
                        OnlineApi.pushState(session.token, seeded, remote.version)
                    } catch (e: StateConflictException) {
                        e.snapshot
                    }
                }
                OnlineApi.postMain { finishLogin(session, chosen, seeded) }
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
                val local = state
                val seeded = normalizeOwnState(local, session).copy(
                    joinedCommunityIds = local.communities.map { it.id }.toSet()
                )
                val chosen = if (remote.state != null) {
                    remote
                } else {
                    try {
                        OnlineApi.pushState(session.token, seeded, remote.version)
                    } catch (e: StateConflictException) {
                        e.snapshot
                    }
                }
                OnlineApi.postMain { finishLogin(session, chosen, seeded) }
            } catch (e: ApiException) {
                OnlineApi.postMain { authBusy = false; authError = e.message }
            } catch (e: Exception) {
                OnlineApi.postMain { authBusy = false; authError = "登录失败，请稍后再试" }
            }
        })
    }

    private fun finishLogin(session: Session, snapshot: StateSnapshot, fallback: AppState) {
        ME_ID = session.userId
        sessionStore.save(session)
        currentSession = session
        val resolved = normalizeOwnState(snapshot.state ?: fallback, session)
        state = resolved
        synchronized(syncLock) {
            stateVersion = snapshot.version
            pendingSnapshot = null
            syncDirty = false
        }
        store.save(resolved)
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
        startPolling(session)
        observeNetwork()
        checkForUpdate(silent = true)
    }

    fun logout() {
        stopPolling()
        stopNetworkObserver()
        sessionStore.clear()
        store.clear()
        postViewPrefs().edit().clear().apply()
        PushHelper.clear(getApplication())
        synchronized(syncLock) {
            stateVersion = 0L
            pendingSnapshot = null
            syncDirty = false
        }
        currentSession = null
        ME_ID = "u_me"
        // 清掉上一账号的本地状态，避免同设备换账号时数据串号。
        state = SeedData.seed(clock.millis(), LocalDate.now(clock))
        publishDraft = defaultDraft()
        needLogin = true
        authError = null
        destination = AppDestination.HOME
        selectedDetail = null
        openedCommunityId = null
        channelCommunityId = null
        searchQuery = ""
        latestAppVersion = null
        updateAvailable = false
        checkingUpdate = false
        updateDialogVisible = false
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

    var refreshTrigger: Int by mutableIntStateOf(0)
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
        messageSubpageOpen = false
        if (destination == target) {
            searchQuery = ""
            return
        }
        destination = target
        searchQuery = ""
        if (target == AppDestination.PROFILE || target == AppDestination.SETTINGS) {
            checkForUpdate(silent = true)
        }
    }

    private fun versionParts(name: String): List<Int> =
        name.trim().removePrefix("v").substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }

    private fun isNewerVersion(info: AppUpdateInfo): Boolean {
        val remote = versionParts(info.versionName)
        val local = versionParts(BuildConfig.VERSION_NAME)
        val size = maxOf(remote.size, local.size)
        for (i in 0 until size) {
            val r = remote.getOrElse(i) { 0 }
            val l = local.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return info.versionCode > BuildConfig.VERSION_CODE
    }

    /** 检查服务端最新版本；发现新版本时点亮「设置」与「更新版本」红点。 */
    fun checkForUpdate(silent: Boolean = true) {
        if (checkingUpdate) return
        checkingUpdate = true
        OnlineApi.background({
            val info = runCatching { OnlineApi.fetchLatestVersion() }.getOrNull()
            OnlineApi.postMain {
                checkingUpdate = false
                if (info != null && info.versionName.isNotBlank()) {
                    latestAppVersion = info
                    val available = isNewerVersion(info)
                    updateAvailable = available
                    if (available) {
                        if (!silent) updateDialogVisible = true
                    } else if (!silent) {
                        notify("当前已是最新版本 v${BuildConfig.VERSION_NAME}")
                    }
                } else if (!silent) {
                    notify("检查更新失败，请检查网络后重试")
                }
            }
        })
    }

    fun openUpdateDialog() {
        if (updateAvailable && latestAppVersion != null) {
            updateDialogVisible = true
        } else {
            checkForUpdate(silent = false)
        }
    }

    fun dismissUpdateDialog() {
        updateDialogVisible = false
    }

    fun openDetail(target: DetailTarget) {
        selectedDetail = target
        // 每次点击帖子/资源/悬赏卡片进入详情，都给对应帖子阅读数 +1。
        val postId = when (target.type) {
            TargetType.POST -> target.id
            TargetType.RESOURCE -> state.resource(target.id)?.postId
            TargetType.BOUNTY -> state.bounty(target.id)?.postId
        }
        if (!postId.isNullOrBlank() && state.post(postId) != null) recordPostView(postId)
    }

    private fun recordPostView(postId: String) {
        val result = execute(CommunityAction.IncreaseView(postId), silentSuccess = true)
        if (result.ok) {
            state.post(postId)?.let { post ->
                postViewPrefs().edit().putInt(post.id, post.views).apply()
            }
        }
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
    /** 从列表底部「写回答」进入详情时，自动展开回答输入框。 */
    var zhihuAnswerAutoOpen: Boolean by mutableStateOf(false)
    /** 独立「写回答」页面对应的问题 id。 */
    var zhihuWriteAnswerPostId: String? by mutableStateOf(null)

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

    /** 点底部「首页」：无论此前停留在哪个二级标签，都回到发现页的「推荐」标签并刷新。 */
    fun openHomeFeed() {
        discoverTab = DiscoverTab.RECOMMEND
        selectHomeTab(HomeTab.DISCOVER)
    }

    fun selectHomeTab(tab: HomeTab) {
        homeTab = tab
        searchQuery = ""
        // 再点一次「社区」回到关注社区列表，社区内部不再保留返回箭头。
        if (tab == HomeTab.COMMUNITY) channelCommunityId = null
        triggerRefresh()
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
        triggerRefresh()
    }

    /** 点击顶栏/底栏频道、二级标签或下拉刷新时，拉取最新云端状态并触发顶部红色刷新圈。 */
    fun triggerRefresh() {
        refreshTrigger += 1
        val session = currentSession ?: return
        OnlineApi.background({
            try {
                val dirty = synchronized(syncLock) { syncDirty }
                if (dirty) {
                    retryPendingPush()
                } else {
                    val snapshot = OnlineApi.fetchState(session.token)
                    applyServerSnapshot(session, snapshot)
                }
            } catch (_: Exception) {
            }
        })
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

    fun addZhihuAnswer(postId: String, content: String) =
        execute(CommunityAction.AddZhihuAnswer(postId, content))

    fun addComment(
        postId: String,
        content: String,
        replyToAuthor: String? = null,
        parentId: String? = null
    ) =
        execute(CommunityAction.AddComment(postId, content, replyToAuthor, parentId))

    /** 当前账号是否有推送知乎权限（仅悟空）。 */
    val canPushToZhihu: Boolean
        get() = ME_ID == "u_c23d06393b" || state.currentUser().name.trim() == "悟空"

    /** 推送帖子到知乎：标题作为问题、正文作为问题详情、配图作为问题图片。 */
    fun pushPostToZhihu(postId: String): Boolean =
        execute(CommunityAction.PushToZhihu(postId)).ok

    /** 删除帖子：本地立即移除并同步服务端墓碑，关闭当前详情。 */
    fun deletePost(postId: String): Boolean {
        val result = execute(CommunityAction.DeletePost(postId))
        if (result.ok) {
            if (selectedDetail?.id == postId) selectedDetail = null
            if (zhihuDetailPostId == postId) zhihuDetailPostId = null
        }
        return result.ok
    }

    /** 删除自己的评论（含子回复），本地立即生效并同步服务端。 */
    fun deleteComment(postId: String, commentId: String): Boolean =
        execute(CommunityAction.DeleteComment(postId, commentId)).ok

    /** 帖子作者置顶 / 取消置顶评论。 */
    fun togglePinComment(postId: String, commentId: String): Boolean =
        execute(CommunityAction.PinComment(postId, commentId)).ok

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

    /** 拉取最新的赞和收藏提醒；失败时保留当前列表，不阻塞页面。 */
    fun refreshNotifications() {
        val session = currentSession ?: return
        OnlineApi.background({
            try {
                val items = OnlineApi.fetchNotifications(session.token)
                OnlineApi.postMain {
                    if (currentSession?.token == session.token) {
                        remoteNotifications = items
                    }
                }
            } catch (_: Exception) {
            }
        })
    }

    /** 点击某条赞/收藏/评论提醒后标记为已读，并立即从提醒列表和角标中移除。 */
    fun markRemoteNotificationRead(id: Long) {
        val session = currentSession ?: return
        if (remoteNotifications.none { it.id == id && !it.read }) return
        remoteNotifications = remoteNotifications.map { if (it.id == id) it.copy(read = true) else it }
        OnlineApi.background({
            try {
                OnlineApi.markNotificationsRead(session.token, listOf(id))
            } catch (_: Exception) {
            }
        })
    }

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

}

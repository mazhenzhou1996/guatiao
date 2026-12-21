package com.tablet.community.data

import android.content.Context
import com.google.gson.Gson
import com.tablet.community.core.AppState
import com.tablet.community.core.ME_ID
import com.tablet.community.core.SCHEMA_VERSION
import com.tablet.community.core.SeedData
import java.io.File
import java.time.LocalDate

/**
 * 本地持久化：整个 AppState 序列化为 JSON，以 UTF-8 文件保存（避免 SharedPreferences XML 中文乱码）。
 */
class CommunityStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val stateFile = File(appContext.filesDir, STATE_FILE_NAME)
    private val gson = Gson()

    @Synchronized
    fun load(): AppState? {
        val json = if (stateFile.exists()) {
            runCatching { stateFile.readText(Charsets.UTF_8) }.getOrNull()
        } else {
            prefs.getString(KEY_STATE, null)
        } ?: return null
        val parsed = runCatching { gson.fromJson(json, AppState::class.java) }.getOrNull() ?: return null
        if (parsed.schemaVersion != SCHEMA_VERSION) return null
        // 防御性校验：没有任何种子结构的数据视为损坏，重新写入种子数据。
        // 用户主动删除唯一帖子后帖子列表允许为空，只要墓碑已记录该帖 id。
        val survivingDeleted = SeedData.SURVIVING_POST_ID in parsed.deletedPostIds.toSet()
        if (parsed.communities.isEmpty() || (parsed.posts.isEmpty() && !survivingDeleted) || parsed.wallet.balance < 0) return null
        // 迁移：社区精简为「吃瓜 / 资源 / 羊毛」，旧社区的内容并入资源社区。
        val migrated = migrateCommunities(parsed)
        // 迁移：早期种子数据里已经用到 p_2001 之类的 id，若自增游标落后就会生成重复 id，
        // 直接顶到安全区间，保证之后新建的帖子 / 评论 / 订单 id 都不会撞车。
        // 彻底清理旧本地缓存中的测试帖与静态演示帖，仅保留唯一帖子「如何办理移动大流量卡」
        val cleaned = SeedData.retainOnlySurvivingPost(migrated, System.currentTimeMillis())
        val result = if (cleaned.nextSeq < MIN_SEQ) cleaned.copy(nextSeq = MIN_SEQ) else cleaned
        save(result)
        return result
    }

    /** 只保留吃瓜、资源、羊毛三个社区；旧社区帖子的归属统一落到资源社区。 */
    private fun migrateCommunities(state: AppState): AppState {
        val baseline = SeedData.baselineCommunities()
        val existing = state.communities.associateBy { it.id }
        // 已经是新结构就不再动，避免每次启动都覆盖用户自己的加入状态。
        if (state.communities.size == baseline.size && baseline.all { existing.containsKey(it.id) }) return state
        // 按基线顺序重建：名称、简介、标签一律用新定义，避免旧社区名残留。
        val communities = baseline.map { fresh ->
            val old = existing[fresh.id] ?: return@map fresh
            fresh.copy(memberCount = maxOf(fresh.memberCount, old.memberCount))
        }
        val posts = state.posts.map {
            if (it.communityId in KEPT_COMMUNITY_IDS) it else it.copy(communityId = RESOURCE_ID)
        }
        return state.copy(
            communities = communities,
            posts = posts,
            joinedCommunityIds = communities.map { it.id }.toSet()
        )
    }

    @Synchronized
    fun save(state: AppState) {
        runCatching {
            stateFile.parentFile?.mkdirs()
            stateFile.writeText(gson.toJson(state), Charsets.UTF_8)
        }
        if (prefs.contains(KEY_STATE)) prefs.edit().remove(KEY_STATE).apply()
    }

    @Synchronized
    fun clear() {
        runCatching { stateFile.delete() }
        prefs.edit().remove(KEY_STATE).apply()
    }

    companion object {
        const val PREFS_NAME = "tablet_community_store_v1"
        const val KEY_STATE = "app_state_json"
        const val STATE_FILE_NAME = "app_state_v1.json"

        /** 自增序号的起算下限，高于种子数据里出现过的全部 id 序号。 */
        const val MIN_SEQ = 4000L

        const val RESOURCE_ID = "c_resource"
        val KEPT_COMMUNITY_IDS = setOf("c_all", "c_gossip", RESOURCE_ID, "c_wool", "c_zhihu")

        /** 仅供日志与后续迁移参考。 */
        fun today(): LocalDate = LocalDate.now()
    }
}

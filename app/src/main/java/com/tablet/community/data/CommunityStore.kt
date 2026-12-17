package com.tablet.community.data

import android.content.Context
import com.google.gson.Gson
import com.tablet.community.core.AppState
import com.tablet.community.core.SCHEMA_VERSION
import java.time.LocalDate

/**
 * 本地持久化：整个 AppState 序列化为 JSON 存入 SharedPreferences。
 * 内测数据量很小（几十 KB），单键存储足够；每次状态变更后同步落盘，重启后自动恢复。
 */
class CommunityStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    @Synchronized
    fun load(): AppState? {
        val json = prefs.getString(KEY_STATE, null) ?: return null
        val parsed = runCatching { gson.fromJson(json, AppState::class.java) }.getOrNull() ?: return null
        if (parsed.schemaVersion != SCHEMA_VERSION) return null
        // 防御性校验：没有任何种子结构的数据视为损坏，重新写入种子数据。
        if (parsed.communities.isEmpty() || parsed.posts.isEmpty() || parsed.wallet.balance < 0) return null
        return parsed
    }

    @Synchronized
    fun save(state: AppState) {
        prefs.edit().putString(KEY_STATE, gson.toJson(state)).apply()
    }

    @Synchronized
    fun clear() {
        prefs.edit().remove(KEY_STATE).apply()
    }

    companion object {
        const val PREFS_NAME = "tablet_community_store_v1"
        const val KEY_STATE = "app_state_json"

        /** 仅供日志与后续迁移参考。 */
        fun today(): LocalDate = LocalDate.now()
    }
}

package com.tablet.community.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.tablet.community.BuildConfig
import com.tablet.community.core.AppState
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class Session(
    val token: String,
    val userId: String,
    val username: String,
    val displayName: String
)

data class RemoteNotification(
    val id: Long,
    val type: String,
    val title: String,
    val body: String,
    val postId: String?,
    val createdAt: Long,
    val read: Boolean
)

class ApiException(message: String) : Exception(message)

/** 服务端状态快照：version 用于乐观锁，上传时必须回传 baseVersion。 */
data class StateSnapshot(
    val state: AppState?,
    val version: Long
)

data class AppUpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val notes: String
)

/** 其他设备已先更新：携带服务端最新状态，调用方应刷新并提示用户重试。 */
class StateConflictException(val snapshot: StateSnapshot) :
    Exception("社区数据已被其他设备更新")

class SessionStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("guatiao_session_v1", Context.MODE_PRIVATE)

    fun load(): Session? {
        val token = prefs.getString("token", null) ?: return null
        val uid = prefs.getString("userId", null) ?: return null
        val username = prefs.getString("username", null) ?: return null
        val display = prefs.getString("displayName", null) ?: username
        return Session(token, uid, username, display)
    }

    fun save(session: Session) {
        prefs.edit()
            .putString("token", session.token)
            .putString("userId", session.userId)
            .putString("username", session.username)
            .putString("displayName", session.displayName)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}

/** 与 Render 上的瓜条后端通信：只依赖 HttpURLConnection + Gson，不需要额外网络库。 */
object OnlineApi {
    private val gson = Gson()
    private val base: String get() = BuildConfig.API_BASE.trimEnd('/')

    private fun requestRaw(method: String, path: String, token: String?, body: String?): Pair<Int, String> {
        val conn = (URL("$base$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 25000
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { input ->
                BufferedReader(input.reader(Charsets.UTF_8)).readText()
            } ?: ""
            return code to text
        } catch (e: Exception) {
            throw ApiException("无法连接服务器，请检查网络后重试")
        } finally {
            conn.disconnect()
        }
    }

    private fun request(method: String, path: String, token: String?, body: String?): String {
        val (code, text) = requestRaw(method, path, token, body)
        if (code !in 200..299) {
            val msg = runCatching {
                JsonParser.parseString(text).asJsonObject.get("error")?.asString
            }.getOrNull() ?: "网络请求失败（$code）"
            throw ApiException(msg)
        }
        return text
    }

    private fun parseSnapshot(text: String): StateSnapshot {
        val obj = JsonParser.parseString(text).asJsonObject
        val stateEl = obj.get("state")
        val state = if (stateEl == null || stateEl.isJsonNull) {
            null
        } else {
            gson.fromJson(stateEl, AppState::class.java)
        }
        val version = obj.get("version")?.takeIf { !it.isJsonNull }?.asLong ?: 0L
        return StateSnapshot(state, version)
    }

    private fun parseSession(text: String): Session {
        val obj = JsonParser.parseString(text).asJsonObject
        val token = obj.get("token").asString
        val user = obj.getAsJsonObject("user")
        return Session(
            token = token,
            userId = user.get("id").asString,
            username = user.get("username").asString,
            displayName = user.get("displayName")?.asString ?: user.get("username").asString
        )
    }

    @Throws(ApiException::class)
    fun register(inviteCode: String, username: String, password: String, displayName: String): Session {
        val body = gson.toJson(
            mapOf(
                "inviteCode" to inviteCode.trim(),
                "username" to username.trim(),
                "password" to password,
                "displayName" to displayName.trim()
            )
        )
        return parseSession(request("POST", "/api/auth/register", null, body))
    }

    @Throws(ApiException::class)
    fun login(username: String, password: String): Session {
        val body = gson.toJson(mapOf("username" to username.trim(), "password" to password))
        return parseSession(request("POST", "/api/auth/login", null, body))
    }

    @Throws(ApiException::class)
    fun fetchLatestVersion(): AppUpdateInfo {
        val text = request("GET", "/api/version", null, null)
        val obj = JsonParser.parseString(text).asJsonObject
        return AppUpdateInfo(
            versionName = obj.get("versionName")?.asString ?: "",
            versionCode = obj.get("versionCode")?.asInt ?: 0,
            apkUrl = obj.get("apkUrl")?.asString ?: "",
            notes = obj.get("notes")?.asString ?: ""
        )
    }

    @Throws(ApiException::class)
    fun fetchState(token: String): StateSnapshot {
        return parseSnapshot(request("GET", "/api/state", token, null))
    }

    /**
     * 上传状态必须携带读取时的 baseVersion。服务端版本已变化时抛
     * [StateConflictException]，绝不静默覆盖其他设备的数据。
     */
    @Throws(ApiException::class, StateConflictException::class)
    fun pushState(token: String, state: AppState, baseVersion: Long): StateSnapshot {
        val body = gson.toJson(mapOf("state" to state, "baseVersion" to baseVersion))
        val (code, text) = requestRaw("PUT", "/api/state", token, body)
        if (code == 409) {
            throw StateConflictException(parseSnapshot(text))
        }
        if (code !in 200..299) {
            val msg = runCatching {
                JsonParser.parseString(text).asJsonObject.get("error")?.asString
            }.getOrNull() ?: "网络请求失败（$code）"
            throw ApiException(msg)
        }
        return parseSnapshot(text)
    }

    @Throws(ApiException::class)
    fun fetchNotifications(token: String): List<RemoteNotification> {
        val text = request("GET", "/api/notifications", token, null)
        val arr = JsonParser.parseString(text).asJsonObject.getAsJsonArray("items") ?: return emptyList()
        return arr.mapNotNull { el ->
            runCatching {
                val o = el.asJsonObject
                RemoteNotification(
                    id = o.get("id").asLong,
                    type = o.get("type").asString,
                    title = o.get("title").asString,
                    body = o.get("body")?.asString ?: "",
                    postId = o.get("postId")?.takeIf { !it.isJsonNull }?.asString,
                    createdAt = o.get("createdAt")?.takeIf { !it.isJsonNull }?.asLong ?: 0L,
                    read = o.get("read")?.takeIf { !it.isJsonNull }?.asBoolean ?: false
                )
            }.getOrNull()
        }
    }

    @Throws(ApiException::class)
    fun markNotificationsRead(token: String, ids: List<Long>) {
        val body = gson.toJson(mapOf("ids" to ids))
        request("POST", "/api/notifications/read", token, body)
    }

    @Throws(ApiException::class)
    fun report(token: String, targetType: String, targetId: String, reason: String) {
        val body = gson.toJson(
            mapOf("targetType" to targetType, "targetId" to targetId, "reason" to reason)
        )
        request("POST", "/api/report", token, body)
    }

    private val io = Executors.newCachedThreadPool { r ->
        Thread(r, "guatiao-net").apply { isDaemon = true }
    }
    private val main = Handler(Looper.getMainLooper())

    fun background(task: () -> Unit, onMain: (() -> Unit)? = null) {
        io.execute {
            try {
                task()
            } catch (_: Exception) {
            }
            if (onMain != null) main.post { onMain() }
        }
    }

    fun postMain(block: () -> Unit) {
        main.post(block)
    }
}
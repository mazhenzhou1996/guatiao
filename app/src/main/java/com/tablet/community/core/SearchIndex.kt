package com.tablet.community.core

import java.util.Locale

/**
 * 本地搜索：在持久化测试数据中检索帖子、原创资源、悬赏与机友。
 * 不调用远程搜索服务；多个关键词之间是“且”的关系。
 */
object SearchIndex {

    private fun tokens(query: String): List<String> =
        query.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }

    private fun matchAll(haystack: String, tokens: List<String>): Boolean {
        if (tokens.isEmpty()) return false
        val text = haystack.lowercase(Locale.ROOT)
        return tokens.all { text.contains(it) }
    }

    fun posts(state: AppState, query: String): List<Post> {
        val keys = tokens(query)
        if (keys.isEmpty()) return emptyList()
        return state.posts.filter { post ->
            val community = state.community(post.communityId)
            val resource = if (post.kind == PostKind.RESOURCE) state.resourceByPost(post.id) else null
            val bounty = if (post.kind == PostKind.BOUNTY) state.bountyByPost(post.id) else null
            val haystack = buildString {
                append(post.title).append(' ')
                append(post.content).append(' ')
                append(post.authorName).append(' ')
                append(post.tags.joinToString(" ")).append(' ')
                append(community?.name.orEmpty()).append(' ')
                append(community?.slogan.orEmpty()).append(' ')
                if (resource != null) {
                    append(resource.category).append(' ')
                    append(resource.summary).append(' ')
                    append(resource.previewHighlights.joinToString(" ")).append(' ')
                    append(if (resource.isFree) "免费" else "付费 瓜子")
                }
                if (bounty != null) {
                    append(bounty.status.label).append(' ')
                    append("悬赏 吃瓜")
                }
                append(post.kind.label)
            }
            matchAll(haystack, keys)
        }
    }

    fun resources(state: AppState, query: String): List<ResourceItem> {
        val keys = tokens(query)
        if (keys.isEmpty()) return emptyList()
        return state.resources.filter { resource ->
            val community = state.community(resource.communityId)
            val haystack = buildString {
                append(resource.title).append(' ')
                append(resource.summary).append(' ')
                append(resource.description).append(' ')
                append(resource.category).append(' ')
                append(resource.authorName).append(' ')
                append(resource.coverLabel).append(' ')
                append(resource.previewHighlights.joinToString(" ")).append(' ')
                append(community?.name.orEmpty()).append(' ')
                append(if (resource.isFree) "免费" else "付费 瓜子")
                append(" 原创资源")
            }
            matchAll(haystack, keys)
        }
    }

    fun users(state: AppState, query: String): List<UserProfile> {
        val keys = tokens(query)
        if (keys.isEmpty()) return emptyList()
        return state.users.filter { user ->
            val haystack = "${user.name} ${user.handle} ${user.bio} ${user.badge} 机友 用户"
            matchAll(haystack, keys)
        }
    }

    /** 悬赏爆料列表：全部来自持久化 bounties，按“征集中优先、较新优先”排序。 */
    fun sortedBounties(state: AppState): List<Bounty> = state.bounties.sortedWith(
        compareBy<Bounty> { if (it.status == BountyStatus.OPEN) 0 else 1 }
            .thenByDescending { it.createdAt }
    )
}

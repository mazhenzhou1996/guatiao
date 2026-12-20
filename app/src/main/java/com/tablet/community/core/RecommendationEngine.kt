package com.tablet.community.core

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.min

/** All input collections must be a stable snapshot for the duration of a request. */
data class RecommendationContext(
    val userId: String = ME_ID,
    val interestWeights: Map<String, Double> = emptyMap(),
    val followedAuthorIds: Set<String> = emptySet(),
    val joinedCommunityIds: Set<String> = emptySet(),
    val seenPostIds: Set<String> = emptySet(),
    val hiddenPostIds: Set<String> = emptySet(),
    val blockedAuthorIds: Set<String> = emptySet(),
    val nowMillis: Long = System.currentTimeMillis()
)

data class RecommendationWeights(
    val interest: Double = 0.35,
    val quality: Double = 0.25,
    val freshness: Double = 0.20,
    val relationship: Double = 0.10,
    val exploration: Double = 0.10
) {
    init {
        val values = listOf(interest, quality, freshness, relationship, exploration)
        require(values.all { it.isFinite() && it >= 0.0 }) { "Weights must be finite and nonnegative" }
        require(abs(values.sum() - 1.0) < 0.0001) { "Weights must sum to 1" }
    }
}

data class ScoreBreakdown(
    val interest: Double,
    val quality: Double,
    val freshness: Double,
    val relationship: Double,
    val exploration: Double,
    val total: Double
)

data class RankedPost(
    val post: Post,
    val score: Double,
    val breakdown: ScoreBreakdown,
    val isOwnPost: Boolean = false,
    val isFallback: Boolean = false
)

data class RecommendationDiagnostics(
    val candidateCount: Int,
    val filteredSeen: Int,
    val filteredBlocked: Int,
    val ordinaryCreatorCount: Int,
    val ordinaryCreatorRatio: Double,
    val fallbackCount: Int,
    val returnedCount: Int = 0,
    val filteredInvalid: Int = 0,
    val filteredExpired: Int = 0,
    val duplicateIdCount: Int = 0,
    val fallbackCandidateCount: Int = 0,
    val authorCapRelaxedCount: Int = 0,
    val tagConstraintRelaxedCount: Int = 0,
    val coldStart: Boolean = false
)

data class RecommendationResult(
    val items: List<RankedPost>,
    val diagnostics: RecommendationDiagnostics
)

/** Limits are per returned page. Counts and ratios are validated at construction. */
data class RecommendationConfig(
    val weights: RecommendationWeights = RecommendationWeights(),
    val maxPostsPerAuthor: Int = 2,
    val maxSameTagConsecutive: Int = 2,
    val ordinaryCreatorFollowerThreshold: Int = 500,
    val ordinaryCreatorTargetRatio: Double = 0.50,
    // A global ceiling, intersected with the per-kind TTL. Resources retain their 30-day TTL.
    val maxCandidateAgeHours: Long = 24L * 30L,
    val excludeSeenPosts: Boolean = true,
    val includeOwnPosts: Boolean = true,
    val maxRelaxedPostsPerAuthor: Int = maxOf(maxPostsPerAuthor, 4),
    val allowStaleFallback: Boolean = true,
    val maxFallbackAgeHours: Long = 24L * 90L,
    // Local seed counts have no provenance. Opt in only when these counters are trustworthy.
    val useAggregateEngagement: Boolean = false,
    val ordinaryCreatorScoreTolerance: Double = 8.0,
    val allowTagRelaxation: Boolean = true
) {
    init {
        require(maxPostsPerAuthor > 0)
        require(maxRelaxedPostsPerAuthor >= maxPostsPerAuthor)
        require(maxSameTagConsecutive > 0)
        require(ordinaryCreatorFollowerThreshold >= 0)
        require(ordinaryCreatorTargetRatio.isFinite() && ordinaryCreatorTargetRatio in 0.0..1.0)
        require(maxCandidateAgeHours > 0L)
        require(maxFallbackAgeHours >= 0L)
        require(ordinaryCreatorScoreTolerance.isFinite() && ordinaryCreatorScoreTolerance in 0.0..100.0)
    }
}

private const val HOUR_MILLIS = 3_600_000.0
private const val MAX_TAGS = 12
private val LN_TWO = ln(2.0)

/** Normalization is shared by profiling, matching, channel selection and mixing. */
private fun normalizeTag(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFKC)
        .trim().trimStart('#').trim().lowercase(Locale.ROOT)

private fun normalizedTags(tags: List<String>): List<String> = tags.asSequence()
    .map(::normalizeTag).filter { it.isNotBlank() }.distinct().take(MAX_TAGS).toList()

private fun validTime(post: Post, now: Long): Boolean = now > 0L && post.createdAt > 0L &&
    (post.createdAt <= now || post.createdAt - now <= 300_000L)

private fun ageHours(post: Post, now: Long): Double =
    if (post.createdAt >= now) 0.0 else (now - post.createdAt).toDouble() / HOUR_MILLIS

private fun validIdentity(post: Post): Boolean = post.id.isNotBlank() && post.authorId.isNotBlank()

private fun lifetimeHours(kind: PostKind): Double = when (kind) {
    PostKind.QUESTION -> 72.0
    PostKind.IMAGE_TEXT -> 14.0 * 24.0
    PostKind.RESOURCE -> 30.0 * 24.0
    PostKind.BOUNTY -> 0.0
}

private fun fresh(post: Post, now: Long, config: RecommendationConfig): Boolean =
    ageHours(post, now) <= min(lifetimeHours(post.kind), config.maxCandidateAgeHours.toDouble())

private fun staleAllowed(post: Post, now: Long, config: RecommendationConfig): Boolean =
    config.allowStaleFallback &&
        (post.kind == PostKind.IMAGE_TEXT || post.kind == PostKind.RESOURCE) &&
        ageHours(post, now) <= config.maxFallbackAgeHours.toDouble()

private fun matchesTab(post: Post, tab: DiscoverTab): Boolean {
    if (post.kind == PostKind.BOUNTY) return false
    return when (tab) {
        DiscoverTab.RECOMMEND, DiscoverTab.HOT -> true
        DiscoverTab.GOSSIP -> post.communityId == "c_gossip"
        DiscoverTab.RESOURCE -> post.kind == PostKind.RESOURCE
        DiscoverTab.WOOL -> post.communityId == "c_wool" ||
            normalizedTags(post.tags).any { it.contains("羊毛") || it.contains("优惠") }
        DiscoverTab.ZHIHU -> post.kind == PostKind.QUESTION
    }
}

private fun permitted(post: Post, context: RecommendationContext, config: RecommendationConfig): Boolean =
    post.id !in context.hiddenPostIds && post.authorId !in context.blockedAuthorIds &&
        (!config.excludeSeenPosts || post.id !in context.seenPostIds) &&
        (config.includeOwnPosts || post.authorId != context.userId)

private fun cleanInterests(raw: Map<String, Double>): Map<String, Double> {
    val result = mutableMapOf<String, Double>()
    raw.forEach { (tag, value) ->
        val key = normalizeTag(tag)
        if (key.isNotBlank() && value.isFinite() && value > 0.0) {
            result[key] = maxOf(result[key] ?: 0.0, value.coerceAtMost(1.0))
        }
    }
    return result
}

object UserInterestEngine {
    /**
     * A post supplies a fixed total signal budget, split across unique tags.
     * Followed authors each supply at most 2 points, regardless of posting volume.
     * No event timestamps exist in this model: we do not pretend post age is interaction age.
     */
    fun buildContext(
        state: AppState,
        userId: String = ME_ID,
        nowMillis: Long = System.currentTimeMillis(),
        seenPostIds: Set<String> = emptySet(),
        hiddenPostIds: Set<String> = emptySet(),
        blockedAuthorIds: Set<String> = emptySet()
    ): RecommendationContext {
        val joined = if (userId == ME_ID) state.joinedCommunityIds.toSet() else emptySet()
        val followed = if (userId == ME_ID) state.followedUserIds - blockedAuthorIds else emptySet()
        val raw = mutableMapOf<String, Double>()
        fun add(tags: List<String>, budget: Double) {
            val normalized = normalizedTags(tags)
            if (normalized.isEmpty()) return
            val share = budget / normalized.size
            normalized.forEach { raw[it] = (raw[it] ?: 0.0) + share }
        }
        val followedTags = mutableMapOf<String, MutableSet<String>>()
        state.posts.distinctBy { it.id }.forEach { post ->
            if (!validIdentity(post) || !validTime(post, nowMillis) || post.kind == PostKind.BOUNTY ||
                post.authorId == userId || post.id in hiddenPostIds || post.authorId in blockedAuthorIds
            ) return@forEach
            // ByMe flags and AppState relationships belong only to ME_ID in the provided model.
            if (userId == ME_ID) {
                when {
                    post.favoritedByMe -> add(post.tags, 5.0)
                    post.likedByMe -> add(post.tags, 3.0)
                }
            }
            if (post.authorId in followed) {
                followedTags.getOrPut(post.authorId) { mutableSetOf() }.addAll(normalizedTags(post.tags))
            }
        }
        followedTags.values.forEach { add(it.sorted(), 2.0) }
        state.communities.distinctBy { it.id }.filter { it.id in joined }.forEach { add(it.tags, 2.5) }
        // Saturation retains evidence strength: one weak action no longer becomes weight 1.
        val weights = raw.mapValues { (_, value) -> (1.0 - exp(-value / 6.0)).coerceIn(0.0, 1.0) }
        return RecommendationContext(
            userId, weights, followed, joined, seenPostIds.toSet(), hiddenPostIds.toSet(),
            blockedAuthorIds.toSet(), nowMillis
        )
    }
}

private fun halfLife(kind: PostKind): Double = when (kind) {
    PostKind.QUESTION, PostKind.BOUNTY -> 24.0
    PostKind.IMAGE_TEXT -> 72.0
    PostKind.RESOURCE -> 240.0
}

private fun freshnessScore(post: Post, now: Long): Double =
    exp(-LN_TWO * ageHours(post, now) / halfLife(post.kind)).coerceIn(0.0, 1.0)

private fun commentCount(post: Post, userId: String?): Int = post.comments.asSequence()
    .filter { it.content.isNotBlank() && it.authorId.isNotBlank() && (userId == null || it.authorId == userId) }
    .distinctBy { if (it.id.isNotBlank()) "id:${it.id}" else "body:${it.authorId}:${it.content.trim()}" }
    .count()

/** All five dimensions and the output remain finite even with dirty aggregate counters. */
private fun qualityScore(post: Post, userId: String, config: RecommendationConfig): Double {
    val weighted: Double
    val denominator: Double
    if (config.useAggregateEngagement) {
        weighted = post.likes.coerceAtLeast(0).toDouble() +
            post.favorites.coerceAtLeast(0).toDouble() * 3.5 + commentCount(post, null) * 4.0
        denominator = ln(241.0)
    } else {
        weighted = (if (userId == ME_ID && post.likedByMe) 1.0 else 0.0) +
            (if (userId == ME_ID && post.favoritedByMe) 3.5 else 0.0) +
            commentCount(post, userId).coerceAtMost(3) * 4.0
        denominator = ln(17.5)
    }
    val engagement = (ln(1.0 + weighted) / denominator).coerceIn(0.0, 1.0)
    val titleLength = post.title.trim().length
    val contentLength = post.content.trim().length
    val completeness = when {
        titleLength >= 8 && contentLength >= 80 -> 1.0
        titleLength >= 5 && contentLength >= 30 -> 0.7
        titleLength > 0 || contentLength > 0 -> 0.35
        else -> 0.0
    }
    val format = when {
        post.kind == PostKind.RESOURCE && (contentLength > 0 || !post.refId.isNullOrBlank()) -> 1.0
        post.media.isNotEmpty() || post.video != null -> 0.8
        else -> 0.0
    }
    // Interaction counts are a weak heuristic, not a measured quality or click-through rate.
    return (engagement * 0.25 + completeness * 0.65 + format * 0.10).coerceIn(0.0, 1.0)
}

private val rankedOrder = compareByDescending<RankedPost> { it.score }
    .thenByDescending { it.post.createdAt }.thenBy { it.post.id }

class FeedRecommendationEngine(private val config: RecommendationConfig = RecommendationConfig()) {
    fun recommend(
        state: AppState,
        context: RecommendationContext,
        limit: Int = 20,
        tab: DiscoverTab = DiscoverTab.RECOMMEND
    ): RecommendationResult {
        if (limit <= 0) return RecommendationResult(emptyList(), RecommendationDiagnostics(0, 0, 0, 0, 0.0, 0))
        val interests = cleanInterests(context.interestWeights)
        val communityTags = state.communities.associate { it.id to normalizedTags(it.tags) }
        val seenIds = HashSet<String>()
        val unique = mutableListOf<Post>()
        var duplicates = 0
        var invalid = 0
        var blocked = 0
        var seen = 0
        var expired = 0
        state.posts.forEach { post ->
            // First record wins; no conflicting copies are silently merged.
            if (!seenIds.add(post.id)) { duplicates++; return@forEach }
            if (!validIdentity(post) || !validTime(post, context.nowMillis)) { invalid++; return@forEach }
            unique += post
        }
        val authorCounts = unique.asSequence().filter { it.kind != PostKind.BOUNTY }
            .groupingBy { it.authorId }.eachCount()
        val candidates = mutableListOf<RankedPost>()
        val fallback = mutableListOf<RankedPost>()
        val weights = weightsFor(tab, interests.isEmpty())
        unique.forEach { post ->
            if (!matchesTab(post, tab)) return@forEach
            if (post.id in context.hiddenPostIds || post.authorId in context.blockedAuthorIds) {
                blocked++; return@forEach
            }
            if (config.excludeSeenPosts && post.id in context.seenPostIds) { seen++; return@forEach }
            if (!config.includeOwnPosts && post.authorId == context.userId) return@forEach
            val isFresh = fresh(post, context.nowMillis, config)
            if (!isFresh && !staleAllowed(post, context.nowMillis, config)) { expired++; return@forEach }
            val b = score(post, context, interests, communityTags[post.communityId].orEmpty(), authorCounts[post.authorId] ?: 0, weights)
            val item = RankedPost(post, b.total, b, post.authorId == context.userId, !isFresh)
            if (isFresh) candidates += item else fallback += item
        }
        candidates.sortWith(rankedOrder)
        // Stale fallback is explicit and recent-first; its real score is still reported.
        fallback.sortWith(compareByDescending<RankedPost> { it.post.createdAt }.thenBy { it.post.id })
        val mixed = FeedMixer(config).mixDetailed(candidates + fallback, state, limit)
        val users = state.users.associateBy { it.id }
        val ordinary = mixed.items.count { isOrdinary(it.post.authorId, users, config) }
        return RecommendationResult(mixed.items, RecommendationDiagnostics(
            candidateCount = candidates.size,
            filteredSeen = seen,
            filteredBlocked = blocked,
            ordinaryCreatorCount = ordinary,
            ordinaryCreatorRatio = if (mixed.items.isEmpty()) 0.0 else ordinary.toDouble() / mixed.items.size,
            fallbackCount = mixed.items.count { it.isFallback },
            returnedCount = mixed.items.size,
            filteredInvalid = invalid,
            filteredExpired = expired,
            duplicateIdCount = duplicates,
            fallbackCandidateCount = fallback.size,
            authorCapRelaxedCount = mixed.authorRelaxations,
            tagConstraintRelaxedCount = mixed.tagRelaxations,
            coldStart = interests.isEmpty()
        ))
    }

    private fun score(
        post: Post,
        context: RecommendationContext,
        interests: Map<String, Double>,
        communityTags: List<String>,
        authorPostCount: Int,
        weights: RecommendationWeights
    ): ScoreBreakdown {
        fun affinity(tags: List<String>): Double {
            if (tags.isEmpty()) return 0.0
            // Only the strongest three matches count. Extra tags cannot overflow the score.
            return tags.map { interests[it] ?: 0.0 }.sortedDescending().take(3).sum() / min(3, tags.size)
        }
        val interest = if (interests.isEmpty()) 0.35 else {
            val postTags = normalizedTags(post.tags)
            val communityAffinity = affinity(communityTags)
            when {
                postTags.isEmpty() -> 0.6 * communityAffinity
                communityTags.isEmpty() -> affinity(postTags)
                else -> 0.8 * affinity(postTags) + 0.2 * communityAffinity
            }.coerceIn(0.0, 1.0)
        }
        val quality = qualityScore(post, context.userId, config)
        val freshness = freshnessScore(post, context.nowMillis)
        val relationship = when {
            post.authorId in context.followedAuthorIds -> 1.0
            post.communityId in context.joinedCommunityIds -> 0.75
            else -> 0.20
        }
        // Continuous decay avoids an abrupt exposure cliff at exactly 48 hours.
        val exploration = ((if (authorPostCount <= 3) 1.0 else 0.25) * 0.65 +
            exp(-LN_TWO * ageHours(post, context.nowMillis) / 48.0) * 0.35).coerceIn(0.0, 1.0)
        val total = (interest * weights.interest + quality * weights.quality +
            freshness * weights.freshness + relationship * weights.relationship +
            exploration * weights.exploration) * 100.0
        return ScoreBreakdown(interest, quality, freshness, relationship, exploration, total.coerceIn(0.0, 100.0))
    }

    private fun weightsFor(tab: DiscoverTab, coldStart: Boolean): RecommendationWeights {
        val w = when (tab) {
            DiscoverTab.RECOMMEND -> config.weights
            DiscoverTab.HOT -> RecommendationWeights(0.15, 0.45, 0.30, 0.05, 0.05)
            DiscoverTab.GOSSIP -> RecommendationWeights(0.20, 0.30, 0.35, 0.05, 0.10)
            DiscoverTab.RESOURCE -> RecommendationWeights(0.20, 0.40, 0.20, 0.10, 0.10)
            DiscoverTab.WOOL -> RecommendationWeights(0.20, 0.35, 0.30, 0.05, 0.10)
            DiscoverTab.ZHIHU -> RecommendationWeights(0.20, 0.45, 0.25, 0.05, 0.05)
        }
        return if (!coldStart) w else RecommendationWeights(
            0.0, w.quality + w.interest * 0.25, w.freshness + w.interest * 0.50,
            w.relationship, w.exploration + w.interest * 0.25
        )
    }
}

private fun isOrdinary(authorId: String, users: Map<String, UserProfile>, config: RecommendationConfig): Boolean =
    (users[authorId]?.followers?.coerceAtLeast(0) ?: 0) < config.ordinaryCreatorFollowerThreshold

internal data class MixResult(val items: List<RankedPost>, val authorRelaxations: Int, val tagRelaxations: Int)

class FeedMixer(private val config: RecommendationConfig = RecommendationConfig()) {
    /** Input is ranked in priority order. Fresh entries always precede stale fallback. */
    fun mix(ranked: List<RankedPost>, state: AppState, limit: Int): List<RankedPost> =
        mixDetailed(ranked, state, limit).items

    internal fun mixDetailed(ranked: List<RankedPost>, state: AppState, limit: Int): MixResult {
        if (limit <= 0 || ranked.isEmpty()) return MixResult(emptyList(), 0, 0)
        val remaining = ranked.asSequence().filter { validIdentity(it.post) && it.score.isFinite() }
            .distinctBy { it.post.id }.toMutableList()
        val users = state.users.associateBy { it.id }
        val tags = HashMap<String, String>()
        fun primaryTag(item: RankedPost): String = tags.getOrPut(item.post.id) {
            item.post.tags.asSequence().map(::normalizeTag).firstOrNull { it.isNotBlank() }.orEmpty()
        }
        val counts = mutableMapOf<String, Int>()
        val selected = mutableListOf<RankedPost>()
        var ordinaryCount = 0
        var lastTag = ""
        var tagRun = 0
        var authorRelaxations = 0
        var tagRelaxations = 0
        fun tagAllowed(item: RankedPost): Boolean {
            val tag = primaryTag(item)
            return tag.isBlank() || tag != lastTag || tagRun < config.maxSameTagConsecutive
        }
        fun choose(fallbackOnly: Boolean, enforceTag: Boolean): Int {
            var cap = config.maxPostsPerAuthor
            fun eligible(item: RankedPost): Boolean = item.isFallback == fallbackOnly &&
                (counts[item.post.authorId] ?: 0) < cap && (!enforceTag || tagAllowed(item))
            var best = remaining.indexOfFirst { eligible(it) }
            if (best < 0) {
                val minimumCount = remaining.asSequence().filter {
                    it.isFallback == fallbackOnly &&
                        (counts[it.post.authorId] ?: 0) < config.maxRelaxedPostsPerAuthor &&
                        (!enforceTag || tagAllowed(it))
                }.minOfOrNull { counts[it.post.authorId] ?: 0 } ?: return -1
                cap = maxOf(config.maxPostsPerAuthor, minimumCount + 1)
                best = remaining.indexOfFirst { eligible(it) }
            }
            if (best < 0) return -1
            val bestItem = remaining[best]
            val ordinaryTarget = floor((selected.size + 1) * config.ordinaryCreatorTargetRatio).toInt()
            if (ordinaryCount >= ordinaryTarget) return best
            val ordinary = remaining.indexOfFirst {
                eligible(it) && it.isFallback == bestItem.isFallback &&
                    isOrdinary(it.post.authorId, users, config) &&
                    bestItem.score - it.score <= config.ordinaryCreatorScoreTolerance
            }
            return if (ordinary >= 0) ordinary else best
        }
        while (selected.size < limit && remaining.isNotEmpty()) {
            // Exhaust allowed fresh choices before considering old fallback content.
            // Each choice uses a fixed number of scans, independent of the configured author cap.
            var index = choose(false, true)
            if (index < 0 && config.allowTagRelaxation) index = choose(false, false)
            if (index < 0) index = choose(true, true)
            if (index < 0 && config.allowTagRelaxation) index = choose(true, false)
            if (index < 0) break
            val item = remaining.removeAt(index)
            val oldCount = counts[item.post.authorId] ?: 0
            if (oldCount >= config.maxPostsPerAuthor) authorRelaxations++
            if (!tagAllowed(item)) tagRelaxations++
            counts[item.post.authorId] = oldCount + 1
            val tag = primaryTag(item)
            tagRun = if (tag.isNotBlank() && tag == lastTag) tagRun + 1 else if (tag.isBlank()) 0 else 1
            lastTag = tag
            if (isOrdinary(item.post.authorId, users, config)) ordinaryCount++
            selected += item
        }
        return MixResult(selected, authorRelaxations, tagRelaxations)
    }
}

class CommunityRankingEngine(private val config: RecommendationConfig = RecommendationConfig()) {
    fun rankAll(
        state: AppState,
        nowMillis: Long = System.currentTimeMillis(),
        limit: Int = 20,
        context: RecommendationContext = RecommendationContext(nowMillis = nowMillis)
    ): List<Post> = rankInternal(state, null, nowMillis, limit, context)

    fun rank(
        state: AppState,
        communityId: String,
        nowMillis: Long = System.currentTimeMillis(),
        limit: Int = 20,
        context: RecommendationContext = RecommendationContext(nowMillis = nowMillis)
    ): List<Post> = rankInternal(state, communityId, nowMillis, limit, context)

    private fun rankInternal(state: AppState, communityId: String?, now: Long, limit: Int, context: RecommendationContext): List<Post> {
        if (limit <= 0) return emptyList()
        // One pass over posts; missing community metadata does not make posts disappear.
        return state.posts.asSequence().distinctBy { it.id }
            .filter { communityId == null || it.communityId == communityId }
            .filter { validIdentity(it) && validTime(it, now) && it.kind != PostKind.BOUNTY && permitted(it, context, config) }
            .filter { fresh(it, now, config) }
            .map { it to rankScoreForUser(it, now, context.userId) }
            .sortedWith(compareByDescending<Pair<Post, Double>> { it.second }
                .thenByDescending { it.first.createdAt }.thenBy { it.first.id })
            .take(limit).map { it.first }.toList()
    }

    fun rankScore(post: Post, nowMillis: Long): Double = rankScoreForUser(post, nowMillis, ME_ID)

    private fun rankScoreForUser(post: Post, nowMillis: Long, userId: String): Double {
        if (!validIdentity(post) || !validTime(post, nowMillis) || post.kind == PostKind.BOUNTY) return 0.0
        val freshness = exp(-LN_TWO * ageHours(post, nowMillis) / 96.0)
        return (qualityScore(post, userId, config) * 0.65 + freshness * 0.35).coerceIn(0.0, 1.0)
    }
}

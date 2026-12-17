package com.tablet.community.core

/**
 * 案件结构预留（仅数据结构）。
 *
 * 重要边界：
 * - 陪审与 AI 审核在 V1 内测版中【不运行、不开放入口、不参与任何帖子 / 悬赏 / 资源流程】。
 * - 这里只保留案件、当事人、证据、陪审席位、AI 审核席位的最小字段，方便后续立项时评估。
 * - 礼仪测试、二创、现金悬赏、背景认证不在本版本数据结构或功能范围内。
 */
enum class CaseKind(val label: String) {
    CONTENT_APPEAL("内容申诉（预留）"),
    BOUNTY_DISPUTE("悬赏争议（预留）")
}

enum class CaseStage(val label: String) {
    RESERVED("仅预留结构"),
    EVIDENCE_COLLECTION("证据收集（未启用）"),
    JURY_PENDING("陪审团（未启用）"),
    AI_REVIEW_PENDING("AI 审核（未启用）"),
    CLOSED("已结案（未启用）")
}

enum class CasePartyRole(val label: String) {
    CLAIMANT("申诉方"),
    RESPONDENT("被申诉方"),
    WITNESS("见证人")
}

data class CaseParty(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: CasePartyRole = CasePartyRole.CLAIMANT
)

data class CaseEvidence(
    val id: String = "",
    val caseId: String = "",
    val submittedBy: String = "",
    val summary: String = "",
    val attachmentRef: String? = null,
    val submittedAt: Long = 0L
)

/** 陪审席位：V1 仅占位，enabled 恒为 false，不提供报名、投票或裁决能力。 */
data class JurySlot(
    val enabled: Boolean = false,
    val requiredJurorCount: Int = 0,
    val assignedJurorIds: List<String> = emptyList(),
    val note: String = "预留：陪审机制未开放，未接入任何业务流程"
)

/** AI 审核席位：V1 仅占位，未配置模型、密钥或自动裁决能力。 */
data class AiReviewSlot(
    val enabled: Boolean = false,
    val modelId: String? = null,
    val requestedAt: Long? = null,
    val verdict: String? = null,
    val note: String = "预留：AI 审核未开放，未配置模型与密钥"
)

data class CaseFile(
    val id: String = "",
    val kind: CaseKind = CaseKind.CONTENT_APPEAL,
    val stage: CaseStage = CaseStage.RESERVED,
    val title: String = "",
    val summary: String = "",
    val parties: List<CaseParty> = emptyList(),
    val evidence: List<CaseEvidence> = emptyList(),
    val jury: JurySlot = JurySlot(),
    val aiReview: AiReviewSlot = AiReviewSlot(),
    val createdAt: Long = 0L,
    val structureOnly: Boolean = true,
    val notice: String = "案件结构仅作预留，V1 不运行陪审与 AI 审核"
)

object CaseStructureReservation {
    /** 与界面保持一致的开关：V1 永远为 false。 */
    const val OPERATIONAL: Boolean = false

    fun template(now: Long = 0L): CaseFile = CaseFile(
        id = "case_structure_template",
        kind = CaseKind.CONTENT_APPEAL,
        stage = CaseStage.RESERVED,
        title = "案件结构预留样例（不进入业务流程）",
        summary = "仅用于说明后续可能需要的案件字段，当前不可创建、不可流转。",
        parties = emptyList(),
        evidence = emptyList(),
        jury = JurySlot(),
        aiReview = AiReviewSlot(),
        createdAt = now,
        structureOnly = true
    )
}

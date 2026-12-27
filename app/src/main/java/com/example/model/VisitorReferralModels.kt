package com.example.model

/**
 * Visitor & Sales Rep Referral Club state for tracking commissions,
 * active shop signups, and commission bonuses.
 */
data class VisitorReferralState(
    val visitorName: String = "ویزیتور ارشد (آل یاسین و بوتیک)",
    val visitorCode: String = "AFRI-VIP-992",
    val activeShopsCount: Int = 14,
    val monthlyCommissionToman: Long = 4_850_000L,
    val pendingPayoutToman: Long = 1_200_000L,
    val referralLink: String = "https://afrinova.app/ref/AFRI-VIP-992",
)

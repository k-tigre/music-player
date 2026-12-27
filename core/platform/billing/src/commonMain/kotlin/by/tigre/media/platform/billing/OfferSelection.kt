package by.tigre.media.platform.billing

enum class TrialUnit {
    Day,
    Week,
    Month,
}

data class TrialDuration(
    val unit: TrialUnit,
    val count: Int,
)

fun preferredOffersByBasePlan(
    offers: List<OfferUi>,
    allowTrial: Boolean = true,
): List<OfferUi> =
    offers
        .groupBy { it.basePlanId }
        .values
        .map { group ->
            if (allowTrial) {
                group.firstOrNull { it.hasFreeTrial } ?: group.first()
            } else {
                group.firstOrNull { !it.hasFreeTrial } ?: group.first()
            }
        }

fun parseTrialDuration(period: String?): TrialDuration? {
    val value = period?.uppercase()?.trim().orEmpty()
    if (value.isEmpty()) return null
    val match = ISO_PERIOD.matchEntire(value) ?: return null
    val count = match.groupValues[1].toIntOrNull() ?: return null
    if (count <= 0) return null
    val unit = when (match.groupValues[2]) {
        "D" -> TrialUnit.Day
        "W" -> TrialUnit.Week
        "M" -> TrialUnit.Month
        else -> return null
    }
    return TrialDuration(unit = unit, count = count)
}

private val ISO_PERIOD = Regex("""P(\d+)([DWM])""")

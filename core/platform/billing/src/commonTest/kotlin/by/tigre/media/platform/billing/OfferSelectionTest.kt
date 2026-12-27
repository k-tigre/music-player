package by.tigre.media.platform.billing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OfferSelectionTest {

    @Test
    fun prefersTrialOfferForTheSameBasePlan() {
        val base = offer(basePlanId = "eq-main", token = "base", hasFreeTrial = false)
        val trial = offer(basePlanId = "eq-main", token = "trial", hasFreeTrial = true)

        val selected = preferredOffersByBasePlan(listOf(base, trial))

        assertEquals(listOf("trial"), selected.map { it.offerToken })
    }

    @Test
    fun skipsTrialOfferWhenTrialIsNotAllowed() {
        val base = offer(basePlanId = "eq-main", token = "base", hasFreeTrial = false)
        val trial = offer(basePlanId = "eq-main", token = "trial", hasFreeTrial = true)

        val selected = preferredOffersByBasePlan(
            offers = listOf(base, trial),
            allowTrial = false,
        )

        assertEquals(listOf("base"), selected.map { it.offerToken })
    }

    @Test
    fun keepsSeparateBasePlans() {
        val monthly = offer(basePlanId = "monthly-music-plus", token = "month")
        val yearly = offer(basePlanId = "yearly-music-plus", token = "year")

        val selected = preferredOffersByBasePlan(listOf(yearly, monthly))

        assertEquals(setOf("month", "year"), selected.map { it.offerToken }.toSet())
    }

    @Test
    fun parsesIsoTrialDurations() {
        assertEquals(TrialDuration(TrialUnit.Day, 7), parseTrialDuration("P7D"))
        assertEquals(TrialDuration(TrialUnit.Week, 1), parseTrialDuration("P1W"))
        assertEquals(TrialDuration(TrialUnit.Month, 1), parseTrialDuration("P1M"))
        assertNull(parseTrialDuration(null))
        assertNull(parseTrialDuration("P1Y"))
    }

    private fun offer(
        basePlanId: String,
        token: String,
        hasFreeTrial: Boolean = false,
    ) = OfferUi(
        basePlanId = basePlanId,
        formattedPrice = "$0.99",
        offerToken = token,
        hasFreeTrial = hasFreeTrial,
    )
}

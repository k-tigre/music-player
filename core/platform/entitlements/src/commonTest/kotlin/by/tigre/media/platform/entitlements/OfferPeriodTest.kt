package by.tigre.media.platform.entitlements

import kotlin.test.Test
import kotlin.test.assertEquals

class OfferPeriodTest {

    @Test
    fun prefersPlayBillingPeriodOverBasePlanId() {
        assertEquals(
            SubscriptionPeriod.Monthly,
            resolveOfferPeriod(billingPeriod = "P1M", basePlanId = "eq-main"),
        )
        assertEquals(
            SubscriptionPeriod.Yearly,
            resolveOfferPeriod(billingPeriod = "P1Y", basePlanId = "eq-main"),
        )
    }

    @Test
    fun fallsBackToBasePlanIdWhenBillingPeriodMissing() {
        assertEquals(
            SubscriptionPeriod.Yearly,
            resolveOfferPeriod(billingPeriod = null, basePlanId = "yearly-music-pro"),
        )
        assertEquals(
            SubscriptionPeriod.Unknown,
            resolveOfferPeriod(billingPeriod = null, basePlanId = "eq-main"),
        )
    }
}

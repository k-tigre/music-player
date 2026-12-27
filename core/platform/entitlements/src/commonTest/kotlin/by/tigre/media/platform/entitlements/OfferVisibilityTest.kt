package by.tigre.media.platform.entitlements

import by.tigre.media.platform.billing.OfferUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OfferVisibilityTest {

    @Test
    fun legacyMonthlyPlusHidesMonthlyV2KeepsYearlyV2() {
        val visible = visibleOffersForProduct(
            productId = SkuIds.Music.PLUS_V2,
            offers = plusV2Offers(),
            tier = Tier.Plus,
            ownedBasePlanIds = mapOf(SkuIds.Music.PLUS to "monthly-music-plus"),
            plusSkus = SkuIds.Music.plusFamily,
            proSkus = SkuIds.Music.proFamily,
        )

        assertEquals(listOf("yearly-music-plus-v2"), visible.map { it.basePlanId })
    }

    @Test
    fun legacyYearlyPlusHidesAllPlusV2Offers() {
        val visible = visibleOffersForProduct(
            productId = SkuIds.Music.PLUS_V2,
            offers = plusV2Offers(),
            tier = Tier.Plus,
            ownedBasePlanIds = mapOf(SkuIds.Music.PLUS to "yearly-music-plus"),
            plusSkus = SkuIds.Music.plusFamily,
            proSkus = SkuIds.Music.proFamily,
        )

        assertTrue(visible.isEmpty())
    }

    @Test
    fun legacyProHidesPlusV2Offers() {
        val visible = visibleOffersForProduct(
            productId = SkuIds.Music.PLUS_V2,
            offers = plusV2Offers(),
            tier = Tier.Pro,
            ownedBasePlanIds = mapOf(SkuIds.Music.PRO to "yearly-music-pro"),
            plusSkus = SkuIds.Music.plusFamily,
            proSkus = SkuIds.Music.proFamily,
        )

        assertTrue(visible.isEmpty())
    }

    @Test
    fun freeTierShowsAllPlusV2Offers() {
        val visible = visibleOffersForProduct(
            productId = SkuIds.Music.PLUS_V2,
            offers = plusV2Offers(),
            tier = Tier.Free,
            ownedBasePlanIds = emptyMap(),
            plusSkus = SkuIds.Music.plusFamily,
            proSkus = SkuIds.Music.proFamily,
        )

        assertEquals(
            listOf("monthly-music-plus-v2", "yearly-music-plus-v2"),
            visible.map { it.basePlanId },
        )
    }

    private fun plusV2Offers() = listOf(
        offer("monthly-music-plus-v2"),
        offer("yearly-music-plus-v2"),
    )

    private fun offer(basePlanId: String) = OfferUi(
        basePlanId = basePlanId,
        formattedPrice = "$0.99",
        offerToken = basePlanId,
    )
}

package by.tigre.media.platform.entitlements

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TierResolveTest {

    @Test
    fun proIncludesPlus() {
        assertTrue(Tier.Pro.includes(Tier.Plus))
        assertTrue(Tier.Pro.includes(Tier.Pro))
        assertFalse(Tier.Plus.includes(Tier.Pro))
    }

    @Test
    fun freePlaylistLimitIs3() {
        assertEquals(3, EntitlementLimits.defaultPlaylistLimit(Tier.Free))
    }

    @Test
    fun homeWidgetRequiresPro() {
        assertEquals(Tier.Pro, Feature.HomeWidget.minTier())
    }

    @Test
    fun equalizerRequiresPlus() {
        assertEquals(Tier.Plus, Feature.Equalizer.minTier())
    }

    @Test
    fun eqDeviceProfilesRequiresPro() {
        assertEquals(Tier.Pro, Feature.EqDeviceProfiles.minTier())
    }

    @Test
    fun musicProSubscriptionResolvesPro() {
        assertEquals(
            Tier.Pro,
            resolveTier(setOf(SkuIds.Music.PRO), AppSku.Music),
        )
    }

    @Test
    fun audioBookPlusSubscriptionResolvesPlus() {
        assertEquals(
            Tier.Plus,
            resolveTier(setOf(SkuIds.AudioBook.PLUS), AppSku.AudioBook),
        )
    }

    @Test
    fun proWinsWhenBothSubscriptionsAreActive() {
        assertEquals(
            Tier.Pro,
            resolveTier(
                setOf(SkuIds.AudioBook.PLUS, SkuIds.AudioBook.PRO),
                AppSku.AudioBook,
            ),
        )
    }

    @Test
    fun otherAppSubscriptionsResolveFree() {
        assertEquals(
            Tier.Free,
            resolveTier(setOf(SkuIds.AudioBook.PRO), AppSku.Music),
        )
    }

    @Test
    fun musicPlusV2ResolvesPlus() {
        assertEquals(
            Tier.Plus,
            resolveTier(setOf("music_plus_v2"), AppSku.Music),
        )
    }

    @Test
    fun musicProV2ResolvesPro() {
        assertEquals(
            Tier.Pro,
            resolveTier(setOf("music_pro_v2"), AppSku.Music),
        )
    }

    @Test
    fun audioBookPlusV2ResolvesPlus() {
        assertEquals(
            Tier.Plus,
            resolveTier(setOf("audiobook_plus_v2"), AppSku.AudioBook),
        )
    }

    @Test
    fun audioBookProV2ResolvesPro() {
        assertEquals(
            Tier.Pro,
            resolveTier(setOf("audiobook_pro_v2"), AppSku.AudioBook),
        )
    }

    @Test
    fun mixedLegacyPlusAndV2ProResolvesPro() {
        assertEquals(
            Tier.Pro,
            resolveTier(setOf("music_plus", "music_pro_v2"), AppSku.Music),
        )
    }

    @Test
    fun otherAppV2SubscriptionsResolveFree() {
        assertEquals(
            Tier.Free,
            resolveTier(setOf("audiobook_pro_v2"), AppSku.Music),
        )
    }
}

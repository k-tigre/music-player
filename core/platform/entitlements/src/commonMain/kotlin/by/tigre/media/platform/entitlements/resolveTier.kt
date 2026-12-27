package by.tigre.media.platform.entitlements

fun resolveTier(productIds: Set<String>, app: AppSku): Tier {
    val (plusFamily, proFamily) = when (app) {
        AppSku.AudioBook -> SkuIds.AudioBook.plusFamily to SkuIds.AudioBook.proFamily
        AppSku.Music -> SkuIds.Music.plusFamily to SkuIds.Music.proFamily
    }
    return when {
        proFamily.any { it in productIds } -> Tier.Pro
        plusFamily.any { it in productIds } -> Tier.Plus
        else -> Tier.Free
    }
}

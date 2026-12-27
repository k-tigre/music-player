package by.tigre.media.platform.entitlements

import by.tigre.media.platform.billing.OfferUi

fun visibleOffersForProduct(
    productId: String,
    offers: List<OfferUi>,
    tier: Tier,
    ownedBasePlanIds: Map<String, String>,
    plusSkus: Collection<String>,
    proSkus: Collection<String>,
): List<OfferUi> {
    if (productId in plusSkus && tier.includes(Tier.Pro)) {
        return emptyList()
    }
    val ownsProduct = when (productId) {
        in plusSkus -> tier.includes(Tier.Plus)
        in proSkus -> tier.includes(Tier.Pro)
        else -> productId in ownedBasePlanIds
    }
    if (!ownsProduct) return offers
    val familySkus = when (productId) {
        in plusSkus -> plusSkus
        in proSkus -> proSkus
        else -> listOf(productId)
    }
    val ownedBasePlanId = familySkus.firstNotNullOfOrNull { ownedBasePlanIds[it] }
    return offers.filter { offer ->
        shouldShowOfferForOwnedSubscription(
            offerBasePlanId = offer.basePlanId,
            ownedBasePlanId = ownedBasePlanId,
        )
    }
}

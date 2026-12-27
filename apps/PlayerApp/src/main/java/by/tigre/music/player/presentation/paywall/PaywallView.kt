package by.tigre.music.player.presentation.paywall

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.tigre.media.platform.billing.BillingStoreAvailability
import by.tigre.media.platform.billing.OfferUi
import by.tigre.media.platform.billing.ProductUi
import by.tigre.media.platform.billing.TrialUnit
import by.tigre.media.platform.billing.parseTrialDuration
import by.tigre.media.platform.billing.preferredOffersByBasePlan
import by.tigre.media.platform.entitlements.SkuIds
import by.tigre.media.platform.entitlements.SubscriptionPeriod
import by.tigre.media.platform.entitlements.Tier
import by.tigre.media.platform.entitlements.resolveOfferPeriod
import by.tigre.media.platform.entitlements.visibleOffersForProduct
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.music.player.R
import by.tigre.music.player.core.di.PaywallSection

class PaywallView(
    private val component: PaywallComponent,
    private val initialSection: PaywallSection,
) : ComposableView {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Draw(modifier: Modifier) {
        val storeAvailability by component.storeAvailability.collectAsState()
        val plusProduct by component.plusProduct.collectAsState()
        val proProduct by component.proProduct.collectAsState()
        val coffeeTip by component.coffeeTip.collectAsState()
        val pizzaTip by component.pizzaTip.collectAsState()
        val tier by component.tier.collectAsState()
        val ownedBasePlanIds by component.ownedBasePlanIds.collectAsState()
        val thanks by component.thanks.collectAsState()
        val scrollState = rememberScrollState()
        val plansSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val thanksSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var showPlansSheet by remember { mutableStateOf(true) }
        var showThanksSheet by remember { mutableStateOf(false) }

        LaunchedEffect(thanks) {
            if (thanks == null) return@LaunchedEffect
            if (showPlansSheet) {
                runCatching { plansSheetState.hide() }
                showPlansSheet = false
            }
            showThanksSheet = true
        }

        if (showPlansSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    if (thanks == null) component.dismiss()
                },
                sheetState = plansSheetState,
                modifier = modifier,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PlansContent(
                        storeAvailability = storeAvailability,
                        plusProduct = plusProduct,
                        proProduct = proProduct,
                        coffeeTip = coffeeTip,
                        pizzaTip = pizzaTip,
                        tier = tier,
                        ownedBasePlanIds = ownedBasePlanIds,
                    )
                }
            }
        }

        if (showThanksSheet && thanks != null) {
            ModalBottomSheet(
                onDismissRequest = component::dismiss,
                sheetState = thanksSheetState,
                modifier = modifier,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                        .padding(bottom = 16.dp),
                ) {
                    ThanksContent(thanks!!)
                }
            }
        }
    }

    @Composable
    private fun PlansContent(
        storeAvailability: BillingStoreAvailability,
        plusProduct: ProductUi?,
        proProduct: ProductUi?,
        coffeeTip: ProductUi?,
        pizzaTip: ProductUi?,
        tier: Tier,
        ownedBasePlanIds: Map<String, String>,
    ) {
        Text(stringResource(R.string.paywall_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.paywall_benefits),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (storeAvailability == BillingStoreAvailability.Unavailable) {
            Text(
                stringResource(R.string.billing_store_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            if (initialSection == PaywallSection.Tips) {
                TipsSection(coffeeTip, pizzaTip)
                HorizontalDivider()
            }
            Text(stringResource(R.string.paywall_plans_heading), style = MaterialTheme.typography.titleMedium)
            SubscriptionPlans(plusProduct, proProduct, tier, ownedBasePlanIds)
            if (initialSection != PaywallSection.Tips) {
                HorizontalDivider()
                TipsSection(coffeeTip, pizzaTip)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (storeAvailability != BillingStoreAvailability.Unavailable) {
                OutlinedButton(onClick = component::restorePurchases, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.paywall_restore))
                }
            }
            OutlinedButton(onClick = component::dismiss, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.paywall_maybe_later))
            }
        }
    }

    @Composable
    private fun ThanksContent(thanks: PaywallThanks) {
        val emoji = when (thanks) {
            PaywallThanks.Coffee -> "☕"
            PaywallThanks.Pizza -> "🍕"
            PaywallThanks.Subscription -> "✨"
        }
        val title = when (thanks) {
            PaywallThanks.Coffee -> stringResource(R.string.paywall_thanks_title_coffee)
            PaywallThanks.Pizza -> stringResource(R.string.paywall_thanks_title_pizza)
            PaywallThanks.Subscription -> stringResource(R.string.paywall_thanks_title_subscription)
        }
        val message = when (thanks) {
            PaywallThanks.Coffee -> stringResource(R.string.paywall_thanks_message_coffee)
            PaywallThanks.Pizza -> stringResource(R.string.paywall_thanks_message_pizza)
            PaywallThanks.Subscription -> stringResource(R.string.paywall_thanks_message_subscription)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = emoji, fontSize = 56.sp)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = component::dismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.paywall_thanks_done))
            }
        }
    }

    @Composable
    private fun SubscriptionPlans(
        plusProduct: ProductUi?,
        proProduct: ProductUi?,
        tier: Tier,
        ownedBasePlanIds: Map<String, String>,
    ) {
        val plusOffers = visiblePaywallOffers(
            product = plusProduct,
            tier = tier,
            ownedBasePlanIds = ownedBasePlanIds,
        )
        val proOffers = visiblePaywallOffers(
            product = proProduct,
            tier = tier,
            ownedBasePlanIds = ownedBasePlanIds,
        )
        val availablePeriods = (plusOffers + proOffers)
            .map { resolveOfferPeriod(it.billingPeriod, it.basePlanId) }
            .filter { it != SubscriptionPeriod.Unknown }
            .distinct()
        var selectedPeriod by remember { mutableStateOf(SubscriptionPeriod.Yearly) }
        LaunchedEffect(availablePeriods) {
            if (availablePeriods.isEmpty()) return@LaunchedEffect
            if (selectedPeriod !in availablePeriods) {
                selectedPeriod = if (SubscriptionPeriod.Yearly in availablePeriods) {
                    SubscriptionPeriod.Yearly
                } else {
                    availablePeriods.first()
                }
            }
        }
        val showPeriodSwitcher =
            SubscriptionPeriod.Yearly in availablePeriods &&
                SubscriptionPeriod.Monthly in availablePeriods
        if (showPeriodSwitcher) {
            PeriodSwitcher(
                selectedPeriod = selectedPeriod,
                onPeriodSelected = { selectedPeriod = it },
            )
        }
        val periodForCards = when {
            selectedPeriod in availablePeriods -> selectedPeriod
            availablePeriods.isNotEmpty() -> availablePeriods.first()
            else -> selectedPeriod
        }
        SubscriptionProduct(
            product = plusProduct,
            offers = plusOffers,
            selectedPeriod = periodForCards,
            tier = stringResource(R.string.paywall_plus),
            benefits = stringResource(R.string.paywall_plus_benefits),
            recommended = false,
        )
        SubscriptionProduct(
            product = proProduct,
            offers = proOffers,
            selectedPeriod = periodForCards,
            tier = stringResource(R.string.paywall_pro),
            benefits = stringResource(R.string.paywall_pro_benefits),
            recommended = periodForCards == SubscriptionPeriod.Yearly,
        )
    }

    @Composable
    private fun PeriodSwitcher(
        selectedPeriod: SubscriptionPeriod,
        onPeriodSelected: (SubscriptionPeriod) -> Unit,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedPeriod == SubscriptionPeriod.Yearly,
                onClick = { onPeriodSelected(SubscriptionPeriod.Yearly) },
                label = {
                    Text(
                        text = stringResource(R.string.paywall_period_year),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = selectedPeriod == SubscriptionPeriod.Monthly,
                onClick = { onPeriodSelected(SubscriptionPeriod.Monthly) },
                label = {
                    Text(
                        text = stringResource(R.string.paywall_period_month),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }

    @Composable
    private fun SubscriptionProduct(
        product: ProductUi?,
        offers: List<OfferUi>,
        selectedPeriod: SubscriptionPeriod,
        tier: String,
        benefits: String,
        recommended: Boolean,
    ) {
        if (product == null) {
            Text(
                stringResource(R.string.paywall_price_loading, tier),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return
        }
        val offer = offers.firstOrNull { candidate ->
            val period = resolveOfferPeriod(candidate.billingPeriod, candidate.basePlanId)
            period == selectedPeriod || period == SubscriptionPeriod.Unknown
        }
        val period = offer?.let { periodLabel(resolveOfferPeriod(it.billingPeriod, it.basePlanId)) }.orEmpty()
        val trialLabel = offer?.let { trialLabel(it) }
        Card(
            border = if (recommended) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = tier,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.paywall_best_value),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.alpha(if (recommended) 1f else 0f),
                    )
                }
                Text(
                    text = benefits,
                    style = MaterialTheme.typography.bodySmall,
                    minLines = 2,
                )
                Column(modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    if (offer == null) {
                        Text(
                            text = stringResource(R.string.paywall_period_unavailable),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (trialLabel != null) {
                        Text(
                            text = trialLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = thenPriceLabel(offer.formattedPrice, period),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = priceLabel(offer.formattedPrice, period),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = " ",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Button(
                    onClick = {
                        if (offer == null) return@Button
                        component.purchaseSubscription(
                            productId = product.productId,
                            offerToken = offer.offerToken,
                            basePlanId = offer.basePlanId,
                        )
                    },
                    enabled = offer != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        when {
                            trialLabel != null -> stringResource(R.string.paywall_start_trial)
                            else -> stringResource(R.string.paywall_subscribe)
                        },
                    )
                }
            }
        }
    }

    @Composable
    private fun TipsSection(coffeeTip: ProductUi?, pizzaTip: ProductUi?) {
        Text(stringResource(R.string.paywall_tips_heading), style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TipButton(coffeeTip, R.string.paywall_tip_coffee, Modifier.weight(1f))
            TipButton(pizzaTip, R.string.paywall_tip_pizza, Modifier.weight(1f))
        }
    }

    @Composable
    private fun TipButton(
        product: ProductUi?,
        labelRes: Int,
        modifier: Modifier,
    ) {
        val offer: OfferUi? = product?.offers?.firstOrNull()
        OutlinedButton(
            onClick = { product?.productId?.let(component::purchaseTip) },
            enabled = product != null && offer != null,
            modifier = modifier,
        ) {
            Text(stringResource(labelRes, offer?.formattedPrice.orEmpty()))
        }
    }

    private fun visiblePaywallOffers(
        product: ProductUi?,
        tier: Tier,
        ownedBasePlanIds: Map<String, String>,
    ): List<OfferUi> {
        if (product == null) return emptyList()
        return preferredOffersByBasePlan(
            offers = visibleOffersForProduct(
                productId = product.productId,
                offers = product.offers,
                tier = tier,
                ownedBasePlanIds = ownedBasePlanIds,
                plusSkus = SkuIds.Music.plusFamily,
                proSkus = SkuIds.Music.proFamily,
            ),
            allowTrial = tier == Tier.Free,
        )
    }

    @Composable
    private fun periodLabel(period: SubscriptionPeriod): String = when (period) {
        SubscriptionPeriod.Yearly -> stringResource(R.string.paywall_period_yearly)
        SubscriptionPeriod.Monthly -> stringResource(R.string.paywall_period_monthly)
        SubscriptionPeriod.Unknown -> ""
    }

    @Composable
    private fun trialLabel(offer: OfferUi): String? {
        if (!offer.hasFreeTrial) return null
        val duration = parseTrialDuration(offer.trialPeriod)
            ?: return stringResource(R.string.paywall_trial_free)
        return when (duration.unit) {
            TrialUnit.Day -> stringResource(R.string.paywall_trial_days, duration.count)
            TrialUnit.Week -> stringResource(R.string.paywall_trial_weeks, duration.count)
            TrialUnit.Month -> stringResource(R.string.paywall_trial_months, duration.count)
        }
    }

    @Composable
    private fun priceLabel(price: String, period: String): String =
        if (period.isEmpty()) {
            price
        } else {
            stringResource(R.string.paywall_price_period, price, period)
        }

    @Composable
    private fun thenPriceLabel(price: String, period: String): String =
        if (period.isEmpty()) {
            stringResource(R.string.paywall_then_price, price)
        } else {
            stringResource(R.string.paywall_then_price_period, price, period)
        }
}

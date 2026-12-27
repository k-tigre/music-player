package by.tigre.media.platform.entitlements

object SkuIds {
    object AudioBook {
        const val PLUS = "audiobook_plus"
        const val PRO = "audiobook_pro"
        const val PLUS_V2 = "audiobook_plus_v2"
        const val PRO_V2 = "audiobook_pro_v2"
        const val TIP_COFFEE = "audiobook_tip_coffee"
        const val TIP_PIZZA = "audiobook_tip_pizza"
        val plusFamily = listOf(PLUS, PLUS_V2)
        val proFamily = listOf(PRO, PRO_V2)
        val subscriptions = plusFamily + proFamily
        val saleSubscriptions = listOf(PLUS_V2, PRO_V2)
    }

    object Music {
        const val PLUS = "music_plus"
        const val PRO = "music_pro"
        const val PLUS_V2 = "music_plus_v2"
        const val PRO_V2 = "music_pro_v2"
        const val TIP_COFFEE = "music_tip_coffee"
        const val TIP_PIZZA = "music_tip_pizza"
        val plusFamily = listOf(PLUS, PLUS_V2)
        val proFamily = listOf(PRO, PRO_V2)
        val subscriptions = plusFamily + proFamily
        val saleSubscriptions = listOf(PLUS_V2, PRO_V2)
    }
}

package com.example.leaflen.core.ui

import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.SpeciesLookup

/** Hướng dẫn chăm sóc có cho đúng loài này không (bậc 1–3 và có plant_care). */
val SpeciesLookup.isExactCare: Boolean
    get() = tier.isSpeciesLevel && care != null

/** F5.3: luôn nói rõ hướng dẫn chăm sóc đang ở bậc nào của cascade. */
fun SpeciesLookup.tierText(): String = when {
    isExactCare -> "Có hướng dẫn chăm sóc cho đúng loài này"
    tier == MatchTier.GENUS && care != null -> "Hướng dẫn chung theo chi $taxon"
    tier == MatchTier.GENUS -> "Chưa có hướng dẫn riêng · có ${relatives.size} cây cùng chi $taxon"
    tier == MatchTier.FAMILY -> "Thuộc họ $taxon · chưa có hướng dẫn chăm sóc riêng"
    else -> "Chưa có hướng dẫn chăm sóc cho loài này"
}

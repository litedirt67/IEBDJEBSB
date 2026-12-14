package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityMythic
import com.example.ui.theme.RarityRare
import com.example.ui.theme.TacticalAmber

enum class WeaponType(
    val displayName: String,
    val shortCode: String,
    val baseDamage: Int,
    val magazineSize: Int,
    val fireCooldownMs: Long,
    val reloadDurationMs: Long,
    val spreadRadius: Float,
    val isAutomatic: Boolean
) {
    VANDAL_RIFLE(
        displayName = "Vandal Rifle",
        shortCode = "AR-V",
        baseDamage = 36,
        magazineSize = 25,
        fireCooldownMs = 115L,
        reloadDurationMs = 1350L,
        spreadRadius = 0.018f,
        isAutomatic = true
    ),
    SPECTER_SMG(
        displayName = "Specter SMG",
        shortCode = "SMG-S",
        baseDamage = 24,
        magazineSize = 35,
        fireCooldownMs = 75L,
        reloadDurationMs = 1100L,
        spreadRadius = 0.025f,
        isAutomatic = true
    ),
    PHANTOM_SNIPER(
        displayName = "Phantom Rail",
        shortCode = "SR-P",
        baseDamage = 95,
        magazineSize = 6,
        fireCooldownMs = 580L,
        reloadDurationMs = 1750L,
        spreadRadius = 0.004f,
        isAutomatic = false
    ),
    BREACH_SHOTGUN(
        displayName = "Breach SG-12",
        shortCode = "SG-B",
        baseDamage = 72,
        magazineSize = 8,
        fireCooldownMs = 460L,
        reloadDurationMs = 1550L,
        spreadRadius = 0.042f,
        isAutomatic = false
    );

    companion object {
        fun fromSafe(raw: String): WeaponType =
            entries.firstOrNull { it.name == raw } ?: VANDAL_RIFLE
    }
}

enum class SkinRarity(
    val displayName: String,
    val neonColor: Color,
    val standardWeight: Double,
    val hyperWeight: Double,
    val baseCreditValue: Long,
    val tierIndex: Int
) {
    COMMON(
        displayName = "Common",
        neonColor = RarityCommon,
        standardWeight = 55.0,
        hyperWeight = 20.0,
        baseCreditValue = 120L,
        tierIndex = 0
    ),
    RARE(
        displayName = "Rare",
        neonColor = RarityRare,
        standardWeight = 26.0,
        hyperWeight = 36.0,
        baseCreditValue = 320L,
        tierIndex = 1
    ),
    EPIC(
        displayName = "Epic",
        neonColor = RarityEpic,
        standardWeight = 13.0,
        hyperWeight = 28.0,
        baseCreditValue = 780L,
        tierIndex = 2
    ),
    LEGENDARY(
        displayName = "Legendary",
        neonColor = RarityLegendary,
        standardWeight = 5.0,
        hyperWeight = 13.0,
        baseCreditValue = 1850L,
        tierIndex = 3
    ),
    MYTHIC(
        displayName = "Mythic Warp",
        neonColor = RarityMythic,
        standardWeight = 1.0,
        hyperWeight = 3.0,
        baseCreditValue = 4500L,
        tierIndex = 4
    );

    fun nextWarpTier(): SkinRarity? = when (this) {
        COMMON -> RARE
        RARE -> EPIC
        EPIC -> LEGENDARY
        LEGENDARY -> MYTHIC
        MYTHIC -> null
    }

    companion object {
        fun fromSafe(raw: String): SkinRarity =
            entries.firstOrNull { it.name == raw } ?: COMMON
    }
}

enum class SkinPattern {
    CARBON,
    HEX_GRID,
    CIRCUIT,
    SOLAR_FLARE,
    VOID_SHARD
}

enum class CharacterOperator(
    val displayName: String,
    val roleTitle: String,
    val armorPrimary: Color,
    val armorSecondary: Color,
    val visorGlow: Color,
    val capeOrTrim: Color
) {
    VANGUARD(
        displayName = "Vanguard MK-IV",
        roleTitle = "Assault Breacher",
        armorPrimary = Color(0xFF1D293D),
        armorSecondary = Color(0xFF0E1524),
        visorGlow = NeonCyan,
        capeOrTrim = Color(0xFF00B8D4)
    ),
    SPECTER_OPS(
        displayName = "Specter Ghost",
        roleTitle = "Stealth Recon",
        armorPrimary = Color(0xFF23193A),
        armorSecondary = Color(0xFF130D21),
        visorGlow = RarityEpic,
        capeOrTrim = Color(0xFFC084FC)
    ),
    AEGIS_HEAVY(
        displayName = "Aegis Bastion",
        roleTitle = "Fort Defender",
        armorPrimary = Color(0xFF2A2418),
        armorSecondary = Color(0xFF17130C),
        visorGlow = TacticalAmber,
        capeOrTrim = Color(0xFFF59E0B)
    ),
    NOVA_STRIKER(
        displayName = "Nova Striker",
        roleTitle = "Mythic Duelist",
        armorPrimary = Color(0xFF311224),
        armorSecondary = Color(0xFF190913),
        visorGlow = RarityMythic,
        capeOrTrim = Color(0xFFFF4D8D)
    );

    companion object {
        fun fromSafe(raw: String): CharacterOperator =
            entries.firstOrNull { it.name == raw } ?: VANGUARD
    }
}

enum class EmoteType(
    val displayName: String,
    val badgeSymbol: String,
    val accentColor: Color,
    val chatPhrase: String
) {
    SALUTE("Tactical Salute", "o7", NeonCyan, "Standing ready for Fort breach!"),
    WEAPON_FLEX("Weapon Inspect", "✦", TacticalAmber, "Checking the finish on this skin."),
    NEON_VICTORY("Neon Victory", "⚡", RarityEpic, "Victory surge activated!"),
    HOLO_GG("Holo GG", "GG", EmeraldHud, "GG well played, squad!"),
    HOLO_CROWN("Apex Crown", "♛", RarityLegendary, "Claiming Sector 04 MVP!"),
    FORT_SHIELD("Fort Guard", "🛡", RarityMythic, "Hold the fort perimeter!")
}

enum class ChatChannel(val label: String) {
    LOBBY("LOBBY"),
    GLOBAL("GLOBAL")
}

enum class CrateTier(
    val id: String,
    val title: String,
    val subtitle: String,
    val costCredits: Long,
    val isHyper: Boolean
) {
    STANDARD(
        id = "standard",
        title = "Tactical Supply Crate",
        subtitle = "Standard fort armory drop rates",
        costCredits = 250L,
        isHyper = false
    ),
    HYPER_WARP(
        id = "hyper",
        title = "Hyper Warp Vault",
        subtitle = "Boosted Epic, Legendary & Mythic odds",
        costCredits = 650L,
        isHyper = true
    )
}

enum class AuctionStatus {
    ACTIVE,
    SOLD,
    CANCELLED;

    companion object {
        fun fromSafe(raw: String): AuctionStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class TradeStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    CANCELLED;

    companion object {
        fun fromSafe(raw: String): TradeStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

fun wearConditionLabel(wearFloat: Double): String = when {
    wearFloat < 0.10 -> "Factory Fresh"
    wearFloat < 0.25 -> "Minimal Wear"
    wearFloat < 0.55 -> "Field-Tested"
    else -> "Battle-Scarred"
}

fun rankTitleForStats(highScore: Int, eliminations: Int): Pair<String, Color> {
    val power = highScore + eliminations * 35
    return when {
        power >= 8000 -> "APEX MYTHIC" to RarityMythic
        power >= 4500 -> "SOLAR MARSHAL" to RarityLegendary
        power >= 2200 -> "VANGUARD ELITE" to RarityEpic
        power >= 800 -> "FORT SENTINEL" to NeonCyan
        else -> "RECRUIT" to RarityRare
    }
}

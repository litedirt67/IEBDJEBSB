package com.example.model

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

data class SkinTemplate(
    val templateId: String,
    val skinName: String,
    val weaponType: WeaponType,
    val rarity: SkinRarity,
    val primaryColor: Color,
    val accentColor: Color,
    val trimColor: Color,
    val pattern: SkinPattern
)

object SkinCatalog {
    val templates: List<SkinTemplate> = listOf(
        // COMMON
        SkinTemplate("c_vandal_slate", "Slate Issue", WeaponType.VANDAL_RIFLE, SkinRarity.COMMON, Color(0xFF283142), Color(0xFF8E9AAF), Color(0xFF151C28), SkinPattern.CARBON),
        SkinTemplate("c_specter_steel", "Iron Bastion", WeaponType.SPECTER_SMG, SkinRarity.COMMON, Color(0xFF2D3748), Color(0xFFA0AEC0), Color(0xFF1A202C), SkinPattern.CARBON),
        SkinTemplate("c_phantom_ash", "Ash Recon", WeaponType.PHANTOM_SNIPER, SkinRarity.COMMON, Color(0xFF333B4A), Color(0xFF94A3B8), Color(0xFF1E2430), SkinPattern.HEX_GRID),
        SkinTemplate("c_breach_gravel", "Bunker Dust", WeaponType.BREACH_SHOTGUN, SkinRarity.COMMON, Color(0xFF393E46), Color(0xFF9CA3AF), Color(0xFF222831), SkinPattern.CARBON),

        // RARE
        SkinTemplate("r_vandal_cobalt", "Cobalt Pulse", WeaponType.VANDAL_RIFLE, SkinRarity.RARE, Color(0xFF14284B), Color(0xFF3B82F6), Color(0xFF00E5FF), SkinPattern.CIRCUIT),
        SkinTemplate("r_specter_frost", "Glacier Core", WeaponType.SPECTER_SMG, SkinRarity.RARE, Color(0xFF16324F), Color(0xFF38BDF8), Color(0xFFE0F2FE), SkinPattern.HEX_GRID),
        SkinTemplate("r_phantom_vector", "Arctic Vector", WeaponType.PHANTOM_SNIPER, SkinRarity.RARE, Color(0xFF172554), Color(0xFF60A5FA), Color(0xFF93C5FD), SkinPattern.CIRCUIT),
        SkinTemplate("r_breach_surge", "Hydro Surge", WeaponType.BREACH_SHOTGUN, SkinRarity.RARE, Color(0xFF0F2942), Color(0xFF0EA5E9), Color(0xFF38BDF8), SkinPattern.HEX_GRID),

        // EPIC
        SkinTemplate("e_vandal_plasma", "Plasma Lotus", WeaponType.VANDAL_RIFLE, SkinRarity.EPIC, Color(0xFF2B1447), Color(0xFFA855F7), Color(0xFF00E5FF), SkinPattern.CIRCUIT),
        SkinTemplate("e_specter_serpent", "Neon Serpent", WeaponType.SPECTER_SMG, SkinRarity.EPIC, Color(0xFF24123D), Color(0xFFC084FC), Color(0xFF34D399), SkinPattern.HEX_GRID),
        SkinTemplate("e_phantom_eclipse", "Void Eclipse", WeaponType.PHANTOM_SNIPER, SkinRarity.EPIC, Color(0xFF1F1035), Color(0xFF9333EA), Color(0xFFE879F9), SkinPattern.VOID_SHARD),
        SkinTemplate("e_breach_ion", "Ion Hammer", WeaponType.BREACH_SHOTGUN, SkinRarity.EPIC, Color(0xFF311042), Color(0xFFD946EF), Color(0xFF38BDF8), SkinPattern.CIRCUIT),

        // LEGENDARY
        SkinTemplate("l_vandal_sovereign", "Solar Sovereign", WeaponType.VANDAL_RIFLE, SkinRarity.LEGENDARY, Color(0xFF3A240B), Color(0xFFF59E0B), Color(0xFFFFF3B0), SkinPattern.SOLAR_FLARE),
        SkinTemplate("l_specter_dragon", "Amber Fang", WeaponType.SPECTER_SMG, SkinRarity.LEGENDARY, Color(0xFF3B1F0A), Color(0xFFFB923C), Color(0xFFFACC15), SkinPattern.SOLAR_FLARE),
        SkinTemplate("l_phantom_rail", "Helios Lance", WeaponType.PHANTOM_SNIPER, SkinRarity.LEGENDARY, Color(0xFF2D1E0B), Color(0xFFFBBF24), Color(0xFF00E5FF), SkinPattern.CIRCUIT),
        SkinTemplate("l_breach_titan", "Forge Titan", WeaponType.BREACH_SHOTGUN, SkinRarity.LEGENDARY, Color(0xFF422006), Color(0xFFEAB308), Color(0xFFFB7185), SkinPattern.SOLAR_FLARE),

        // MYTHIC WARP
        SkinTemplate("m_vandal_hypernova", "Hypernova Warp", WeaponType.VANDAL_RIFLE, SkinRarity.MYTHIC, Color(0xFF380923), Color(0xFFFF2A6D), Color(0xFF00E5FF), SkinPattern.VOID_SHARD),
        SkinTemplate("m_specter_singularity", "Singularity Drift", WeaponType.SPECTER_SMG, SkinRarity.MYTHIC, Color(0xFF2D0B28), Color(0xFFF43F5E), Color(0xFFA855F7), SkinPattern.VOID_SHARD),
        SkinTemplate("m_phantom_astral", "Astral Sovereign", WeaponType.PHANTOM_SNIPER, SkinRarity.MYTHIC, Color(0xFF290922), Color(0xFFFF2A6D), Color(0xFFFDE047), SkinPattern.VOID_SHARD),
        SkinTemplate("m_breach_chronos", "Chronos Rift", WeaponType.BREACH_SHOTGUN, SkinRarity.MYTHIC, Color(0xFF330C27), Color(0xFFFB7185), Color(0xFF22D3EE), SkinPattern.VOID_SHARD)
    )

    private val templateById = templates.associateBy { it.templateId }

    fun findTemplate(templateId: String): SkinTemplate =
        templateById[templateId] ?: templates.first()

    fun rollGachaTemplate(crateTier: CrateTier, random: Random = Random.Default): SkinTemplate {
        val weights = SkinRarity.entries.map { rarity ->
            rarity to if (crateTier.isHyper) rarity.hyperWeight else rarity.standardWeight
        }
        val total = weights.sumOf { it.second }
        var roll = random.nextDouble() * total
        var chosenRarity = SkinRarity.COMMON
        for ((rarity, weight) in weights) {
            roll -= weight
            if (roll <= 0.0) {
                chosenRarity = rarity
                break
            }
        }
        val pool = templates.filter { it.rarity == chosenRarity }
        return pool[random.nextInt(pool.size)]
    }

    fun rollTemplateForRarity(rarity: SkinRarity, random: Random = Random.Default): SkinTemplate {
        val pool = templates.filter { it.rarity == rarity }
        return pool[random.nextInt(pool.size)]
    }

    fun rollWearFloat(biasHighQuality: Boolean = false, random: Random = Random.Default): Double {
        val raw = if (biasHighQuality) {
            0.01 + random.nextDouble() * 0.34
        } else {
            0.01 + random.nextDouble() * 0.89
        }
        return kotlin.math.round(raw * 1000.0) / 1000.0
    }

    fun estimateSkinValue(rarity: SkinRarity, wearFloat: Double): Long {
        val wearMultiplier = (1.35 - wearFloat * 0.6).coerceIn(0.6, 1.35)
        return (rarity.baseCreditValue * wearMultiplier).toLong()
    }
}

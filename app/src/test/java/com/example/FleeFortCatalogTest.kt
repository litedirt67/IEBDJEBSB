package com.example

import com.example.engine3d.Bootstrap3DEngine
import com.example.engine3d.FortPropType
import com.example.engine3d.ModelBlueprintSerializer
import com.example.engine3d.ModelCategory
import com.example.model.CharacterOperator
import com.example.model.ChatChannel
import com.example.model.CrateTier
import com.example.model.EmoteType
import com.example.model.SkinCatalog
import com.example.model.SkinRarity
import com.example.model.rankTitleForStats
import com.example.model.wearConditionLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FleeFortCatalogTest {

    @Test
    fun `rarity warp tier progression ends at mythic`() {
        assertEquals(SkinRarity.RARE, SkinRarity.COMMON.nextWarpTier())
        assertEquals(SkinRarity.EPIC, SkinRarity.RARE.nextWarpTier())
        assertEquals(SkinRarity.LEGENDARY, SkinRarity.EPIC.nextWarpTier())
        assertEquals(SkinRarity.MYTHIC, SkinRarity.LEGENDARY.nextWarpTier())
        assertNull(SkinRarity.MYTHIC.nextWarpTier())
    }

    @Test
    fun `gacha roll respects crate tiers and wear bounds`() {
        val rng = Random(42)
        val hyperPulls = List(300) { SkinCatalog.rollGachaTemplate(CrateTier.HYPER_WARP, rng) }
        val highTierCount = hyperPulls.count { it.rarity.tierIndex >= SkinRarity.EPIC.tierIndex }
        assertTrue("Expected boosted high-tier pulls in hyper vault", highTierCount > 75)

        repeat(100) {
            val wear = SkinCatalog.rollWearFloat(biasHighQuality = true, random = rng)
            assertTrue(wear in 0.01..0.35)
        }
    }

    @Test
    fun `wear condition labels and valuations match float ranges`() {
        assertEquals("Factory Fresh", wearConditionLabel(0.05))
        assertEquals("Minimal Wear", wearConditionLabel(0.18))
        assertEquals("Field-Tested", wearConditionLabel(0.40))
        assertEquals("Battle-Scarred", wearConditionLabel(0.75))

        val freshMythic = SkinCatalog.estimateSkinValue(SkinRarity.MYTHIC, 0.02)
        val scarredMythic = SkinCatalog.estimateSkinValue(SkinRarity.MYTHIC, 0.85)
        assertTrue(freshMythic > scarredMythic)
    }

    @Test
    fun `operators, emotes, chat channels, and rank titles resolve safely`() {
        assertEquals(4, CharacterOperator.entries.size)
        assertEquals(CharacterOperator.VANGUARD, CharacterOperator.fromSafe("UNKNOWN_OP"))
        assertEquals(CharacterOperator.NOVA_STRIKER, CharacterOperator.fromSafe("NOVA_STRIKER"))

        assertEquals(6, EmoteType.entries.size)
        assertEquals(2, ChatChannel.entries.size)

        val (rookieRank, _) = rankTitleForStats(highScore = 100, eliminations = 2)
        val (mythicRank, _) = rankTitleForStats(highScore = 6000, eliminations = 60)
        assertEquals("RECRUIT", rookieRank)
        assertEquals("APEX MYTHIC", mythicRank)
    }

    @Test
    fun `bootstrap 3d engine builds meshes for all models and serializes custom blueprints`() {
        SkinCatalog.templates.forEach { tpl ->
            val weaponMesh = Bootstrap3DEngine.buildWeaponMesh3D(tpl, 0.15)
            assertTrue("Weapon ${tpl.skinName} should have 3D faces", weaponMesh.faceCount > 15)
        }

        val sampleWeapon = SkinCatalog.findTemplate("r_vandal_cobalt")
        CharacterOperator.entries.forEach { op ->
            val opMesh = Bootstrap3DEngine.buildOperatorMesh3D(op, sampleWeapon, 0.10, EmoteType.NEON_VICTORY)
            assertTrue("Operator ${op.displayName} should have 3D faces", opMesh.faceCount > 40)
        }

        FortPropType.entries.forEach { prop ->
            val propMesh = Bootstrap3DEngine.buildFortPropMesh3D(prop)
            assertTrue("Prop ${prop.displayName} should have 3D faces", propMesh.faceCount > 10)
        }

        ModelCategory.entries.forEach { cat ->
            val parts = Bootstrap3DEngine.bootstrapRandomParts(cat, Random(7))
            val serialized = ModelBlueprintSerializer.serialize(parts)
            val restored = ModelBlueprintSerializer.deserialize(serialized)
            assertEquals(parts.size, restored.size)
            val customMesh = Bootstrap3DEngine.buildCustomMesh3D(restored)
            assertTrue(customMesh.vertexCount > 20)
        }
    }
}

package com.example.engine3d

import androidx.compose.ui.graphics.Color
import com.example.model.CharacterOperator
import com.example.model.EmoteType
import com.example.model.SkinTemplate
import com.example.model.WeaponType
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityMythic
import com.example.ui.theme.TacticalAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)

    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )

    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z)
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

data class MeshFace(
    val vertices: List<Vec3>,
    val color: Color,
    val emissive: Boolean = false,
    val metallic: Float = 0.35f,
    val partTag: String = ""
)

data class Mesh3D(
    val faces: List<MeshFace>,
    val boundingRadius: Float = 1.6f
) {
    val vertexCount: Int get() = faces.sumOf { it.vertices.size }
    val faceCount: Int get() = faces.size
}

enum class ModelPrimitive(val displayName: String) {
    BOX("Cube"),
    PRISM("Wedge"),
    CYLINDER("Cylinder"),
    OCTAHEDRON("Crystal")
}

enum class ModelCategory(val displayName: String) {
    WEAPON("Weapon"),
    CHARACTER("Character / Mech"),
    VEHICLE("Drone / Vehicle"),
    FORT_PROP("Fort Structure"),
    CUSTOM("Custom Asset")
}

enum class FortPropType(val displayName: String, val subtitle: String) {
    MECH("Fort Assault Mech", "Heavy bipedal defense walker"),
    TURRET("Apex Rail Turret", "Automated sector perimeter sentry"),
    DRONE("Recon Drone MK-II", "Airborne cyber-scout unit"),
    CRATE("Hyper Supply Crate", "Armored gacha drop pod"),
    WARP_CRYSTAL("Warp Fusion Core", "High-energy tier catalyst")
}

data class ModelPartSpec(
    val id: String,
    val name: String,
    val primitive: ModelPrimitive,
    val posX: Float,
    val posY: Float,
    val posZ: Float,
    val scaleX: Float,
    val scaleY: Float,
    val scaleZ: Float,
    val colorArgb: Long,
    val emissive: Boolean = false
)

object ModelBlueprintSerializer {
    fun serialize(parts: List<ModelPartSpec>): String = parts.joinToString(";") { p ->
        listOf(
            p.id.replace("|", "_").replace(";", "_"),
            p.name.replace("|", "_").replace(";", "_"),
            p.primitive.name,
            p.posX,
            p.posY,
            p.posZ,
            p.scaleX,
            p.scaleY,
            p.scaleZ,
            p.colorArgb,
            if (p.emissive) 1 else 0
        ).joinToString("|")
    }

    fun deserialize(raw: String): List<ModelPartSpec> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { chunk ->
            val f = chunk.split("|")
            if (f.size < 11) return@mapNotNull null
            val prim = ModelPrimitive.entries.firstOrNull { it.name == f[2] } ?: ModelPrimitive.BOX
            ModelPartSpec(
                id = f[0],
                name = f[1],
                primitive = prim,
                posX = f[3].toFloatOrNull() ?: 0f,
                posY = f[4].toFloatOrNull() ?: 0f,
                posZ = f[5].toFloatOrNull() ?: 0f,
                scaleX = (f[6].toFloatOrNull() ?: 0.5f).coerceIn(0.08f, 3f),
                scaleY = (f[7].toFloatOrNull() ?: 0.5f).coerceIn(0.08f, 3f),
                scaleZ = (f[8].toFloatOrNull() ?: 0.5f).coerceIn(0.08f, 3f),
                colorArgb = f[9].toLongOrNull() ?: 0xFF1E293BL,
                emissive = f[10] == "1"
            )
        }
    }
}

object Bootstrap3DEngine {

    val paletteSwatches: List<Pair<String, Long>> = listOf(
        "Slate" to 0xFF1E293BL,
        "Gunmetal" to 0xFF475569L,
        "Cyan" to 0xFF00E5FFL,
        "Amber" to 0xFFFFB300L,
        "Epic" to 0xFFA855F7L,
        "Mythic" to 0xFFFF2A6DL,
        "Emerald" to 0xFF10B981L,
        "Titanium" to 0xFFE2E8F0L
    )

    fun buildCustomMesh3D(parts: List<ModelPartSpec>): Mesh3D {
        val faces = mutableListOf<MeshFace>()
        parts.forEach { part ->
            val center = Vec3(part.posX, part.posY, part.posZ)
            val resolvedColor = Color(
                red = ((part.colorArgb shr 16) and 0xFF) / 255f,
                green = ((part.colorArgb shr 8) and 0xFF) / 255f,
                blue = (part.colorArgb and 0xFF) / 255f,
                alpha = ((part.colorArgb ushr 24) and 0xFF).let { if (it == 0L) 255L else it } / 255f
            )
            val tag = part.id
            when (part.primitive) {
                ModelPrimitive.BOX -> addBox(
                    faces, center, part.scaleX, part.scaleY, part.scaleZ,
                    resolvedColor, part.emissive, 0.45f, tag
                )
                ModelPrimitive.PRISM -> addPrism(
                    faces, center, part.scaleX, part.scaleY, part.scaleZ,
                    resolvedColor, part.emissive, 0.45f, tag
                )
                ModelPrimitive.CYLINDER -> addCylinder(
                    faces, center, radius = minOf(part.scaleX, part.scaleZ) * 0.5f,
                    height = part.scaleY, segments = 8,
                    color = resolvedColor, emissive = part.emissive, metallic = 0.55f, tag = tag
                )
                ModelPrimitive.OCTAHEDRON -> addOctahedron(
                    faces, center, part.scaleX * 0.55f, part.scaleY * 0.65f, part.scaleZ * 0.55f,
                    resolvedColor, part.emissive, 0.7f, tag
                )
            }
        }
        return Mesh3D(faces = faces, boundingRadius = 1.9f)
    }

    fun buildWeaponMesh3D(template: SkinTemplate, wearFloat: Double): Mesh3D {
        val faces = mutableListOf<MeshFace>()
        val wearFactor = wearFloat.toFloat().coerceIn(0f, 1f) * 0.25f
        val bodyBase = blendColor(template.primaryColor, Color(0xFF3A414E), wearFactor)
        val bodyDark = blendColor(template.trimColor, Color(0xFF141922), wearFactor * 0.5f)
        val accent = template.accentColor
        val barrelColor = Color(0xFF64748B)

        when (template.weaponType) {
            WeaponType.VANDAL_RIFLE -> {
                // Main Receiver
                addBox(faces, Vec3(-0.05f, 0.04f, 0f), 0.95f, 0.22f, 0.16f, bodyBase, false, 0.55f)
                // Upper Tactical Rail
                addBox(faces, Vec3(0.0f, 0.18f, 0f), 0.72f, 0.05f, 0.10f, bodyDark, false, 0.6f)
                // Barrel Shroud + Inner Barrel
                addBox(faces, Vec3(0.62f, 0.08f, 0f), 0.46f, 0.13f, 0.12f, bodyDark, false, 0.5f)
                addBox(faces, Vec3(0.95f, 0.08f, 0f), 0.34f, 0.06f, 0.06f, barrelColor, false, 0.8f)
                // Glowing Accent Strips
                addBox(faces, Vec3(0.15f, 0.06f, 0f), 0.52f, 0.04f, 0.175f, accent, true, 0.8f)
                addBox(faces, Vec3(1.11f, 0.08f, 0f), 0.05f, 0.08f, 0.08f, accent, true, 0.9f)
                // Buttstock
                addPrism(faces, Vec3(-0.68f, -0.02f, 0f), 0.40f, 0.24f, 0.13f, bodyDark, false, 0.4f)
                // Angled Magazine & Grip
                addBox(faces, Vec3(0.10f, -0.26f, 0f), 0.16f, 0.36f, 0.11f, accent, false, 0.5f)
                addBox(faces, Vec3(-0.32f, -0.22f, 0f), 0.13f, 0.28f, 0.12f, bodyDark, false, 0.35f)
                // Holographic Sight
                addBox(faces, Vec3(-0.04f, 0.28f, 0f), 0.24f, 0.14f, 0.11f, bodyDark, false, 0.6f)
                addBox(faces, Vec3(-0.04f, 0.29f, 0f), 0.08f, 0.08f, 0.12f, accent, true, 0.9f)
            }

            WeaponType.SPECTER_SMG -> {
                // Compact Receiver
                addBox(faces, Vec3(-0.06f, 0.05f, 0f), 0.72f, 0.22f, 0.16f, bodyBase, false, 0.55f)
                // Integrated Suppressor
                addCylinder(faces, Vec3(0.58f, 0.07f, 0f), 0.075f, 0.52f, 8, bodyDark, false, 0.75f, axisZ = true)
                addBox(faces, Vec3(0.58f, 0.07f, 0f), 0.36f, 0.04f, 0.16f, accent, true, 0.9f)
                // Extended Stick Mag + Grip
                addBox(faces, Vec3(0.08f, -0.30f, 0f), 0.11f, 0.44f, 0.10f, bodyDark, false, 0.45f)
                addBox(faces, Vec3(-0.24f, -0.20f, 0f), 0.12f, 0.26f, 0.12f, bodyBase, false, 0.4f)
                // Wire Stock
                addBox(faces, Vec3(-0.56f, 0.05f, 0f), 0.32f, 0.07f, 0.12f, barrelColor, false, 0.7f)
                // Reflex Optic
                addBox(faces, Vec3(0.0f, 0.22f, 0f), 0.18f, 0.10f, 0.10f, accent, true, 0.85f)
            }

            WeaponType.PHANTOM_SNIPER -> {
                // Long Precision Chassis
                addBox(faces, Vec3(-0.10f, 0.04f, 0f), 1.05f, 0.20f, 0.16f, bodyBase, false, 0.6f)
                // Railgun Twin Prongs
                addBox(faces, Vec3(0.76f, 0.11f, 0f), 0.78f, 0.06f, 0.12f, bodyDark, false, 0.7f)
                addBox(faces, Vec3(0.76f, -0.01f, 0f), 0.74f, 0.06f, 0.12f, bodyDark, false, 0.7f)
                // Glowing Plasma Coil Core
                addBox(faces, Vec3(0.68f, 0.05f, 0f), 0.76f, 0.045f, 0.08f, accent, true, 1.0f)
                // Precision Scope
                addCylinder(faces, Vec3(-0.02f, 0.26f, 0f), 0.07f, 0.56f, 8, bodyDark, false, 0.75f, axisZ = true)
                addBox(faces, Vec3(0.27f, 0.26f, 0f), 0.04f, 0.11f, 0.11f, accent, true, 0.95f)
                // Sniper Stock & Cheek Rest
                addBox(faces, Vec3(-0.78f, 0.01f, 0f), 0.42f, 0.22f, 0.13f, bodyDark, false, 0.45f)
                addBox(faces, Vec3(-0.74f, 0.15f, 0f), 0.24f, 0.06f, 0.14f, accent, false, 0.6f)
                addBox(faces, Vec3(-0.32f, -0.22f, 0f), 0.12f, 0.28f, 0.12f, bodyDark, false, 0.4f)
            }

            WeaponType.BREACH_SHOTGUN -> {
                // Heavy Breach Frame
                addBox(faces, Vec3(-0.04f, 0.04f, 0f), 0.88f, 0.24f, 0.20f, bodyBase, false, 0.5f)
                // Twin Stacked Barrels
                addBox(faces, Vec3(0.62f, 0.11f, 0f), 0.58f, 0.09f, 0.14f, barrelColor, false, 0.8f)
                addBox(faces, Vec3(0.58f, 0.00f, 0f), 0.52f, 0.09f, 0.14f, bodyDark, false, 0.65f)
                // Pump & Shell Tube Accent
                addBox(faces, Vec3(0.36f, -0.04f, 0f), 0.30f, 0.12f, 0.21f, accent, true, 0.8f)
                // Drum / Box Mag + Heavy Stock
                addBox(faces, Vec3(-0.62f, -0.01f, 0f), 0.38f, 0.24f, 0.16f, bodyDark, false, 0.4f)
                addBox(faces, Vec3(-0.28f, -0.21f, 0f), 0.14f, 0.26f, 0.14f, bodyDark, false, 0.35f)
            }
        }
        return Mesh3D(faces = faces, boundingRadius = 1.65f)
    }

    fun buildOperatorMesh3D(
        operator: CharacterOperator,
        weaponTemplate: SkinTemplate,
        wearFloat: Double,
        activeEmote: EmoteType? = null,
        animPhase: Float = 0f
    ): Mesh3D {
        val faces = mutableListOf<MeshFace>()
        val armor1 = operator.armorPrimary
        val armor2 = operator.armorSecondary
        val visor = operator.visorGlow
        val trim = operator.capeOrTrim

        val bounce = when (activeEmote) {
            EmoteType.NEON_VICTORY -> 0.08f * (0.5f + 0.5f * sin(animPhase * 2f))
            else -> 0.02f * sin(animPhase)
        }

        // Holographic Pedestal
        addCylinder(faces, Vec3(0f, -0.98f, 0f), 0.62f, 0.06f, 10, armor2, false, 0.5f)
        addCylinder(faces, Vec3(0f, -0.94f, 0f), 0.54f, 0.025f, 10, visor, true, 0.9f)

        // Legs + Neon Knee Pads
        addBox(faces, Vec3(-0.18f, -0.58f + bounce, 0f), 0.22f, 0.66f, 0.24f, armor1, false, 0.45f)
        addBox(faces, Vec3(0.18f, -0.58f + bounce, 0f), 0.22f, 0.66f, 0.24f, armor1, false, 0.45f)
        addBox(faces, Vec3(-0.18f, -0.52f + bounce, 0.13f), 0.16f, 0.12f, 0.04f, visor, true, 0.9f)
        addBox(faces, Vec3(0.18f, -0.52f + bounce, 0.13f), 0.16f, 0.12f, 0.04f, visor, true, 0.9f)
        // Armored Boots
        addBox(faces, Vec3(-0.18f, -0.88f + bounce, 0.06f), 0.24f, 0.14f, 0.34f, armor2, false, 0.4f)
        addBox(faces, Vec3(0.18f, -0.88f + bounce, 0.06f), 0.24f, 0.14f, 0.34f, armor2, false, 0.4f)

        // Torso & Chestplate + Backpack
        addBox(faces, Vec3(0f, 0.05f + bounce, 0f), 0.56f, 0.62f, 0.34f, armor1, false, 0.55f)
        addBox(faces, Vec3(0f, 0.14f + bounce, 0.18f), 0.42f, 0.32f, 0.06f, armor2, false, 0.6f)
        addBox(faces, Vec3(0f, 0.15f + bounce, 0.22f), 0.12f, 0.12f, 0.03f, visor, true, 0.95f)
        addBox(faces, Vec3(0f, 0.12f + bounce, -0.22f), 0.38f, 0.46f, 0.16f, armor2, false, 0.5f)
        addBox(faces, Vec3(0f, 0.18f + bounce, -0.31f), 0.20f, 0.28f, 0.03f, trim, true, 0.85f)

        // Shoulder Pauldrons
        addBox(faces, Vec3(-0.39f, 0.28f + bounce, 0f), 0.22f, 0.22f, 0.30f, armor1, false, 0.6f)
        addBox(faces, Vec3(0.39f, 0.28f + bounce, 0f), 0.22f, 0.22f, 0.30f, armor1, false, 0.6f)
        addBox(faces, Vec3(-0.39f, 0.40f + bounce, 0f), 0.18f, 0.04f, 0.24f, visor, true, 0.9f)
        addBox(faces, Vec3(0.39f, 0.40f + bounce, 0f), 0.18f, 0.04f, 0.24f, visor, true, 0.9f)

        // Helmet & Tactical Visor
        addBox(faces, Vec3(0f, 0.62f + bounce, 0.02f), 0.34f, 0.36f, 0.36f, armor1, false, 0.6f)
        addBox(faces, Vec3(0f, 0.64f + bounce, 0.21f), 0.26f, 0.12f, 0.05f, visor, true, 1.0f)
        addPrism(faces, Vec3(0f, 0.84f + bounce, 0f), 0.16f, 0.12f, 0.30f, trim, false, 0.65f)

        // Arms (dynamic pose for Emotes!)
        when (activeEmote) {
            EmoteType.NEON_VICTORY -> {
                addBox(faces, Vec3(-0.46f, 0.52f + bounce, 0.04f), 0.16f, 0.50f, 0.18f, armor2, false, 0.45f)
                addBox(faces, Vec3(0.46f, 0.52f + bounce, 0.04f), 0.16f, 0.50f, 0.18f, armor2, false, 0.45f)
            }
            EmoteType.SALUTE -> {
                addBox(faces, Vec3(-0.39f, 0.02f + bounce, 0f), 0.16f, 0.44f, 0.18f, armor2, false, 0.45f)
                addBox(faces, Vec3(0.34f, 0.48f + bounce, 0.16f), 0.16f, 0.38f, 0.18f, armor2, false, 0.45f)
            }
            else -> {
                addBox(faces, Vec3(-0.35f, 0.06f + bounce, 0.14f), 0.16f, 0.38f, 0.24f, armor2, false, 0.45f)
                addBox(faces, Vec3(0.35f, 0.06f + bounce, 0.18f), 0.16f, 0.38f, 0.24f, armor2, false, 0.45f)
            }
        }

        // Equipped 3D Weapon scaled & mounted in front of chest/hands
        val weaponMesh = buildWeaponMesh3D(weaponTemplate, wearFloat)
        val wOffset = when (activeEmote) {
            EmoteType.WEAPON_FLEX -> Vec3(0.05f, 0.18f + bounce, 0.42f)
            EmoteType.NEON_VICTORY, EmoteType.SALUTE -> Vec3(0.0f, -0.05f + bounce, -0.35f)
            else -> Vec3(0.08f, 0.06f + bounce, 0.34f)
        }
        weaponMesh.faces.forEach { wf ->
            faces += wf.copy(
                vertices = wf.vertices.map { v ->
                    Vec3(v.x * 0.52f + wOffset.x, v.y * 0.52f + wOffset.y, v.z * 0.52f + wOffset.z)
                }
            )
        }

        // Floating Emote Holo Crystal above head
        if (activeEmote != null) {
            addOctahedron(
                faces,
                Vec3(0f, 1.12f + 0.06f * sin(animPhase * 2f), 0f),
                0.15f, 0.20f, 0.15f,
                activeEmote.accentColor,
                emissive = true,
                metallic = 0.9f
            )
        }

        return Mesh3D(faces = faces, boundingRadius = 1.75f)
    }

    fun buildFortPropMesh3D(propType: FortPropType): Mesh3D {
        val faces = mutableListOf<MeshFace>()
        when (propType) {
            FortPropType.MECH -> {
                val hull = Color(0xFF283244)
                val dark = Color(0xFF141B29)
                addBox(faces, Vec3(-0.28f, -0.58f, 0f), 0.26f, 0.72f, 0.30f, dark, false, 0.5f)
                addBox(faces, Vec3(0.28f, -0.58f, 0f), 0.26f, 0.72f, 0.30f, dark, false, 0.5f)
                addBox(faces, Vec3(0f, 0.16f, 0f), 0.82f, 0.66f, 0.56f, hull, false, 0.65f)
                addBox(faces, Vec3(0f, 0.22f, 0.30f), 0.48f, 0.16f, 0.06f, RarityMythic, true, 0.95f)
                addBox(faces, Vec3(-0.62f, 0.24f, 0.14f), 0.28f, 0.28f, 0.70f, dark, false, 0.7f)
                addBox(faces, Vec3(0.62f, 0.24f, 0.14f), 0.28f, 0.28f, 0.70f, dark, false, 0.7f)
                addBox(faces, Vec3(-0.62f, 0.24f, 0.52f), 0.10f, 0.10f, 0.08f, TacticalAmber, true, 1.0f)
                addBox(faces, Vec3(0.62f, 0.24f, 0.52f), 0.10f, 0.10f, 0.08f, TacticalAmber, true, 1.0f)
            }
            FortPropType.TURRET -> {
                val base = Color(0xFF1F2937)
                addCylinder(faces, Vec3(0f, -0.56f, 0f), 0.58f, 0.26f, 8, base, false, 0.6f)
                addCylinder(faces, Vec3(0f, -0.22f, 0f), 0.22f, 0.44f, 8, Color(0xFF334155), false, 0.7f)
                addBox(faces, Vec3(0f, 0.16f, -0.05f), 0.48f, 0.32f, 0.56f, base, false, 0.65f)
                addBox(faces, Vec3(-0.14f, 0.18f, 0.52f), 0.10f, 0.10f, 0.68f, Color(0xFF64748B), false, 0.85f)
                addBox(faces, Vec3(0.14f, 0.18f, 0.52f), 0.10f, 0.10f, 0.68f, Color(0xFF64748B), false, 0.85f)
                addBox(faces, Vec3(0f, 0.36f, 0.02f), 0.26f, 0.10f, 0.24f, NeonCyan, true, 0.95f)
            }
            FortPropType.DRONE -> {
                val shell = Color(0xFF1E293B)
                addOctahedron(faces, Vec3(0f, 0.06f, 0f), 0.46f, 0.28f, 0.46f, shell, false, 0.65f)
                addBox(faces, Vec3(0f, 0.08f, 0.44f), 0.22f, 0.10f, 0.08f, NeonCyan, true, 1.0f)
                addBox(faces, Vec3(-0.62f, 0.18f, 0f), 0.42f, 0.05f, 0.20f, RarityEpic, true, 0.8f)
                addBox(faces, Vec3(0.62f, 0.18f, 0f), 0.42f, 0.05f, 0.20f, RarityEpic, true, 0.8f)
            }
            FortPropType.CRATE -> {
                val frame = Color(0xFF1A2234)
                addBox(faces, Vec3(0f, 0f, 0f), 0.96f, 0.78f, 0.78f, frame, false, 0.5f)
                addBox(faces, Vec3(0f, 0.42f, 0f), 1.02f, 0.10f, 0.84f, Color(0xFF334155), false, 0.65f)
                addBox(faces, Vec3(0f, 0.02f, 0f), 1.00f, 0.12f, 0.82f, TacticalAmber, true, 0.9f)
                addBox(faces, Vec3(0f, 0f, 0f), 0.18f, 0.82f, 0.82f, NeonCyan, true, 0.9f)
            }
            FortPropType.WARP_CRYSTAL -> {
                addOctahedron(faces, Vec3(0f, 0.15f, 0f), 0.45f, 0.75f, 0.45f, RarityEpic, true, 0.95f)
                addOctahedron(faces, Vec3(0f, 0.15f, 0f), 0.25f, 0.45f, 0.25f, NeonCyan, true, 1.0f)
                addCylinder(faces, Vec3(0f, -0.72f, 0f), 0.56f, 0.14f, 8, Color(0xFF1E293B), false, 0.6f)
                addCylinder(faces, Vec3(0f, -0.62f, 0f), 0.44f, 0.04f, 8, RarityMythic, true, 0.9f)
            }
        }
        return Mesh3D(faces = faces, boundingRadius = 1.65f)
    }

    fun createStarterBlueprint(category: ModelCategory): List<ModelPartSpec> = when (category) {
        ModelCategory.WEAPON -> listOf(
            ModelPartSpec("p1", "Receiver Hull", ModelPrimitive.BOX, 0f, 0.04f, 0f, 0.95f, 0.22f, 0.18f, 0xFF1E293BL),
            ModelPartSpec("p2", "Rail Barrel", ModelPrimitive.BOX, 0.68f, 0.08f, 0f, 0.62f, 0.10f, 0.10f, 0xFF475569L),
            ModelPartSpec("p3", "Neon Core Strip", ModelPrimitive.BOX, 0.16f, 0.06f, 0f, 0.52f, 0.05f, 0.20f, 0xFF00E5FFL, emissive = true),
            ModelPartSpec("p4", "Optic Sight", ModelPrimitive.PRISM, -0.04f, 0.24f, 0f, 0.26f, 0.14f, 0.12f, 0xFFA855F7L, emissive = true),
            ModelPartSpec("p5", "Energy Mag", ModelPrimitive.BOX, 0.08f, -0.24f, 0f, 0.16f, 0.34f, 0.12f, 0xFFFFB300L)
        )
        ModelCategory.CHARACTER -> listOf(
            ModelPartSpec("p1", "Armor Torso", ModelPrimitive.BOX, 0f, 0.08f, 0f, 0.56f, 0.60f, 0.34f, 0xFF1E293BL),
            ModelPartSpec("p2", "Helmet Dome", ModelPrimitive.BOX, 0f, 0.60f, 0f, 0.34f, 0.34f, 0.34f, 0xFF475569L),
            ModelPartSpec("p3", "Cyber Visor", ModelPrimitive.BOX, 0f, 0.62f, 0.19f, 0.26f, 0.11f, 0.06f, 0xFF00E5FFL, emissive = true),
            ModelPartSpec("p4", "Left Pauldron", ModelPrimitive.PRISM, -0.40f, 0.28f, 0f, 0.24f, 0.24f, 0.28f, 0xFFFFB300L),
            ModelPartSpec("p5", "Right Pauldron", ModelPrimitive.PRISM, 0.40f, 0.28f, 0f, 0.24f, 0.24f, 0.28f, 0xFFFFB300L),
            ModelPartSpec("p6", "Left Leg", ModelPrimitive.CYLINDER, -0.18f, -0.52f, 0f, 0.22f, 0.62f, 0.22f, 0xFF1E293BL),
            ModelPartSpec("p7", "Right Leg", ModelPrimitive.CYLINDER, 0.18f, -0.52f, 0f, 0.22f, 0.62f, 0.22f, 0xFF1E293BL)
        )
        ModelCategory.VEHICLE -> listOf(
            ModelPartSpec("p1", "Fuselage", ModelPrimitive.PRISM, 0f, 0.0f, 0f, 0.72f, 0.34f, 1.05f, 0xFF1E293BL),
            ModelPartSpec("p2", "Left Wing", ModelPrimitive.BOX, -0.64f, 0.02f, -0.08f, 0.72f, 0.08f, 0.44f, 0xFF475569L),
            ModelPartSpec("p3", "Right Wing", ModelPrimitive.BOX, 0.64f, 0.02f, -0.08f, 0.72f, 0.08f, 0.44f, 0xFF475569L),
            ModelPartSpec("p4", "Cockpit Glass", ModelPrimitive.OCTAHEDRON, 0f, 0.22f, 0.18f, 0.36f, 0.22f, 0.44f, 0xFF00E5FFL, emissive = true),
            ModelPartSpec("p5", "Thruster Core", ModelPrimitive.CYLINDER, 0f, 0.0f, -0.58f, 0.28f, 0.20f, 0.28f, 0xFFFF2A6DL, emissive = true)
        )
        ModelCategory.FORT_PROP -> listOf(
            ModelPartSpec("p1", "Fort Bunker", ModelPrimitive.BOX, 0f, -0.20f, 0f, 1.05f, 0.68f, 0.90f, 0xFF1E293BL),
            ModelPartSpec("p2", "Watch Spire", ModelPrimitive.CYLINDER, 0f, 0.42f, 0f, 0.46f, 0.62f, 0.46f, 0xFF475569L),
            ModelPartSpec("p3", "Shield Beacon", ModelPrimitive.OCTAHEDRON, 0f, 0.92f, 0f, 0.34f, 0.42f, 0.34f, 0xFF10B981L, emissive = true)
        )
        ModelCategory.CUSTOM -> listOf(
            ModelPartSpec("p1", "Base Block", ModelPrimitive.BOX, 0f, -0.25f, 0f, 0.85f, 0.35f, 0.85f, 0xFF1E293BL),
            ModelPartSpec("p2", "Warp Crystal", ModelPrimitive.OCTAHEDRON, 0f, 0.32f, 0f, 0.55f, 0.70f, 0.55f, 0xFFA855F7L, emissive = true)
        )
    }

    fun bootstrapRandomParts(category: ModelCategory, random: Random = Random.Default): List<ModelPartSpec> {
        val base = createStarterBlueprint(category).toMutableList()
        val accents = listOf(0xFF00E5FFL, 0xFFFFB300L, 0xFFA855F7L, 0xFFFF2A6DL, 0xFF10B981L)
        val chosenAccent = accents[random.nextInt(accents.size)]
        val extraCount = random.nextInt(1, 4)
        repeat(extraCount) { idx ->
            val prim = ModelPrimitive.entries[random.nextInt(ModelPrimitive.entries.size)]
            val symX = (random.nextFloat() * 0.8f - 0.4f)
            base += ModelPartSpec(
                id = "boot_${random.nextInt(1000, 9999)}_$idx",
                name = "Mod ${prim.displayName} ${idx + 1}",
                primitive = prim,
                posX = (symX * 10f).toInt() / 10f,
                posY = ((random.nextFloat() * 0.9f - 0.35f) * 10f).toInt() / 10f,
                posZ = ((random.nextFloat() * 0.7f - 0.35f) * 10f).toInt() / 10f,
                scaleX = 0.18f + random.nextFloat() * 0.35f,
                scaleY = 0.18f + random.nextFloat() * 0.35f,
                scaleZ = 0.18f + random.nextFloat() * 0.35f,
                colorArgb = if (idx % 2 == 0) chosenAccent else 0xFF334155L,
                emissive = idx % 2 == 0
            )
        }
        return base
    }

    private fun addBox(
        out: MutableList<MeshFace>,
        center: Vec3,
        sx: Float,
        sy: Float,
        sz: Float,
        color: Color,
        emissive: Boolean,
        metallic: Float,
        tag: String = ""
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val p000 = Vec3(center.x - hx, center.y - hy, center.z - hz)
        val p001 = Vec3(center.x - hx, center.y - hy, center.z + hz)
        val p010 = Vec3(center.x - hx, center.y + hy, center.z - hz)
        val p011 = Vec3(center.x - hx, center.y + hy, center.z + hz)
        val p100 = Vec3(center.x + hx, center.y - hy, center.z - hz)
        val p101 = Vec3(center.x + hx, center.y - hy, center.z + hz)
        val p110 = Vec3(center.x + hx, center.y + hy, center.z - hz)
        val p111 = Vec3(center.x + hx, center.y + hy, center.z + hz)

        // 6 quad faces with outward CCW winding
        out += MeshFace(listOf(p001, p101, p111, p011), color, emissive, metallic, tag) // Front +Z
        out += MeshFace(listOf(p100, p000, p010, p110), color, emissive, metallic, tag) // Back -Z
        out += MeshFace(listOf(p011, p111, p110, p010), color, emissive, metallic, tag) // Top +Y
        out += MeshFace(listOf(p000, p100, p101, p001), color, emissive, metallic, tag) // Bottom -Y
        out += MeshFace(listOf(p101, p100, p110, p111), color, emissive, metallic, tag) // Right +X
        out += MeshFace(listOf(p000, p001, p011, p010), color, emissive, metallic, tag) // Left -X
    }

    private fun addPrism(
        out: MutableList<MeshFace>,
        center: Vec3,
        sx: Float,
        sy: Float,
        sz: Float,
        color: Color,
        emissive: Boolean,
        metallic: Float,
        tag: String = ""
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val b0 = Vec3(center.x - hx, center.y - hy, center.z - hz)
        val b1 = Vec3(center.x + hx, center.y - hy, center.z - hz)
        val b2 = Vec3(center.x + hx, center.y - hy, center.z + hz)
        val b3 = Vec3(center.x - hx, center.y - hy, center.z + hz)
        val tFront = Vec3(center.x, center.y + hy, center.z + hz * 0.45f)
        val tBack = Vec3(center.x, center.y + hy, center.z - hz * 0.45f)

        out += MeshFace(listOf(b0, b1, b2, b3), color, emissive, metallic, tag)
        out += MeshFace(listOf(b3, b2, tFront), color, emissive, metallic, tag)
        out += MeshFace(listOf(b1, b0, tBack), color, emissive, metallic, tag)
        out += MeshFace(listOf(b2, b1, tBack, tFront), color, emissive, metallic, tag)
        out += MeshFace(listOf(b0, b3, tFront, tBack), color, emissive, metallic, tag)
    }

    private fun addOctahedron(
        out: MutableList<MeshFace>,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        color: Color,
        emissive: Boolean,
        metallic: Float,
        tag: String = ""
    ) {
        val top = Vec3(center.x, center.y + ry, center.z)
        val bot = Vec3(center.x, center.y - ry, center.z)
        val px = Vec3(center.x + rx, center.y, center.z)
        val nx = Vec3(center.x - rx, center.y, center.z)
        val pz = Vec3(center.x, center.y, center.z + rz)
        val nz = Vec3(center.x, center.y, center.z - rz)

        out += MeshFace(listOf(pz, px, top), color, emissive, metallic, tag)
        out += MeshFace(listOf(px, nz, top), color, emissive, metallic, tag)
        out += MeshFace(listOf(nz, nx, top), color, emissive, metallic, tag)
        out += MeshFace(listOf(nx, pz, top), color, emissive, metallic, tag)
        out += MeshFace(listOf(px, pz, bot), color, emissive, metallic, tag)
        out += MeshFace(listOf(nz, px, bot), color, emissive, metallic, tag)
        out += MeshFace(listOf(nx, nz, bot), color, emissive, metallic, tag)
        out += MeshFace(listOf(pz, nx, bot), color, emissive, metallic, tag)
    }

    private fun addCylinder(
        out: MutableList<MeshFace>,
        center: Vec3,
        radius: Float,
        height: Float,
        segments: Int,
        color: Color,
        emissive: Boolean,
        metallic: Float,
        tag: String = "",
        axisZ: Boolean = false
    ) {
        val halfH = height * 0.5f
        val ringA = mutableListOf<Vec3>()
        val ringB = mutableListOf<Vec3>()
        for (i in 0 until segments) {
            val angle = (2.0 * PI * i / segments).toFloat()
            val c = cos(angle) * radius
            val s = sin(angle) * radius
            if (axisZ) {
                // Cylinder oriented along X-axis for weapon barrels/scopes
                ringA += Vec3(center.x - halfH, center.y + c, center.z + s)
                ringB += Vec3(center.x + halfH, center.y + c, center.z + s)
            } else {
                ringA += Vec3(center.x + c, center.y - halfH, center.z + s)
                ringB += Vec3(center.x + c, center.y + halfH, center.z + s)
            }
        }
        for (i in 0 until segments) {
            val next = (i + 1) % segments
            out += MeshFace(listOf(ringA[i], ringA[next], ringB[next], ringB[i]), color, emissive, metallic, tag)
        }
        out += MeshFace(ringB.toList(), color, emissive, metallic, tag)
        out += MeshFace(ringA.reversed(), color, emissive, metallic, tag)
    }

    private fun blendColor(a: Color, b: Color, t: Float): Color {
        val k = t.coerceIn(0f, 1f)
        return Color(
            red = a.red * (1f - k) + b.red * k,
            green = a.green * (1f - k) + b.green * k,
            blue = a.blue * (1f - k) + b.blue * k,
            alpha = 1f
        )
    }
}

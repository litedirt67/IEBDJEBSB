package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.model.CharacterOperator
import com.example.model.EmoteType
import com.example.model.SkinCatalog
import com.example.model.SkinTemplate
import kotlin.math.sin

@Composable
fun CharacterOperatorArt(
    operator: CharacterOperator,
    equippedTemplateId: String,
    wearFloat: Double,
    activeEmote: EmoteType? = null,
    isCompactSquadmate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val template = SkinCatalog.findTemplate(equippedTemplateId)
    val infinite = rememberInfiniteTransition(label = "operator_idle")
    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    val emoteIntensity by animateFloatAsState(
        targetValue = if (activeEmote != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 240f),
        label = "emote_intensity"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawOperatorCharacter(
            operator = operator,
            weaponTemplate = template,
            wearFloat = wearFloat,
            breath = breath,
            pulsePhase = pulsePhase,
            activeEmote = activeEmote,
            emoteIntensity = emoteIntensity,
            isCompact = isCompactSquadmate
        )
    }
}

private fun DrawScope.drawOperatorCharacter(
    operator: CharacterOperator,
    weaponTemplate: SkinTemplate,
    wearFloat: Double,
    breath: Float,
    pulsePhase: Float,
    activeEmote: EmoteType?,
    emoteIntensity: Float,
    isCompact: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    val bodyBounce = when (activeEmote) {
        EmoteType.NEON_VICTORY -> -h * 0.03f * (0.5f + 0.5f * sin(pulsePhase * 2f)) * emoteIntensity
        else -> -h * 0.01f * breath
    }

    // Glowing holographic pedestal under operator feet
    val padY = h * 0.87f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(operator.visorGlow.copy(alpha = 0.42f), Color.Transparent),
            center = Offset(cx, padY),
            radius = w * 0.36f
        ),
        topLeft = Offset(cx - w * 0.34f, padY - h * 0.06f),
        size = Size(w * 0.68f, h * 0.12f)
    )
    drawOval(
        color = operator.visorGlow.copy(alpha = 0.78f),
        topLeft = Offset(cx - w * 0.25f, padY - h * 0.032f),
        size = Size(w * 0.50f, h * 0.064f),
        style = Stroke(width = 2.4f)
    )

    // Emote Background Aura Ring
    if (activeEmote != null && emoteIntensity > 0.05f) {
        val auraRadius = minOf(w, h) * (0.34f + 0.04f * sin(pulsePhase)) * emoteIntensity
        drawCircle(
            color = activeEmote.accentColor.copy(alpha = 0.28f * emoteIntensity),
            radius = auraRadius,
            center = Offset(cx, h * 0.45f),
            style = Stroke(width = 3.5f)
        )
    }

    withTransform({ translate(left = 0f, top = bodyBounce) }) {
        // Armored Legs & Boots
        val hipY = h * 0.56f
        val footY = h * 0.85f
        val legW = w * 0.085f

        // Left Leg
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(operator.armorPrimary, operator.armorSecondary)),
            topLeft = Offset(cx - w * 0.115f, hipY),
            size = Size(legW, footY - hipY),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Right Leg
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(operator.armorPrimary, operator.armorSecondary)),
            topLeft = Offset(cx + w * 0.03f, hipY),
            size = Size(legW, footY - hipY),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Knee Pads Neon Trim
        drawRect(
            color = operator.visorGlow.copy(alpha = 0.8f),
            topLeft = Offset(cx - w * 0.105f, h * 0.68f),
            size = Size(legW * 0.75f, h * 0.022f)
        )
        drawRect(
            color = operator.visorGlow.copy(alpha = 0.8f),
            topLeft = Offset(cx + w * 0.04f, h * 0.68f),
            size = Size(legW * 0.75f, h * 0.022f)
        )

        // Torso & Tactical Chest Rig
        val torsoPath = Path().apply {
            moveTo(cx - w * 0.16f, h * 0.31f)
            lineTo(cx + w * 0.16f, h * 0.31f)
            lineTo(cx + w * 0.12f, h * 0.58f)
            lineTo(cx - w * 0.12f, h * 0.58f)
            close()
        }
        drawPath(
            path = torsoPath,
            brush = Brush.linearGradient(
                colors = listOf(operator.armorPrimary, operator.armorSecondary, operator.armorPrimary)
            )
        )
        drawPath(
            path = torsoPath,
            color = operator.capeOrTrim.copy(alpha = 0.65f),
            style = Stroke(width = 2.2f)
        )

        // Glowing Chest Reactor Core
        drawCircle(
            color = operator.visorGlow,
            radius = minOf(w, h) * 0.025f,
            center = Offset(cx, h * 0.41f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.7f),
            radius = minOf(w, h) * 0.011f,
            center = Offset(cx, h * 0.41f)
        )

        // Heavy Shoulder Pauldrons
        drawRoundRect(
            color = operator.armorPrimary,
            topLeft = Offset(cx - w * 0.21f, h * 0.30f),
            size = Size(w * 0.085f, h * 0.09f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = operator.armorPrimary,
            topLeft = Offset(cx + w * 0.125f, h * 0.30f),
            size = Size(w * 0.085f, h * 0.09f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawLine(
            color = operator.visorGlow,
            start = Offset(cx - w * 0.195f, h * 0.32f),
            end = Offset(cx - w * 0.135f, h * 0.32f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = operator.visorGlow,
            start = Offset(cx + w * 0.135f, h * 0.32f),
            end = Offset(cx + w * 0.195f, h * 0.32f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )

        // Armored Helmet & Glowing Visor
        val headY = h * 0.22f
        val headRadius = minOf(w, h) * 0.088f
        drawCircle(
            brush = Brush.verticalGradient(listOf(operator.armorPrimary, operator.armorSecondary)),
            radius = headRadius,
            center = Offset(cx, headY)
        )
        drawCircle(
            color = operator.capeOrTrim.copy(alpha = 0.75f),
            radius = headRadius,
            center = Offset(cx, headY),
            style = Stroke(width = 2.2f)
        )

        // Tactical Visor shape
        val visorPath = Path().apply {
            moveTo(cx - headRadius * 0.68f, headY - headRadius * 0.18f)
            lineTo(cx + headRadius * 0.68f, headY - headRadius * 0.18f)
            lineTo(cx + headRadius * 0.45f, headY + headRadius * 0.26f)
            lineTo(cx - headRadius * 0.45f, headY + headRadius * 0.26f)
            close()
        }
        drawPath(
            path = visorPath,
            brush = Brush.horizontalGradient(
                colors = listOf(operator.visorGlow, Color.White.copy(alpha = 0.9f), operator.visorGlow)
            )
        )

        // Arms & Equipped Weapon Pose (responds dynamically to activeEmote!)
        when (activeEmote) {
            EmoteType.SALUTE -> {
                // Left arm down, right arm crisp salute to helmet
                drawLine(
                    color = operator.armorPrimary,
                    start = Offset(cx - w * 0.17f, h * 0.36f),
                    end = Offset(cx - w * 0.19f, h * 0.54f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = operator.armorPrimary,
                    start = Offset(cx + w * 0.17f, h * 0.36f),
                    end = Offset(cx + w * 0.08f, headY - headRadius * 0.1f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
            }
            EmoteType.NEON_VICTORY -> {
                // Both arms raised triumphantly!
                drawLine(
                    color = operator.armorPrimary,
                    start = Offset(cx - w * 0.17f, h * 0.36f),
                    end = Offset(cx - w * 0.25f, h * 0.18f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = operator.armorPrimary,
                    start = Offset(cx + w * 0.17f, h * 0.36f),
                    end = Offset(cx + w * 0.25f, h * 0.18f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                // Combat ready arms holding the equipped weapon model across torso
                drawLine(
                    color = operator.armorPrimary,
                    start = Offset(cx - w * 0.17f, h * 0.36f),
                    end = Offset(cx - w * 0.05f, h * 0.48f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = operator.armorPrimary,
                    start = Offset(cx + w * 0.17f, h * 0.36f),
                    end = Offset(cx + w * 0.12f, h * 0.46f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Render Equipped Weapon Model in Operator's Hands!
        val weaponScale = if (isCompact) 0.48f else 0.62f
        val weaponW = w * weaponScale
        val weaponH = h * (if (isCompact) 0.24f else 0.28f)
        val weaponAngle = when (activeEmote) {
            EmoteType.WEAPON_FLEX -> -24f + sin(pulsePhase) * 6f
            EmoteType.SALUTE, EmoteType.NEON_VICTORY -> 22f
            else -> -8f
        }
        val weaponOffset = when (activeEmote) {
            EmoteType.WEAPON_FLEX -> Offset(cx - weaponW * 0.48f, h * 0.28f)
            EmoteType.SALUTE, EmoteType.NEON_VICTORY -> Offset(cx - weaponW * 0.55f, h * 0.44f)
            else -> Offset(cx - weaponW * 0.44f, h * 0.34f)
        }

        withTransform({
            translate(left = weaponOffset.x, top = weaponOffset.y)
            rotate(degrees = weaponAngle, pivot = Offset(weaponW * 0.5f, weaponH * 0.5f))
            scale(scaleX = weaponW / w, scaleY = weaponH / h, pivot = Offset.Zero)
        }) {
            drawWeaponSkin(
                template = weaponTemplate,
                wearFloat = wearFloat,
                showBackdropGlow = false
            )
        }
    }

    // Floating Emote Hologram Projection above Character
    if (activeEmote != null && emoteIntensity > 0.1f) {
        val holoY = h * 0.08f
        drawCircle(
            color = activeEmote.accentColor.copy(alpha = 0.22f * emoteIntensity),
            radius = minOf(w, h) * 0.075f,
            center = Offset(cx, holoY)
        )
        drawCircle(
            color = activeEmote.accentColor,
            radius = minOf(w, h) * 0.075f,
            center = Offset(cx, holoY),
            style = Stroke(width = 2.6f)
        )
    }
}

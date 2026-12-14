package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.model.SkinCatalog
import com.example.model.SkinPattern
import com.example.model.SkinTemplate
import com.example.model.WeaponType

@Composable
fun WeaponSkinArt(
    templateId: String,
    wearFloat: Double,
    modifier: Modifier = Modifier
) {
    val template = SkinCatalog.findTemplate(templateId)
    Canvas(modifier = modifier.fillMaxSize()) {
        drawWeaponSkin(template = template, wearFloat = wearFloat, showBackdropGlow = true)
    }
}

fun DrawScope.drawWeaponSkin(
    template: SkinTemplate,
    wearFloat: Double,
    showBackdropGlow: Boolean = true
) {
    val w = size.width
    val h = size.height

    if (showBackdropGlow) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    template.accentColor.copy(alpha = 0.28f),
                    template.primaryColor.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.50f),
                radius = maxOf(w, h) * 0.65f
            )
        )
    }

    val bodyPath = buildWeaponBodyPath(template.weaponType, w, h)
    val upperReceiverPath = buildUpperReceiverPath(template.weaponType, w, h)
    val accentPath = buildWeaponAccentPath(template.weaponType, w, h)

    // Soft 3D offset drop shadow
    withTransform({ translate(left = w * 0.012f, top = h * 0.032f) }) {
        drawPath(path = bodyPath, color = Color.Black.copy(alpha = 0.58f))
    }

    // Lower receiver & stock base gradient
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                template.primaryColor,
                template.trimColor,
                Color(0xFF0B0F17)
            )
        )
    )

    // Upper receiver metallic highlight bevel
    drawPath(
        path = upperReceiverPath,
        brush = Brush.linearGradient(
            colors = listOf(
                template.primaryColor.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.16f),
                template.primaryColor.copy(alpha = 0.85f)
            ),
            start = Offset(w * 0.2f, h * 0.25f),
            end = Offset(w * 0.85f, h * 0.50f)
        )
    )

    // Clipped pattern & wear float scuffs
    clipPath(bodyPath) {
        drawPatternOverlay(
            pattern = template.pattern,
            accent = template.accentColor,
            trim = template.trimColor,
            w = w,
            h = h
        )
        // Specular metallic sheen
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent),
                start = Offset(w * 0.25f, h * 0.2f),
                end = Offset(w * 0.65f, h * 0.7f)
            )
        )
        if (wearFloat > 0.18) {
            val scuffAlpha = ((wearFloat - 0.14) * 0.38).toFloat().coerceIn(0.06f, 0.30f)
            for (i in 0..6) {
                val x = w * (0.16f + i * 0.11f)
                val y = h * (0.37f + ((i * 37) % 24) / 100f)
                drawLine(
                    color = Color(0xFFCBD5E1).copy(alpha = scuffAlpha),
                    start = Offset(x, y),
                    end = Offset(x + w * 0.045f, y - h * 0.055f),
                    strokeWidth = 2.0f
                )
            }
        }
    }

    // Optic / Holographic Sight Glass & Reticle
    drawWeaponOptic(template.weaponType, template.accentColor, w, h)

    // Muzzle Brake & Barrel Vents
    drawBarrelDetails(template.weaponType, template.accentColor, w, h)

    // Glowing Neon Core Strip
    drawPath(
        path = accentPath,
        brush = Brush.horizontalGradient(
            colors = listOf(template.accentColor, Color.White.copy(alpha = 0.8f), template.accentColor)
        )
    )

    // Crisp rim outline
    drawPath(
        path = bodyPath,
        color = template.accentColor.copy(alpha = 0.85f),
        style = Stroke(width = (h * 0.018f).coerceIn(1.5f, 3.0f))
    )
}

private fun DrawScope.drawWeaponOptic(type: WeaponType, accent: Color, w: Float, h: Float) {
    when (type) {
        WeaponType.PHANTOM_SNIPER -> {
            // Long sniper scope with glowing objective glass
            drawRoundRect(
                color = Color(0xFF141B29),
                topLeft = Offset(w * 0.37f, h * 0.23f),
                size = Size(w * 0.22f, h * 0.08f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawCircle(
                color = accent.copy(alpha = 0.85f),
                radius = h * 0.028f,
                center = Offset(w * 0.585f, h * 0.27f)
            )
        }
        WeaponType.VANDAL_RIFLE, WeaponType.SPECTER_SMG -> {
            // Compact reflex holo sight
            drawRoundRect(
                color = Color(0xFF141B29),
                topLeft = Offset(w * 0.39f, h * 0.27f),
                size = Size(w * 0.11f, h * 0.07f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawCircle(
                color = accent,
                radius = h * 0.014f,
                center = Offset(w * 0.445f, h * 0.305f)
            )
        }
        WeaponType.BREACH_SHOTGUN -> {
            // Iron ghost-ring sight
            drawRect(
                color = accent,
                topLeft = Offset(w * 0.35f, h * 0.355f),
                size = Size(w * 0.06f, h * 0.03f)
            )
        }
    }
}

private fun DrawScope.drawBarrelDetails(type: WeaponType, accent: Color, w: Float, h: Float) {
    val barrelY = when (type) {
        WeaponType.PHANTOM_SNIPER -> h * 0.415f
        WeaponType.BREACH_SHOTGUN -> h * 0.425f
        else -> h * 0.415f
    }
    val startX = when (type) {
        WeaponType.SPECTER_SMG -> w * 0.67f
        WeaponType.PHANTOM_SNIPER -> w * 0.62f
        else -> w * 0.64f
    }
    val endX = if (type == WeaponType.PHANTOM_SNIPER) w * 0.90f else w * 0.84f
    val step = (endX - startX) / 5f
    for (i in 0..3) {
        val x = startX + i * step
        drawLine(
            color = accent.copy(alpha = 0.65f),
            start = Offset(x, barrelY - h * 0.015f),
            end = Offset(x, barrelY + h * 0.015f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawPatternOverlay(
    pattern: SkinPattern,
    accent: Color,
    trim: Color,
    w: Float,
    h: Float
) {
    when (pattern) {
        SkinPattern.CARBON -> {
            val step = w * 0.035f
            var x = 0f
            while (x < w) {
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(x, 0f),
                    end = Offset(x - h * 0.32f, h),
                    strokeWidth = 1.6f
                )
                x += step
            }
        }
        SkinPattern.HEX_GRID -> {
            val step = w * 0.065f
            var x = w * 0.1f
            while (x < w * 0.9f) {
                drawCircle(
                    color = accent.copy(alpha = 0.24f),
                    radius = step * 0.30f,
                    center = Offset(x, h * 0.44f),
                    style = Stroke(width = 1.7f)
                )
                drawCircle(
                    color = trim.copy(alpha = 0.18f),
                    radius = step * 0.25f,
                    center = Offset(x + step * 0.5f, h * 0.54f),
                    style = Stroke(width = 1.5f)
                )
                x += step
            }
        }
        SkinPattern.CIRCUIT -> {
            for (i in 0..4) {
                val y = h * (0.38f + i * 0.052f)
                val startX = w * (0.18f + i * 0.07f)
                val midX = startX + w * 0.18f
                drawLine(
                    color = accent.copy(alpha = 0.52f),
                    start = Offset(startX, y),
                    end = Offset(midX, y),
                    strokeWidth = 2.3f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = accent,
                    radius = 3.5f,
                    center = Offset(midX, y)
                )
            }
        }
        SkinPattern.SOLAR_FLARE -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, accent.copy(alpha = 0.62f), trim.copy(alpha = 0.45f), Color.Transparent),
                    start = Offset(w * 0.15f, h * 0.2f),
                    end = Offset(w * 0.85f, h * 0.75f)
                ),
                size = Size(w, h)
            )
        }
        SkinPattern.VOID_SHARD -> {
            val shard = Path().apply {
                moveTo(w * 0.22f, h * 0.32f)
                lineTo(w * 0.46f, h * 0.48f)
                lineTo(w * 0.35f, h * 0.65f)
                close()
                moveTo(w * 0.52f, h * 0.36f)
                lineTo(w * 0.78f, h * 0.44f)
                lineTo(w * 0.62f, h * 0.62f)
                close()
            }
            drawPath(shard, color = accent.copy(alpha = 0.42f))
            drawRoundRect(
                color = trim.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.38f, h * 0.41f),
                size = Size(w * 0.24f, h * 0.05f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
}

private fun buildUpperReceiverPath(type: WeaponType, w: Float, h: Float): Path = Path().apply {
    when (type) {
        WeaponType.VANDAL_RIFLE -> {
            moveTo(w * 0.24f, h * 0.38f)
            lineTo(w * 0.60f, h * 0.34f)
            lineTo(w * 0.88f, h * 0.39f)
            lineTo(w * 0.88f, h * 0.43f)
            lineTo(w * 0.24f, h * 0.43f)
            close()
        }
        WeaponType.SPECTER_SMG -> {
            moveTo(w * 0.28f, h * 0.37f)
            lineTo(w * 0.63f, h * 0.37f)
            lineTo(w * 0.84f, h * 0.40f)
            lineTo(w * 0.84f, h * 0.44f)
            lineTo(w * 0.28f, h * 0.44f)
            close()
        }
        WeaponType.PHANTOM_SNIPER -> {
            moveTo(w * 0.25f, h * 0.40f)
            lineTo(w * 0.58f, h * 0.35f)
            lineTo(w * 0.95f, h * 0.39f)
            lineTo(w * 0.95f, h * 0.425f)
            lineTo(w * 0.25f, h * 0.43f)
            close()
        }
        WeaponType.BREACH_SHOTGUN -> {
            moveTo(w * 0.29f, h * 0.39f)
            lineTo(w * 0.88f, h * 0.39f)
            lineTo(w * 0.88f, h * 0.44f)
            lineTo(w * 0.29f, h * 0.44f)
            close()
        }
    }
}

private fun buildWeaponBodyPath(type: WeaponType, w: Float, h: Float): Path = Path().apply {
    when (type) {
        WeaponType.VANDAL_RIFLE -> {
            moveTo(w * 0.08f, h * 0.44f)
            lineTo(w * 0.26f, h * 0.40f)
            lineTo(w * 0.33f, h * 0.34f)
            lineTo(w * 0.58f, h * 0.34f)
            lineTo(w * 0.62f, h * 0.39f)
            lineTo(w * 0.90f, h * 0.39f)
            lineTo(w * 0.90f, h * 0.44f)
            lineTo(w * 0.74f, h * 0.44f)
            lineTo(w * 0.72f, h * 0.50f)
            lineTo(w * 0.55f, h * 0.50f)
            lineTo(w * 0.59f, h * 0.72f)
            lineTo(w * 0.50f, h * 0.73f)
            lineTo(w * 0.46f, h * 0.51f)
            lineTo(w * 0.36f, h * 0.51f)
            lineTo(w * 0.32f, h * 0.70f)
            lineTo(w * 0.24f, h * 0.70f)
            lineTo(w * 0.27f, h * 0.51f)
            lineTo(w * 0.08f, h * 0.58f)
            close()
        }
        WeaponType.SPECTER_SMG -> {
            moveTo(w * 0.16f, h * 0.42f)
            lineTo(w * 0.30f, h * 0.37f)
            lineTo(w * 0.60f, h * 0.37f)
            lineTo(w * 0.65f, h * 0.40f)
            lineTo(w * 0.84f, h * 0.40f)
            lineTo(w * 0.84f, h * 0.48f)
            lineTo(w * 0.58f, h * 0.48f)
            lineTo(w * 0.56f, h * 0.72f)
            lineTo(w * 0.48f, h * 0.72f)
            lineTo(w * 0.48f, h * 0.51f)
            lineTo(w * 0.36f, h * 0.51f)
            lineTo(w * 0.32f, h * 0.69f)
            lineTo(w * 0.24f, h * 0.69f)
            lineTo(w * 0.26f, h * 0.50f)
            lineTo(w * 0.16f, h * 0.50f)
            close()
        }
        WeaponType.PHANTOM_SNIPER -> {
            moveTo(w * 0.05f, h * 0.45f)
            lineTo(w * 0.25f, h * 0.41f)
            lineTo(w * 0.36f, h * 0.35f)
            lineTo(w * 0.40f, h * 0.31f)
            lineTo(w * 0.57f, h * 0.31f)
            lineTo(w * 0.58f, h * 0.36f)
            lineTo(w * 0.95f, h * 0.39f)
            lineTo(w * 0.95f, h * 0.44f)
            lineTo(w * 0.64f, h * 0.45f)
            lineTo(w * 0.56f, h * 0.52f)
            lineTo(w * 0.54f, h * 0.64f)
            lineTo(w * 0.44f, h * 0.64f)
            lineTo(w * 0.43f, h * 0.52f)
            lineTo(w * 0.32f, h * 0.52f)
            lineTo(w * 0.28f, h * 0.69f)
            lineTo(w * 0.21f, h * 0.69f)
            lineTo(w * 0.23f, h * 0.52f)
            lineTo(w * 0.05f, h * 0.57f)
            close()
        }
        WeaponType.BREACH_SHOTGUN -> {
            moveTo(w * 0.10f, h * 0.47f)
            lineTo(w * 0.29f, h * 0.39f)
            lineTo(w * 0.88f, h * 0.39f)
            lineTo(w * 0.88f, h * 0.46f)
            lineTo(w * 0.82f, h * 0.47f)
            lineTo(w * 0.82f, h * 0.53f)
            lineTo(w * 0.46f, h * 0.53f)
            lineTo(w * 0.37f, h * 0.53f)
            lineTo(w * 0.29f, h * 0.69f)
            lineTo(w * 0.20f, h * 0.69f)
            lineTo(w * 0.25f, h * 0.54f)
            lineTo(w * 0.10f, h * 0.62f)
            close()
        }
    }
}

private fun buildWeaponAccentPath(type: WeaponType, w: Float, h: Float): Path = Path().apply {
    when (type) {
        WeaponType.VANDAL_RIFLE -> {
            moveTo(w * 0.31f, h * 0.42f)
            lineTo(w * 0.66f, h * 0.42f)
            lineTo(w * 0.64f, h * 0.46f)
            lineTo(w * 0.30f, h * 0.46f)
            close()
        }
        WeaponType.SPECTER_SMG -> {
            moveTo(w * 0.30f, h * 0.42f)
            lineTo(w * 0.61f, h * 0.42f)
            lineTo(w * 0.59f, h * 0.46f)
            lineTo(w * 0.29f, h * 0.46f)
            close()
        }
        WeaponType.PHANTOM_SNIPER -> {
            moveTo(w * 0.34f, h * 0.41f)
            lineTo(w * 0.88f, h * 0.41f)
            lineTo(w * 0.88f, h * 0.435f)
            lineTo(w * 0.34f, h * 0.435f)
            close()
        }
        WeaponType.BREACH_SHOTGUN -> {
            moveTo(w * 0.32f, h * 0.44f)
            lineTo(w * 0.78f, h * 0.44f)
            lineTo(w * 0.78f, h * 0.48f)
            lineTo(w * 0.32f, h * 0.48f)
            close()
        }
    }
}

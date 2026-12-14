package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.engine3d.Mesh3D
import com.example.engine3d.Vec3
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import kotlin.math.cos
import kotlin.math.sin

private data class ProjectedFace(
    val points: List<Offset>,
    val avgDepth: Float,
    val fillColor: Color,
    val strokeColor: Color,
    val emissive: Boolean
)

@Composable
fun Viewport3D(
    mesh: Mesh3D,
    modifier: Modifier = Modifier,
    autoSpin: Boolean = true,
    showUnityGrid: Boolean = true,
    showWireframe: Boolean = false,
    showAxisGizmo: Boolean = true,
    initialYawDeg: Float = -28f,
    initialPitchDeg: Float = 16f,
    cameraZoom: Float = 1.0f,
    highlightTag: String? = null
) {
    var manualYaw by remember { mutableFloatStateOf(initialYawDeg) }
    var manualPitch by remember { mutableFloatStateOf(initialPitchDeg) }

    val infinite = rememberInfiniteTransition(label = "viewport_spin")
    val spinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_deg"
    )

    val effectiveYawRad = Math.toRadians((manualYaw + if (autoSpin) spinDeg else 0f).toDouble()).toFloat()
    val effectivePitchRad = Math.toRadians(manualPitch.coerceIn(-70f, 70f).toDouble()).toFloat()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    manualYaw += dragAmount.x * 0.45f
                    manualPitch = (manualPitch + dragAmount.y * 0.35f).coerceIn(-70f, 70f)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f
        val scaleBase = minOf(w, h) * 0.46f * cameraZoom
        val camDist = 3.7f

        if (showUnityGrid) {
            drawUnityFloorGrid(cx, cy, scaleBase, camDist, effectiveYawRad, effectivePitchRad)
        }

        val lightDir = Vec3(0.45f, 0.78f, 0.55f).normalized()
        val rimDir = Vec3(-0.6f, 0.35f, -0.7f).normalized()

        val projected = ArrayList<ProjectedFace>(mesh.faces.size)
        for (face in mesh.faces) {
            if (face.vertices.size < 3) continue
            val rotated = face.vertices.map { rotateVec(it, effectiveYawRad, effectivePitchRad) }

            val e1 = rotated[1] - rotated[0]
            val e2 = rotated[2] - rotated[0]
            val normal = e1.cross(e2).normalized()

            val avgZ = rotated.sumOf { it.z.toDouble() }.toFloat() / rotated.size
            // Camera sits at +Z looking toward origin; backfaces point away when normal.z < -0.15
            if (!showWireframe && normal.z < -0.25f) continue

            val points = rotated.map { v ->
                val perspective = camDist / (camDist - v.z).coerceAtLeast(0.45f)
                Offset(
                    x = cx + v.x * scaleBase * perspective,
                    y = cy - v.y * scaleBase * perspective
                )
            }

            val ndotl = normal.dot(lightDir).coerceIn(0f, 1f)
            val rim = (-normal.dot(rimDir)).coerceIn(0f, 1f) * face.metallic * 0.45f
            val shade = if (face.emissive) 1.0f else (0.34f + ndotl * 0.58f + rim).coerceIn(0.22f, 1.15f)
            val isHighlighted = highlightTag != null && face.partTag == highlightTag

            val litColor = Color(
                red = (face.color.red * shade).coerceIn(0f, 1f),
                green = (face.color.green * shade).coerceIn(0f, 1f),
                blue = (face.color.blue * shade).coerceIn(0f, 1f),
                alpha = if (showWireframe) 0.32f else face.color.alpha
            )

            val edgeColor = when {
                isHighlighted -> Color.White
                showWireframe -> NeonCyan.copy(alpha = 0.85f)
                face.emissive -> Color.White.copy(alpha = 0.45f)
                else -> Color.White.copy(alpha = 0.14f)
            }

            projected += ProjectedFace(
                points = points,
                avgDepth = avgZ,
                fillColor = litColor,
                strokeColor = edgeColor,
                emissive = face.emissive
            )
        }

        // Painter's depth sort: furthest (-Z) to nearest (+Z)
        projected.sortBy { it.avgDepth }

        for (pf in projected) {
            val path = Path().apply {
                moveTo(pf.points[0].x, pf.points[0].y)
                for (i in 1 until pf.points.size) {
                    lineTo(pf.points[i].x, pf.points[i].y)
                }
                close()
            }
            drawPath(path = path, color = pf.fillColor, style = Fill)
            drawPath(
                path = path,
                color = pf.strokeColor,
                style = Stroke(width = if (showWireframe) 1.6f else 1.0f)
            )
        }

        if (showAxisGizmo) {
            drawUnityAxisGizmo(
                origin = Offset(w - 36f, 36f),
                yaw = effectiveYawRad,
                pitch = effectivePitchRad
            )
        }
    }
}

private fun rotateVec(v: Vec3, yaw: Float, pitch: Float): Vec3 {
    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val x1 = v.x * cosY + v.z * sinY
    val z1 = -v.x * sinY + v.z * cosY

    val cosP = cos(pitch)
    val sinP = sin(pitch)
    val y2 = v.y * cosP - z1 * sinP
    val z2 = v.y * sinP + z1 * cosP
    return Vec3(x1, y2, z2)
}

private fun DrawScope.drawUnityFloorGrid(
    cx: Float,
    cy: Float,
    scaleBase: Float,
    camDist: Float,
    yaw: Float,
    pitch: Float
) {
    val floorY = -1.02f
    val extent = 2.0f
    val step = 0.5f

    fun projectPoint(p: Vec3): Offset {
        val r = rotateVec(p, yaw, pitch)
        val persp = camDist / (camDist - r.z).coerceAtLeast(0.45f)
        return Offset(cx + r.x * scaleBase * persp, cy - r.y * scaleBase * persp)
    }

    var g = -extent
    while (g <= extent + 0.01f) {
        val isAxis = kotlin.math.abs(g) < 0.05f
        val lineColor = if (isAxis) NeonCyan.copy(alpha = 0.34f) else Color(0xFF334155).copy(alpha = 0.38f)
        drawLine(
            color = lineColor,
            start = projectPoint(Vec3(g, floorY, -extent)),
            end = projectPoint(Vec3(g, floorY, extent)),
            strokeWidth = if (isAxis) 1.6f else 1.0f
        )
        drawLine(
            color = lineColor,
            start = projectPoint(Vec3(-extent, floorY, g)),
            end = projectPoint(Vec3(extent, floorY, g)),
            strokeWidth = if (isAxis) 1.6f else 1.0f
        )
        g += step
    }
}

private fun DrawScope.drawUnityAxisGizmo(
    origin: Offset,
    yaw: Float,
    pitch: Float
) {
    val axisLen = 20f
    val xAxis = rotateVec(Vec3(1f, 0f, 0f), yaw, pitch)
    val yAxis = rotateVec(Vec3(0f, 1f, 0f), yaw, pitch)
    val zAxis = rotateVec(Vec3(0f, 0f, 1f), yaw, pitch)

    drawLine(
        color = CrimsonAlert,
        start = origin,
        end = Offset(origin.x + xAxis.x * axisLen, origin.y - xAxis.y * axisLen),
        strokeWidth = 2.4f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = EmeraldHud,
        start = origin,
        end = Offset(origin.x + yAxis.x * axisLen, origin.y - yAxis.y * axisLen),
        strokeWidth = 2.4f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = NeonCyan,
        start = origin,
        end = Offset(origin.x + zAxis.x * axisLen, origin.y - zAxis.y * axisLen),
        strokeWidth = 2.4f,
        cap = StrokeCap.Round
    )
}

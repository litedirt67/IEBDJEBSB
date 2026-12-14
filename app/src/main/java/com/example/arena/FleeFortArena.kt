package com.example.arena

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.WeaponSkinEntity
import com.example.model.EmoteType
import com.example.model.SkinCatalog
import com.example.model.SkinTemplate
import com.example.model.WeaponType
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TacticalAmber
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class FortEnemy(
    val id: Int,
    var worldX: Float,
    var worldY: Float,
    var depth: Float,
    var vx: Float,
    var bobPhase: Float,
    var hp: Int,
    val maxHp: Int,
    val isHeavyDrone: Boolean,
    var attackTimer: Float,
    var hitFlash: Float = 0f,
    var muzzleFlash: Float = 0f
)

private data class TracerBeam(
    val start: Offset,
    val end: Offset,
    val color: Color,
    var life: Float = 0.14f
)

private data class ImpactSpark(
    var pos: Offset,
    var vel: Offset,
    val color: Color,
    var life: Float = 0.28f
)

private data class DamagePopup(
    val id: Int,
    val text: String,
    val isCrit: Boolean,
    var life: Float = 0.70f
)

@Composable
fun FleeFortArena(
    equippedSkin: WeaponSkinEntity?,
    onMatchComplete: (score: Int, eliminations: Int, creditsEarned: Long, warpShardsEarned: Int) -> Unit,
    onExitArena: () -> Unit
) {
    val template = remember(equippedSkin) {
        equippedSkin?.let { SkinCatalog.findTemplate(it.templateId) }
            ?: SkinCatalog.findTemplate("c_vandal_slate")
    }
    val weapon = template.weaponType

    var aimYaw by remember { mutableFloatStateOf(0f) }
    var aimPitch by remember { mutableFloatStateOf(0f) }
    var strafeX by remember { mutableFloatStateOf(0f) }
    var strafeDir by remember { mutableIntStateOf(0) }
    var isAds by remember { mutableStateOf(false) }
    var isFiringHeld by remember { mutableStateOf(false) }

    var hp by remember { mutableIntStateOf(100) }
    var wave by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var eliminations by remember { mutableIntStateOf(0) }
    var ammo by remember { mutableIntStateOf(weapon.magazineSize) }
    var isReloading by remember { mutableStateOf(false) }
    var reloadProgress by remember { mutableFloatStateOf(0f) }

    var muzzleFlash by remember { mutableFloatStateOf(0f) }
    var recoilKick by remember { mutableFloatStateOf(0f) }
    var hitMarkerAlpha by remember { mutableFloatStateOf(0f) }
    var hitMarkerCrit by remember { mutableStateOf(false) }
    var damageVignette by remember { mutableFloatStateOf(0f) }
    var arenaEmote by remember { mutableStateOf<EmoteType?>(null) }
    var matchEnded by remember { mutableStateOf(false) }
    var matchSaved by remember { mutableStateOf(false) }

    var lastShotMs by remember { mutableLongStateOf(0L) }
    var nextEntityId by remember { mutableIntStateOf(1) }
    var beaconPulse by remember { mutableFloatStateOf(0f) }

    val enemies = remember { mutableStateListOf<FortEnemy>() }
    val tracers = remember { mutableStateListOf<TracerBeam>() }
    val sparks = remember { mutableStateListOf<ImpactSpark>() }
    val popups = remember { mutableStateListOf<DamagePopup>() }

    BackHandler {
        if (!matchEnded) matchEnded = true else onExitArena()
    }

    fun spawnWave(waveNum: Int) {
        enemies.clear()
        val count = (3 + waveNum).coerceAtMost(8)
        repeat(count) { idx ->
            val heavy = waveNum >= 2 && idx % 3 == 0
            val maxHp = if (heavy) 115 + waveNum * 16 else 68 + waveNum * 11
            enemies += FortEnemy(
                id = nextEntityId++,
                worldX = Random.nextFloat() * 1.4f - 0.7f,
                worldY = Random.nextFloat() * 0.16f - 0.08f,
                depth = 0.42f + Random.nextFloat() * 0.50f,
                vx = (if (Random.nextBoolean()) 1f else -1f) * (0.16f + waveNum * 0.04f),
                bobPhase = Random.nextFloat() * 6.28f,
                hp = maxHp,
                maxHp = maxHp,
                isHeavyDrone = heavy,
                attackTimer = 2.6f + Random.nextFloat() * 2.2f
            )
        }
    }

    fun triggerReload() {
        if (!isReloading && ammo < weapon.magazineSize && !matchEnded) {
            isReloading = true
            reloadProgress = 0f
        }
    }

    fun fireWeapon(viewportSize: Size) {
        val now = System.currentTimeMillis()
        if (matchEnded || isReloading) return
        if (ammo <= 0) {
            triggerReload()
            return
        }
        if (now - lastShotMs < weapon.fireCooldownMs) return

        lastShotMs = now
        ammo -= 1
        muzzleFlash = 1f
        recoilKick = (recoilKick + 0.65f).coerceAtMost(1.3f)

        val fovFactor = if (isAds) 1.45f else 1.0f
        val spread = if (isAds) weapon.spreadRadius * 0.35f else weapon.spreadRadius
        val shotOffsetX = (Random.nextFloat() * 2f - 1f) * spread
        val shotOffsetY = (Random.nextFloat() * 2f - 1f) * spread

        val cx = viewportSize.width * 0.5f
        val cy = viewportSize.height * 0.48f
        val muzzlePos = Offset(
            if (isAds) viewportSize.width * 0.53f else viewportSize.width * 0.66f,
            viewportSize.height * 0.68f
        )
        val impactEnd = Offset(cx + shotOffsetX * viewportSize.width, cy + shotOffsetY * viewportSize.height)
        tracers += TracerBeam(start = muzzlePos, end = impactEnd, color = template.accentColor)

        var hitEnemy: FortEnemy? = null
        var isCrit = false
        var bestDepth = Float.MAX_VALUE

        for (enemy in enemies) {
            val scale = (1.10f / enemy.depth) * fovFactor
            val ex = cx + ((enemy.worldX - strafeX) - aimYaw) * viewportSize.width * 0.48f * scale
            val ey = cy + (enemy.worldY - aimPitch) * viewportSize.height * 0.72f * scale
            val bodyRadius = viewportSize.minDimension * 0.135f * scale
            val headCenter = Offset(ex, ey - bodyRadius * 0.85f)
            val headRadius = bodyRadius * 0.38f

            val distToHead = hypot(cx - headCenter.x, cy - headCenter.y)
            val distToBody = hypot(cx - ex, cy - ey)

            if (distToHead <= headRadius * 1.3f && enemy.depth < bestDepth) {
                hitEnemy = enemy
                isCrit = true
                bestDepth = enemy.depth
            } else if (distToBody <= bodyRadius * 1.05f && enemy.depth < bestDepth) {
                hitEnemy = enemy
                isCrit = false
                bestDepth = enemy.depth
            }
        }

        if (hitEnemy != null) {
            val dmg = if (isCrit) (weapon.baseDamage * 2.2f).toInt() else weapon.baseDamage
            hitEnemy.hp -= dmg
            hitEnemy.hitFlash = 1f
            hitMarkerAlpha = 1f
            hitMarkerCrit = isCrit
            repeat(8) {
                sparks += ImpactSpark(
                    pos = Offset(cx, cy),
                    vel = Offset(Random.nextFloat() * 520f - 260f, Random.nextFloat() * 520f - 260f),
                    color = if (isCrit) TacticalAmber else template.accentColor
                )
            }
            popups += DamagePopup(
                id = nextEntityId++,
                text = if (isCrit) "-$dmg CRIT" else "-$dmg",
                isCrit = isCrit
            )
            if (hitEnemy.hp <= 0) {
                enemies.remove(hitEnemy)
                eliminations += 1
                score += (if (isCrit) 240 else 130) + wave * 25
            }
        }

        if (ammo == 0) triggerReload()
    }

    var viewportSize by remember { mutableStateOf(Size(1920f, 1080f)) }

    LaunchedEffect(Unit) { spawnWave(1) }

    LaunchedEffect(arenaEmote) {
        if (arenaEmote != null) {
            delay(1800L)
            arenaEmote = null
        }
    }

    LaunchedEffect(isReloading) {
        if (isReloading) {
            val steps = 20
            val stepDelay = weapon.reloadDurationMs / steps
            for (i in 1..steps) {
                delay(stepDelay)
                reloadProgress = i / steps.toFloat()
            }
            ammo = weapon.magazineSize
            isReloading = false
            reloadProgress = 0f
        }
    }

    LaunchedEffect(matchEnded) {
        var lastNanos = 0L
        while (!matchEnded) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                beaconPulse += dt * 3.5f

                if (isFiringHeld && weapon.isAutomatic) {
                    fireWeapon(viewportSize)
                }

                if (strafeDir != 0) {
                    strafeX = (strafeX + strafeDir * dt * 0.9f).coerceIn(-0.48f, 0.48f)
                }

                muzzleFlash = (muzzleFlash - dt * 9f).coerceAtLeast(0f)
                recoilKick = (recoilKick - dt * 4.2f).coerceAtLeast(0f)
                hitMarkerAlpha = (hitMarkerAlpha - dt * 4.5f).coerceAtLeast(0f)
                damageVignette = (damageVignette - dt * 2.5f).coerceAtLeast(0f)

                val tIter = tracers.listIterator()
                while (tIter.hasNext()) {
                    val tr = tIter.next()
                    tr.life -= dt
                    if (tr.life <= 0f) tIter.remove()
                }

                val sIter = sparks.listIterator()
                while (sIter.hasNext()) {
                    val sp = sIter.next()
                    sp.pos += sp.vel * dt
                    sp.life -= dt
                    if (sp.life <= 0f) sIter.remove()
                }

                val pIter = popups.listIterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.life -= dt
                    if (p.life <= 0f) pIter.remove()
                }

                for (i in enemies.indices) {
                    val e = enemies[i]
                    e.hitFlash = (e.hitFlash - dt * 6f).coerceAtLeast(0f)
                    e.muzzleFlash = (e.muzzleFlash - dt * 7f).coerceAtLeast(0f)
                    e.bobPhase += dt * 5f
                    e.worldX += e.vx * dt
                    if (e.worldX > 0.78f || e.worldX < -0.78f) {
                        e.vx = -e.vx
                        e.worldX = e.worldX.coerceIn(-0.78f, 0.78f)
                    }
                    if (e.depth > 0.30f) {
                        e.depth = (e.depth - dt * 0.03f).coerceAtLeast(0.30f)
                    }
                    e.attackTimer -= dt
                    if (e.attackTimer <= 0f) {
                        e.muzzleFlash = 1f
                        val dmgToPlayer = if (e.isHeavyDrone) 14 else 9
                        hp = (hp - dmgToPlayer).coerceAtLeast(0)
                        damageVignette = 1f
                        e.attackTimer = (2.8f - wave * 0.15f).coerceAtLeast(1.4f)
                        if (hp <= 0) matchEnded = true
                    }
                }

                if (enemies.isEmpty() && !matchEnded) {
                    wave += 1
                    hp = (hp + 15).coerceAtMost(100)
                    spawnWave(wave)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBackground)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(matchEnded) {
                    if (!matchEnded) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val sensitivity = if (isAds) 0.0011f else 0.0018f
                            aimYaw = (aimYaw - dragAmount.x * sensitivity).coerceIn(-0.95f, 0.95f)
                            aimPitch = (aimPitch - dragAmount.y * sensitivity).coerceIn(-0.42f, 0.42f)
                        }
                    }
                }
        ) {
            viewportSize = size
            val w = size.width
            val h = size.height
            val fovFactor = if (isAds) 1.45f else 1.0f
            val vpX = w * 0.5f - (aimYaw + strafeX * 0.4f) * w * 0.40f * fovFactor
            val vpY = h * 0.44f - aimPitch * h * 0.45f * fovFactor

            // Atmospheric Fort Hangar Sky & Volumetric Glow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF05080F), Color(0xFF0F192B), Color(0xFF0A101B))
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(vpX, vpY),
                    radius = w * 0.45f
                ),
                center = Offset(vpX, vpY),
                radius = w * 0.45f
            )

            // 3D Fort Corridor Ribs, Floor Perspective Strips & Overhead Beacons
            drawFortCorridor(vpX, vpY, w, h, fovFactor, beaconPulse)

            // Fort Side Cover Barricades
            drawFortCover(vpX, vpY, w, h, fovFactor)

            // Armored 3D-Shaded Enemy Bots
            val sortedEnemies = enemies.sortedByDescending { it.depth }
            for (enemy in sortedEnemies) {
                drawArmoredFortEnemy(
                    enemy = enemy,
                    w = w,
                    h = h,
                    aimYaw = aimYaw,
                    aimPitch = aimPitch,
                    strafeX = strafeX,
                    fovFactor = fovFactor
                )
            }

            // Bullet Tracer Beams & Impact Sparks
            tracers.forEach { tr ->
                drawLine(
                    color = tr.color.copy(alpha = (tr.life / 0.14f).coerceIn(0f, 1f)),
                    start = tr.start,
                    end = tr.end,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = (tr.life / 0.14f).coerceIn(0f, 1f)),
                    start = tr.start,
                    end = tr.end,
                    strokeWidth = 2f
                )
            }
            sparks.forEach { sp ->
                drawCircle(
                    color = sp.color.copy(alpha = (sp.life / 0.28f).coerceIn(0f, 1f)),
                    radius = 4f,
                    center = sp.pos
                )
            }

            // First-Person Equipped Weapon Viewmodel
            drawDetailedFirstPersonWeapon(
                template = template,
                w = w,
                h = h,
                recoilKick = recoilKick,
                muzzleFlash = muzzleFlash,
                isAds = isAds,
                isReloading = isReloading,
                reloadProgress = reloadProgress
            )

            // Crosshair
            drawCrosshair(
                center = Offset(w * 0.5f, h * 0.48f),
                isAds = isAds,
                recoilKick = recoilKick,
                hitMarkerAlpha = hitMarkerAlpha,
                hitMarkerCrit = hitMarkerCrit
            )

            if (damageVignette > 0.01f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, CrimsonAlert.copy(alpha = damageVignette * 0.55f)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxOf(w, h) * 0.65f
                    )
                )
            }
        }

        // Top Combat HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = SlateSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    IconButton(
                        onClick = { matchEnded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("arena_exit_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Extract from arena", tint = NeonCyan)
                    }
                    Column {
                        Text("WAVE $wave", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        Text("SCORE $score • ${eliminations}K", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                    }
                }
            }

            AnimatedVisibility(visible = arenaEmote != null, enter = fadeIn(), exit = fadeOut()) {
                arenaEmote?.let { em ->
                    Surface(
                        color = SlateSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, em.accentColor)
                    ) {
                        Text(
                            text = "${em.badgeSymbol} ${em.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = em.accentColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Surface(
                color = SlateSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (hp > 35) EmeraldHud.copy(alpha = 0.6f) else CrimsonAlert)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .width(135.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = "Armor integrity",
                            tint = if (hp > 35) EmeraldHud else CrimsonAlert,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("HP $hp%", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { hp / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (hp > 35) EmeraldHud else CrimsonAlert,
                        trackColor = SlateBorder
                    )
                }
            }
        }

        // Floating Damage Callout
        popups.lastOrNull()?.let { latest ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 95.dp)
            ) {
                Text(
                    text = latest.text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (latest.isCrit) TacticalAmber else NeonCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom Landscape FPS Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left: Strafe + Quick Emote
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = SlateSurface.copy(alpha = 0.85f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .size(58.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                strafeDir = -1
                                tryAwaitRelease()
                                strafeDir = 0
                            })
                        }
                        .testTag("arena_strafe_left")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("◀", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Surface(
                    color = SlateSurface.copy(alpha = 0.85f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .size(58.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                strafeDir = 1
                                tryAwaitRelease()
                                strafeDir = 0
                            })
                        }
                        .testTag("arena_strafe_right")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("▶", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
                IconButton(
                    onClick = { arenaEmote = EmoteType.entries.random() },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(SlateSurface.copy(alpha = 0.85f))
                        .border(1.dp, TacticalAmber.copy(alpha = 0.7f), CircleShape)
                        .testTag("arena_emote_button")
                ) {
                    Icon(Icons.Default.EmojiEmotions, contentDescription = "Trigger Emote", tint = TacticalAmber)
                }
            }

            // Right: Weapon Ammo + ADS + Reload + Fire
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = SlateSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, template.accentColor.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            text = "${weapon.shortCode} • ${template.skinName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = template.accentColor
                        )
                        Text(
                            text = if (isReloading) "RELOADING..." else "AMMO $ammo / ${weapon.magazineSize}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (ammo <= 4 && !isReloading) CrimsonAlert else Color.White
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { isAds = !isAds },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isAds) NeonCyan.copy(alpha = 0.25f) else SlateSurface.copy(alpha = 0.85f))
                            .border(1.dp, if (isAds) NeonCyan else SlateBorder, CircleShape)
                            .testTag("arena_ads_button")
                    ) {
                        Icon(
                            Icons.Default.CenterFocusStrong,
                            contentDescription = "Toggle aim down sights",
                            tint = if (isAds) NeonCyan else Color.White
                        )
                    }

                    IconButton(
                        onClick = { triggerReload() },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(SlateSurface.copy(alpha = 0.85f))
                            .border(1.dp, SlateBorder, CircleShape)
                            .testTag("arena_reload_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload weapon", tint = TacticalAmber)
                    }

                    Surface(
                        color = CrimsonAlert.copy(alpha = 0.92f),
                        shape = CircleShape,
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .size(78.dp)
                            .pointerInput(weapon) {
                                detectTapGestures(
                                    onPress = {
                                        fireWeapon(viewportSize)
                                        isFiringHeld = true
                                        tryAwaitRelease()
                                        isFiringHeld = false
                                    }
                                )
                            }
                            .testTag("arena_fire_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.GpsFixed,
                                contentDescription = "Fire weapon",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }
        }

        if (matchEnded) {
            val creditsEarned = (60L + eliminations * 35L + (wave - 1) * 45L)
            val shardsEarned = if (eliminations >= 4) 1 else 0

            LaunchedEffect(Unit) {
                if (!matchSaved) {
                    matchSaved = true
                    onMatchComplete(score, eliminations, creditsEarned, shardsEarned)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.80f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, NeonCyan),
                    modifier = Modifier.width(460.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (hp <= 0) "FORT BREACHED" else "EXTRACTION COMPLETE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (hp <= 0) CrimsonAlert else NeonCyan
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${template.skinName} (${weapon.displayName})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("SCORE", "$score", NeonCyan)
                            StatPill("ELIMS", "$eliminations", TacticalAmber)
                            StatPill("WAVE", "$wave", EmeraldHud)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "+$creditsEarned CR" + if (shardsEarned > 0) "  •  +$shardsEarned WARP SHARD" else "",
                            style = MaterialTheme.typography.titleLarge,
                            color = TacticalAmber
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onExitArena,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("arena_return_hub_button")
                        ) {
                            Text("RETURN TO LOBBY", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}

private fun DrawScope.drawFortCorridor(
    vpX: Float,
    vpY: Float,
    w: Float,
    h: Float,
    fov: Float,
    beaconPulse: Float
) {
    val rings = 8
    for (r in 1..rings) {
        val t = r / rings.toFloat()
        val halfW = w * (0.14f + t * 0.55f) * fov
        val halfH = h * (0.12f + t * 0.46f) * fov
        val alpha = (0.14f + t * 0.36f).coerceAtMost(0.55f)
        drawRect(
            color = NeonCyan.copy(alpha = alpha * 0.45f),
            topLeft = Offset(vpX - halfW, vpY - halfH),
            size = Size(halfW * 2f, halfH * 2f),
            style = Stroke(width = 1.6f + t * 2.2f)
        )
        // Pulsing overhead emergency amber beacon
        if (r % 3 == 0) {
            val glow = 0.4f + 0.5f * sin(beaconPulse + r).toFloat()
            drawCircle(
                color = TacticalAmber.copy(alpha = glow * 0.55f),
                radius = 5f + t * 6f,
                center = Offset(vpX, vpY - halfH)
            )
        }
    }

    // Perspective corridor floor deck lines
    for (i in -3..3) {
        drawLine(
            color = if (i == -2 || i == 2) NeonCyan.copy(alpha = 0.25f) else SlateBorder.copy(alpha = 0.5f),
            start = Offset(vpX + i * w * 0.04f, vpY + h * 0.12f),
            end = Offset(w * 0.5f + i * w * 0.24f, h),
            strokeWidth = if (i == -2 || i == 2) 3f else 1.8f
        )
    }
}

private fun DrawScope.drawFortCover(vpX: Float, vpY: Float, w: Float, h: Float, fov: Float) {
    val leftCover = Path().apply {
        moveTo(0f, h * 0.68f)
        lineTo(vpX - w * 0.16f * fov, vpY + h * 0.16f * fov)
        lineTo(vpX - w * 0.16f * fov, h)
        lineTo(0f, h)
        close()
    }
    drawPath(leftCover, brush = Brush.verticalGradient(listOf(Color(0xFF1A2438), Color(0xFF0E1420))))
    drawPath(leftCover, color = NeonCyan.copy(alpha = 0.35f), style = Stroke(2.2f))

    val rightCover = Path().apply {
        moveTo(w, h * 0.68f)
        lineTo(vpX + w * 0.16f * fov, vpY + h * 0.16f * fov)
        lineTo(vpX + w * 0.16f * fov, h)
        lineTo(w, h)
        close()
    }
    drawPath(rightCover, brush = Brush.verticalGradient(listOf(Color(0xFF1A2438), Color(0xFF0E1420))))
    drawPath(rightCover, color = NeonCyan.copy(alpha = 0.35f), style = Stroke(2.2f))
}

private fun DrawScope.drawArmoredFortEnemy(
    enemy: FortEnemy,
    w: Float,
    h: Float,
    aimYaw: Float,
    aimPitch: Float,
    strafeX: Float,
    fovFactor: Float
) {
    val cx = w * 0.5f
    val cy = h * 0.48f
    val scale = (1.10f / enemy.depth) * fovFactor
    val bob = sin(enemy.bobPhase) * 6f * scale
    val ex = cx + ((enemy.worldX - strafeX) - aimYaw) * w * 0.48f * scale
    val ey = cy + (enemy.worldY - aimPitch) * h * 0.72f * scale + bob
    val bodyRadius = size.minDimension * 0.135f * scale

    val accent = when {
        enemy.hitFlash > 0.2f -> Color.White
        enemy.isHeavyDrone -> Color(0xFFA855F7)
        else -> CrimsonAlert
    }

    // Threat laser charge halo
    if (enemy.attackTimer < 0.9f) {
        drawCircle(
            color = CrimsonAlert.copy(alpha = 0.55f),
            radius = bodyRadius * (1.28f + (0.9f - enemy.attackTimer) * 0.45f),
            center = Offset(ex, ey),
            style = Stroke(width = 3f)
        )
    }

    // Armored Legs
    drawRoundRect(
        color = Color(0xFF141C2B),
        topLeft = Offset(ex - bodyRadius * 0.48f, ey + bodyRadius * 0.55f),
        size = Size(bodyRadius * 0.34f, bodyRadius * 0.85f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = Color(0xFF141C2B),
        topLeft = Offset(ex + bodyRadius * 0.14f, ey + bodyRadius * 0.55f),
        size = Size(bodyRadius * 0.34f, bodyRadius * 0.85f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Shoulder Pauldrons & Torso Rig
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF26334D), Color(0xFF121826))),
        topLeft = Offset(ex - bodyRadius * 0.82f, ey - bodyRadius * 0.45f),
        size = Size(bodyRadius * 1.64f, bodyRadius * 1.15f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(ex - bodyRadius * 0.82f, ey - bodyRadius * 0.45f),
        size = Size(bodyRadius * 1.64f, bodyRadius * 1.15f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 2.6f)
    )

    // Enemy held tactical weapon + muzzle flash
    drawLine(
        color = Color(0xFF0B0F17),
        start = Offset(ex - bodyRadius * 0.2f, ey + bodyRadius * 0.15f),
        end = Offset(ex + bodyRadius * 0.95f, ey + bodyRadius * 0.05f),
        strokeWidth = bodyRadius * 0.22f,
        cap = StrokeCap.Round
    )
    if (enemy.muzzleFlash > 0.1f) {
        drawCircle(
            color = TacticalAmber.copy(alpha = enemy.muzzleFlash),
            radius = bodyRadius * 0.35f,
            center = Offset(ex + bodyRadius * 0.98f, ey + bodyRadius * 0.05f)
        )
    }

    // Armored Helmet & Glowing Crit Visor
    val headCenter = Offset(ex, ey - bodyRadius * 0.85f)
    drawCircle(color = Color(0xFF1A2438), radius = bodyRadius * 0.38f, center = headCenter)
    drawRect(
        color = TacticalAmber,
        topLeft = Offset(headCenter.x - bodyRadius * 0.24f, headCenter.y - bodyRadius * 0.09f),
        size = Size(bodyRadius * 0.48f, bodyRadius * 0.18f)
    )
    drawCircle(color = accent, radius = bodyRadius * 0.38f, center = headCenter, style = Stroke(width = 2.4f))

    // Health bar
    val barW = bodyRadius * 1.5f
    val hpRatio = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
    drawRect(
        color = Color.Black.copy(alpha = 0.7f),
        topLeft = Offset(ex - barW * 0.5f, ey - bodyRadius * 1.48f),
        size = Size(barW, 7f)
    )
    drawRect(
        color = accent,
        topLeft = Offset(ex - barW * 0.5f, ey - bodyRadius * 1.48f),
        size = Size(barW * hpRatio, 7f)
    )
}

private fun DrawScope.drawDetailedFirstPersonWeapon(
    template: SkinTemplate,
    w: Float,
    h: Float,
    recoilKick: Float,
    muzzleFlash: Float,
    isAds: Boolean,
    isReloading: Boolean,
    reloadProgress: Float
) {
    val shiftX = if (isAds) w * 0.44f else w * 0.54f
    val reloadDrop = if (isReloading) sin(reloadProgress * Math.PI).toFloat() * h * 0.22f else 0f
    val shiftY = h * 0.58f + recoilKick * h * 0.05f + reloadDrop
    val rot = if (isReloading) -22f * sin(reloadProgress * Math.PI).toFloat() else -12f - recoilKick * 6f

    withTransform({
        translate(left = shiftX, top = shiftY)
        rotate(degrees = rot, pivot = Offset(w * 0.15f, h * 0.2f))
    }) {
        if (muzzleFlash > 0.05f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, TacticalAmber.copy(alpha = muzzleFlash), Color.Transparent),
                    center = Offset(w * 0.03f, h * 0.09f),
                    radius = h * 0.24f * muzzleFlash
                ),
                center = Offset(w * 0.03f, h * 0.09f),
                radius = h * 0.24f * muzzleFlash
            )
        }

        // First-person weapon barrel + upper shroud + optic
        val barrelPath = Path().apply {
            moveTo(w * 0.04f, h * 0.06f)
            lineTo(w * 0.40f, h * 0.15f)
            lineTo(w * 0.44f, h * 0.44f)
            lineTo(w * 0.06f, h * 0.19f)
            close()
        }
        drawPath(
            path = barrelPath,
            brush = Brush.linearGradient(listOf(template.primaryColor, template.trimColor, Color(0xFF090D14)))
        )
        // Glowing Holographic Optic Glass on weapon
        drawRoundRect(
            color = Color(0xFF141C2B),
            topLeft = Offset(w * 0.12f, h * 0.01f),
            size = Size(w * 0.11f, h * 0.08f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawCircle(
            color = template.accentColor.copy(alpha = 0.85f),
            radius = h * 0.025f,
            center = Offset(w * 0.16f, h * 0.05f)
        )
        // Neon Skin Trim Rail
        drawLine(
            color = template.accentColor,
            start = Offset(w * 0.06f, h * 0.11f),
            end = Offset(w * 0.36f, h * 0.21f),
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )
        drawPath(path = barrelPath, color = template.accentColor.copy(alpha = 0.85f), style = Stroke(width = 3.2f))
    }
}

private fun DrawScope.drawCrosshair(
    center: Offset,
    isAds: Boolean,
    recoilKick: Float,
    hitMarkerAlpha: Float,
    hitMarkerCrit: Boolean
) {
    val gap = (if (isAds) 9f else 18f) + recoilKick * 16f
    val len = if (isAds) 14f else 16f
    val color = if (isAds) TacticalAmber else NeonCyan

    drawLine(color, Offset(center.x - gap - len, center.y), Offset(center.x - gap, center.y), 3f)
    drawLine(color, Offset(center.x + gap, center.y), Offset(center.x + gap + len, center.y), 3f)
    drawLine(color, Offset(center.x, center.y - gap - len), Offset(center.x, center.y - gap), 3f)
    drawLine(color, Offset(center.x, center.y + gap), Offset(center.x, center.y + gap + len), 3f)
    drawCircle(color, radius = 3.5f, center = center)

    if (hitMarkerAlpha > 0.05f) {
        val hmColor = (if (hitMarkerCrit) TacticalAmber else Color.White).copy(alpha = hitMarkerAlpha)
        val hmStart = 10f
        val hmEnd = 24f
        drawLine(hmColor, Offset(center.x - hmEnd, center.y - hmEnd), Offset(center.x - hmStart, center.y - hmStart), 4f)
        drawLine(hmColor, Offset(center.x + hmStart, center.y - hmStart), Offset(center.x + hmEnd, center.y - hmEnd), 4f)
        drawLine(hmColor, Offset(center.x - hmEnd, center.y + hmEnd), Offset(center.x - hmStart, center.y + hmStart), 4f)
        drawLine(hmColor, Offset(center.x + hmStart, center.y + hmStart), Offset(center.x + hmEnd, center.y + hmEnd), 4f)
    }
}

private fun hypot(dx: Float, dy: Float): Float = sqrt(dx * dx + dy * dy)

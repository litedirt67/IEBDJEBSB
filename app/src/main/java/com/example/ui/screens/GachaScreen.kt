package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.WeaponSkinEntity
import com.example.model.CrateTier
import com.example.model.SkinRarity
import com.example.model.WeaponType
import com.example.ui.components.RarityBadge
import com.example.ui.components.WeaponSkinArt
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun GachaScreen(
    account: PlayerAccountEntity,
    lastPulled: List<WeaponSkinEntity>?,
    isBusy: Boolean,
    onOpenCrate: (CrateTier, Int) -> Unit,
    onEquipSkin: (String) -> Unit,
    onDismissReveal: () -> Unit
) {
    var selectedCrate by remember { mutableStateOf(CrateTier.STANDARD) }
    val singleCost = selectedCrate.costCredits
    val fiveCost = singleCost * 5
    val accent = if (selectedCrate.isHyper) RarityEpic else NeonCyan

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT 45%: Gacha Vault Banner + Crate Selector
        Column(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RarityEpic.copy(alpha = 0.65f)),
                color = SlateSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gacha_vault_1797264229621),
                        contentDescription = "Flee Fort Gacha Vault",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        SlateBackground.copy(alpha = 0.20f),
                                        SlateBackground.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text("RNG ARMORY CRATES", style = MaterialTheme.typography.labelSmall, color = RarityEpic)
                        Text("GACHA SUPPLY VAULT", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            text = "Every crate guarantees a weapon skin + 1 Warp Shard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CrateTier.entries.forEach { crate ->
                    val isSelected = selectedCrate == crate
                    val crateAccent = if (crate.isHyper) RarityEpic else NeonCyan
                    Surface(
                        onClick = { selectedCrate = crate },
                        color = if (isSelected) SlateSurfaceElevated else SlateSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) crateAccent else SlateBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("crate_${crate.id}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(crate.title, style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Spacer(Modifier.height(2.dp))
                            Text(crate.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${crate.costCredits} CR / PULL",
                                style = MaterialTheme.typography.labelMedium,
                                color = TacticalAmber
                            )
                        }
                    }
                }
            }
        }

        // RIGHT 55%: Transparent RNG Drop Odds + Pull Actions
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TRANSPARENT DROP ODDS", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(selectedCrate.title, style = MaterialTheme.typography.labelMedium, color = accent)
                    }

                    SkinRarity.entries.forEach { rarity ->
                        val weight = if (selectedCrate.isHyper) rarity.hyperWeight else rarity.standardWeight
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rarity.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = rarity.neonColor,
                                modifier = Modifier.width(86.dp)
                            )
                            LinearProgressIndicator(
                                progress = { (weight / 60.0).toFloat().coerceIn(0.03f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = rarity.neonColor,
                                trackColor = SlateBackground
                            )
                            Text(
                                text = "${weight.toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.width(42.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenCrate(selectedCrate, 1) },
                        enabled = !isBusy && account.credits >= singleCost,
                        border = BorderStroke(1.5.dp, accent),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("gacha_pull_1x")
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(6.dp))
                        Text("OPEN 1x ($singleCost CR)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }

                    Button(
                        onClick = { onOpenCrate(selectedCrate, 5) },
                        enabled = !isBusy && account.credits >= fiveCost,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = SlateBackground),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("gacha_pull_5x")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("OPEN 5x ($fiveCost CR)", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    if (!lastPulled.isNullOrEmpty()) {
        val topRarity = lastPulled.maxByOrNull { SkinRarity.fromSafe(it.rarity).tierIndex }
            ?.let { SkinRarity.fromSafe(it.rarity) } ?: SkinRarity.COMMON

        AlertDialog(
            onDismissRequest = onDismissReveal,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth(0.84f),
            containerColor = SlateSurface,
            title = {
                Text(
                    text = if (lastPulled.size == 1) "CRATE UNLOCKED" else "5x SUPPLY DROP",
                    color = topRarity.neonColor,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(lastPulled, key = { it.skinId }) { skin ->
                        val r = SkinRarity.fromSafe(skin.rarity)
                        val w = WeaponType.fromSafe(skin.weaponType)
                        Surface(
                            color = SlateBackground,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, r.neonColor.copy(alpha = 0.7f)),
                            modifier = Modifier.width(190.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RarityBadge(r)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(78.dp)
                                ) {
                                    WeaponSkinArt(templateId = skin.templateId, wearFloat = skin.wearFloat)
                                }
                                Text(skin.skinName, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
                                Text(
                                    "${w.shortCode} • Float ${"%.3f".format(skin.wearFloat)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val bestSkin = lastPulled.maxByOrNull { SkinRarity.fromSafe(it.rarity).tierIndex }
                Button(
                    onClick = {
                        bestSkin?.let { onEquipSkin(it.skinId) }
                        onDismissReveal()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground)
                ) {
                    Text("EQUIP BEST")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReveal) {
                    Text("CLOSE", color = TextSecondary)
                }
            }
        )
    }
}

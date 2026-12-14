package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.WeaponSkinEntity
import com.example.engine3d.Bootstrap3DEngine
import com.example.engine3d.Mesh3D
import com.example.model.CharacterOperator
import com.example.model.SkinCatalog
import com.example.model.SkinRarity
import com.example.ui.components.CharacterOperatorArt
import com.example.ui.components.RarityBadge
import com.example.ui.components.Viewport3D
import com.example.ui.components.WeaponSkinArt
import com.example.ui.components.WeaponSkinCard
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun ArmoryAndWarpScreen(
    account: PlayerAccountEntity,
    inventory: List<WeaponSkinEntity>,
    equippedSkin: WeaponSkinEntity?,
    warpedResult: WeaponSkinEntity?,
    onEquipSkin: (String) -> Unit,
    onSelectOperator: (CharacterOperator) -> Unit,
    onListAuction: (skinId: String, startBid: Long, buyout: Long, hours: Int) -> Unit,
    onWarpSkins: (List<String>) -> Unit,
    onDismissWarpResult: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var rarityFilter by remember { mutableStateOf<SkinRarity?>(null) }
    var auctionTargetSkin by remember { mutableStateOf<WeaponSkinEntity?>(null) }
    var inspect3DTarget by remember { mutableStateOf<Pair<String, Mesh3D>?>(null) }

    val selectedWarpIds = remember { mutableStateListOf<String>() }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SlateSurface,
            contentColor = NeonCyan
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("WEAPON SKINS (${inventory.size})") },
                modifier = Modifier.testTag("tab_armory")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("WARP FORGE") },
                modifier = Modifier.testTag("tab_warp_forge")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("CHARACTER MODELS (${CharacterOperator.entries.size})") },
                modifier = Modifier.testTag("tab_operators")
            )
        }

        when (selectedTab) {
            0 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = rarityFilter == null,
                        onClick = { rarityFilter = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                    SkinRarity.entries.forEach { rarity ->
                        FilterChip(
                            selected = rarityFilter == rarity,
                            onClick = { rarityFilter = if (rarityFilter == rarity) null else rarity },
                            label = { Text(rarity.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = rarity.neonColor.copy(alpha = 0.2f),
                                selectedLabelColor = rarity.neonColor
                            )
                        )
                    }
                }

                val filtered = inventory.filter { skin ->
                    rarityFilter == null || skin.rarity == rarityFilter?.name
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("No skins match this filter.", color = TextSecondary)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 310.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.skinId }) { skin ->
                            val isEquipped = skin.skinId == account.equippedSkinId
                            val isLocked = skin.isListedInAuction || skin.lockedInTradeId != null

                            WeaponSkinCard(
                                skin = skin,
                                isEquipped = isEquipped,
                                onClick = {
                                    if (!isLocked && !isEquipped) onEquipSkin(skin.skinId)
                                },
                                footerContent = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onEquipSkin(skin.skinId) },
                                            enabled = !isEquipped && !isLocked,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = NeonCyan,
                                                contentColor = SlateBackground
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("equip_${skin.skinId}")
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isEquipped) "EQUIPPED" else "EQUIP")
                                        }

                                        OutlinedButton(
                                            onClick = { auctionTargetSkin = skin },
                                            enabled = !isEquipped && !isLocked,
                                            border = BorderStroke(
                                                1.dp,
                                                if (!isEquipped && !isLocked) TacticalAmber else SlateBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("auction_${skin.skinId}")
                                        ) {
                                            Icon(
                                                Icons.Default.Gavel,
                                                contentDescription = null,
                                                tint = if (!isEquipped && !isLocked) TacticalAmber else TextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = when {
                                                    skin.isListedInAuction -> "IN AUCTION"
                                                    skin.lockedInTradeId != null -> "IN TRADE"
                                                    else -> "AUCTION"
                                                },
                                                color = if (!isEquipped && !isLocked) TacticalAmber else TextSecondary
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                val tpl = SkinCatalog.findTemplate(skin.templateId)
                                                inspect3DTarget = skin.skinName to Bootstrap3DEngine.buildWeaponMesh3D(tpl, skin.wearFloat)
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("inspect_3d_${skin.skinId}")
                                        ) {
                                            Icon(Icons.Default.ViewInAr, contentDescription = "Inspect in 3D", tint = NeonCyan)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                // Landscape 2-Pane WARP FORGE
                val eligibleSkins = inventory.filter { skin ->
                    skin.skinId != account.equippedSkinId &&
                        !skin.isListedInAuction &&
                        skin.lockedInTradeId == null &&
                        SkinRarity.fromSafe(skin.rarity).nextWarpTier() != null
                }

                val lockedRarity: SkinRarity? = selectedWarpIds.firstOrNull()?.let { firstId ->
                    eligibleSkins.firstOrNull { it.skinId == firstId }?.let { SkinRarity.fromSafe(it.rarity) }
                }
                val nextTier = lockedRarity?.nextWarpTier()

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left 38%: Warp Core Reactor Control
                    Surface(
                        color = SlateSurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, RarityEpic.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RarityEpic)
                                    Spacer(Modifier.width(8.dp))
                                    Text("SKIN WARP (3 → 1)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                                Text(
                                    text = "Sacrifice 3 unequipped skins of matching rarity to forge 1 guaranteed higher-tier weapon skin.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )

                                Surface(
                                    color = SlateBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SlateBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Slots: ${selectedWarpIds.size} / 3",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NeonCyan
                                        )
                                        if (nextTier != null) {
                                            RarityBadge(nextTier)
                                        } else {
                                            Text("Pick 3 skins →", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val ids = selectedWarpIds.toList()
                                        selectedWarpIds.clear()
                                        onWarpSkins(ids)
                                    },
                                    enabled = selectedWarpIds.size == 3,
                                    colors = ButtonDefaults.buttonColors(containerColor = RarityEpic, contentColor = Color.White),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("engage_warp_button")
                                ) {
                                    Text("ENGAGE SKIN WARP")
                                }
                                if (selectedWarpIds.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { selectedWarpIds.clear() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                    ) {
                                        Text("CLEAR SLOTS")
                                    }
                                }
                            }
                        }
                    }

                    // Right 62%: Eligible Skins Grid
                    if (eligibleSkins.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No eligible skins available. Unequip skins or open Gacha crates first.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 250.dp),
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(eligibleSkins, key = { it.skinId }) { skin ->
                                val rarity = SkinRarity.fromSafe(skin.rarity)
                                val isSelected = selectedWarpIds.contains(skin.skinId)
                                val isCompatible = lockedRarity == null || lockedRarity == rarity

                                WeaponSkinCard(
                                    skin = skin,
                                    isEquipped = false,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (isSelected) {
                                            selectedWarpIds.remove(skin.skinId)
                                        } else if (isCompatible && selectedWarpIds.size < 3) {
                                            selectedWarpIds.add(skin.skinId)
                                        }
                                    },
                                    footerContent = {
                                        Text(
                                            text = when {
                                                isSelected -> "SELECTED FOR WARP"
                                                !isCompatible -> "Requires ${lockedRarity?.displayName} rarity"
                                                selectedWarpIds.size >= 3 -> "3/3 slots filled"
                                                else -> "Tap to add to Warp Core"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) NeonCyan else TextSecondary
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                // CHARACTER OPERATOR MODELS SHOWCASE
                val currentOp = CharacterOperator.fromSafe(account.operatorId)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(CharacterOperator.entries, key = { it.name }) { op ->
                        val isSelected = op == currentOp
                        Surface(
                            onClick = { if (!isSelected) onSelectOperator(op) },
                            color = if (isSelected) SlateSurfaceElevated else SlateSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) op.visorGlow else SlateBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(255.dp)
                                .testTag("operator_card_${op.name}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(op.displayName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                Text(op.roleTitle, style = MaterialTheme.typography.labelSmall, color = op.visorGlow)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    CharacterOperatorArt(
                                        operator = op,
                                        equippedTemplateId = equippedSkin?.templateId ?: "c_vandal_slate",
                                        wearFloat = equippedSkin?.wearFloat ?: 0.25
                                    )
                                }
                                Button(
                                    onClick = { onSelectOperator(op) },
                                    enabled = !isSelected,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) EmeraldHud else op.visorGlow,
                                        contentColor = SlateBackground
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isSelected) "ACTIVE MODEL" else "EQUIP", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    auctionTargetSkin?.let { skin ->
        ListAuctionDialog(
            skin = skin,
            onDismiss = { auctionTargetSkin = null },
            onConfirm = { startBid, buyout, hours ->
                onListAuction(skin.skinId, startBid, buyout, hours)
                auctionTargetSkin = null
            }
        )
    }

    warpedResult?.let { forged ->
        val rarity = SkinRarity.fromSafe(forged.rarity)
        AlertDialog(
            onDismissRequest = onDismissWarpResult,
            containerColor = SlateSurface,
            title = {
                Text("WARP FUSION COMPLETE", color = rarity.neonColor, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .height(95.dp)
                    ) {
                        WeaponSkinArt(templateId = forged.templateId, wearFloat = forged.wearFloat)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RarityBadge(rarity)
                        Text(forged.skinName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            "Float ${"%.3f".format(forged.wearFloat)} • Seed #${forged.patternSeed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEquipSkin(forged.skinId)
                        onDismissWarpResult()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground)
                ) {
                    Text("EQUIP NOW")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissWarpResult) {
                    Text("KEEP IN ARMORY", color = TextSecondary)
                }
            }
        )
    }

    inspect3DTarget?.let { (title, mesh) ->
        AlertDialog(
            onDismissRequest = { inspect3DTarget = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth(0.75f),
            containerColor = SlateSurface,
            title = {
                Text("3D INSPECT • $title", color = NeonCyan, style = MaterialTheme.typography.titleMedium)
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Viewport3D(
                        mesh = mesh,
                        autoSpin = true,
                        showUnityGrid = true,
                        cameraZoom = 1.15f
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { inspect3DTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground)
                ) {
                    Text("DONE")
                }
            }
        )
    }
}

@Composable
private fun ListAuctionDialog(
    skin: WeaponSkinEntity,
    onDismiss: () -> Unit,
    onConfirm: (startBid: Long, buyout: Long, hours: Int) -> Unit
) {
    val estimated = SkinCatalog.estimateSkinValue(SkinRarity.fromSafe(skin.rarity), skin.wearFloat)
    var startBidText by remember { mutableStateOf(((estimated * 0.75).toLong().coerceAtLeast(100L)).toString()) }
    var buyoutText by remember { mutableStateOf(((estimated * 1.25).toLong().coerceAtLeast(200L)).toString()) }
    var durationHours by remember { mutableIntStateOf(6) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = { Text("LIST ON AUCTION HOUSE", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${skin.skinName} (Est. $estimated CR)", color = TacticalAmber, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startBidText,
                        onValueChange = { startBidText = it.filter(Char::isDigit) },
                        label = { Text("Start Bid") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = buyoutText,
                        onValueChange = { buyoutText = it.filter(Char::isDigit) },
                        label = { Text("Buyout") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 6, 24).forEach { hrs ->
                        FilterChip(
                            selected = durationHours == hrs,
                            onClick = { durationHours = hrs },
                            label = { Text("${hrs}h") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val start = startBidText.toLongOrNull() ?: 0L
            val buyout = buyoutText.toLongOrNull() ?: 0L
            Button(
                onClick = { onConfirm(start, buyout, durationHours) },
                enabled = start >= 50L && buyout >= start,
                colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = SlateBackground)
            ) {
                Text("POST LISTING")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

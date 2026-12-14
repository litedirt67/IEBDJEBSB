package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FriendEntity
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.WeaponSkinEntity
import com.example.engine3d.Bootstrap3DEngine
import com.example.model.CharacterOperator
import com.example.model.ChatChannel
import com.example.model.EmoteType
import com.example.model.SkinCatalog
import com.example.model.SkinRarity
import com.example.model.WeaponType
import com.example.model.rankTitleForStats
import com.example.ui.components.CharacterOperatorArt
import com.example.ui.components.RarityBadge
import com.example.ui.components.Viewport3D
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
    account: PlayerAccountEntity,
    equippedSkin: WeaponSkinEntity?,
    friends: List<FriendEntity>,
    lobbyMessages: List<ChatMessageEntity>,
    globalMessages: List<ChatMessageEntity>,
    activeEmote: EmoteType?,
    onDeployArena: () -> Unit,
    onTriggerEmote: (EmoteType) -> Unit,
    onSendChat: (ChatChannel, String) -> Unit,
    onToggleSquad: (String) -> Unit,
    onOpenArmory: () -> Unit,
    onOpenSocial: () -> Unit
) {
    val operator = CharacterOperator.fromSafe(account.operatorId)
    val weapon = equippedSkin?.let { WeaponType.fromSafe(it.weaponType) } ?: WeaponType.VANDAL_RIFLE
    val rarity = equippedSkin?.let { SkinRarity.fromSafe(it.rarity) } ?: SkinRarity.COMMON
    val squadmates = friends.filter { it.isInLobbySquad }.take(2)
    val (rankTitle, rankColor) = rankTitleForStats(account.highScore, account.totalEliminations)

    var rightTab by remember { mutableIntStateOf(0) } // 0 = Lobby Chat, 1 = Global Chat, 2 = Squad/Friends
    var chatDraft by remember { mutableStateOf("") }
    var showEmotePicker by remember { mutableStateOf(false) }
    var use3DStage by remember { mutableStateOf(true) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // LEFT/CENTER 60%: Landscape Hangar Character Stage + Emotes + Deploy
        Surface(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
            color = SlateSurface,
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_lobby_hangar_bg_1797264931407),
                    contentDescription = "Flee Fort lobby hangar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    SlateBackground.copy(alpha = 0.35f),
                                    SlateBackground.copy(alpha = 0.15f),
                                    SlateBackground.copy(alpha = 0.88f)
                                )
                            )
                        )
                )

                // Top Stage Header: Squad Status + Rank + Equipped Weapon Chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = SlateSurface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, rankColor.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "$rankTitle • ${operator.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rankColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = { use3DStage = !use3DStage },
                                color = if (use3DStage) NeonCyan.copy(alpha = 0.22f) else SlateSurface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (use3DStage) NeonCyan else SlateBorder),
                                modifier = Modifier.testTag("lobby_3d_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.ViewInAr, contentDescription = "Toggle 3D model", tint = NeonCyan, modifier = Modifier.size(13.dp))
                                    Text(if (use3DStage) "3D ENGINE" else "2D ART", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "SQUAD ${1 + squadmates.size} / 3 READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldHud
                        )
                    }

                    Surface(
                        onClick = onOpenArmory,
                        color = SlateSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, rarity.neonColor.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = equippedSkin?.skinName ?: "Slate Issue",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = weapon.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            RarityBadge(rarity)
                        }
                    }
                }

                // Center Character & Squadmates Stage
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp, bottom = 74.dp, start = 8.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left Squadmate slot (if invited)
                    if (squadmates.isNotEmpty()) {
                        val ally = squadmates[0]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(0.75f)
                                .fillMaxHeight(0.84f)
                        ) {
                            CharacterOperatorArt(
                                operator = CharacterOperator.fromSafe(ally.friendOperatorId),
                                equippedTemplateId = "e_specter_serpent",
                                wearFloat = 0.12,
                                isCompactSquadmate = true,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ally.friendCallsign,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }

                    // Primary Player Character Model + Emote Holo
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (use3DStage) {
                            val tpl = remember(equippedSkin) {
                                SkinCatalog.findTemplate(equippedSkin?.templateId ?: "c_vandal_slate")
                            }
                            val mesh3D = remember(operator, tpl, equippedSkin?.wearFloat, activeEmote) {
                                Bootstrap3DEngine.buildOperatorMesh3D(
                                    operator = operator,
                                    weaponTemplate = tpl,
                                    wearFloat = equippedSkin?.wearFloat ?: 0.25,
                                    activeEmote = activeEmote
                                )
                            }
                            Viewport3D(
                                mesh = mesh3D,
                                autoSpin = true,
                                showUnityGrid = false,
                                showAxisGizmo = false,
                                initialYawDeg = -18f,
                                initialPitchDeg = 10f,
                                cameraZoom = 1.08f
                            )
                        } else {
                            CharacterOperatorArt(
                                operator = operator,
                                equippedTemplateId = equippedSkin?.templateId ?: "c_vandal_slate",
                                wearFloat = equippedSkin?.wearFloat ?: 0.25,
                                activeEmote = activeEmote
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = activeEmote != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            activeEmote?.let { em ->
                                Surface(
                                    color = SlateSurface.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, em.accentColor)
                                ) {
                                    Text(
                                        text = "${em.badgeSymbol} ${em.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = em.accentColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Right Squadmate slot (if 2 invited)
                    if (squadmates.size > 1) {
                        val ally2 = squadmates[1]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(0.75f)
                                .fillMaxHeight(0.84f)
                        ) {
                            CharacterOperatorArt(
                                operator = CharacterOperator.fromSafe(ally2.friendOperatorId),
                                equippedTemplateId = "l_phantom_rail",
                                wearFloat = 0.15,
                                isCompactSquadmate = true,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ally2.friendCallsign,
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalAmber
                            )
                        }
                    }
                }

                // Emote Tray Overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, end = 12.dp, bottom = 72.dp)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showEmotePicker,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            color = SlateSurface.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.7f))
                        ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmoteType.entries.forEach { emote ->
                                OutlinedButton(
                                    onClick = {
                                        onTriggerEmote(emote)
                                        showEmotePicker = false
                                    },
                                    border = BorderStroke(1.dp, emote.accentColor.copy(alpha = 0.7f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("emote_${emote.name}")
                                ) {
                                    Text(
                                        text = "${emote.badgeSymbol} ${emote.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = emote.accentColor
                                    )
                                }
                            }
                        }
                    }
                    }
                }


                // Bottom Stage Action Bar: Emotes + Armory + DEPLOY TO FORT
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showEmotePicker = !showEmotePicker },
                        border = BorderStroke(1.dp, TacticalAmber),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("lobby_emote_button")
                    ) {
                        Icon(Icons.Default.EmojiEmotions, contentDescription = "Emotes", tint = TacticalAmber)
                        Spacer(Modifier.width(6.dp))
                        Text("EMOTE", color = TacticalAmber, style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onOpenArmory,
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("swap_skin_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("SKINS", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onDeployArena,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("deploy_arena_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.deploy_to_fort),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // RIGHT 42%: Lobby Chat, Global Chat & Squad Friends
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = rightTab,
                    containerColor = SlateSurfaceElevated,
                    contentColor = NeonCyan
                ) {
                    Tab(
                        selected = rightTab == 0,
                        onClick = { rightTab = 0 },
                        text = { Text("LOBBY", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("lobby_chat_tab")
                    )
                    Tab(
                        selected = rightTab == 1,
                        onClick = { rightTab = 1 },
                        text = { Text("GLOBAL", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("global_chat_tab")
                    )
                    Tab(
                        selected = rightTab == 2,
                        onClick = { rightTab = 2 },
                        text = { Text("SQUAD (${friends.size})", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("lobby_friends_tab")
                    )
                }

                if (rightTab == 2) {
                    // Quick Squad / Friends Panel
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(friends, key = { it.friendAccountId }) { friend ->
                                Surface(
                                    color = SlateBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (friend.isInLobbySquad) EmeraldHud.copy(alpha = 0.7f) else SlateBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${friend.friendCallsign} (${friend.friendAccountId})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                friend.statusText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (friend.isInLobbySquad) EmeraldHud else TextSecondary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleSquad(friend.friendAccountId) },
                                            border = BorderStroke(
                                                1.dp,
                                                if (friend.isInLobbySquad) EmeraldHud else NeonCyan
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Text(
                                                if (friend.isInLobbySquad) "IN SQUAD" else "INVITE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (friend.isInLobbySquad) EmeraldHud else NeonCyan
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenSocial,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, tint = NeonCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("ADD FRIENDS BY ACCOUNT ID", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else {
                    val channel = if (rightTab == 0) ChatChannel.LOBBY else ChatChannel.GLOBAL
                    val messages = if (rightTab == 0) lobbyMessages else globalMessages
                    val listState = rememberLazyListState()

                    LaunchedEffect(messages.size, rightTab) {
                        if (messages.isNotEmpty()) {
                            listState.animateScrollToItem(messages.lastIndex)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(messages, key = { it.messageId }) { msg ->
                                val isMine = msg.senderAccountId == account.accountId
                                val emoteBadge = msg.emoteId?.let { id ->
                                    EmoteType.entries.firstOrNull { it.name == id }
                                }
                                Surface(
                                    color = if (isMine) SlateSurfaceElevated else SlateBackground,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isMine) NeonCyan.copy(alpha = 0.45f) else SlateBorder.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${msg.senderCallsign} • ${msg.senderAccountId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) NeonCyan else TacticalAmber
                                            )
                                            if (emoteBadge != null) {
                                                Text(
                                                    text = emoteBadge.badgeSymbol,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = emoteBadge.accentColor
                                                )
                                            }
                                        }
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = chatDraft,
                                onValueChange = { chatDraft = it },
                                placeholder = {
                                    Text(
                                        if (channel == ChatChannel.LOBBY) "Message squad..." else "Message global...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lobby_chat_input")
                            )
                            IconButton(
                                onClick = {
                                    if (chatDraft.isNotBlank()) {
                                        onSendChat(channel, chatDraft)
                                        chatDraft = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NeonCyan)
                                    .testTag("lobby_chat_send")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = SlateBackground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

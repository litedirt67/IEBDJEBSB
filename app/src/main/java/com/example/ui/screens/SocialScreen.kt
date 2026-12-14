package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FriendEntity
import com.example.data.local.PlayerAccountEntity
import com.example.model.ChatChannel
import com.example.model.EmoteType
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun SocialScreen(
    account: PlayerAccountEntity,
    friends: List<FriendEntity>,
    lobbyMessages: List<ChatMessageEntity>,
    globalMessages: List<ChatMessageEntity>,
    onAddFriend: (String) -> Unit,
    onToggleSquad: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onSendChat: (ChatChannel, String) -> Unit,
    onQuickTrade: (String) -> Unit
) {
    var friendIdInput by remember { mutableStateOf("") }
    var chatTab by remember { mutableIntStateOf(1) } // Default Global Chat on full Social screen
    var messageText by remember { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT 46%: Friends List & Add by Account ID
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .weight(0.46f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("FRIENDS LIST (${friends.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = friendIdInput,
                        onValueChange = { friendIdInput = it.uppercase() },
                        label = { Text("Add Account ID (FF-...)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_friend_input")
                    )
                    Button(
                        onClick = {
                            if (friendIdInput.isNotBlank()) {
                                onAddFriend(friendIdInput)
                                friendIdInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("add_friend_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Add friend")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(friends, key = { it.friendAccountId }) { friend ->
                        Surface(
                            color = SlateBackground,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (friend.isInLobbySquad) EmeraldHud else SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${friend.friendCallsign} • ${friend.friendAccountId}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        friend.statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (friend.isInLobbySquad) EmeraldHud else TextSecondary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { onToggleSquad(friend.friendAccountId) },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.height(42.dp)
                                    ) {
                                        Text(
                                            if (friend.isInLobbySquad) "SQUAD" else "INVITE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (friend.isInLobbySquad) EmeraldHud else NeonCyan
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onQuickTrade(friend.friendAccountId) },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.height(42.dp)
                                    ) {
                                        Text("TRADE", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                                    }
                                    IconButton(
                                        onClick = { onRemoveFriend(friend.friendAccountId) },
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove friend",
                                            tint = CrimsonAlert
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // RIGHT 54%: Global Chat & Lobby Chat
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight()
        ) {
            val channel = if (chatTab == 0) ChatChannel.LOBBY else ChatChannel.GLOBAL
            val messages = if (chatTab == 0) lobbyMessages else globalMessages
            val listState = rememberLazyListState()

            LaunchedEffect(messages.size, chatTab) {
                if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
            }

            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = chatTab,
                    containerColor = SlateSurfaceElevated,
                    contentColor = NeonCyan
                ) {
                    Tab(
                        selected = chatTab == 0,
                        onClick = { chatTab = 0 },
                        text = { Text("LOBBY CHAT") }
                    )
                    Tab(
                        selected = chatTab == 1,
                        onClick = { chatTab = 1 },
                        text = { Text("GLOBAL CHAT") }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.messageId }) { msg ->
                            val isMine = msg.senderAccountId == account.accountId
                            val emote = msg.emoteId?.let { id -> EmoteType.entries.firstOrNull { it.name == id } }
                            Surface(
                                color = if (isMine) SlateSurfaceElevated else SlateBackground,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isMine) NeonCyan.copy(alpha = 0.5f) else SlateBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "[${msg.senderRank}] ${msg.senderCallsign} (${msg.senderAccountId})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMine) NeonCyan else TacticalAmber
                                        )
                                        if (emote != null) {
                                            Text(
                                                "${emote.badgeSymbol} ${emote.displayName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = emote.accentColor
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            placeholder = { Text("Send to ${channel.label} chat...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("social_chat_input")
                        )
                        IconButton(
                            onClick = {
                                if (messageText.isNotBlank()) {
                                    onSendChat(channel, messageText)
                                    messageText = ""
                                }
                            },
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeonCyan)
                                .testTag("social_chat_send")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send chat", tint = SlateBackground)
                        }
                    }
                }
            }
        }
    }
}

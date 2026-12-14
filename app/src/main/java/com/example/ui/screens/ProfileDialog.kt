package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.WeaponSkinEntity
import com.example.model.CharacterOperator
import com.example.model.rankTitleForStats
import com.example.ui.components.CharacterOperatorArt
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileDialog(
    activeAccount: PlayerAccountEntity,
    equippedSkin: WeaponSkinEntity?,
    skinCount: Int,
    allAccounts: List<PlayerAccountEntity>,
    onCopyAccountId: (String) -> Unit,
    onSaveProfile: (callsign: String, bio: String, operator: CharacterOperator) -> Unit,
    onCreateAccount: (String) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var callsign by remember(activeAccount.accountId) { mutableStateOf(activeAccount.callsign) }
    var bio by remember(activeAccount.accountId) { mutableStateOf(activeAccount.bio) }
    var selectedOperator by remember(activeAccount.accountId) {
        mutableStateOf(CharacterOperator.fromSafe(activeAccount.operatorId))
    }
    var newCallsign by remember { mutableStateOf("") }
    val humanAccounts = allAccounts.filter { it.isHumanProfile }
    val (rankTitle, rankColor) = rankTitleForStats(activeAccount.highScore, activeAccount.totalEliminations)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // LEFT: Live Character Operator Preview & Model Selector
                Surface(
                    color = SlateBackground,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, selectedOperator.visorGlow.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("CHARACTER MODEL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(selectedOperator.displayName, style = MaterialTheme.typography.titleMedium, color = selectedOperator.visorGlow)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            CharacterOperatorArt(
                                operator = selectedOperator,
                                equippedTemplateId = equippedSkin?.templateId ?: "c_vandal_slate",
                                wearFloat = equippedSkin?.wearFloat ?: 0.25
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CharacterOperator.entries.forEach { op ->
                                FilterChip(
                                    selected = selectedOperator == op,
                                    onClick = { selectedOperator = op },
                                    label = { Text(op.displayName.substringBefore(" ")) }
                                )
                            }
                        }
                    }
                }

                // RIGHT: Profile Details, Account ID, Stats & Operator Switcher
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("OPERATOR PROFILE", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(
                                text = "$rankTitle • ID ${activeAccount.accountId}",
                                style = MaterialTheme.typography.labelMedium,
                                color = rankColor
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(activeAccount.accountId))
                                    onCopyAccountId("Copied ${activeAccount.accountId}")
                                },
                                modifier = Modifier.testTag("copy_account_id_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy ID", tint = NeonCyan)
                                Spacer(Modifier.width(4.dp))
                                Text("COPY ID", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close profile", tint = TextSecondary)
                            }
                        }
                    }

                    // Career Stats Strip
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
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            ProfileStat("HIGH SCORE", "${activeAccount.highScore}", NeonCyan)
                            ProfileStat("ELIMS", "${activeAccount.totalEliminations}", TacticalAmber)
                            ProfileStat("MATCHES", "${activeAccount.matchesPlayed}", EmeraldHud)
                            ProfileStat("SKINS", "$skinCount", Color.White)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = callsign,
                                    onValueChange = { callsign = it },
                                    label = { Text("Callsign") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.45f)
                                )
                                OutlinedTextField(
                                    value = bio,
                                    onValueChange = { bio = it },
                                    label = { Text("Tactical Bio") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.55f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = { onSaveProfile(callsign, bio, selectedOperator) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("save_profile_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("SAVE PROFILE & CHARACTER")
                            }
                        }

                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("SWITCH / CREATE ACCOUNT ID", style = MaterialTheme.typography.labelLarge, color = TacticalAmber)
                        }

                        items(humanAccounts, key = { it.accountId }) { acc ->
                            val isCurrent = acc.accountId == activeAccount.accountId
                            Surface(
                                onClick = { if (!isCurrent) onSwitchAccount(acc.accountId) },
                                color = if (isCurrent) SlateSurfaceElevated else SlateBackground,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isCurrent) EmeraldHud else SlateBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${acc.callsign} (${acc.accountId})", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    Text(
                                        if (isCurrent) "ACTIVE" else "${acc.credits} CR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrent) EmeraldHud else TextSecondary
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newCallsign,
                                    onValueChange = { newCallsign = it },
                                    label = { Text("New Callsign") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("new_callsign_input")
                                )
                                Button(
                                    onClick = {
                                        if (newCallsign.trim().length >= 2) {
                                            onCreateAccount(newCallsign)
                                            newCallsign = ""
                                        }
                                    },
                                    enabled = newCallsign.trim().length >= 2,
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = SlateBackground),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("create_account_button")
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = "Create new Account ID")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

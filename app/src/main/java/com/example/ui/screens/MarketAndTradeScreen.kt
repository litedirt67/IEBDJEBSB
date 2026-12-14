package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AuctionListingEntity
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.TradeOfferEntity
import com.example.data.local.WeaponSkinEntity
import com.example.model.SkinRarity
import com.example.model.TradeStatus
import com.example.model.WeaponType
import com.example.ui.components.RarityBadge
import com.example.ui.components.WeaponSkinArt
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
fun MarketAndTradeScreen(
    account: PlayerAccountEntity,
    allAccounts: List<PlayerAccountEntity>,
    myInventory: List<WeaponSkinEntity>,
    auctions: List<AuctionListingEntity>,
    trades: List<TradeOfferEntity>,
    lookedUpTrader: PlayerAccountEntity?,
    lookedUpTraderSkins: List<WeaponSkinEntity>,
    initialTradeAccountId: String? = null,
    onConsumeTradePrefill: () -> Unit = {},
    onPlaceBid: (auctionId: String, bidAmount: Long) -> Unit,
    onBuyout: (auctionId: String) -> Unit,
    onCancelAuction: (auctionId: String) -> Unit,
    onRefreshMarket: () -> Unit,
    onLookupAccount: (String) -> Unit,
    onSendTrade: (recipientId: String, offeredSkinId: String, requestedSkinId: String, credits: Long) -> Unit,
    onAcceptTrade: (String) -> Unit,
    onDeclineOrCancelTrade: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(if (initialTradeAccountId != null) 1 else 0) }
    var searchIdPrefill by remember { mutableStateOf(initialTradeAccountId ?: "") }

    LaunchedEffect(initialTradeAccountId) {
        if (!initialTradeAccountId.isNullOrBlank()) {
            selectedTab = 1
            searchIdPrefill = initialTradeAccountId
            onLookupAccount(initialTradeAccountId)
            onConsumeTradePrefill()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SlateSurface,
            contentColor = NeonCyan
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("AUCTIONS (${auctions.size})") },
                modifier = Modifier.testTag("tab_auctions")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("DIRECT TRADE") },
                modifier = Modifier.testTag("tab_direct_trade")
            )
        }

        if (selectedTab == 0) {
            AuctionsSection(
                account = account,
                auctions = auctions,
                onPlaceBid = onPlaceBid,
                onBuyout = onBuyout,
                onCancelAuction = onCancelAuction,
                onRefreshMarket = onRefreshMarket
            )
        } else {
            DirectTradeSection(
                account = account,
                allAccounts = allAccounts,
                myInventory = myInventory,
                trades = trades,
                lookedUpTrader = lookedUpTrader,
                lookedUpTraderSkins = lookedUpTraderSkins,
                prefillAccountId = searchIdPrefill,
                onLookupAccount = onLookupAccount,
                onSendTrade = onSendTrade,
                onAcceptTrade = onAcceptTrade,
                onDeclineOrCancelTrade = onDeclineOrCancelTrade
            )
        }
    }
}

@Composable
private fun AuctionsSection(
    account: PlayerAccountEntity,
    auctions: List<AuctionListingEntity>,
    onPlaceBid: (String, Long) -> Unit,
    onBuyout: (String) -> Unit,
    onCancelAuction: (String) -> Unit,
    onRefreshMarket: () -> Unit
) {
    var rarityFilter by remember { mutableStateOf<SkinRarity?>(null) }
    val filtered = auctions.filter { rarityFilter == null || it.rarity == rarityFilter?.name }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = rarityFilter == null,
                    onClick = { rarityFilter = null },
                    label = { Text("All") }
                )
                SkinRarity.entries.forEach { rarity ->
                    FilterChip(
                        selected = rarityFilter == rarity,
                        onClick = { rarityFilter = if (rarityFilter == rarity) null else rarity },
                        label = { Text(rarity.displayName) }
                    )
                }
            }
            IconButton(
                onClick = onRefreshMarket,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("refresh_market_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh rival listings", tint = NeonCyan)
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No active auctions in this tier.", color = TextSecondary)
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
                items(filtered, key = { it.auctionId }) { auction ->
                    val rarity = SkinRarity.fromSafe(auction.rarity)
                    val weapon = WeaponType.fromSafe(auction.weaponType)
                    val isSeller = auction.sellerAccountId == account.accountId
                    val isTopBidder = auction.highestBidderAccountId == account.accountId
                    val nextMinBid = if (auction.highestBidderAccountId == null) {
                        auction.startingBid
                    } else {
                        auction.currentBid + 25L
                    }
                    val remainingMins = ((auction.expiresAt - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
                    val timeLabel = if (remainingMins >= 60) "${remainingMins / 60}h ${remainingMins % 60}m" else "${remainingMins}m"

                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, rarity.neonColor.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RarityBadge(rarity)
                                Text(
                                    text = "ENDS IN $timeLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(116.dp)
                                        .height(74.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SlateBackground)
                                ) {
                                    WeaponSkinArt(templateId = auction.templateId, wearFloat = auction.wearFloat)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(auction.skinName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                                    Text(
                                        "${weapon.shortCode} • Float ${"%.3f".format(auction.wearFloat)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        "Seller: ${auction.sellerCallsign} (${auction.sellerAccountId})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        if (auction.highestBidderAccountId == null) "STARTING BID" else "CURRENT BID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        "${auction.currentBid} CR" + (auction.highestBidderCallsign?.let { " ($it)" } ?: ""),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isTopBidder) EmeraldHud else Color.White
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("BUYOUT", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text("${auction.buyoutPrice} CR", style = MaterialTheme.typography.labelLarge, color = TacticalAmber)
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            if (isSeller) {
                                OutlinedButton(
                                    onClick = { onCancelAuction(auction.auctionId) },
                                    enabled = auction.highestBidderAccountId == null,
                                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(
                                        if (auction.highestBidderAccountId == null) "CANCEL LISTING" else "ACTIVE BIDS — LOCKED",
                                        color = CrimsonAlert
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onPlaceBid(auction.auctionId, nextMinBid) },
                                        enabled = !isTopBidder && nextMinBid < auction.buyoutPrice && account.credits >= nextMinBid,
                                        border = BorderStroke(1.dp, NeonCyan),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("bid_${auction.auctionId}")
                                    ) {
                                        Text(
                                            text = if (isTopBidder) "LEADING" else "BID $nextMinBid",
                                            color = NeonCyan
                                        )
                                    }
                                    Button(
                                        onClick = { onBuyout(auction.auctionId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = SlateBackground),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("buyout_${auction.auctionId}")
                                    ) {
                                        Text("BUY ${auction.buyoutPrice}")
                                    }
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
private fun DirectTradeSection(
    account: PlayerAccountEntity,
    allAccounts: List<PlayerAccountEntity>,
    myInventory: List<WeaponSkinEntity>,
    trades: List<TradeOfferEntity>,
    lookedUpTrader: PlayerAccountEntity?,
    lookedUpTraderSkins: List<WeaponSkinEntity>,
    prefillAccountId: String,
    onLookupAccount: (String) -> Unit,
    onSendTrade: (String, String, String, Long) -> Unit,
    onAcceptTrade: (String) -> Unit,
    onDeclineOrCancelTrade: (String) -> Unit
) {
    var searchId by remember(prefillAccountId) { mutableStateOf(prefillAccountId) }
    var selectedOfferedSkinId by remember { mutableStateOf<String?>(null) }
    var selectedRequestedSkinId by remember { mutableStateOf<String?>(null) }
    var sweetenerText by remember { mutableStateOf("0") }

    val tradableMine = myInventory.filter {
        it.skinId != account.equippedSkinId && !it.isListedInAuction && it.lockedInTradeId == null
    }
    val otherAccounts = allAccounts.filter { it.accountId != account.accountId }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT 54%: Lookup + Offer Builder
        LazyColumn(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("DIRECT TRADE BY ACCOUNT ID", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchId,
                                onValueChange = { searchId = it.uppercase() },
                                label = { Text("Recipient ID (e.g. FF-1048V)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("trade_account_id_input")
                            )
                            Button(
                                onClick = { onLookupAccount(searchId) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("trade_lookup_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Lookup Account ID")
                            }
                        }

                        if (otherAccounts.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                otherAccounts.forEach { other ->
                                    FilterChip(
                                        selected = lookedUpTrader?.accountId == other.accountId,
                                        onClick = {
                                            searchId = other.accountId
                                            onLookupAccount(other.accountId)
                                        },
                                        label = { Text("${other.callsign} (${other.accountId})") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (lookedUpTrader != null && lookedUpTrader.accountId != account.accountId) {
                item {
                    Surface(
                        color = SlateSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "OFFER TO ${lookedUpTrader.callsign} (${lookedUpTrader.accountId})",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )

                            Text("1. Your Skin:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            if (tradableMine.isEmpty()) {
                                Text("No unequipped/unlocked skins available.", color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    tradableMine.forEach { skin ->
                                        FilterChip(
                                            selected = selectedOfferedSkinId == skin.skinId,
                                            onClick = { selectedOfferedSkinId = skin.skinId },
                                            label = { Text("${skin.skinName} (${SkinRarity.fromSafe(skin.rarity).displayName})") }
                                        )
                                    }
                                }
                            }

                            Text("2. Their Skin:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            if (lookedUpTraderSkins.isEmpty()) {
                                Text("This operator has no unlocked skins available.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    lookedUpTraderSkins.forEach { skin ->
                                        FilterChip(
                                            selected = selectedRequestedSkinId == skin.skinId,
                                            onClick = { selectedRequestedSkinId = skin.skinId },
                                            label = { Text("${skin.skinName} (${SkinRarity.fromSafe(skin.rarity).displayName})") }
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = sweetenerText,
                                    onValueChange = { sweetenerText = it.filter(Char::isDigit) },
                                    label = { Text("+ CR") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.width(110.dp)
                                )

                                val offeredId = selectedOfferedSkinId
                                val requestedId = selectedRequestedSkinId
                                Button(
                                    onClick = {
                                        if (offeredId != null && requestedId != null) {
                                            onSendTrade(
                                                lookedUpTrader.accountId,
                                                offeredId,
                                                requestedId,
                                                sweetenerText.toLongOrNull() ?: 0L
                                            )
                                            selectedOfferedSkinId = null
                                            selectedRequestedSkinId = null
                                        }
                                    },
                                    enabled = offeredId != null && requestedId != null,
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("send_trade_button")
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("SEND OFFER")
                                }
                            }
                        }
                    }
                }
            }
        }

        // RIGHT 46%: Trade Inbox & History
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .weight(0.46f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("TRADE INBOX & HISTORY", style = MaterialTheme.typography.titleMedium, color = Color.White)

                if (trades.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "No trade offers yet. Lookup an Account ID on the left to swap skins.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(trades, key = { it.tradeId }) { trade ->
                            val isIncoming = trade.recipientAccountId == account.accountId
                            val status = TradeStatus.fromSafe(trade.status)
                            val statusColor = when (status) {
                                TradeStatus.PENDING -> TacticalAmber
                                TradeStatus.ACCEPTED -> EmeraldHud
                                TradeStatus.DECLINED, TradeStatus.CANCELLED -> CrimsonAlert
                            }

                            Surface(
                                color = SlateBackground,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isIncoming) {
                                                "FROM ${trade.senderCallsign} (${trade.senderAccountId})"
                                            } else {
                                                "TO ${trade.recipientCallsign} (${trade.recipientAccountId})"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan
                                        )
                                        Text(status.name, style = MaterialTheme.typography.labelSmall, color = statusColor)
                                    }

                                    Text(
                                        text = "Offers: ${trade.offeredSkinName}" +
                                            (if (trade.creditSweetener > 0) " + ${trade.creditSweetener} CR" else "") +
                                            " ⇄ Wants: ${trade.requestedSkinName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White
                                    )

                                    if (status == TradeStatus.PENDING) {
                                        if (isIncoming) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onAcceptTrade(trade.tradeId) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldHud, contentColor = SlateBackground),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                ) {
                                                    Text("ACCEPT")
                                                }
                                                OutlinedButton(
                                                    onClick = { onDeclineOrCancelTrade(trade.tradeId) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                ) {
                                                    Text("DECLINE", color = CrimsonAlert)
                                                }
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { onDeclineOrCancelTrade(trade.tradeId) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(44.dp)
                                            ) {
                                                Text("CANCEL OFFER", color = CrimsonAlert)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

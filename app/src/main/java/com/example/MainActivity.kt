package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.arena.FleeFortArena
import com.example.data.FleeFortRepository
import com.example.data.local.FleeFortDatabase
import com.example.ui.FleeFortViewModel
import com.example.ui.components.AccountIdChip
import com.example.ui.screens.ArmoryAndWarpScreen
import com.example.ui.screens.GachaScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MarketAndTradeScreen
import com.example.ui.screens.ModelForgeScreen
import com.example.ui.screens.ProfileDialog
import com.example.ui.screens.SocialScreen
import com.example.ui.theme.FleeFortTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FleeFortTheme {
                FleeFortApp()
            }
        }
    }
}

@Composable
fun FleeFortApp() {
    val viewModel: FleeFortViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FleeFortDatabase.getInstance(app)
                FleeFortViewModel(FleeFortRepository(db))
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableIntStateOf(0) }
    var inArenaGameplay by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var tradePrefillAccountId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val account = state.activeAccount

    if (state.isLoading || account == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SlateBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NeonCyan)
        }
        return
    }

    if (inArenaGameplay) {
        FleeFortArena(
            equippedSkin = state.equippedSkin,
            onMatchComplete = { score, elims, credits, shards ->
                viewModel.recordArenaMatch(score, elims, credits, shards)
            },
            onExitArena = { inArenaGameplay = false }
        )
        return
    }

    val safeSideInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)

    Scaffold(
        containerColor = SlateBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Landscape NavigationRail on Left Edge
            NavigationRail(
                containerColor = SlateSurface,
                windowInsets = safeSideInsets,
                header = {
                    Surface(
                        onClick = { showProfileDialog = true },
                        color = SlateSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .padding(top = 6.dp, bottom = 4.dp)
                            .size(48.dp)
                            .testTag("rail_profile_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = stringResource(R.string.nav_profile),
                                tint = NeonCyan
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxHeight()
            ) {
                val railColors = NavigationRailItemDefaults.colors(
                    selectedIconColor = SlateBackground,
                    selectedTextColor = NeonCyan,
                    indicatorColor = NeonCyan,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )

                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NavigationRailItem(
                        selected = currentTab == 0,
                        onClick = { currentTab = 0 },
                        icon = { Icon(Icons.Default.GpsFixed, contentDescription = stringResource(R.string.nav_lobby)) },
                        label = { Text(stringResource(R.string.nav_lobby)) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_lobby")
                    )
                    NavigationRailItem(
                        selected = currentTab == 1,
                        onClick = { currentTab = 1 },
                        icon = { Icon(Icons.Default.Inventory2, contentDescription = stringResource(R.string.nav_armory)) },
                        label = { Text(stringResource(R.string.nav_armory)) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_armory")
                    )
                    NavigationRailItem(
                        selected = currentTab == 2,
                        onClick = { currentTab = 2 },
                        icon = { Icon(Icons.Default.Casino, contentDescription = stringResource(R.string.nav_gacha)) },
                        label = { Text(stringResource(R.string.nav_gacha)) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_gacha")
                    )
                    NavigationRailItem(
                        selected = currentTab == 3,
                        onClick = { currentTab = 3 },
                        icon = { Icon(Icons.Default.Storefront, contentDescription = stringResource(R.string.nav_market)) },
                        label = { Text(stringResource(R.string.nav_market)) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_market")
                    )
                    NavigationRailItem(
                        selected = currentTab == 4,
                        onClick = { currentTab = 4 },
                        icon = { Icon(Icons.Default.Groups, contentDescription = stringResource(R.string.nav_social)) },
                        label = { Text(stringResource(R.string.nav_social)) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_social")
                    )
                    NavigationRailItem(
                        selected = currentTab == 5,
                        onClick = { currentTab = 5 },
                        icon = { Icon(Icons.Default.ViewInAr, contentDescription = stringResource(R.string.nav_studio)) },
                        label = { Text(stringResource(R.string.nav_studio)) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_studio")
                    )
                }
            }

            // Main Right Content Area: Slim Top Bar + Screen Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Surface(
                    color = SlateSurface,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "FLEE FORT",
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                            AccountIdChip(
                                accountId = account.accountId,
                                callsign = account.callsign,
                                onClick = { showProfileDialog = true }
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencyPill(label = "CR", value = "${account.credits}", accent = TacticalAmber)
                            CurrencyPill(label = "WARP", value = "${account.warpShards}", accent = RarityEpic)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (currentTab) {
                        0 -> LobbyScreen(
                            account = account,
                            equippedSkin = state.equippedSkin,
                            friends = state.friends,
                            lobbyMessages = state.lobbyMessages,
                            globalMessages = state.globalMessages,
                            activeEmote = state.activeEmote,
                            onDeployArena = { inArenaGameplay = true },
                            onTriggerEmote = { emote -> viewModel.triggerEmote(emote, broadcastToLobby = true) },
                            onSendChat = viewModel::sendChatMessage,
                            onToggleSquad = viewModel::toggleSquadMember,
                            onOpenArmory = { currentTab = 1 },
                            onOpenSocial = { currentTab = 4 }
                        )
                        1 -> ArmoryAndWarpScreen(
                            account = account,
                            inventory = state.inventory,
                            equippedSkin = state.equippedSkin,
                            warpedResult = state.lastWarpedSkin,
                            onEquipSkin = viewModel::equipSkin,
                            onSelectOperator = viewModel::selectOperator,
                            onListAuction = viewModel::listSkinForAuction,
                            onWarpSkins = viewModel::warpSkins,
                            onDismissWarpResult = viewModel::dismissWarpReveal
                        )
                        2 -> GachaScreen(
                            account = account,
                            lastPulled = state.lastGachaPull,
                            isBusy = state.isBusy,
                            onOpenCrate = viewModel::openCrate,
                            onEquipSkin = viewModel::equipSkin,
                            onDismissReveal = viewModel::dismissGachaReveal
                        )
                        3 -> MarketAndTradeScreen(
                            account = account,
                            allAccounts = state.allAccounts,
                            myInventory = state.inventory,
                            auctions = state.activeAuctions,
                            trades = state.trades,
                            lookedUpTrader = state.lookedUpTrader,
                            lookedUpTraderSkins = state.lookedUpTraderSkins,
                            initialTradeAccountId = tradePrefillAccountId,
                            onConsumeTradePrefill = { tradePrefillAccountId = null },
                            onPlaceBid = viewModel::placeBid,
                            onBuyout = viewModel::buyoutAuction,
                            onCancelAuction = viewModel::cancelAuction,
                            onRefreshMarket = viewModel::refreshRivalMarket,
                            onLookupAccount = viewModel::lookupAccountForTrade,
                            onSendTrade = viewModel::sendTradeOffer,
                            onAcceptTrade = viewModel::acceptTrade,
                            onDeclineOrCancelTrade = viewModel::declineOrCancelTrade
                        )
                        4 -> SocialScreen(
                            account = account,
                            friends = state.friends,
                            lobbyMessages = state.lobbyMessages,
                            globalMessages = state.globalMessages,
                            onAddFriend = viewModel::addFriend,
                            onToggleSquad = viewModel::toggleSquadMember,
                            onRemoveFriend = viewModel::removeFriend,
                            onSendChat = viewModel::sendChatMessage,
                            onQuickTrade = { friendId ->
                                tradePrefillAccountId = friendId
                                currentTab = 3
                            }
                        )
                        5 -> ModelForgeScreen(
                            inventory = state.inventory,
                            equippedSkin = state.equippedSkin,
                            customModels = state.customModels,
                            onSaveModel = viewModel::saveCustomModel,
                            onDeleteModel = viewModel::deleteCustomModel
                        )
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        ProfileDialog(
            activeAccount = account,
            equippedSkin = state.equippedSkin,
            skinCount = state.inventory.size,
            allAccounts = state.allAccounts,
            onCopyAccountId = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onSaveProfile = viewModel::updateProfile,
            onCreateAccount = viewModel::createAccount,
            onSwitchAccount = viewModel::switchAccount,
            onDismiss = { showProfileDialog = false }
        )
    }
}

@Composable
private fun CurrencyPill(label: String, value: String, accent: Color) {
    Surface(
        color = SlateSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
            Spacer(Modifier.width(5.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}

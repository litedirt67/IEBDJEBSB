package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FleeFortRepository
import com.example.data.local.AuctionListingEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CustomModelEntity
import com.example.data.local.FriendEntity
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.TradeOfferEntity
import com.example.data.local.WeaponSkinEntity
import com.example.engine3d.ModelCategory
import com.example.engine3d.ModelPartSpec
import com.example.model.CharacterOperator
import com.example.model.ChatChannel
import com.example.model.CrateTier
import com.example.model.EmoteType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FleeFortUiState(
    val isLoading: Boolean = true,
    val activeAccount: PlayerAccountEntity? = null,
    val allAccounts: List<PlayerAccountEntity> = emptyList(),
    val inventory: List<WeaponSkinEntity> = emptyList(),
    val equippedSkin: WeaponSkinEntity? = null,
    val activeAuctions: List<AuctionListingEntity> = emptyList(),
    val trades: List<TradeOfferEntity> = emptyList(),
    val friends: List<FriendEntity> = emptyList(),
    val lobbyMessages: List<ChatMessageEntity> = emptyList(),
    val globalMessages: List<ChatMessageEntity> = emptyList(),
    val activeEmote: EmoteType? = null,
    val emoteNonce: Int = 0,
    val customModels: List<CustomModelEntity> = emptyList(),
    val lookedUpTrader: PlayerAccountEntity? = null,
    val lookedUpTraderSkins: List<WeaponSkinEntity> = emptyList(),
    val lastGachaPull: List<WeaponSkinEntity>? = null,
    val lastWarpedSkin: WeaponSkinEntity? = null,
    val isBusy: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class FleeFortViewModel(
    private val repository: FleeFortRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _lookedUpTrader = MutableStateFlow<PlayerAccountEntity?>(null)
    private val _lookedUpTraderSkins = MutableStateFlow<List<WeaponSkinEntity>>(emptyList())
    private val _lastGachaPull = MutableStateFlow<List<WeaponSkinEntity>?>(null)
    private val _lastWarpedSkin = MutableStateFlow<WeaponSkinEntity?>(null)
    private val _activeEmote = MutableStateFlow<Pair<EmoteType?, Int>>(null to 0)
    private val _isBusy = MutableStateFlow(false)

    private val activeAccountFlow = repository.observeActiveAccount()

    private val inventoryFlow = activeAccountFlow.flatMapLatest { account ->
        if (account == null) flowOf(emptyList()) else repository.observeSkinsForAccount(account.accountId)
    }

    private val tradesFlow = activeAccountFlow.flatMapLatest { account ->
        if (account == null) flowOf(emptyList()) else repository.observeTradesForAccount(account.accountId)
    }

    private val friendsFlow = activeAccountFlow.flatMapLatest { account ->
        if (account == null) flowOf(emptyList()) else repository.observeFriends(account.accountId)
    }

    private val coreStateFlow = combine(
        activeAccountFlow,
        repository.observeAllAccounts(),
        inventoryFlow,
        repository.observeActiveAuctions(),
        tradesFlow
    ) { account, allAccounts, inventory, auctions, trades ->
        CoreSnapshot(account, allAccounts, inventory, auctions, trades)
    }

    private val socialStateFlow = combine(
        friendsFlow,
        repository.observeChat(ChatChannel.LOBBY),
        repository.observeChat(ChatChannel.GLOBAL),
        repository.observeCustomModels(),
        _activeEmote.asStateFlow()
    ) { friends, lobbyChat, globalChat, customModels, emotePair ->
        SocialSnapshot(friends, lobbyChat, globalChat, customModels, emotePair.first, emotePair.second)
    }

    private val transientStateFlow = combine(
        _lookedUpTrader.asStateFlow(),
        _lookedUpTraderSkins.asStateFlow(),
        _lastGachaPull.asStateFlow(),
        _lastWarpedSkin.asStateFlow(),
        _isBusy.asStateFlow()
    ) { trader, traderSkins, gachaPull, warpedSkin, busy ->
        TransientSnapshot(trader, traderSkins, gachaPull, warpedSkin, busy)
    }

    val uiState: StateFlow<FleeFortUiState> = combine(
        coreStateFlow,
        socialStateFlow,
        transientStateFlow
    ) { core, social, transient ->
        val equipped = core.inventory.firstOrNull { it.skinId == core.account?.equippedSkinId }
            ?: core.inventory.firstOrNull { !it.isListedInAuction && it.lockedInTradeId == null }
        FleeFortUiState(
            isLoading = core.account == null,
            activeAccount = core.account,
            allAccounts = core.allAccounts,
            inventory = core.inventory,
            equippedSkin = equipped,
            activeAuctions = core.auctions,
            trades = core.trades,
            friends = social.friends,
            lobbyMessages = social.lobbyMessages,
            globalMessages = social.globalMessages,
            activeEmote = social.activeEmote,
            emoteNonce = social.emoteNonce,
            customModels = social.customModels,
            lookedUpTrader = transient.trader,
            lookedUpTraderSkins = transient.traderSkins,
            lastGachaPull = transient.gachaPull,
            lastWarpedSkin = transient.warpedSkin,
            isBusy = transient.busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FleeFortUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.settleExpiredAuctions()
        }
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                repository.settleExpiredAuctions()
            }
        }
    }

    fun triggerEmote(emote: EmoteType, broadcastToLobby: Boolean = true) {
        val nextNonce = _activeEmote.value.second + 1
        _activeEmote.value = emote to nextNonce
        viewModelScope.launch {
            if (broadcastToLobby) {
                repository.sendChatMessage(ChatChannel.LOBBY, "", emote)
            }
            delay(3000L)
            if (_activeEmote.value.second == nextNonce) {
                _activeEmote.value = null to nextNonce
            }
        }
    }

    fun sendChatMessage(channel: ChatChannel, text: String) {
        viewModelScope.launch {
            repository.sendChatMessage(channel, text)
                .onFailure { emitMessage(it.message ?: "Failed to send message.") }
        }
    }

    fun updateProfile(callsign: String, bio: String, operator: CharacterOperator) {
        viewModelScope.launch {
            repository.updateProfile(callsign, bio, operator)
                .onSuccess { emitMessage("Operator profile saved.") }
                .onFailure { emitMessage(it.message ?: "Failed to update profile.") }
        }
    }

    fun selectOperator(operator: CharacterOperator) {
        viewModelScope.launch {
            repository.selectOperator(operator)
                .onSuccess { emitMessage("Equipped character model: ${operator.displayName}") }
                .onFailure { emitMessage(it.message ?: "Failed to switch character.") }
        }
    }

    fun addFriend(accountId: String) {
        viewModelScope.launch {
            repository.addFriendByAccountId(accountId)
                .onSuccess { emitMessage("Added ${it.friendCallsign} (${it.friendAccountId}) to Friends!") }
                .onFailure { emitMessage(it.message ?: "Unable to add friend.") }
        }
    }

    fun toggleSquadMember(friendAccountId: String) {
        viewModelScope.launch {
            repository.toggleSquadMember(friendAccountId)
                .onSuccess { joined ->
                    emitMessage(if (joined) "Operator joined Lobby Squad." else "Operator left Lobby Squad.")
                }
                .onFailure { emitMessage(it.message ?: "Squad update failed.") }
        }
    }

    fun removeFriend(friendAccountId: String) {
        viewModelScope.launch {
            repository.removeFriend(friendAccountId)
                .onSuccess { emitMessage("Removed from Friends List.") }
                .onFailure { emitMessage(it.message ?: "Unable to remove friend.") }
        }
    }

    fun equipSkin(skinId: String) {
        viewModelScope.launch {
            repository.equipSkin(skinId)
                .onSuccess { emitMessage("Loadout updated.") }
                .onFailure { emitMessage(it.message ?: "Unable to equip skin.") }
        }
    }

    fun openCrate(crateTier: CrateTier, count: Int) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.openCrate(crateTier, count)
                .onSuccess { pulled -> _lastGachaPull.value = pulled }
                .onFailure { emitMessage(it.message ?: "Crate opening failed.") }
            _isBusy.value = false
        }
    }

    fun dismissGachaReveal() {
        _lastGachaPull.value = null
    }

    fun warpSkins(skinIds: List<String>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.warpSkins(skinIds)
                .onSuccess { forged -> _lastWarpedSkin.value = forged }
                .onFailure { emitMessage(it.message ?: "Warp fusion failed.") }
            _isBusy.value = false
        }
    }

    fun dismissWarpReveal() {
        _lastWarpedSkin.value = null
    }

    fun listSkinForAuction(skinId: String, startingBid: Long, buyoutPrice: Long, durationHours: Int) {
        viewModelScope.launch {
            repository.listSkinForAuction(skinId, startingBid, buyoutPrice, durationHours)
                .onSuccess { emitMessage("Listed ${it.skinName} on the Auction House.") }
                .onFailure { emitMessage(it.message ?: "Could not list auction.") }
        }
    }

    fun placeBid(auctionId: String, bidAmount: Long) {
        viewModelScope.launch {
            repository.placeBid(auctionId, bidAmount)
                .onSuccess { emitMessage("Bid of $bidAmount CR placed!") }
                .onFailure { emitMessage(it.message ?: "Bid failed.") }
        }
    }

    fun buyoutAuction(auctionId: String) {
        viewModelScope.launch {
            repository.buyoutAuction(auctionId)
                .onSuccess { emitMessage("Buyout complete! Skin delivered to Armory.") }
                .onFailure { emitMessage(it.message ?: "Buyout failed.") }
        }
    }

    fun cancelAuction(auctionId: String) {
        viewModelScope.launch {
            repository.cancelAuction(auctionId)
                .onSuccess { emitMessage("Auction cancelled. Skin returned.") }
                .onFailure { emitMessage(it.message ?: "Cannot cancel auction.") }
        }
    }

    fun refreshRivalMarket() {
        viewModelScope.launch {
            repository.refreshRivalMarket()
                .onSuccess { msg -> emitMessage(msg) }
                .onFailure { emitMessage(it.message ?: "Market refresh failed.") }
        }
    }

    fun lookupAccountForTrade(accountId: String) {
        viewModelScope.launch {
            val cleanId = accountId.trim().uppercase()
            if (cleanId.isBlank()) {
                emitMessage("Enter an Account ID (e.g. FF-1048V).")
                return@launch
            }
            val account = repository.getAccountById(cleanId)
            if (account == null) {
                _lookedUpTrader.value = null
                _lookedUpTraderSkins.value = emptyList()
                emitMessage("No player found with ID $cleanId.")
            } else {
                _lookedUpTrader.value = account
                _lookedUpTraderSkins.value = repository.getTradableSkinsByOwner(account.accountId)
            }
        }
    }

    fun sendTradeOffer(
        recipientAccountId: String,
        offeredSkinId: String,
        requestedSkinId: String,
        creditSweetener: Long
    ) {
        viewModelScope.launch {
            repository.sendTradeOffer(recipientAccountId, offeredSkinId, requestedSkinId, creditSweetener)
                .onSuccess { trade ->
                    val statusMsg = when (trade.status) {
                        "ACCEPTED" -> "Trade accepted by ${trade.recipientCallsign}!"
                        "DECLINED" -> "${trade.recipientCallsign} declined: offer value too low."
                        else -> "Trade offer sent to ${trade.recipientAccountId}!"
                    }
                    emitMessage(statusMsg)
                    lookupAccountForTrade(recipientAccountId)
                }
                .onFailure { emitMessage(it.message ?: "Failed to send trade offer.") }
        }
    }

    fun acceptTrade(tradeId: String) {
        viewModelScope.launch {
            repository.acceptTradeOffer(tradeId)
                .onSuccess { emitMessage("Trade completed! Skins swapped.") }
                .onFailure { emitMessage(it.message ?: "Could not accept trade.") }
        }
    }

    fun declineOrCancelTrade(tradeId: String) {
        viewModelScope.launch {
            repository.declineOrCancelTrade(tradeId)
                .onSuccess { emitMessage("Trade closed.") }
                .onFailure { emitMessage(it.message ?: "Could not close trade.") }
        }
    }

    fun createAccount(callsign: String) {
        viewModelScope.launch {
            repository.createHumanAccount(callsign)
                .onSuccess { account -> emitMessage("Created & switched to ${account.callsign} (${account.accountId}).") }
                .onFailure { emitMessage(it.message ?: "Failed to create account.") }
        }
    }

    fun switchAccount(accountId: String) {
        viewModelScope.launch {
            repository.switchActiveAccount(accountId)
                .onSuccess {
                    _lookedUpTrader.value = null
                    _lookedUpTraderSkins.value = emptyList()
                    emitMessage("Switched active Account ID to $accountId.")
                }
                .onFailure { emitMessage(it.message ?: "Failed to switch account.") }
        }
    }

    fun recordArenaMatch(score: Int, eliminations: Int, creditsEarned: Long, warpShardsEarned: Int) {
        viewModelScope.launch {
            repository.recordArenaMatch(score, eliminations, creditsEarned, warpShardsEarned)
                .onSuccess { emitMessage("Earned +$creditsEarned CR & +$warpShardsEarned Warp Shards!") }
        }
    }

    fun saveCustomModel(modelId: String?, name: String, category: ModelCategory, parts: List<ModelPartSpec>) {
        viewModelScope.launch {
            repository.saveCustomModel(modelId, name, category, parts)
                .onSuccess { saved -> emitMessage("Saved 3D model: ${saved.name} (${saved.partCount} parts)") }
                .onFailure { emitMessage(it.message ?: "Failed to save 3D model.") }
        }
    }

    fun deleteCustomModel(modelId: String) {
        viewModelScope.launch {
            repository.deleteCustomModel(modelId)
                .onSuccess { emitMessage("Deleted custom 3D model.") }
                .onFailure { emitMessage(it.message ?: "Failed to delete model.") }
        }
    }

    private fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    private data class CoreSnapshot(
        val account: PlayerAccountEntity?,
        val allAccounts: List<PlayerAccountEntity>,
        val inventory: List<WeaponSkinEntity>,
        val auctions: List<AuctionListingEntity>,
        val trades: List<TradeOfferEntity>
    )

    private data class SocialSnapshot(
        val friends: List<FriendEntity>,
        val lobbyMessages: List<ChatMessageEntity>,
        val globalMessages: List<ChatMessageEntity>,
        val customModels: List<CustomModelEntity>,
        val activeEmote: EmoteType?,
        val emoteNonce: Int
    )

    private data class TransientSnapshot(
        val trader: PlayerAccountEntity?,
        val traderSkins: List<WeaponSkinEntity>,
        val gachaPull: List<WeaponSkinEntity>?,
        val warpedSkin: WeaponSkinEntity?,
        val busy: Boolean
    )
}

package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_accounts")
data class PlayerAccountEntity(
    @PrimaryKey val accountId: String,
    val callsign: String,
    val bio: String,
    val operatorId: String,
    val credits: Long,
    val warpShards: Int,
    val equippedSkinId: String?,
    val highScore: Int,
    val totalEliminations: Int,
    val matchesPlayed: Int,
    val isActive: Boolean,
    val isHumanProfile: Boolean,
    val createdAt: Long
)

@Entity(tableName = "weapon_skins")
data class WeaponSkinEntity(
    @PrimaryKey val skinId: String,
    val ownerAccountId: String,
    val templateId: String,
    val weaponType: String,
    val skinName: String,
    val rarity: String,
    val wearFloat: Double,
    val patternSeed: Int,
    val isListedInAuction: Boolean,
    val lockedInTradeId: String?,
    val acquiredVia: String,
    val acquiredAt: Long
)

@Entity(tableName = "auction_listings")
data class AuctionListingEntity(
    @PrimaryKey val auctionId: String,
    val sellerAccountId: String,
    val sellerCallsign: String,
    val skinId: String,
    val templateId: String,
    val weaponType: String,
    val skinName: String,
    val rarity: String,
    val wearFloat: Double,
    val patternSeed: Int,
    val startingBid: Long,
    val currentBid: Long,
    val highestBidderAccountId: String?,
    val highestBidderCallsign: String?,
    val buyoutPrice: Long,
    val status: String,
    val expiresAt: Long,
    val createdAt: Long
)

@Entity(tableName = "trade_offers")
data class TradeOfferEntity(
    @PrimaryKey val tradeId: String,
    val senderAccountId: String,
    val senderCallsign: String,
    val recipientAccountId: String,
    val recipientCallsign: String,
    val offeredSkinId: String,
    val offeredTemplateId: String,
    val offeredSkinName: String,
    val offeredRarity: String,
    val offeredWearFloat: Double,
    val requestedSkinId: String,
    val requestedTemplateId: String,
    val requestedSkinName: String,
    val requestedRarity: String,
    val requestedWearFloat: Double,
    val creditSweetener: Long,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "friends", primaryKeys = ["ownerAccountId", "friendAccountId"])
data class FriendEntity(
    val ownerAccountId: String,
    val friendAccountId: String,
    val friendCallsign: String,
    val friendOperatorId: String,
    val statusText: String,
    val isInLobbySquad: Boolean,
    val addedAt: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val messageId: String,
    val channel: String,
    val senderAccountId: String,
    val senderCallsign: String,
    val senderRank: String,
    val text: String,
    val emoteId: String?,
    val createdAt: Long
)

@Entity(tableName = "custom_models")
data class CustomModelEntity(
    @PrimaryKey val modelId: String,
    val ownerAccountId: String,
    val name: String,
    val category: String,
    val partsSerialized: String,
    val partCount: Int,
    val updatedAt: Long
)

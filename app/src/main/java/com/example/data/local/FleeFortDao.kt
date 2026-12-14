package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FleeFortDao {
    // Accounts
    @Query("SELECT * FROM player_accounts WHERE isActive = 1 LIMIT 1")
    fun observeActiveAccount(): Flow<PlayerAccountEntity?>

    @Query("SELECT * FROM player_accounts WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveAccount(): PlayerAccountEntity?

    @Query("SELECT * FROM player_accounts ORDER BY isHumanProfile DESC, createdAt ASC")
    fun observeAllAccounts(): Flow<List<PlayerAccountEntity>>

    @Query("SELECT * FROM player_accounts WHERE accountId = :accountId LIMIT 1")
    suspend fun getAccountById(accountId: String): PlayerAccountEntity?

    @Query("SELECT * FROM player_accounts WHERE isHumanProfile = 0")
    suspend fun getRivalAccounts(): List<PlayerAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: PlayerAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<PlayerAccountEntity>)

    @Update
    suspend fun updateAccount(account: PlayerAccountEntity)

    @Query("UPDATE player_accounts SET isActive = CASE WHEN accountId = :targetAccountId THEN 1 ELSE 0 END")
    suspend fun setActiveAccountFlag(targetAccountId: String)

    // Skins
    @Query("SELECT * FROM weapon_skins WHERE ownerAccountId = :accountId ORDER BY acquiredAt DESC")
    fun observeSkinsByOwner(accountId: String): Flow<List<WeaponSkinEntity>>

    @Query("SELECT * FROM weapon_skins WHERE ownerAccountId = :accountId AND isListedInAuction = 0 AND lockedInTradeId IS NULL ORDER BY acquiredAt DESC")
    suspend fun getTradableSkinsByOwner(accountId: String): List<WeaponSkinEntity>

    @Query("SELECT * FROM weapon_skins WHERE skinId = :skinId LIMIT 1")
    suspend fun getSkinById(skinId: String): WeaponSkinEntity?

    @Query("SELECT * FROM weapon_skins WHERE skinId IN (:skinIds)")
    suspend fun getSkinsByIds(skinIds: List<String>): List<WeaponSkinEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkin(skin: WeaponSkinEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkins(skins: List<WeaponSkinEntity>)

    @Update
    suspend fun updateSkin(skin: WeaponSkinEntity)

    @Query("DELETE FROM weapon_skins WHERE skinId IN (:skinIds)")
    suspend fun deleteSkinsByIds(skinIds: List<String>)

    // Auctions
    @Query("SELECT * FROM auction_listings WHERE status = 'ACTIVE' ORDER BY createdAt DESC")
    fun observeActiveAuctions(): Flow<List<AuctionListingEntity>>

    @Query("SELECT * FROM auction_listings WHERE status = 'ACTIVE' AND expiresAt <= :nowMs")
    suspend fun getExpiredActiveAuctions(nowMs: Long): List<AuctionListingEntity>

    @Query("SELECT * FROM auction_listings WHERE auctionId = :auctionId LIMIT 1")
    suspend fun getAuctionById(auctionId: String): AuctionListingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuction(auction: AuctionListingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuctions(auctions: List<AuctionListingEntity>)

    @Update
    suspend fun updateAuction(auction: AuctionListingEntity)

    // Direct Trades
    @Query("SELECT * FROM trade_offers WHERE senderAccountId = :accountId OR recipientAccountId = :accountId ORDER BY createdAt DESC")
    fun observeTradesForAccount(accountId: String): Flow<List<TradeOfferEntity>>

    @Query("SELECT * FROM trade_offers WHERE tradeId = :tradeId LIMIT 1")
    suspend fun getTradeById(tradeId: String): TradeOfferEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: TradeOfferEntity)

    @Update
    suspend fun updateTrade(trade: TradeOfferEntity)

    // Friends List
    @Query("SELECT * FROM friends WHERE ownerAccountId = :accountId ORDER BY isInLobbySquad DESC, addedAt DESC")
    fun observeFriends(accountId: String): Flow<List<FriendEntity>>

    @Query("SELECT * FROM friends WHERE ownerAccountId = :ownerId AND friendAccountId = :friendId LIMIT 1")
    suspend fun getFriend(ownerId: String, friendId: String): FriendEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriend(friend: FriendEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriends(friends: List<FriendEntity>)

    @Update
    suspend fun updateFriend(friend: FriendEntity)

    @Query("DELETE FROM friends WHERE ownerAccountId = :ownerId AND friendAccountId = :friendId")
    suspend fun deleteFriend(ownerId: String, friendId: String)

    // Lobby & Global Chat
    @Query("SELECT * FROM chat_messages WHERE channel = :channel ORDER BY createdAt ASC")
    fun observeChatMessages(channel: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessages(messages: List<ChatMessageEntity>)

    // Custom 3D Models (Model Forge)
    @Query("SELECT * FROM custom_models ORDER BY updatedAt DESC")
    fun observeCustomModels(): Flow<List<CustomModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomModel(model: CustomModelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomModels(models: List<CustomModelEntity>)

    @Query("DELETE FROM custom_models WHERE modelId = :modelId")
    suspend fun deleteCustomModel(modelId: String)
}

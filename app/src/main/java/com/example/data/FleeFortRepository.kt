package com.example.data

import androidx.room.withTransaction
import com.example.data.local.AuctionListingEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CustomModelEntity
import com.example.data.local.FleeFortDatabase
import com.example.data.local.FriendEntity
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.TradeOfferEntity
import com.example.data.local.WeaponSkinEntity
import com.example.engine3d.Bootstrap3DEngine
import com.example.engine3d.ModelBlueprintSerializer
import com.example.engine3d.ModelCategory
import com.example.engine3d.ModelPartSpec
import com.example.model.AuctionStatus
import com.example.model.CharacterOperator
import com.example.model.ChatChannel
import com.example.model.CrateTier
import com.example.model.EmoteType
import com.example.model.SkinCatalog
import com.example.model.SkinRarity
import com.example.model.SkinTemplate
import com.example.model.TradeStatus
import com.example.model.rankTitleForStats
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import kotlin.random.Random

class FleeFortRepository(
    private val db: FleeFortDatabase
) {
    private val dao = db.fleeFortDao()

    fun observeActiveAccount(): Flow<PlayerAccountEntity?> = dao.observeActiveAccount()

    fun observeAllAccounts(): Flow<List<PlayerAccountEntity>> = dao.observeAllAccounts()

    fun observeSkinsForAccount(accountId: String): Flow<List<WeaponSkinEntity>> =
        dao.observeSkinsByOwner(accountId)

    fun observeActiveAuctions(): Flow<List<AuctionListingEntity>> = dao.observeActiveAuctions()

    fun observeTradesForAccount(accountId: String): Flow<List<TradeOfferEntity>> =
        dao.observeTradesForAccount(accountId)

    fun observeFriends(accountId: String): Flow<List<FriendEntity>> =
        dao.observeFriends(accountId)

    fun observeChat(channel: ChatChannel): Flow<List<ChatMessageEntity>> =
        dao.observeChatMessages(channel.name)

    fun observeCustomModels(): Flow<List<CustomModelEntity>> =
        dao.observeCustomModels()

    suspend fun getAccountById(accountId: String): PlayerAccountEntity? =
        dao.getAccountById(accountId.trim().uppercase())

    suspend fun getTradableSkinsByOwner(accountId: String): List<WeaponSkinEntity> =
        dao.getTradableSkinsByOwner(accountId)

    suspend fun ensureSeeded() {
        db.withTransaction {
            if (dao.getActiveAccount() != null) return@withTransaction

            val now = System.currentTimeMillis()
            val primaryId = "FF-7429K"
            val starterRifleId = UUID.randomUUID().toString()

            val starterSkins = listOf(
                buildSkin(
                    skinId = starterRifleId,
                    ownerId = primaryId,
                    template = SkinCatalog.findTemplate("r_vandal_cobalt"),
                    wearFloat = 0.142,
                    acquiredVia = "STARTER",
                    now = now - 600_000
                ),
                buildSkin(
                    ownerId = primaryId,
                    template = SkinCatalog.findTemplate("c_vandal_slate"),
                    wearFloat = 0.285,
                    acquiredVia = "STARTER",
                    now = now - 500_000
                ),
                buildSkin(
                    ownerId = primaryId,
                    template = SkinCatalog.findTemplate("c_specter_steel"),
                    wearFloat = 0.310,
                    acquiredVia = "STARTER",
                    now = now - 400_000
                ),
                buildSkin(
                    ownerId = primaryId,
                    template = SkinCatalog.findTemplate("c_phantom_ash"),
                    wearFloat = 0.194,
                    acquiredVia = "STARTER",
                    now = now - 300_000
                ),
                buildSkin(
                    ownerId = primaryId,
                    template = SkinCatalog.findTemplate("e_specter_serpent"),
                    wearFloat = 0.088,
                    acquiredVia = "STARTER",
                    now = now - 200_000
                )
            )

            val primaryAccount = PlayerAccountEntity(
                accountId = primaryId,
                callsign = "Vanguard",
                bio = "Sector 04 pointman • Collecting Neon & Mythic Warp finishes.",
                operatorId = CharacterOperator.VANGUARD.name,
                credits = 1850L,
                warpShards = 3,
                equippedSkinId = starterRifleId,
                highScore = 1480,
                totalEliminations = 24,
                matchesPlayed = 3,
                isActive = true,
                isHumanProfile = true,
                createdAt = now - 600_000
            )

            val rivalAccounts = listOf(
                PlayerAccountEntity(
                    "FF-1048V", "Valkyrie", "Stealth SMG main • Always open for fair swaps.",
                    CharacterOperator.SPECTER_OPS.name, 6400L, 4, null, 4200, 148, 12, false, false, now - 900_000
                ),
                PlayerAccountEntity(
                    "FF-5920R", "Specter", "Long-range rail sniper specialist.",
                    CharacterOperator.AEGIS_HEAVY.name, 5100L, 2, null, 3850, 119, 9, false, false, now - 850_000
                ),
                PlayerAccountEntity(
                    "FF-8831X", "NovaForge", "High-tier auction collector & Warp smith.",
                    CharacterOperator.NOVA_STRIKER.name, 9200L, 6, null, 6100, 230, 19, false, false, now - 800_000
                )
            )

            val rivalSkins = mutableListOf<WeaponSkinEntity>()
            val seedAuctions = mutableListOf<AuctionListingEntity>()

            val auctionSpecs = listOf(
                Triple("FF-1048V", "Valkyrie", "e_vandal_plasma") to Pair(620L, 980L),
                Triple("FF-5920R", "Specter", "l_specter_dragon") to Pair(1400L, 2100L),
                Triple("FF-8831X", "NovaForge", "m_vandal_hypernova") to Pair(3200L, 4800L),
                Triple("FF-1048V", "Valkyrie", "r_phantom_vector") to Pair(240L, 420L),
                Triple("FF-8831X", "NovaForge", "l_phantom_rail") to Pair(1550L, 2400L)
            )

            auctionSpecs.forEachIndexed { index, (seller, prices) ->
                val template = SkinCatalog.findTemplate(seller.third)
                val wear = SkinCatalog.rollWearFloat(biasHighQuality = index % 2 == 0)
                val skin = buildSkin(
                    ownerId = seller.first,
                    template = template,
                    wearFloat = wear,
                    acquiredVia = "GACHA",
                    now = now - 150_000 + index * 1000,
                    isListed = true
                )
                rivalSkins += skin
                seedAuctions += AuctionListingEntity(
                    auctionId = UUID.randomUUID().toString(),
                    sellerAccountId = seller.first,
                    sellerCallsign = seller.second,
                    skinId = skin.skinId,
                    templateId = skin.templateId,
                    weaponType = skin.weaponType,
                    skinName = skin.skinName,
                    rarity = skin.rarity,
                    wearFloat = skin.wearFloat,
                    patternSeed = skin.patternSeed,
                    startingBid = prices.first,
                    currentBid = prices.first,
                    highestBidderAccountId = null,
                    highestBidderCallsign = null,
                    buyoutPrice = prices.second,
                    status = AuctionStatus.ACTIVE.name,
                    expiresAt = now + (2L + index * 3L) * 3_600_000L,
                    createdAt = now - 100_000
                )
            }

            val rivalTradableTemplates = listOf(
                "FF-1048V" to "r_breach_surge",
                "FF-1048V" to "e_breach_ion",
                "FF-5920R" to "e_phantom_eclipse",
                "FF-5920R" to "r_specter_frost",
                "FF-8831X" to "l_vandal_sovereign",
                "FF-8831X" to "l_breach_titan"
            )
            rivalTradableTemplates.forEachIndexed { idx, (ownerId, templateId) ->
                rivalSkins += buildSkin(
                    ownerId = ownerId,
                    template = SkinCatalog.findTemplate(templateId),
                    wearFloat = SkinCatalog.rollWearFloat(biasHighQuality = true),
                    acquiredVia = "GACHA",
                    now = now - 120_000 + idx * 1000
                )
            }

            val seedFriends = listOf(
                FriendEntity(
                    ownerAccountId = primaryId,
                    friendAccountId = "FF-1048V",
                    friendCallsign = "Valkyrie",
                    friendOperatorId = CharacterOperator.SPECTER_OPS.name,
                    statusText = "In Squad • Ready",
                    isInLobbySquad = true,
                    addedAt = now - 300_000
                ),
                FriendEntity(
                    ownerAccountId = primaryId,
                    friendAccountId = "FF-5920R",
                    friendCallsign = "Specter",
                    friendOperatorId = CharacterOperator.AEGIS_HEAVY.name,
                    statusText = "Online • Armory",
                    isInLobbySquad = false,
                    addedAt = now - 250_000
                ),
                FriendEntity(
                    ownerAccountId = primaryId,
                    friendAccountId = "FF-8831X",
                    friendCallsign = "NovaForge",
                    friendOperatorId = CharacterOperator.NOVA_STRIKER.name,
                    statusText = "Online • Auction House",
                    isInLobbySquad = false,
                    addedAt = now - 200_000
                )
            )

            val seedChat = listOf(
                ChatMessageEntity(
                    messageId = UUID.randomUUID().toString(),
                    channel = ChatChannel.LOBBY.name,
                    senderAccountId = "FF-1048V",
                    senderCallsign = "Valkyrie",
                    senderRank = "SOLAR MARSHAL",
                    text = "Squad comms online. Ready to breach Sector 04 whenever you deploy!",
                    emoteId = EmoteType.SALUTE.name,
                    createdAt = now - 180_000
                ),
                ChatMessageEntity(
                    messageId = UUID.randomUUID().toString(),
                    channel = ChatChannel.GLOBAL.name,
                    senderAccountId = "FF-8831X",
                    senderCallsign = "NovaForge",
                    senderRank = "APEX MYTHIC",
                    text = "Just listed a Hypernova Warp Vandal on the Auction House!",
                    emoteId = EmoteType.HOLO_CROWN.name,
                    createdAt = now - 240_000
                ),
                ChatMessageEntity(
                    messageId = UUID.randomUUID().toString(),
                    channel = ChatChannel.GLOBAL.name,
                    senderAccountId = "FF-5920R",
                    senderCallsign = "Specter",
                    senderRank = "VANGUARD ELITE",
                    text = "Looking to trade Void Eclipse Rail for Rifle skins — send offers to FF-5920R.",
                    emoteId = null,
                    createdAt = now - 120_000
                )
            )

            val starterWeaponParts = Bootstrap3DEngine.createStarterBlueprint(ModelCategory.WEAPON)
            val starterMechParts = Bootstrap3DEngine.createStarterBlueprint(ModelCategory.CHARACTER)
            val starterJetParts = Bootstrap3DEngine.createStarterBlueprint(ModelCategory.VEHICLE)
            val seedCustomModels = listOf(
                CustomModelEntity(
                    modelId = "model_seed_rail_01",
                    ownerAccountId = primaryId,
                    name = "Pulse Rail MK-1",
                    category = ModelCategory.WEAPON.name,
                    partsSerialized = ModelBlueprintSerializer.serialize(starterWeaponParts),
                    partCount = starterWeaponParts.size,
                    updatedAt = now - 300_000
                ),
                CustomModelEntity(
                    modelId = "model_seed_exo_02",
                    ownerAccountId = primaryId,
                    name = "Exo Sentinel Armor",
                    category = ModelCategory.CHARACTER.name,
                    partsSerialized = ModelBlueprintSerializer.serialize(starterMechParts),
                    partCount = starterMechParts.size,
                    updatedAt = now - 200_000
                ),
                CustomModelEntity(
                    modelId = "model_seed_interceptor_03",
                    ownerAccountId = primaryId,
                    name = "Valkyrie Interceptor",
                    category = ModelCategory.VEHICLE.name,
                    partsSerialized = ModelBlueprintSerializer.serialize(starterJetParts),
                    partCount = starterJetParts.size,
                    updatedAt = now - 100_000
                )
            )

            dao.insertAccounts(listOf(primaryAccount) + rivalAccounts)
            dao.insertSkins(starterSkins + rivalSkins)
            dao.insertAuctions(seedAuctions)
            dao.insertFriends(seedFriends)
            dao.insertChatMessages(seedChat)
            dao.insertCustomModels(seedCustomModels)
        }
    }

    suspend fun saveCustomModel(
        modelId: String?,
        name: String,
        category: ModelCategory,
        parts: List<ModelPartSpec>
    ): Result<CustomModelEntity> = runCatching {
        val cleanName = name.trim().take(28)
        require(cleanName.length >= 2) { "Model name must be at least 2 characters." }
        require(parts.isNotEmpty()) { "Add at least 1 3D part before saving." }
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            val entity = CustomModelEntity(
                modelId = modelId ?: UUID.randomUUID().toString(),
                ownerAccountId = active.accountId,
                name = cleanName,
                category = category.name,
                partsSerialized = ModelBlueprintSerializer.serialize(parts),
                partCount = parts.size,
                updatedAt = System.currentTimeMillis()
            )
            dao.insertCustomModel(entity)
            entity
        }
    }

    suspend fun deleteCustomModel(modelId: String): Result<Unit> = runCatching {
        dao.deleteCustomModel(modelId)
    }

    suspend fun updateProfile(callsign: String, bio: String, operator: CharacterOperator): Result<Unit> = runCatching {
        val cleanCallsign = callsign.trim().take(18)
        require(cleanCallsign.length >= 2) { "Callsign must be at least 2 characters." }
        val cleanBio = bio.trim().take(120)
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            dao.updateAccount(
                active.copy(
                    callsign = cleanCallsign,
                    bio = cleanBio,
                    operatorId = operator.name
                )
            )
        }
    }

    suspend fun selectOperator(operator: CharacterOperator): Result<Unit> = runCatching {
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            dao.updateAccount(active.copy(operatorId = operator.name))
        }
    }

    suspend fun addFriendByAccountId(targetIdInput: String): Result<FriendEntity> = runCatching {
        val targetId = targetIdInput.trim().uppercase()
        require(targetId.isNotBlank()) { "Enter an Account ID (e.g. FF-8831X)." }
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            require(targetId != active.accountId) { "Cannot add yourself as a friend." }
            val existing = dao.getFriend(active.accountId, targetId)
            if (existing != null) return@withTransaction existing

            val targetAcc = dao.getAccountById(targetId)
                ?: error("Account ID $targetId not found.")
            val friend = FriendEntity(
                ownerAccountId = active.accountId,
                friendAccountId = targetAcc.accountId,
                friendCallsign = targetAcc.callsign,
                friendOperatorId = targetAcc.operatorId,
                statusText = if (targetAcc.isHumanProfile) "Local Operator • Online" else "Online • Active",
                isInLobbySquad = false,
                addedAt = System.currentTimeMillis()
            )
            dao.insertFriend(friend)
            friend
        }
    }

    suspend fun toggleSquadMember(friendAccountId: String): Result<Boolean> = runCatching {
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            val friend = dao.getFriend(active.accountId, friendAccountId) ?: error("Friend not found.")
            val nextInSquad = !friend.isInLobbySquad
            dao.updateFriend(
                friend.copy(
                    isInLobbySquad = nextInSquad,
                    statusText = if (nextInSquad) "In Squad • Ready" else "Online • Available"
                )
            )
            nextInSquad
        }
    }

    suspend fun removeFriend(friendAccountId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            dao.deleteFriend(active.accountId, friendAccountId)
        }
    }

    suspend fun sendChatMessage(
        channel: ChatChannel,
        text: String,
        emote: EmoteType? = null
    ): Result<Unit> = runCatching {
        val cleanText = text.trim().take(180)
        require(cleanText.isNotEmpty() || emote != null) { "Message cannot be empty." }
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            val rank = rankTitleForStats(active.highScore, active.totalEliminations).first
            val finalBody = cleanText.ifEmpty { emote?.chatPhrase ?: "" }
            val now = System.currentTimeMillis()
            dao.insertChatMessage(
                ChatMessageEntity(
                    messageId = UUID.randomUUID().toString(),
                    channel = channel.name,
                    senderAccountId = active.accountId,
                    senderCallsign = active.callsign,
                    senderRank = rank,
                    text = finalBody,
                    emoteId = emote?.name,
                    createdAt = now
                )
            )
        }
    }

    suspend fun createHumanAccount(callsignInput: String): Result<PlayerAccountEntity> = runCatching {
        val cleanCallsign = callsignInput.trim().take(18)
        require(cleanCallsign.length >= 2) { "Callsign must be at least 2 characters." }

        db.withTransaction {
            val newId = generateUniqueAccountId()
            val now = System.currentTimeMillis()
            val starterSkinId = UUID.randomUUID().toString()
            val starter = buildSkin(
                skinId = starterSkinId,
                ownerId = newId,
                template = SkinCatalog.findTemplate("c_vandal_slate"),
                wearFloat = SkinCatalog.rollWearFloat(),
                acquiredVia = "STARTER",
                now = now
            )
            val secondary = buildSkin(
                ownerId = newId,
                template = SkinCatalog.findTemplate("r_specter_frost"),
                wearFloat = SkinCatalog.rollWearFloat(biasHighQuality = true),
                acquiredVia = "STARTER",
                now = now + 1
            )
            val account = PlayerAccountEntity(
                accountId = newId,
                callsign = cleanCallsign,
                bio = "New Flee Fort operator ready for deployment.",
                operatorId = CharacterOperator.entries.random().name,
                credits = 1200L,
                warpShards = 1,
                equippedSkinId = starterSkinId,
                highScore = 0,
                totalEliminations = 0,
                matchesPlayed = 0,
                isActive = true,
                isHumanProfile = true,
                createdAt = now
            )
            dao.insertAccount(account)
            dao.insertSkins(listOf(starter, secondary))
            dao.insertFriend(
                FriendEntity(
                    ownerAccountId = newId,
                    friendAccountId = "FF-1048V",
                    friendCallsign = "Valkyrie",
                    friendOperatorId = CharacterOperator.SPECTER_OPS.name,
                    statusText = "In Squad • Ready",
                    isInLobbySquad = true,
                    addedAt = now
                )
            )
            dao.setActiveAccountFlag(newId)
            account
        }
    }

    suspend fun switchActiveAccount(accountId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val target = dao.getAccountById(accountId) ?: error("Account $accountId not found.")
            require(target.isHumanProfile) { "Cannot sign into rival NPC accounts." }
            dao.setActiveAccountFlag(target.accountId)
        }
    }

    suspend fun equipSkin(skinId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val account = dao.getActiveAccount() ?: error("No active account.")
            val skin = dao.getSkinById(skinId) ?: error("Skin not found.")
            require(skin.ownerAccountId == account.accountId) { "You do not own this skin." }
            require(!skin.isListedInAuction && skin.lockedInTradeId == null) {
                "Unlock skin from auction or trade before equipping."
            }
            dao.updateAccount(account.copy(equippedSkinId = skin.skinId))
        }
    }

    suspend fun openCrate(crateTier: CrateTier, count: Int): Result<List<WeaponSkinEntity>> = runCatching {
        require(count == 1 || count == 5) { "Invalid crate pull count." }
        db.withTransaction {
            val account = dao.getActiveAccount() ?: error("No active account.")
            val totalCost = crateTier.costCredits * count
            require(account.credits >= totalCost) {
                "Need $totalCost Credits (you have ${account.credits}). Play Arena to earn more!"
            }

            val now = System.currentTimeMillis()
            val pulled = List(count) { idx ->
                val template = SkinCatalog.rollGachaTemplate(crateTier)
                buildSkin(
                    ownerId = account.accountId,
                    template = template,
                    wearFloat = SkinCatalog.rollWearFloat(biasHighQuality = crateTier.isHyper),
                    acquiredVia = "GACHA",
                    now = now + idx
                )
            }

            dao.insertSkins(pulled)
            dao.updateAccount(
                account.copy(
                    credits = account.credits - totalCost,
                    warpShards = account.warpShards + count
                )
            )
            pulled
        }
    }

    suspend fun warpSkins(skinIds: List<String>): Result<WeaponSkinEntity> = runCatching {
        require(skinIds.distinct().size == 3) { "Select exactly 3 distinct skins to warp." }
        db.withTransaction {
            val account = dao.getActiveAccount() ?: error("No active account.")
            val skins = dao.getSkinsByIds(skinIds)
            require(skins.size == 3) { "One or more selected skins could not be found." }
            require(skins.all { it.ownerAccountId == account.accountId }) { "All skins must belong to your account." }
            require(skins.none { it.skinId == account.equippedSkinId }) { "Unequip a skin before using it in Warp Fusion." }
            require(skins.none { it.isListedInAuction || it.lockedInTradeId != null }) {
                "Skins locked in auctions or trades cannot be warped."
            }

            val rarities = skins.map { SkinRarity.fromSafe(it.rarity) }.distinct()
            require(rarities.size == 1) { "All 3 skins must be the same rarity tier." }
            val nextTier = rarities.first().nextWarpTier()
                ?: error("Mythic Warp skins are already at maximum tier.")

            val targetTemplate = SkinCatalog.rollTemplateForRarity(nextTier)
            val forged = buildSkin(
                ownerId = account.accountId,
                template = targetTemplate,
                wearFloat = SkinCatalog.rollWearFloat(biasHighQuality = true),
                acquiredVia = "WARP",
                now = System.currentTimeMillis()
            )

            dao.deleteSkinsByIds(skinIds)
            dao.insertSkin(forged)
            forged
        }
    }

    suspend fun listSkinForAuction(
        skinId: String,
        startingBid: Long,
        buyoutPrice: Long,
        durationHours: Int
    ): Result<AuctionListingEntity> = runCatching {
        require(startingBid >= 50L) { "Starting bid must be at least 50 CR." }
        require(buyoutPrice >= startingBid) { "Buyout price must be >= starting bid." }

        db.withTransaction {
            val account = dao.getActiveAccount() ?: error("No active account.")
            val skin = dao.getSkinById(skinId) ?: error("Skin not found.")
            require(skin.ownerAccountId == account.accountId) { "You do not own this skin." }
            require(skin.skinId != account.equippedSkinId) { "Equip another skin before listing this one." }
            require(!skin.isListedInAuction && skin.lockedInTradeId == null) { "Skin is already locked." }

            val now = System.currentTimeMillis()
            val listing = AuctionListingEntity(
                auctionId = UUID.randomUUID().toString(),
                sellerAccountId = account.accountId,
                sellerCallsign = account.callsign,
                skinId = skin.skinId,
                templateId = skin.templateId,
                weaponType = skin.weaponType,
                skinName = skin.skinName,
                rarity = skin.rarity,
                wearFloat = skin.wearFloat,
                patternSeed = skin.patternSeed,
                startingBid = startingBid,
                currentBid = startingBid,
                highestBidderAccountId = null,
                highestBidderCallsign = null,
                buyoutPrice = buyoutPrice,
                status = AuctionStatus.ACTIVE.name,
                expiresAt = now + durationHours * 3_600_000L,
                createdAt = now
            )
            dao.updateSkin(skin.copy(isListedInAuction = true))
            dao.insertAuction(listing)
            listing
        }
    }

    suspend fun placeBid(auctionId: String, bidAmount: Long): Result<Unit> = runCatching {
        db.withTransaction {
            val bidder = dao.getActiveAccount() ?: error("No active account.")
            val auction = dao.getAuctionById(auctionId) ?: error("Auction not found.")
            require(auction.status == AuctionStatus.ACTIVE.name) { "Auction is no longer active." }
            require(auction.sellerAccountId != bidder.accountId) { "Cannot bid on your own listing." }
            require(auction.highestBidderAccountId != bidder.accountId) { "You already hold the highest bid." }

            val minRequired = if (auction.highestBidderAccountId == null) auction.startingBid else auction.currentBid + 25L
            require(bidAmount >= minRequired) { "Minimum bid is $minRequired CR." }
            require(bidAmount < auction.buyoutPrice) { "Bid meets buyout price — use Instant Buyout instead." }
            require(bidder.credits >= bidAmount) { "Insufficient Credits ($bidAmount CR required)." }

            auction.highestBidderAccountId?.let { prevBidderId ->
                dao.getAccountById(prevBidderId)?.let { prev ->
                    dao.updateAccount(prev.copy(credits = prev.credits + auction.currentBid))
                }
            }

            dao.updateAccount(bidder.copy(credits = bidder.credits - bidAmount))
            dao.updateAuction(
                auction.copy(
                    currentBid = bidAmount,
                    highestBidderAccountId = bidder.accountId,
                    highestBidderCallsign = bidder.callsign
                )
            )
        }
    }

    suspend fun buyoutAuction(auctionId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val buyer = dao.getActiveAccount() ?: error("No active account.")
            val auction = dao.getAuctionById(auctionId) ?: error("Auction not found.")
            require(auction.status == AuctionStatus.ACTIVE.name) { "Auction already closed." }
            require(auction.sellerAccountId != buyer.accountId) { "Cannot buy out your own listing." }

            val alreadyEscrowed = if (auction.highestBidderAccountId == buyer.accountId) auction.currentBid else 0L
            val netCost = auction.buyoutPrice - alreadyEscrowed
            require(buyer.credits >= netCost) { "Need $netCost more Credits for buyout." }

            if (auction.highestBidderAccountId != null && auction.highestBidderAccountId != buyer.accountId) {
                dao.getAccountById(auction.highestBidderAccountId)?.let { prev ->
                    dao.updateAccount(prev.copy(credits = prev.credits + auction.currentBid))
                }
            }

            dao.updateAccount(buyer.copy(credits = buyer.credits - netCost))
            dao.getAccountById(auction.sellerAccountId)?.let { seller ->
                dao.updateAccount(seller.copy(credits = seller.credits + auction.buyoutPrice))
            }

            val skin = dao.getSkinById(auction.skinId) ?: error("Skin missing.")
            dao.updateSkin(
                skin.copy(
                    ownerAccountId = buyer.accountId,
                    isListedInAuction = false,
                    acquiredVia = "AUCTION",
                    acquiredAt = System.currentTimeMillis()
                )
            )
            dao.updateAuction(
                auction.copy(
                    currentBid = auction.buyoutPrice,
                    highestBidderAccountId = buyer.accountId,
                    highestBidderCallsign = buyer.callsign,
                    status = AuctionStatus.SOLD.name
                )
            )
        }
    }

    suspend fun cancelAuction(auctionId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val account = dao.getActiveAccount() ?: error("No active account.")
            val auction = dao.getAuctionById(auctionId) ?: error("Auction not found.")
            require(auction.sellerAccountId == account.accountId) { "Only the seller can cancel." }
            require(auction.status == AuctionStatus.ACTIVE.name) { "Auction already closed." }
            require(auction.highestBidderAccountId == null) { "Cannot cancel once a player has placed a bid." }

            dao.getSkinById(auction.skinId)?.let { skin ->
                dao.updateSkin(skin.copy(isListedInAuction = false))
            }
            dao.updateAuction(auction.copy(status = AuctionStatus.CANCELLED.name))
        }
    }

    suspend fun settleExpiredAuctions() {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val expired = dao.getExpiredActiveAuctions(now)
            for (auction in expired) {
                val skin = dao.getSkinById(auction.skinId)
                val winnerId = auction.highestBidderAccountId
                if (winnerId != null && skin != null) {
                    dao.getAccountById(auction.sellerAccountId)?.let { seller ->
                        dao.updateAccount(seller.copy(credits = seller.credits + auction.currentBid))
                    }
                    dao.updateSkin(
                        skin.copy(
                            ownerAccountId = winnerId,
                            isListedInAuction = false,
                            acquiredVia = "AUCTION",
                            acquiredAt = now
                        )
                    )
                    dao.updateAuction(auction.copy(status = AuctionStatus.SOLD.name))
                } else {
                    if (skin != null) {
                        dao.updateSkin(skin.copy(isListedInAuction = false))
                    }
                    dao.updateAuction(auction.copy(status = AuctionStatus.CANCELLED.name))
                }
            }
        }
    }

    suspend fun refreshRivalMarket(): Result<String> = runCatching {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val rivals = dao.getRivalAccounts()
            if (rivals.isEmpty()) return@withTransaction "No rival operators available."

            val rival = rivals.random()
            val rarities = listOf(SkinRarity.RARE, SkinRarity.EPIC, SkinRarity.LEGENDARY, SkinRarity.MYTHIC)
            val chosenRarity = rarities.random()
            val template = SkinCatalog.rollTemplateForRarity(chosenRarity)
            val wear = SkinCatalog.rollWearFloat(biasHighQuality = true)
            val est = SkinCatalog.estimateSkinValue(chosenRarity, wear)

            val newSkin = buildSkin(
                ownerId = rival.accountId,
                template = template,
                wearFloat = wear,
                acquiredVia = "GACHA",
                now = now,
                isListed = true
            )
            val startBid = (est * 0.72).toLong().coerceAtLeast(100L)
            val buyout = (est * 1.18).toLong().coerceAtLeast(startBid + 150L)

            val listing = AuctionListingEntity(
                auctionId = UUID.randomUUID().toString(),
                sellerAccountId = rival.accountId,
                sellerCallsign = rival.callsign,
                skinId = newSkin.skinId,
                templateId = newSkin.templateId,
                weaponType = newSkin.weaponType,
                skinName = newSkin.skinName,
                rarity = newSkin.rarity,
                wearFloat = newSkin.wearFloat,
                patternSeed = newSkin.patternSeed,
                startingBid = startBid,
                currentBid = startBid,
                highestBidderAccountId = null,
                highestBidderCallsign = null,
                buyoutPrice = buyout,
                status = AuctionStatus.ACTIVE.name,
                expiresAt = now + 4 * 3_600_000L,
                createdAt = now
            )
            dao.insertSkin(newSkin)
            dao.insertAuction(listing)
            "${rival.callsign} (${rival.accountId}) listed ${template.skinName}!"
        }
    }

    suspend fun sendTradeOffer(
        recipientAccountId: String,
        offeredSkinId: String,
        requestedSkinId: String,
        creditSweetener: Long
    ): Result<TradeOfferEntity> = runCatching {
        require(creditSweetener >= 0L) { "Credit offer cannot be negative." }
        db.withTransaction {
            val sender = dao.getActiveAccount() ?: error("No active account.")
            val cleanRecipientId = recipientAccountId.trim().uppercase()
            require(cleanRecipientId != sender.accountId) { "Cannot trade with yourself." }

            val recipient = dao.getAccountById(cleanRecipientId)
                ?: error("Account ID $cleanRecipientId not found.")
            val offeredSkin = dao.getSkinById(offeredSkinId) ?: error("Offered skin not found.")
            val requestedSkin = dao.getSkinById(requestedSkinId) ?: error("Requested skin not found.")

            require(offeredSkin.ownerAccountId == sender.accountId) { "You do not own the offered skin." }
            require(offeredSkin.skinId != sender.equippedSkinId) { "Unequip your skin before offering it in a trade." }
            require(!offeredSkin.isListedInAuction && offeredSkin.lockedInTradeId == null) {
                "Offered skin is already locked."
            }
            require(requestedSkin.ownerAccountId == recipient.accountId) {
                "Requested skin is no longer owned by $cleanRecipientId."
            }
            require(!requestedSkin.isListedInAuction && requestedSkin.lockedInTradeId == null) {
                "Requested skin is currently locked."
            }
            require(sender.credits >= creditSweetener) { "Insufficient Credits for sweetener." }

            val tradeId = UUID.randomUUID().toString()
            val offer = TradeOfferEntity(
                tradeId = tradeId,
                senderAccountId = sender.accountId,
                senderCallsign = sender.callsign,
                recipientAccountId = recipient.accountId,
                recipientCallsign = recipient.callsign,
                offeredSkinId = offeredSkin.skinId,
                offeredTemplateId = offeredSkin.templateId,
                offeredSkinName = offeredSkin.skinName,
                offeredRarity = offeredSkin.rarity,
                offeredWearFloat = offeredSkin.wearFloat,
                requestedSkinId = requestedSkin.skinId,
                requestedTemplateId = requestedSkin.templateId,
                requestedSkinName = requestedSkin.skinName,
                requestedRarity = requestedSkin.rarity,
                requestedWearFloat = requestedSkin.wearFloat,
                creditSweetener = creditSweetener,
                status = TradeStatus.PENDING.name,
                createdAt = System.currentTimeMillis()
            )

            if (creditSweetener > 0L) {
                dao.updateAccount(sender.copy(credits = sender.credits - creditSweetener))
            }
            dao.updateSkin(offeredSkin.copy(lockedInTradeId = tradeId))

            if (!recipient.isHumanProfile) {
                val offeredVal = SkinCatalog.estimateSkinValue(
                    SkinRarity.fromSafe(offeredSkin.rarity),
                    offeredSkin.wearFloat
                ) + creditSweetener
                val requestedVal = SkinCatalog.estimateSkinValue(
                    SkinRarity.fromSafe(requestedSkin.rarity),
                    requestedSkin.wearFloat
                )
                if (offeredVal >= (requestedVal * 0.85).toLong()) {
                    val accepted = offer.copy(status = TradeStatus.ACCEPTED.name)
                    dao.insertTrade(accepted)
                    executeTradeSwap(accepted)
                    return@withTransaction accepted
                } else {
                    val declined = offer.copy(status = TradeStatus.DECLINED.name)
                    if (creditSweetener > 0L) {
                        val refreshedSender = dao.getAccountById(sender.accountId) ?: sender
                        dao.updateAccount(refreshedSender.copy(credits = refreshedSender.credits + creditSweetener))
                    }
                    dao.updateSkin(offeredSkin.copy(lockedInTradeId = null))
                    dao.insertTrade(declined)
                    return@withTransaction declined
                }
            }

            dao.insertTrade(offer)
            offer
        }
    }

    suspend fun acceptTradeOffer(tradeId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            val trade = dao.getTradeById(tradeId) ?: error("Trade not found.")
            require(trade.recipientAccountId == active.accountId) { "Only recipient can accept." }
            require(trade.status == TradeStatus.PENDING.name) { "Trade is no longer pending." }

            executeTradeSwap(trade)
            dao.updateTrade(trade.copy(status = TradeStatus.ACCEPTED.name))
        }
    }

    suspend fun declineOrCancelTrade(tradeId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val active = dao.getActiveAccount() ?: error("No active account.")
            val trade = dao.getTradeById(tradeId) ?: error("Trade not found.")
            require(trade.status == TradeStatus.PENDING.name) { "Trade already finalized." }
            require(trade.senderAccountId == active.accountId || trade.recipientAccountId == active.accountId) {
                "Not a participant in this trade."
            }

            val nextStatus = if (trade.senderAccountId == active.accountId) {
                TradeStatus.CANCELLED.name
            } else {
                TradeStatus.DECLINED.name
            }

            if (trade.creditSweetener > 0L) {
                dao.getAccountById(trade.senderAccountId)?.let { sender ->
                    dao.updateAccount(sender.copy(credits = sender.credits + trade.creditSweetener))
                }
            }
            dao.getSkinById(trade.offeredSkinId)?.let { offered ->
                dao.updateSkin(offered.copy(lockedInTradeId = null))
            }
            dao.updateTrade(trade.copy(status = nextStatus))
        }
    }

    private suspend fun executeTradeSwap(trade: TradeOfferEntity) {
        val offeredSkin = dao.getSkinById(trade.offeredSkinId) ?: error("Offered skin missing.")
        val requestedSkin = dao.getSkinById(trade.requestedSkinId) ?: error("Requested skin missing.")
        require(!requestedSkin.isListedInAuction && requestedSkin.lockedInTradeId == null) {
            "Requested skin is locked in another deal."
        }
        val now = System.currentTimeMillis()

        dao.getAccountById(trade.recipientAccountId)?.let { recipient ->
            val updatedRecipient = recipient.copy(
                credits = recipient.credits + trade.creditSweetener,
                equippedSkinId = if (recipient.equippedSkinId == requestedSkin.skinId) null else recipient.equippedSkinId
            )
            dao.updateAccount(updatedRecipient)
        }

        dao.updateSkin(
            offeredSkin.copy(
                ownerAccountId = trade.recipientAccountId,
                lockedInTradeId = null,
                acquiredVia = "TRADE",
                acquiredAt = now
            )
        )
        dao.updateSkin(
            requestedSkin.copy(
                ownerAccountId = trade.senderAccountId,
                lockedInTradeId = null,
                acquiredVia = "TRADE",
                acquiredAt = now
            )
        )
    }

    suspend fun recordArenaMatch(
        score: Int,
        eliminations: Int,
        creditsEarned: Long,
        warpShardsEarned: Int
    ): Result<Unit> = runCatching {
        db.withTransaction {
            val account = dao.getActiveAccount() ?: error("No active account.")
            dao.updateAccount(
                account.copy(
                    credits = account.credits + creditsEarned,
                    warpShards = account.warpShards + warpShardsEarned,
                    highScore = maxOf(account.highScore, score),
                    totalEliminations = account.totalEliminations + eliminations,
                    matchesPlayed = account.matchesPlayed + 1
                )
            )
        }
    }

    private suspend fun generateUniqueAccountId(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(15) {
            val suffix = (1..5).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
            val candidate = "FF-$suffix"
            if (dao.getAccountById(candidate) == null) return candidate
        }
        return "FF-${System.currentTimeMillis().toString().takeLast(5)}"
    }

    private fun buildSkin(
        skinId: String = UUID.randomUUID().toString(),
        ownerId: String,
        template: SkinTemplate,
        wearFloat: Double,
        acquiredVia: String,
        now: Long,
        isListed: Boolean = false
    ): WeaponSkinEntity = WeaponSkinEntity(
        skinId = skinId,
        ownerAccountId = ownerId,
        templateId = template.templateId,
        weaponType = template.weaponType.name,
        skinName = template.skinName,
        rarity = template.rarity.name,
        wearFloat = wearFloat,
        patternSeed = Random.nextInt(100, 999),
        isListedInAuction = isListed,
        lockedInTradeId = null,
        acquiredVia = acquiredVia,
        acquiredAt = now
    )
}

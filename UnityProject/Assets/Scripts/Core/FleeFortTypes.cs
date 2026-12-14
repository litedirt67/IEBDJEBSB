using System;
using System.Collections.Generic;
using UnityEngine;

namespace FleeFort.Core
{
    public enum WeaponType
    {
        VandalRifle,
        SpecterSmg,
        PhantomSniper,
        BreachShotgun
    }

    public enum SkinRarity
    {
        Common = 0,
        Rare = 1,
        Epic = 2,
        Legendary = 3,
        Mythic = 4
    }

    public enum CharacterOperatorType
    {
        Vanguard,
        SpecterOps,
        AegisHeavy,
        NovaStriker
    }

    public enum EmoteType
    {
        Salute,
        WeaponFlex,
        NeonVictory,
        HoloGG,
        ApexCrown,
        FortGuard
    }

    public enum ChatChannel
    {
        Lobby,
        Global
    }

    public enum ModelPrimitiveShape
    {
        Cube,
        Cylinder,
        Sphere,
        Capsule
    }

    public enum ModelCategory
    {
        Weapon,
        Character,
        Vehicle,
        FortProp,
        Custom
    }

    [Serializable]
    public class SkinTemplate
    {
        public string templateId;
        public string skinName;
        public WeaponType weaponType;
        public SkinRarity rarity;
        public Color primaryColor;
        public Color accentColor;
        public Color trimColor;
    }

    [Serializable]
    public class WeaponSkinItem
    {
        public string skinId;
        public string ownerAccountId;
        public string templateId;
        public WeaponType weaponType;
        public string skinName;
        public SkinRarity rarity;
        public float wearFloat;
        public int patternSeed;
        public bool isListedInAuction;
        public string lockedInTradeId;
    }

    [Serializable]
    public class PlayerAccountData
    {
        public string accountId;
        public string callsign;
        public string bio;
        public CharacterOperatorType operatorType;
        public long credits;
        public int warpShards;
        public string equippedSkinId;
        public int highScore;
        public int totalEliminations;
        public int matchesPlayed;
    }

    [Serializable]
    public class AuctionListingData
    {
        public string auctionId;
        public string sellerAccountId;
        public string sellerCallsign;
        public WeaponSkinItem skin;
        public long startingBid;
        public long currentBid;
        public string highestBidderAccountId;
        public long buyoutPrice;
        public long expiresAtUnixMs;
        public bool isActive;
    }

    [Serializable]
    public class TradeOfferData
    {
        public string tradeId;
        public string senderAccountId;
        public string recipientAccountId;
        public string offeredSkinId;
        public string requestedSkinId;
        public long creditSweetener;
        public string status; // PENDING, ACCEPTED, DECLINED
    }

    [Serializable]
    public class FriendEntryData
    {
        public string friendAccountId;
        public string friendCallsign;
        public CharacterOperatorType operatorType;
        public bool isInSquad;
        public string statusText;
    }

    [Serializable]
    public class ChatMessageData
    {
        public string messageId;
        public ChatChannel channel;
        public string senderAccountId;
        public string senderCallsign;
        public string text;
        public string emoteLabel;
    }

    [Serializable]
    public class ModelPartSpec
    {
        public string partId;
        public string partName;
        public ModelPrimitiveShape shape;
        public Vector3 localPosition;
        public Vector3 localScale = Vector3.one * 0.4f;
        public Vector3 localRotationEuler;
        public Color color = Color.cyan;
        public bool emissive;
    }

    [Serializable]
    public class CustomModelBlueprint
    {
        public string modelId;
        public string modelName;
        public ModelCategory category;
        public List<ModelPartSpec> parts = new List<ModelPartSpec>();
    }

    [Serializable]
    public class FleeFortSaveBlob
    {
        public PlayerAccountData activeAccount = new PlayerAccountData();
        public List<WeaponSkinItem> inventory = new List<WeaponSkinItem>();
        public List<AuctionListingData> auctions = new List<AuctionListingData>();
        public List<TradeOfferData> trades = new List<TradeOfferData>();
        public List<FriendEntryData> friends = new List<FriendEntryData>();
        public List<ChatMessageData> chatMessages = new List<ChatMessageData>();
        public List<CustomModelBlueprint> customModels = new List<CustomModelBlueprint>();
    }
}

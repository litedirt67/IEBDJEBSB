using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using UnityEngine;

namespace FleeFort.Core
{
    public class FleeFortEconomyManager : MonoBehaviour
    {
        public static FleeFortEconomyManager Instance { get; private set; }

        public FleeFortSaveBlob State { get; private set; }
        public event Action OnStateChanged;

        private string SavePath => Path.Combine(Application.persistentDataPath, "flee_fort_unity_save.json");

        public static readonly SkinTemplate[] Catalog = new[]
        {
            new SkinTemplate { templateId = "c_vandal_slate", skinName = "Slate Issue", weaponType = WeaponType.VandalRifle, rarity = SkinRarity.Common, primaryColor = new Color(0.16f, 0.19f, 0.26f), accentColor = new Color(0.56f, 0.60f, 0.69f), trimColor = new Color(0.08f, 0.11f, 0.16f) },
            new SkinTemplate { templateId = "r_vandal_cobalt", skinName = "Cobalt Pulse", weaponType = WeaponType.VandalRifle, rarity = SkinRarity.Rare, primaryColor = new Color(0.08f, 0.16f, 0.29f), accentColor = new Color(0.23f, 0.51f, 0.96f), trimColor = new Color(0.0f, 0.90f, 1.0f) },
            new SkinTemplate { templateId = "e_specter_serpent", skinName = "Neon Serpent", weaponType = WeaponType.SpecterSmg, rarity = SkinRarity.Epic, primaryColor = new Color(0.14f, 0.07f, 0.24f), accentColor = new Color(0.75f, 0.52f, 0.99f), trimColor = new Color(0.20f, 0.83f, 0.60f) },
            new SkinTemplate { templateId = "l_phantom_rail", skinName = "Helios Lance", weaponType = WeaponType.PhantomSniper, rarity = SkinRarity.Legendary, primaryColor = new Color(0.18f, 0.12f, 0.04f), accentColor = new Color(0.98f, 0.75f, 0.14f), trimColor = new Color(0.0f, 0.90f, 1.0f) },
            new SkinTemplate { templateId = "m_vandal_hypernova", skinName = "Hypernova Warp", weaponType = WeaponType.VandalRifle, rarity = SkinRarity.Mythic, primaryColor = new Color(0.22f, 0.04f, 0.14f), accentColor = new Color(1.0f, 0.16f, 0.43f), trimColor = new Color(0.0f, 0.90f, 1.0f) }
        };

        private void Awake()
        {
            if (Instance != null && Instance != this)
            {
                Destroy(gameObject);
                return;
            }
            Instance = this;
            DontDestroyOnLoad(gameObject);
            LoadOrSeed();
        }

        public SkinTemplate FindTemplate(string templateId) =>
            Catalog.FirstOrDefault(t => t.templateId == templateId) ?? Catalog[0];

        public WeaponSkinItem GetEquippedSkin() =>
            State.inventory.FirstOrDefault(s => s.skinId == State.activeAccount.equippedSkinId)
            ?? State.inventory.FirstOrDefault();

        public void LoadOrSeed()
        {
            if (File.Exists(SavePath))
            {
                try
                {
                    var json = File.ReadAllText(SavePath);
                    State = JsonUtility.FromJson<FleeFortSaveBlob>(json);
                    if (State != null && !string.IsNullOrEmpty(State.activeAccount.accountId))
                    {
                        OnStateChanged?.Invoke();
                        return;
                    }
                }
                catch (Exception ex)
                {
                    Debug.LogWarning($"Failed to parse save: {ex.Message}");
                }
            }

            State = new FleeFortSaveBlob();
            string myId = GenerateAccountId();
            var starterSkin = CreateSkinInstance(myId, Catalog[1], 0.142f);
            var secondSkin = CreateSkinInstance(myId, Catalog[0], 0.285f);
            var thirdSkin = CreateSkinInstance(myId, Catalog[2], 0.095f);

            State.activeAccount = new PlayerAccountData
            {
                accountId = myId,
                callsign = "Vanguard",
                bio = "Flee Fort Operator • Unity IL2CPP Build",
                operatorType = CharacterOperatorType.Vanguard,
                credits = 2000,
                warpShards = 3,
                equippedSkinId = starterSkin.skinId,
                highScore = 1200,
                totalEliminations = 18,
                matchesPlayed = 2
            };
            State.inventory.AddRange(new[] { starterSkin, secondSkin, thirdSkin });

            State.friends.Add(new FriendEntryData
            {
                friendAccountId = "FF-1048V",
                friendCallsign = "Valkyrie",
                operatorType = CharacterOperatorType.SpecterOps,
                isInSquad = true,
                statusText = "In Lobby Squad"
            });
            State.friends.Add(new FriendEntryData
            {
                friendAccountId = "FF-8831X",
                friendCallsign = "NovaForge",
                operatorType = CharacterOperatorType.NovaStriker,
                isInSquad = false,
                statusText = "Online • Auction House"
            });

            State.auctions.Add(new AuctionListingData
            {
                auctionId = Guid.NewGuid().ToString(),
                sellerAccountId = "FF-8831X",
                sellerCallsign = "NovaForge",
                skin = CreateSkinInstance("FF-8831X", Catalog[4], 0.06f),
                startingBid = 1400,
                currentBid = 1400,
                buyoutPrice = 2800,
                expiresAtUnixMs = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds() + 3600000L * 4,
                isActive = true
            });

            State.chatMessages.Add(new ChatMessageData
            {
                messageId = Guid.NewGuid().ToString(),
                channel = ChatChannel.Lobby,
                senderAccountId = "FF-1048V",
                senderCallsign = "Valkyrie",
                text = "Squad ready! Drop into Flee Fort whenever you're set."
            });
            State.chatMessages.Add(new ChatMessageData
            {
                messageId = Guid.NewGuid().ToString(),
                channel = ChatChannel.Global,
                senderAccountId = "FF-8831X",
                senderCallsign = "NovaForge",
                text = "Hypernova Warp Vandal up on Auction House!"
            });

            Save();
        }

        public List<WeaponSkinItem> OpenGachaCrate(bool hyperVault, int count)
        {
            long unitCost = hyperVault ? 650 : 250;
            long totalCost = unitCost * count;
            if (State.activeAccount.credits < totalCost) return new List<WeaponSkinItem>();

            State.activeAccount.credits -= totalCost;
            State.activeAccount.warpShards += count;
            var pulled = new List<WeaponSkinItem>();

            for (int i = 0; i < count; i++)
            {
                SkinRarity rarity = RollRarity(hyperVault);
                var pool = Catalog.Where(t => t.rarity == rarity).ToArray();
                if (pool.Length == 0) pool = Catalog;
                var tpl = pool[UnityEngine.Random.Range(0, pool.Length)];
                float wear = UnityEngine.Random.Range(0.01f, hyperVault ? 0.35f : 0.85f);
                var item = CreateSkinInstance(State.activeAccount.accountId, tpl, wear);
                State.inventory.Add(item);
                pulled.Add(item);
            }

            Save();
            return pulled;
        }

        public WeaponSkinItem WarpThreeSkins(List<string> skinIds)
        {
            if (skinIds == null || skinIds.Count != 3) return null;
            var chosen = State.inventory.Where(s => skinIds.Contains(s.skinId) && s.skinId != State.activeAccount.equippedSkinId && !s.isListedInAuction).ToList();
            if (chosen.Count != 3) return null;

            SkinRarity baseRarity = chosen[0].rarity;
            if (chosen.Any(s => s.rarity != baseRarity) || baseRarity == SkinRarity.Mythic) return null;

            SkinRarity nextRarity = (SkinRarity)((int)baseRarity + 1);
            var pool = Catalog.Where(t => t.rarity == nextRarity).ToArray();
            if (pool.Length == 0) pool = Catalog;
            var forgedTpl = pool[UnityEngine.Random.Range(0, pool.Length)];
            var forged = CreateSkinInstance(State.activeAccount.accountId, forgedTpl, UnityEngine.Random.Range(0.01f, 0.25f));

            State.inventory.RemoveAll(s => skinIds.Contains(s.skinId));
            State.inventory.Add(forged);
            Save();
            return forged;
        }

        public bool BuyoutAuction(string auctionId)
        {
            var listing = State.auctions.FirstOrDefault(a => a.auctionId == auctionId && a.isActive);
            if (listing == null || State.activeAccount.credits < listing.buyoutPrice) return false;

            State.activeAccount.credits -= listing.buyoutPrice;
            listing.isActive = false;
            listing.skin.ownerAccountId = State.activeAccount.accountId;
            listing.skin.isListedInAuction = false;
            State.inventory.Add(listing.skin);
            Save();
            return true;
        }

        public void EquipSkin(string skinId)
        {
            if (State.inventory.Any(s => s.skinId == skinId))
            {
                State.activeAccount.equippedSkinId = skinId;
                Save();
            }
        }

        public void SelectOperator(CharacterOperatorType op)
        {
            State.activeAccount.operatorType = op;
            Save();
        }

        public void SendChat(ChatChannel channel, string text, EmoteType? emote = null)
        {
            if (string.IsNullOrWhiteSpace(text) && !emote.HasValue) return;
            State.chatMessages.Add(new ChatMessageData
            {
                messageId = Guid.NewGuid().ToString(),
                channel = channel,
                senderAccountId = State.activeAccount.accountId,
                senderCallsign = State.activeAccount.callsign,
                text = string.IsNullOrWhiteSpace(text) ? $"Triggered emote: {emote}" : text.Trim(),
                emoteLabel = emote?.ToString() ?? string.Empty
            });
            Save();
        }

        public void AddFriendById(string accountId)
        {
            string clean = accountId.Trim().ToUpperInvariant();
            if (string.IsNullOrEmpty(clean) || clean == State.activeAccount.accountId) return;
            if (State.friends.Any(f => f.friendAccountId == clean)) return;

            State.friends.Add(new FriendEntryData
            {
                friendAccountId = clean,
                friendCallsign = $"Op-{clean.Substring(Math.Max(0, clean.Length - 4))}",
                operatorType = CharacterOperatorType.AegisHeavy,
                isInSquad = false,
                statusText = "Online • Added via ID"
            });
            Save();
        }

        public void SaveCustomModel(CustomModelBlueprint blueprint)
        {
            if (string.IsNullOrEmpty(blueprint.modelId))
                blueprint.modelId = Guid.NewGuid().ToString();
            State.customModels.RemoveAll(m => m.modelId == blueprint.modelId);
            State.customModels.Add(blueprint);
            Save();
        }

        public void RecordMatch(int score, int elims, long creditsEarned, int shardsEarned)
        {
            State.activeAccount.credits += creditsEarned;
            State.activeAccount.warpShards += shardsEarned;
            State.activeAccount.highScore = Math.Max(State.activeAccount.highScore, score);
            State.activeAccount.totalEliminations += elims;
            State.activeAccount.matchesPlayed += 1;
            Save();
        }

        public void Save()
        {
            try
            {
                File.WriteAllText(SavePath, JsonUtility.ToJson(State, true));
            }
            catch (Exception ex)
            {
                Debug.LogWarning($"Save error: {ex.Message}");
            }
            OnStateChanged?.Invoke();
        }

        private SkinRarity RollRarity(bool hyper)
        {
            float roll = UnityEngine.Random.Range(0f, 100f);
            if (hyper)
            {
                if (roll < 3f) return SkinRarity.Mythic;
                if (roll < 16f) return SkinRarity.Legendary;
                if (roll < 44f) return SkinRarity.Epic;
                if (roll < 80f) return SkinRarity.Rare;
                return SkinRarity.Common;
            }
            if (roll < 1f) return SkinRarity.Mythic;
            if (roll < 6f) return SkinRarity.Legendary;
            if (roll < 19f) return SkinRarity.Epic;
            if (roll < 45f) return SkinRarity.Rare;
            return SkinRarity.Common;
        }

        private static WeaponSkinItem CreateSkinInstance(string ownerId, SkinTemplate tpl, float wear) => new WeaponSkinItem
        {
            skinId = Guid.NewGuid().ToString(),
            ownerAccountId = ownerId,
            templateId = tpl.templateId,
            weaponType = tpl.weaponType,
            skinName = tpl.skinName,
            rarity = tpl.rarity,
            wearFloat = wear,
            patternSeed = UnityEngine.Random.Range(100, 999)
        };

        private static string GenerateAccountId()
        {
            const string chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
            char[] buf = new char[5];
            for (int i = 0; i < 5; i++)
                buf[i] = chars[UnityEngine.Random.Range(0, chars.Length)];
            return "FF-" + new string(buf);
        }
    }
}

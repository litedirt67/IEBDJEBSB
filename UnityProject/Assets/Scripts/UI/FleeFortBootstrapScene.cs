using System.Collections.Generic;
using UnityEngine;
using UnityEngine.UI;
using FleeFort.Core;
using FleeFort.Engine;
using FleeFort.Gameplay;

namespace FleeFort.UI
{
    public class FleeFortBootstrapScene : MonoBehaviour
    {
        private Transform _lobbyStageRoot;
        private GameObject _currentStageModel;
        private FleeFortFPSController _fpsController;
        private Text _headerText;
        private Text _feedText;
        private GameObject _lobbyCanvasGo;
        private GameObject _arenaHudGo;
        private Text _arenaHudText;
        private CustomModelBlueprint _workingBlueprint;

        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        private static void BootstrapOnLaunch()
        {
            if (FindObjectOfType<FleeFortBootstrapScene>() != null) return;
            var root = new GameObject("FleeFort_UnityBootstrap");
            DontDestroyOnLoad(root);
            root.AddComponent<FleeFortEconomyManager>();
            root.AddComponent<FleeFortBootstrapScene>();
        }

        private void Start()
        {
            Screen.orientation = ScreenOrientation.LandscapeLeft;
            SetupLightingAndCamera();
            SetupFpsRig();
            BuildRuntimeCanvasUi();

            FleeFortEconomyManager.Instance.OnStateChanged += RefreshLobbyState;
            _workingBlueprint = UnityModelBootstrapper.BootstrapAnyModel(ModelCategory.Weapon, "Unity Boot Rifle");
            RefreshLobbyState();
        }

        private void Update()
        {
            if (_currentStageModel != null && _lobbyCanvasGo != null && _lobbyCanvasGo.activeSelf)
            {
                _currentStageModel.transform.Rotate(Vector3.up, 28f * Time.deltaTime, Space.World);
            }
        }

        private void SetupLightingAndCamera()
        {
            if (Camera.main == null)
            {
                var camGo = new GameObject("Main Camera");
                camGo.tag = "MainCamera";
                var cam = camGo.AddComponent<Camera>();
                cam.backgroundColor = new Color(0.043f, 0.059f, 0.090f);
                cam.clearFlags = CameraClearFlags.SolidColor;
                camGo.transform.position = new Vector3(0f, 1.4f, -3.4f);
                camGo.transform.LookAt(new Vector3(0f, 0.4f, 0f));
            }

            if (FindObjectOfType<Light>() == null)
            {
                var lightGo = new GameObject("Directional Light");
                var light = lightGo.AddComponent<Light>();
                light.type = LightType.Directional;
                light.intensity = 1.25f;
                lightGo.transform.rotation = Quaternion.Euler(45f, -35f, 0f);
            }

            _lobbyStageRoot = new GameObject("Lobby3DStage").transform;
        }

        private void SetupFpsRig()
        {
            var playerGo = new GameObject("FleeFortPlayer");
            playerGo.transform.position = new Vector3(0f, 1.0f, -6f);
            var cc = playerGo.AddComponent<CharacterController>();
            cc.height = 1.8f;

            var camMount = new GameObject("FpsCamera");
            camMount.transform.SetParent(playerGo.transform, false);
            camMount.transform.localPosition = new Vector3(0f, 0.65f, 0f);
            var fpsCam = camMount.AddComponent<Camera>();
            fpsCam.enabled = false;

            var weaponMount = new GameObject("WeaponMount").transform;
            weaponMount.SetParent(camMount.transform, false);

            _fpsController = playerGo.AddComponent<FleeFortFPSController>();
            _fpsController.playerCamera = fpsCam;
            _fpsController.characterController = cc;
            _fpsController.weaponMount = weaponMount;
            _fpsController.OnHudUpdated += () =>
            {
                if (_arenaHudText != null)
                    _arenaHudText.text = $"WAVE {_fpsController.wave} | SCORE {_fpsController.score} | ELIMS {_fpsController.eliminations} | AMMO {_fpsController.ammo}/{_fpsController.maxAmmo}";
            };
            _fpsController.OnMatchCompleted += (score, elims, cr, shards) =>
            {
                FleeFortEconomyManager.Instance.RecordMatch(score, elims, cr, shards);
                ExitArenaToLobby();
            };
        }

        private void RefreshLobbyState()
        {
            var econ = FleeFortEconomyManager.Instance;
            if (econ == null || econ.State == null) return;
            var acc = econ.State.activeAccount;
            var skin = econ.GetEquippedSkin();

            if (_headerText != null)
            {
                _headerText.text = $"FLEE FORT (UNITY IL2CPP)  |  ID: {acc.accountId} ({acc.callsign})  |  {acc.credits} CR  |  {acc.warpShards} WARP";
            }
            if (_feedText != null)
            {
                _feedText.text = $"Skins: {econ.State.inventory.Count}  •  Custom 3D Models: {econ.State.customModels.Count}  •  Friends: {econ.State.friends.Count}";
            }

            if (_currentStageModel != null) Destroy(_currentStageModel);
            var tpl = econ.FindTemplate(skin?.templateId);
            _currentStageModel = UnityModelBootstrapper.CreateOperatorModel(acc.operatorType, tpl, null, _lobbyStageRoot);
        }

        private void BuildRuntimeCanvasUi()
        {
            _lobbyCanvasGo = new GameObject("LobbyCanvas");
            var canvas = _lobbyCanvasGo.AddComponent<Canvas>();
            canvas.renderMode = RenderMode.ScreenSpaceOverlay;
            _lobbyCanvasGo.AddComponent<CanvasScaler>().uiScaleMode = CanvasScaler.ScaleMode.ScaleWithScreenSize;
            _lobbyCanvasGo.AddComponent<GraphicRaycaster>();

            _headerText = CreateLabel(_lobbyCanvasGo.transform, new Vector2(0.5f, 0.94f), new Vector2(900f, 44f), "FLEE FORT", Color.cyan);
            _feedText = CreateLabel(_lobbyCanvasGo.transform, new Vector2(0.5f, 0.87f), new Vector2(900f, 36f), "", Color.white);

            CreateButton(_lobbyCanvasGo.transform, "DEPLOY TO FORT", new Vector2(0.5f, 0.10f), new Color(0f, 0.9f, 1f), EnterArenaFromLobby);
            CreateButton(_lobbyCanvasGo.transform, "OPEN GACHA (250)", new Vector2(0.16f, 0.24f), new Color(0.66f, 0.33f, 0.97f), () =>
            {
                var pulls = FleeFortEconomyManager.Instance.OpenGachaCrate(false, 1);
                if (pulls.Count > 0) FleeFortEconomyManager.Instance.EquipSkin(pulls[0].skinId);
            });
            CreateButton(_lobbyCanvasGo.transform, "BOOTSTRAP 3D MODEL", new Vector2(0.84f, 0.24f), new Color(1f, 0.7f, 0f), () =>
            {
                var cat = (ModelCategory)Random.Range(0, 5);
                _workingBlueprint = UnityModelBootstrapper.BootstrapAnyModel(cat, $"Boot_{cat}_{Random.Range(10, 99)}");
                FleeFortEconomyManager.Instance.SaveCustomModel(_workingBlueprint);
                if (_currentStageModel != null) Destroy(_currentStageModel);
                _currentStageModel = UnityModelBootstrapper.CreateCustomModelFromBlueprint(_workingBlueprint, _lobbyStageRoot);
            });
            CreateButton(_lobbyCanvasGo.transform, "EMOTE VICTORY", new Vector2(0.16f, 0.10f), new Color(0.06f, 0.72f, 0.50f), () =>
            {
                var econ = FleeFortEconomyManager.Instance;
                econ.SendChat(ChatChannel.Lobby, "Victory surge!", EmoteType.NeonVictory);
                if (_currentStageModel != null) Destroy(_currentStageModel);
                _currentStageModel = UnityModelBootstrapper.CreateOperatorModel(econ.State.activeAccount.operatorType, econ.FindTemplate(econ.GetEquippedSkin()?.templateId), EmoteType.NeonVictory, _lobbyStageRoot);
            });

            // Arena HUD Canvas
            _arenaHudGo = new GameObject("ArenaHudCanvas");
            var arenaCanvas = _arenaHudGo.AddComponent<Canvas>();
            arenaCanvas.renderMode = RenderMode.ScreenSpaceOverlay;
            _arenaHudGo.AddComponent<CanvasScaler>().uiScaleMode = CanvasScaler.ScaleMode.ScaleWithScreenSize;
            _arenaHudGo.AddComponent<GraphicRaycaster>();
            _arenaHudText = CreateLabel(_arenaHudGo.transform, new Vector2(0.5f, 0.92f), new Vector2(820f, 44f), "ARENA HUD", Color.cyan);
            CreateButton(_arenaHudGo.transform, "FIRE", new Vector2(0.86f, 0.16f), Color.red, () => _fpsController.FireShot());
            CreateButton(_arenaHudGo.transform, "EXTRACT", new Vector2(0.12f, 0.90f), Color.gray, () => _fpsController.EndMatch());
            _arenaHudGo.SetActive(false);
        }

        private void EnterArenaFromLobby()
        {
            _lobbyCanvasGo.SetActive(false);
            _lobbyStageRoot.gameObject.SetActive(false);
            if (Camera.main != null) Camera.main.enabled = false;
            _fpsController.playerCamera.enabled = true;
            _arenaHudGo.SetActive(true);

            var tpl = FleeFortEconomyManager.Instance.FindTemplate(FleeFortEconomyManager.Instance.GetEquippedSkin()?.templateId);
            _fpsController.BeginArenaMatch(tpl);
        }

        private void ExitArenaToLobby()
        {
            _arenaHudGo.SetActive(false);
            _fpsController.playerCamera.enabled = false;
            if (Camera.main != null) Camera.main.enabled = true;
            _lobbyStageRoot.gameObject.SetActive(true);
            _lobbyCanvasGo.SetActive(true);
            RefreshLobbyState();
        }

        private static Text CreateLabel(Transform parent, Vector2 anchor, Vector2 size, string text, Color color)
        {
            var go = new GameObject("Label");
            go.transform.SetParent(parent, false);
            var rt = go.AddComponent<RectTransform>();
            rt.anchorMin = anchor;
            rt.anchorMax = anchor;
            rt.sizeDelta = size;
            var t = go.AddComponent<Text>();
            t.font = Resources.GetBuiltinResource<Font>("LegacyRuntime.ttf");
            t.text = text;
            t.color = color;
            t.alignment = TextAnchor.MiddleCenter;
            t.fontSize = 20;
            return t;
        }

        private static void CreateButton(Transform parent, string label, Vector2 anchor, Color bg, UnityEngine.Events.UnityAction onClick)
        {
            var go = new GameObject($"Btn_{label}");
            go.transform.SetParent(parent, false);
            var rt = go.AddComponent<RectTransform>();
            rt.anchorMin = anchor;
            rt.anchorMax = anchor;
            rt.sizeDelta = new Vector2(210f, 52f);
            var img = go.AddComponent<Image>();
            img.color = bg;
            var btn = go.AddComponent<Button>();
            btn.onClick.AddListener(onClick);
            CreateLabel(go.transform, new Vector2(0.5f, 0.5f), new Vector2(200f, 44f), label, Color.black);
        }
    }
}

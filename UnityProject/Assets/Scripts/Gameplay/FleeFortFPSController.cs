using System;
using System.Collections.Generic;
using UnityEngine;
using FleeFort.Core;
using FleeFort.Engine;

namespace FleeFort.Gameplay
{
    public class FleeFortFPSController : MonoBehaviour
    {
        public Camera playerCamera;
        public CharacterController characterController;
        public Transform weaponMount;

        public int playerHp = 100;
        public int wave = 1;
        public int score = 0;
        public int eliminations = 0;
        public int ammo = 25;
        public int maxAmmo = 25;

        public event Action OnHudUpdated;
        public event Action<int, int, long, int> OnMatchCompleted;

        private readonly List<FortBot> _bots = new List<FortBot>();
        private float _yaw;
        private float _pitch;
        private float _lastShotTime;
        private bool _isPlaying;
        private Vector2 _moveInput;

        private class FortBot
        {
            public GameObject root;
            public int hp;
            public float speed;
        }

        public void BeginArenaMatch(SkinTemplate equippedTpl)
        {
            ClearArena();
            _isPlaying = true;
            playerHp = 100;
            wave = 1;
            score = 0;
            eliminations = 0;
            maxAmmo = equippedTpl.weaponType == WeaponType.PhantomSniper ? 6 : 25;
            ammo = maxAmmo;

            BuildFortArenaGeometry();
            if (weaponMount != null)
            {
                foreach (Transform c in weaponMount) Destroy(c.gameObject);
                var viewmodel = UnityModelBootstrapper.CreateWeaponModel(equippedTpl, weaponMount);
                viewmodel.transform.localScale = Vector3.one * 0.45f;
                viewmodel.transform.localPosition = new Vector3(0.24f, -0.22f, 0.48f);
            }

            SpawnWave(1);
            OnHudUpdated?.Invoke();
        }

        public void SetMoveInput(Vector2 input) => _moveInput = input;

        public void ApplyLookDelta(Vector2 delta)
        {
            _yaw += delta.x * 0.25f;
            _pitch = Mathf.Clamp(_pitch - delta.y * 0.20f, -65f, 65f);
            transform.localRotation = Quaternion.Euler(0f, _yaw, 0f);
            if (playerCamera != null)
                playerCamera.transform.localRotation = Quaternion.Euler(_pitch, 0f, 0f);
        }

        public void FireShot()
        {
            if (!_isPlaying || ammo <= 0 || Time.time - _lastShotTime < 0.12f) return;
            _lastShotTime = Time.time;
            ammo--;

            if (playerCamera != null && Physics.Raycast(playerCamera.transform.position, playerCamera.transform.forward, out RaycastHit hit, 80f))
            {
                var bot = _bots.Find(b => b.root != null && (hit.collider.gameObject == b.root || hit.collider.transform.IsChildOf(b.root.transform)));
                if (bot != null)
                {
                    bot.hp -= 36;
                    if (bot.hp <= 0)
                    {
                        Destroy(bot.root);
                        _bots.Remove(bot);
                        eliminations++;
                        score += 120 + wave * 25;
                        if (_bots.Count == 0)
                        {
                            wave++;
                            SpawnWave(wave);
                        }
                    }
                }
            }

            if (ammo == 0) Reload();
            OnHudUpdated?.Invoke();
        }

        public void Reload()
        {
            ammo = maxAmmo;
            OnHudUpdated?.Invoke();
        }

        public void EndMatch()
        {
            if (!_isPlaying) return;
            _isPlaying = false;
            long creditsEarned = Math.Max(60L, score / 4L);
            int shardsEarned = Math.Max(1, wave / 2);
            ClearArena();
            OnMatchCompleted?.Invoke(score, eliminations, creditsEarned, shardsEarned);
        }

        private void Update()
        {
            if (!_isPlaying) return;

            float h = Input.GetAxis("Horizontal") + _moveInput.x;
            float v = Input.GetAxis("Vertical") + _moveInput.y;
            Vector3 move = (transform.right * h + transform.forward * v) * 6.5f;
            if (characterController != null)
                characterController.SimpleMove(move);

            for (int i = _bots.Count - 1; i >= 0; i--)
            {
                var bot = _bots[i];
                if (bot.root == null) continue;
                Vector3 dir = (transform.position - bot.root.transform.position);
                dir.y = 0f;
                if (dir.magnitude > 3.2f)
                {
                    bot.root.transform.position += dir.normalized * (bot.speed * Time.deltaTime);
                    bot.root.transform.LookAt(new Vector3(transform.position.x, bot.root.transform.position.y, transform.position.z));
                }
            }
        }

        private void SpawnWave(int waveNum)
        {
            int count = Mathf.Min(8, 3 + waveNum);
            for (int i = 0; i < count; i++)
            {
                var tpl = FleeFortEconomyManager.Catalog[0];
                var opType = (CharacterOperatorType)(i % 4);
                var go = UnityModelBootstrapper.CreateOperatorModel(opType, tpl);
                go.transform.position = new Vector3(UnityEngine.Random.Range(-10f, 10f), 1.0f, UnityEngine.Random.Range(8f, 20f));
                var col = go.AddComponent<CapsuleCollider>();
                col.height = 1.9f;
                col.radius = 0.45f;
                _bots.Add(new FortBot { root = go, hp = 75 + waveNum * 15, speed = 1.8f + waveNum * 0.2f });
            }
        }

        private void BuildFortArenaGeometry()
        {
            var floor = GameObject.CreatePrimitive(PrimitiveType.Plane);
            floor.name = "FortArenaFloor";
            floor.transform.position = Vector3.zero;
            floor.transform.localScale = new Vector3(4f, 1f, 4f);
            var mat = new Material(Shader.Find("Standard") ?? Shader.Find("Sprites/Default"));
            mat.color = new Color(0.06f, 0.09f, 0.14f);
            floor.GetComponent<Renderer>().sharedMaterial = mat;
        }

        private void ClearArena()
        {
            foreach (var b in _bots)
                if (b.root != null) Destroy(b.root);
            _bots.Clear();
            var floor = GameObject.Find("FortArenaFloor");
            if (floor != null) Destroy(floor);
        }
    }
}

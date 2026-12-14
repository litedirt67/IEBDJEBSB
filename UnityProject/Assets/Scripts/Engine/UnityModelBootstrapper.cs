using System;
using System.Collections.Generic;
using UnityEngine;
using FleeFort.Core;

namespace FleeFort.Engine
{
    public static class UnityModelBootstrapper
    {
        public static GameObject CreateWeaponModel(SkinTemplate tpl, Transform parent = null)
        {
            var root = new GameObject($"Weapon_{tpl.skinName}");
            if (parent != null) root.transform.SetParent(parent, false);

            Color body = tpl.primaryColor;
            Color accent = tpl.accentColor;
            Color dark = tpl.trimColor;

            // Receiver
            SpawnPart(root.transform, "Receiver", PrimitiveType.Cube, new Vector3(0f, 0f, 0f), new Vector3(0.16f, 0.22f, 0.95f), body, false);
            // Barrel Shroud + Inner Barrel
            SpawnPart(root.transform, "Barrel", PrimitiveType.Cylinder, new Vector3(0f, 0.04f, 0.72f), new Vector3(0.08f, 0.36f, 0.08f), Color.gray, false, new Vector3(90f, 0f, 0f));
            // Neon Accent Strip
            SpawnPart(root.transform, "NeonStrip", PrimitiveType.Cube, new Vector3(0f, 0.05f, 0.16f), new Vector3(0.175f, 0.045f, 0.56f), accent, true);
            // Holographic Optic
            SpawnPart(root.transform, "OpticFrame", PrimitiveType.Cube, new Vector3(0f, 0.16f, -0.05f), new Vector3(0.10f, 0.11f, 0.22f), dark, false);
            SpawnPart(root.transform, "OpticLens", PrimitiveType.Cube, new Vector3(0f, 0.17f, -0.05f), new Vector3(0.08f, 0.07f, 0.23f), accent, true);
            // Magazine & Grip
            SpawnPart(root.transform, "Magazine", PrimitiveType.Cube, new Vector3(0f, -0.24f, 0.12f), new Vector3(0.10f, 0.34f, 0.15f), accent, false);
            SpawnPart(root.transform, "Stock", PrimitiveType.Cube, new Vector3(0f, -0.02f, -0.62f), new Vector3(0.12f, 0.20f, 0.38f), dark, false);

            return root;
        }

        public static GameObject CreateOperatorModel(CharacterOperatorType opType, SkinTemplate weaponTpl, EmoteType? activeEmote = null, Transform parent = null)
        {
            var root = new GameObject($"Operator_{opType}");
            if (parent != null) root.transform.SetParent(parent, false);

            GetOperatorPalette(opType, out Color armor, out Color trim, out Color visor);

            // Pedestal
            SpawnPart(root.transform, "HoloPad", PrimitiveType.Cylinder, new Vector3(0f, -0.95f, 0f), new Vector3(1.15f, 0.04f, 1.15f), visor, true);
            // Legs
            SpawnPart(root.transform, "LeftLeg", PrimitiveType.Capsule, new Vector3(-0.18f, -0.52f, 0f), new Vector3(0.22f, 0.42f, 0.22f), armor, false);
            SpawnPart(root.transform, "RightLeg", PrimitiveType.Capsule, new Vector3(0.18f, -0.52f, 0f), new Vector3(0.22f, 0.42f, 0.22f), armor, false);
            // Torso & Core
            SpawnPart(root.transform, "Torso", PrimitiveType.Cube, new Vector3(0f, 0.08f, 0f), new Vector3(0.56f, 0.64f, 0.34f), armor, false);
            SpawnPart(root.transform, "ChestCore", PrimitiveType.Sphere, new Vector3(0f, 0.16f, 0.18f), new Vector3(0.14f, 0.14f, 0.08f), visor, true);
            // Pauldrons
            SpawnPart(root.transform, "LeftPauldron", PrimitiveType.Sphere, new Vector3(-0.39f, 0.28f, 0f), new Vector3(0.24f, 0.24f, 0.26f), trim, false);
            SpawnPart(root.transform, "RightPauldron", PrimitiveType.Sphere, new Vector3(0.39f, 0.28f, 0f), new Vector3(0.24f, 0.24f, 0.26f), trim, false);
            // Helmet + Glowing Visor
            SpawnPart(root.transform, "Helmet", PrimitiveType.Sphere, new Vector3(0f, 0.62f, 0f), new Vector3(0.34f, 0.36f, 0.36f), armor, false);
            SpawnPart(root.transform, "Visor", PrimitiveType.Cube, new Vector3(0f, 0.64f, 0.16f), new Vector3(0.26f, 0.10f, 0.08f), visor, true);

            // Arms responding to active Emote
            Vector3 leftArmEuler = activeEmote == EmoteType.NeonVictory ? new Vector3(0f, 0f, 145f) : new Vector3(25f, 0f, 12f);
            Vector3 rightArmEuler = activeEmote == EmoteType.NeonVictory ? new Vector3(0f, 0f, -145f)
                : (activeEmote == EmoteType.Salute ? new Vector3(-40f, 0f, -120f) : new Vector3(25f, 0f, -12f));

            SpawnPart(root.transform, "LeftArm", PrimitiveType.Capsule, new Vector3(-0.38f, 0.06f, 0.08f), new Vector3(0.16f, 0.28f, 0.16f), trim, false, leftArmEuler);
            SpawnPart(root.transform, "RightArm", PrimitiveType.Capsule, new Vector3(0.38f, 0.06f, 0.08f), new Vector3(0.16f, 0.28f, 0.16f), trim, false, rightArmEuler);

            // Equipped 3D Weapon in hands
            var weapon = CreateWeaponModel(weaponTpl, root.transform);
            weapon.transform.localScale = Vector3.one * 0.58f;
            weapon.transform.localPosition = activeEmote == EmoteType.WeaponFlex
                ? new Vector3(0.12f, 0.22f, 0.42f)
                : new Vector3(0.10f, 0.05f, 0.32f);
            weapon.transform.localRotation = Quaternion.Euler(0f, 82f, -8f);

            if (activeEmote.HasValue)
            {
                SpawnPart(root.transform, "EmoteHolo", PrimitiveType.Sphere, new Vector3(0f, 1.12f, 0f), Vector3.one * 0.20f, visor, true);
            }

            return root;
        }

        public static GameObject CreateCustomModelFromBlueprint(CustomModelBlueprint blueprint, Transform parent = null)
        {
            var root = new GameObject($"Custom_{blueprint.modelName}");
            if (parent != null) root.transform.SetParent(parent, false);

            foreach (var part in blueprint.parts)
            {
                PrimitiveType prim = part.shape switch
                {
                    ModelPrimitiveShape.Cylinder => PrimitiveType.Cylinder,
                    ModelPrimitiveShape.Sphere => PrimitiveType.Sphere,
                    ModelPrimitiveShape.Capsule => PrimitiveType.Capsule,
                    _ => PrimitiveType.Cube
                };
                SpawnPart(root.transform, part.partName, prim, part.localPosition, part.localScale, part.color, part.emissive, part.localRotationEuler);
            }
            return root;
        }

        public static CustomModelBlueprint BootstrapAnyModel(ModelCategory category, string modelName)
        {
            var bp = new CustomModelBlueprint
            {
                modelId = Guid.NewGuid().ToString(),
                modelName = modelName,
                category = category,
                parts = new List<ModelPartSpec>()
            };

            Color accent = UnityEngine.Random.ColorHSV(0.45f, 0.95f, 0.8f, 1f, 0.8f, 1f);
            Color baseColor = new Color(0.14f, 0.18f, 0.26f);

            bp.parts.Add(new ModelPartSpec
            {
                partId = "core",
                partName = "Primary Chassis",
                shape = category == ModelCategory.Character ? ModelPrimitiveShape.Capsule : ModelPrimitiveShape.Cube,
                localPosition = Vector3.zero,
                localScale = category == ModelCategory.Weapon ? new Vector3(0.2f, 0.24f, 1.1f) : new Vector3(0.65f, 0.7f, 0.65f),
                color = baseColor
            });

            int extras = UnityEngine.Random.Range(3, 7);
            for (int i = 0; i < extras; i++)
            {
                var shape = (ModelPrimitiveShape)UnityEngine.Random.Range(0, 4);
                bp.parts.Add(new ModelPartSpec
                {
                    partId = $"mod_{i}",
                    partName = $"Module_{i + 1}",
                    shape = shape,
                    localPosition = new Vector3(
                        UnityEngine.Random.Range(-0.55f, 0.55f),
                        UnityEngine.Random.Range(-0.45f, 0.65f),
                        UnityEngine.Random.Range(-0.55f, 0.55f)
                    ),
                    localScale = new Vector3(
                        UnityEngine.Random.Range(0.15f, 0.45f),
                        UnityEngine.Random.Range(0.15f, 0.45f),
                        UnityEngine.Random.Range(0.15f, 0.45f)
                    ),
                    color = i % 2 == 0 ? accent : Color.gray,
                    emissive = i % 2 == 0
                });
            }
            return bp;
        }

        private static void SpawnPart(
            Transform parent,
            string name,
            PrimitiveType primitive,
            Vector3 pos,
            Vector3 scale,
            Color color,
            bool emissive,
            Vector3 euler = default
        )
        {
            var go = GameObject.CreatePrimitive(primitive);
            go.name = name;
            go.transform.SetParent(parent, false);
            go.transform.localPosition = pos;
            go.transform.localScale = scale;
            go.transform.localEulerAngles = euler;

            var renderer = go.GetComponent<Renderer>();
            if (renderer != null)
            {
                var shader = Shader.Find("Standard") ?? Shader.Find("Universal Render Pipeline/Lit") ?? Shader.Find("Sprites/Default");
                var mat = new Material(shader);
                mat.color = color;
                if (emissive && mat.HasProperty("_EmissionColor"))
                {
                    mat.EnableKeyword("_EMISSION");
                    mat.SetColor("_EmissionColor", color * 1.8f);
                }
                renderer.sharedMaterial = mat;
            }
        }

        private static void GetOperatorPalette(CharacterOperatorType op, out Color armor, out Color trim, out Color visor)
        {
            switch (op)
            {
                case CharacterOperatorType.SpecterOps:
                    armor = new Color(0.14f, 0.10f, 0.23f);
                    trim = new Color(0.75f, 0.52f, 0.99f);
                    visor = new Color(0.66f, 0.33f, 0.97f);
                    break;
                case CharacterOperatorType.AegisHeavy:
                    armor = new Color(0.18f, 0.14f, 0.09f);
                    trim = new Color(0.96f, 0.62f, 0.04f);
                    visor = new Color(1.0f, 0.70f, 0.0f);
                    break;
                case CharacterOperatorType.NovaStriker:
                    armor = new Color(0.20f, 0.07f, 0.14f);
                    trim = new Color(1.0f, 0.30f, 0.55f);
                    visor = new Color(1.0f, 0.16f, 0.43f);
                    break;
                default:
                    armor = new Color(0.11f, 0.16f, 0.24f);
                    trim = new Color(0.0f, 0.72f, 0.83f);
                    visor = new Color(0.0f, 0.90f, 1.0f);
                    break;
            }
        }
    }
}

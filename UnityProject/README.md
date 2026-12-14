# Flee Fort — Unity + IL2CPP Project

This folder (`UnityProject/`) contains the **Unity C# + IL2CPP** source project ready to push to GitHub and build/release in **Unity Hub / Unity Editor (2022.3 LTS or newer)** or **GameCI**.

> **Note:** The AI Studio browser preview runs the native Android Kotlin/Jetpack Compose build (`app/`), because Unity Editor binaries are not installed in the cloud container. Open `UnityProject/` locally in Unity Hub to compile the IL2CPP `.aab`/`.apk`.

## Configured Android IL2CPP Settings
- **Scripting Backend:** IL2CPP (`scriptingBackend.Android: 1`)
- **Target Architecture:** ARM64 (`AndroidTargetArchitectures: 2`)
- **Orientation:** Landscape (`defaultScreenOrientation: 3`)
- **Application ID:** `com.aistudio.fleefort.xkqvmw`

## Included C# Systems (`Assets/Scripts/`)
1. `Core/FleeFortTypes.cs` — Account ID (`FF-XXXXX`), Weapons, Rarity tiers, Operators, Emotes, Auctions, Trades, Friends, Chat, and Modular 3D Blueprint models.
2. `Core/FleeFortEconomyManager.cs` — Persistent JSON storage (`Application.persistentDataPath`), Gacha RNG crates, 3→1 Skin Warp Fusion, Timed Auctions + Buyout, Direct Account-ID Skin Trading, Friends List, Lobby/Global Chat, and Custom 3D Model storage.
3. `Engine/UnityModelBootstrapper.cs` — Runtime Unity `GameObject` + `MeshRenderer` + `Material` bootstrapper that builds 3D Weapons, Characters, Fort Props, and User-Created 3D Models ("Create model, any model all").
4. `Gameplay/FleeFortFPSController.cs` — Unity FPS Controller (`CharacterController`, `Physics.Raycast` shooting, recoil, ADS, enemy wave bots, rewards).
5. `UI/FleeFortBootstrapScene.cs` — Zero-scene-setup `[RuntimeInitializeOnLoadMethod]` bootstrapper that builds the Unity 3D Lobby stage, Hangar lights, FPS Arena, and UI automatically on Play.

## Release Steps (Unity Editor)
1. Open **Unity Hub** -> **Add project from disk** -> select `UnityProject/`.
2. Switch Build Target to **Android** (`File -> Build Settings -> Android`).
3. Verify `Player Settings -> Other Settings -> Scripting Backend = IL2CPP` and `ARM64` checked.
4. Click **Build App Bundle (Google Play)** or **Build** to export your release `.aab`/`.apk`.

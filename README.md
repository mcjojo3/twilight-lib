# Twilight Lib

[![CurseForge](https://img.shields.io/badge/CurseForge-Twilight_Lib-orange?style=for-the-badge&logo=curseforge)](https://legacy.curseforge.com/minecraft/mc-mods/twilight-lib)
[![Modrinth](https://img.shields.io/badge/Modrinth-Twilight_Lib-green?style=for-the-badge&logo=modrinth)](https://modrinth.com/mod/twilight-lib)
[![Patreon](https://img.shields.io/badge/Patreon-Support_Me-red?style=for-the-badge&logo=patreon)](https://www.patreon.com/creraces)

**Twilight Lib** is the library mod behind mc_jojo3's projects. It handles player cosmetics, morphs and the syncing that goes with them, on Fabric, Forge and NeoForge.

---

## Key Features

### Morph System
Transform into any supported Minecraft entity. The system automatically handles:
- **Visual Transforms**: Accurate entity rendering.
- **Custom Sounds**: When Morphed the player will mimic the current Morph's death and hit sounds.

### Cosmetic Addon System
Attach custom 3D models directly to the player rig:
- **Modular Addons**: Equipment like tails, ears, wings, and more.
- **Tinting System**: Support for per-layer color overrides.
- **Low Impact**: Textures and models are cached, so addons cost very little per frame.

### Ambient Cosmetics
- **Particle Trails**: Custom particle effects that follow movement.
- **Visual Effects**: Special effects for spawning, death, and persistent idle states.

### Supporter Integration
- **Cross-Platform Sync**: Automatic unlocking of cosmetics based on supporter tiers.
- **Persistent Storage**: All selections are saved to player NBT and synchronized across servers.

---

## Repository Structure

One Gradle build covers both supported Minecraft versions, using Architectury:

- **[`1.20.1/`](1.20.1)**: Forge & Fabric.
- **[`1.21.1/`](1.21.1)**: NeoForge & Fabric.

Each version is further divided into:
- **`common`**: Shared core logic, registry, and assets.
- **`fabric` / `forge` / `neoforge`**: Platform-specific hooks and implementation.

---

## Build Information

Everything builds from the root directory.

### Building
```bash
./gradlew build
```

### Running a dev client
```bash
# 1.20.1 Fabric
./gradlew :1.20.1:fabric:runClient

# 1.21.1 NeoForge
./gradlew :1.21.1:neoforge:runClient
```

---

## Used By
- [CreRaces](https://modrinth.com/mod/creraces-experimental)
- [CreRaces Classic](https://modrinth.com/mod/creraces)

---

## Credits
- **Primary Developer**: [mc_jojo3](https://www.legacy.curseforge.com/members/mc_jojo3/)
- **Icon Art**: Traced from original art by [Kezi](https://www.artstation.com/kezi)
- **Support**: Join our [Patreon](https://www.patreon.com/creraces) to support development!
- **Special Thanks**: To all supporters who make development possible!

---
<p align="center">Made by mc_jojo3</p>

<div align="center">

<img src="common/src/main/resources/assets/voxelskin/icon.png" alt="VoxelSkin" width="128" height="128" />

# VoxelSkin

**Standalone high-definition 3D skin layer renderer for Minecraft (64x–512x).**

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-orange?style=flat-square)](https://github.com/Speechlessmanbilibili/VoxelSkin)
[![Loaders](https://img.shields.io/badge/Loaders-NeoForge%20%7C%20Fabric-e5534b?style=flat-square)](https://github.com/Speechlessmanbilibili/VoxelSkin)
[![Java](https://img.shields.io/badge/Java-25%2B-3b82f6?style=flat-square)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-LGPL--3.0--or--later-2ea043?style=flat-square)](LICENSE)

**English** · [简体中文](README.zh-CN.md)

</div>

---

**VoxelSkin** is a lightweight, zero-dependency, client-side Minecraft mod for **NeoForge** and **Fabric** that turns player outer skin layers into crisp, gap-free 3D voxel relief meshes — supporting standard `64×64` skins as well as high-definition **`128×128`**, **`256×256`**, and **`512×512`** skins loaded through **CustomSkinLoader** or resource packs.

Unlike traditional 3D skin layer mods that reject non-64x textures and bundle heavy shared runtime libraries, **VoxelSkin** is completely standalone (~110 KB), requires no Fabric API or third-party config libraries, and is designed natively around Minecraft 26.3's deferred `SubmitNodeCollector` pipeline.

## Key Features

- **Native HD Skin Support (64x to 512x)**: Automatically detects integer resolution scales (`64×64`, `128×128`, `256×256`, `512×512`) as well as legacy `2:1` skins (`64×32`, `128×64`, hat layer only). Seamlessly reads `DynamicTexture` pixel buffers populated by **CustomSkinLoader** and reloads meshes automatically whenever a skin or resource pack changes.
- **Gap-Free Mitered Frustum Shell**: Divides the extruded outer shell across all six faces into strictly non-overlapping frustums that share exact 45° miter edges and inset inner bases — eliminating edge Z-fighting, corner gaps, and torso elongation at any resolution or thickness.
- **2D Greedy Meshing & 1D Sidewall Merging**: Merges contiguous outer surfaces into minimal quads and strips same-color sidewalls with centered UV inset to prevent texture bleeding under shaders or anti-aliasing. Typical 128×128 skins drop from ~1,900 quads to ~440 quads (>75% reduction) and bake in ~1 ms.
- **Translucent Outer Layers & Inner-Transparency Backfaces**: Properly preserves internal sidewalls next to semi-transparent details (glasses, veils, visors) without double-sided coplanar Z-fighting, and automatically adds inner backfaces wherever the underlying base skin is transparent.
- **Full Coverage — Body, First-Person Hands & Player Heads**:
  - All six player outer layers (hat, jacket, left & right sleeves, left & right pants) for third-person, multiplayer, and GUI previews, with configurable LOD fallback distance.
  - Stateless first-person 3D sleeves built on isolated per-submit `ModelPart` snapshots — no shared state leakage across dual-wield hands.
  - Placed, worn, and inventory/held player heads using a dedicated single-part skull mesh cache.
- **Zero-Dependency In-Game Config GUI**: Accessible directly from NeoForge's built-in Mods screen and Fabric's **Mod Menu** (optional integration, zero hard dependency). Live status bar shows active skin resolution and baked quad count, with instant real-time preview.

## Compatibility

| Mod / Environment | Support Details |
| :--- | :--- |
| **Minecraft** | `26.3` (client-side only) |
| **Loaders** | **NeoForge** (`>= 26.3`) and **Fabric** (`>= 0.20.1`, no Fabric API required) |
| **CustomSkinLoader** | Full native support for local and remote 128x–512x HD skins, translucent skins, and live skin reloads |
| **Hold My Items (HMI)** | Fully compatible with arm scaling, custom hand overlays, and simultaneous dual-hand first-person rendering |
| **Entity Model Features (EMF)** | Includes optional compatibility hook (`@Pseudo`) and safely falls back on custom multi-cube player models |
| **Sodium & ImmediatelyFast** | High-priority `ModelPart` compile hook (`priority = 900`) and standard `VertexConsumer` emission; vanilla armor models are cleanly skipped |
| **Mod Menu (Fabric)** | Automatic config screen integration when Mod Menu is present |
| **3D Skin Layers** | **Standalone replacement** — remove `skinlayers3d` when using VoxelSkin to avoid overlapping outer layers |

## Configuration

Settings are saved to `config/voxelskin.json` and can be adjusted in-game at any time:

```json
{
  "enabled": true,
  "enableHat": true,
  "enableJacket": true,
  "enableLeftSleeve": true,
  "enableRightSleeve": true,
  "enableLeftPants": true,
  "enableRightPants": true,
  "enableFirstPersonSleeves": true,
  "enableSkullBlocks": true,
  "enableSkullItems": true,
  "thicknessStyle": "FINE_RELIEF",
  "headThickness": 0.5,
  "bodyThickness": 0.32,
  "skullThickness": 0.3,
  "maxResolutionScale": 8,
  "greedyMeshing": true,
  "enableTranslucentPixels": true,
  "renderBackfacesOnTransparentInner": true,
  "alphaThreshold": 1,
  "renderDistanceLod": 20
}
```

- `thicknessStyle`: `FINE_RELIEF` (default — gently slims extrusion on 128x–512x HD skins for crisp relief) or `CLASSIC_FULL` (uniform extrusion depth across all resolutions).
- `maxResolutionScale`: `1` (64 px), `2` (128 px), `4` (256 px), or `8` (512 px).

## Building from Source

Requires **Java 25**.

```bash
./gradlew :neoforge:test :neoforge:jar :fabric:jar
```

Built JARs are written to:
- `neoforge/build/libs/voxelskin-26.3-<version>-neoforge.jar`
- `fabric/build/libs/voxelskin-26.3-<version>-fabric.jar`

## License

This project is licensed under the **GNU Lesser General Public License v3.0 or later** (`LGPL-3.0-or-later`). Full license texts are included in [LICENSE](LICENSE), [COPYING.GPL](COPYING.GPL), and the [LICENSES](LICENSES) directory.

<div align="center">

<img src="common/src/main/resources/assets/voxelskin/icon.png" alt="VoxelSkin" width="128" height="128" />

# VoxelSkin

**支持 64x～512x 高清皮肤的独立 Minecraft 3D 皮肤层渲染模组。**

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-orange?style=flat-square)](https://github.com/Speechlessmanbilibili/VoxelSkin)
[![Loaders](https://img.shields.io/badge/Loaders-NeoForge%20%7C%20Fabric-e5534b?style=flat-square)](https://github.com/Speechlessmanbilibili/VoxelSkin)
[![Java](https://img.shields.io/badge/Java-25%2B-3b82f6?style=flat-square)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-LGPL--3.0--or--later-2ea043?style=flat-square)](LICENSE)

[English](README.md) · **简体中文**

</div>

---

**VoxelSkin** 是一款轻量、零前置依赖的纯客户端 Minecraft 模组（同时支持 **NeoForge** 与 **Fabric**），可以将玩家皮肤的外层转换为清晰锐利、严丝合缝的 3D 体素立体浮雕，不仅支持原版 `64×64` 皮肤，更原生支持通过 **CustomSkinLoader** 或资源包加载的 **`128×128`**、**`256×256`** 与 **`512×512`** 高清皮肤。

不同于仅限 64×64 且附带庞大前置库的传统 3D 皮肤层模组，**VoxelSkin** 完全独立运行（单端体积约 110 KB），不依赖 Fabric API 或第三方配置库，并针对 Minecraft 26.3 的延迟提交渲染管线原生设计。

## 核心特性

- **原生多倍率高清皮肤支持（64x～512x）**：自动识别 `64×64`、`128×128`、`256×256`、`512×512` 现代皮肤及 `64×32`、`128×64` 旧版皮肤（旧版仅启用头部帽子层）；直接安全读取 CustomSkinLoader 注册的高清 `DynamicTexture` 像素，并在换肤或 `F3+T` 重载资源包后自动刷新网格。
- **共用双盒体四棱台无缝壳体**：将六个外层面的挤出空间划分为严格互不重叠的四棱台，在 12 条棱边上自然 45° 斜接并微缩内底面，在任意分辨率与厚度下都能杜绝棱边闪烁、漏缝与躯干拉长穿模。
- **2D 外表面贪婪合并与 1D 同色侧壁合并**：自动把连续外表面合并为最少数量的矩形面，并对同色侧壁做条带合并与像素中心 UV 微缩（避免抗锯齿或光影下的边缘串色）。实测常规 128×128 高清皮肤可从约 1900 面压缩至约 440 面（压缩率超过 75%），全套烘焙耗时约 1 ms。
- **半透明外层与透明内层自动补底面**：对眼镜、护目镜、头纱等半透明外层像素采用单向防闪烁侧壁策略，杜绝双面渲染下的共面闪烁；当对应位置的内层皮肤透明时自动生成外层底面，从背面观察同样立体完整。
- **全场景 3D 化覆盖**：
  - **玩家本体与界面预览**：完整支持帽子、外套、左右袖子与左右裤腿六大部位，提供可调 LOD 降级距离。
  - **第一人称 3D 手臂**：采用无状态隔离 `ModelPart` 快照统一提交，杜绝多实体与双持切换时的状态串扰。
  - **玩家头颅**：放置的头颅方块、生物或玩家佩戴的头颅以及物品栏与手持头颅全部支持 3D 帽子层，并采用独立的单部位轻量缓存。
- **零依赖原生可视化配置界面**：支持 NeoForge 模组列表内置“配置”按钮与 Fabric **Mod Menu**（可选集成、无硬依赖）；顶部状态条实时显示当前本地皮肤分辨率与烘焙面数，滑块与开关即时生效。

## 兼容说明

| 模组或运行环境 | 兼容详情 |
| :--- | :--- |
| **Minecraft** | `26.3`（纯客户端） |
| **模组加载器** | **NeoForge**（`>= 26.3`）与 **Fabric**（`>= 0.20.1`，无需 Fabric API） |
| **CustomSkinLoader** | 原生支持本地与皮肤站 128x～512x 高清皮肤、透明皮肤与动态换肤热更新 |
| **Hold My Items** | 完整兼容第一人称手臂缩放、自定义覆层与双手同时渲染 |
| **Entity Model Features** | 内置零依赖可选兼容混入，遇到多盒自定义玩家模型时自动安全回退 |
| **Sodium 与 ImmediatelyFast** | 提升部件编译混入优先级（`priority = 900`），精准跳过原版四件套护甲模型 |
| **Mod Menu（Fabric）** | 安装后自动接入配置界面入口 |
| **3D Skin Layers** | **完全独立替代**——使用 VoxelSkin 时请移除原版 `skinlayers3d`，避免两套 3D 外层叠加渲染 |

## 配置文件

首次启动后自动生成于 `config/voxelskin.json`，也可在游戏内随时可视化修改：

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

- `thicknessStyle`：可选 `FINE_RELIEF`（默认“精细浮雕”，对 128x～512x 高清皮肤适度收薄厚度以凸显细腻轮廓）或 `CLASSIC_FULL`（“经典饱满”，所有分辨率保持一致外扩深度）。
- `maxResolutionScale`：允许 3D 化的最高皮肤倍率，可选 `1`（64 px）、`2`（128 px）、`4`（256 px）或 `8`（512 px）。

## 本地构建

需要 **Java 25**。

```bash
./gradlew :neoforge:test :neoforge:jar :fabric:jar
```

编译产物分别输出于：
- `neoforge/build/libs/voxelskin-26.3-<version>-neoforge.jar`
- `fabric/build/libs/voxelskin-26.3-<version>-fabric.jar`

## 开源许可

本项目遵循 **GNU Lesser General Public License v3.0 or later**（`LGPL-3.0-or-later`）开源，完整协议正文见 [LICENSE](LICENSE)、[COPYING.GPL](COPYING.GPL) 及 [LICENSES](LICENSES) 目录。

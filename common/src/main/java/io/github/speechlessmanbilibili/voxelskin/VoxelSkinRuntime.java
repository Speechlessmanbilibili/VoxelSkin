// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin;

import io.github.speechlessmanbilibili.voxelskin.cache.SkinMeshCache;
import io.github.speechlessmanbilibili.voxelskin.config.VoxelSkinConfig;
import java.nio.file.Path;
import java.util.function.Predicate;

/**
 * VoxelSkin 跨平台客户端运行时协调器，由 NeoForge 与 Fabric 入口统一初始化。
 */
public final class VoxelSkinRuntime {
    private static volatile boolean initialized;
    private static volatile String loaderName = "Unknown";
    private static volatile boolean legacySkinLayersDetected;

    private VoxelSkinRuntime() {
    }

    public static synchronized void init(String platformName, Path configDir, Predicate<String> isModLoaded) {
        if (initialized) {
            return;
        }
        loaderName = platformName;
        VoxelSkinConfig.load(configDir);
        legacySkinLayersDetected = isModLoaded != null && isModLoaded.test(VoxelSkinConstants.LEGACY_SKINLAYERS_MOD_ID);
        initialized = true;

        VoxelSkinConstants.LOGGER.info(
                "VoxelSkin 已在 {} 客户端初始化（最高支持 {}x 皮肤倍率，默认厚度模式：{}）",
                platformName,
                VoxelSkinConfig.get().maxResolutionScale,
                VoxelSkinConfig.get().thicknessStyle);
        if (legacySkinLayersDetected) {
            VoxelSkinConstants.LOGGER.warn(
                    "检测到同时安装了原版 3D Skin Layers（{}），建议移除其中一个以免两套 3D 皮肤层叠加渲染。",
                    VoxelSkinConstants.LEGACY_SKINLAYERS_MOD_ID);
        }
    }

    public static String getLoaderName() {
        return loaderName;
    }

    public static boolean isLegacySkinLayersDetected() {
        return legacySkinLayersDetected;
    }

    /**
     * 清空全部已烘焙的皮肤 3D 网格缓存并递增几何版本号，立即触发重建。
     */
    public static void clearAllMeshes() {
        VoxelSkinConfig.markGeometryDirty();
        SkinMeshCache.clear();
    }
}

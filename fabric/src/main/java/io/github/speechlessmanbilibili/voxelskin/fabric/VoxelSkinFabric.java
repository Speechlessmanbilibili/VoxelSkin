// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.fabric;

import io.github.speechlessmanbilibili.voxelskin.VoxelSkinRuntime;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/**
 * VoxelSkin Fabric 客户端入口。
 */
public final class VoxelSkinFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        VoxelSkinRuntime.init("Fabric", loader.getConfigDir(), loader::isModLoaded);
    }
}

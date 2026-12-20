// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.neoforge;

import io.github.speechlessmanbilibili.voxelskin.VoxelSkinConstants;
import io.github.speechlessmanbilibili.voxelskin.VoxelSkinRuntime;
import io.github.speechlessmanbilibili.voxelskin.gui.VoxelSkinConfigScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * VoxelSkin NeoForge 客户端入口，同时注册原生的模组列表配置界面。
 */
@Mod(value = VoxelSkinConstants.MOD_ID, dist = Dist.CLIENT)
public final class VoxelSkinNeoForge {
    public VoxelSkinNeoForge(ModContainer modContainer) {
        VoxelSkinRuntime.init(
                "NeoForge",
                FMLPaths.CONFIGDIR.get(),
                modId -> ModList.get().isLoaded(modId));
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> new VoxelSkinConfigScreen(parent));
    }
}

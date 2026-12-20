// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.github.speechlessmanbilibili.voxelskin.gui.VoxelSkinConfigScreen;

/**
 * VoxelSkin Fabric ModMenu 配置页面入口（未安装 ModMenu 时不会加载此类，零硬依赖）。
 */
public final class VoxelSkinModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return VoxelSkinConfigScreen::new;
    }
}

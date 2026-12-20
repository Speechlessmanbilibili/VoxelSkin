// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * VoxelSkin 全局常量与共享元数据。
 */
public final class VoxelSkinConstants {
    public static final String MOD_ID = "voxelskin";
    public static final String MOD_NAME = "VoxelSkin";
    public static final String LEGACY_SKINLAYERS_MOD_ID = "skinlayers3d";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    /**
     * 标准 Minecraft 皮肤的基准宽度（像素）。高清皮肤为其正整数倍。
     */
    public static final int BASE_SKIN_WIDTH = 64;

    /**
     * 标准现代皮肤的基准高度（像素）。
     */
    public static final int BASE_SKIN_HEIGHT = 64;

    /**
     * 旧版 2:1 皮肤的基准高度（像素），仅支持头部帽子外层。
     */
    public static final int LEGACY_SKIN_HEIGHT = 32;

    /**
     * 允许处理的皮肤最大分辨率倍率上限（8 倍对应 512x512），防止异常超大图片耗尽内存。
     */
    public static final int MAX_SUPPORTED_SCALE = 8;

    private VoxelSkinConstants() {
    }
}

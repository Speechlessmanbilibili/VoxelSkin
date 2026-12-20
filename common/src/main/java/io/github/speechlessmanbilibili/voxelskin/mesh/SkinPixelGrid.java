// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mesh;

import io.github.speechlessmanbilibili.voxelskin.VoxelSkinConstants;

/**
 * 与 Minecraft 渲染层解耦的皮肤像素网格抽象，便于纯 Java 单元测试与多分辨率安全读取。
 */
public interface SkinPixelGrid {
    int width();

    int height();

    /**
     * 返回坐标 (x, y) 处的 ARGB 颜色值（高 8 位为 Alpha）。
     */
    int getArgb(int x, int y);

    default int getAlpha(int x, int y) {
        return (getArgb(x, y) >>> 24) & 0xFF;
    }

    /**
     * 解析皮肤分辨率倍率与格式信息。
     * <p>
     * 支持所有 64×N 宽度的标准 1:1 现代皮肤（如 64×64、128×128、256×256、512×512），
     * 以及 2:1 旧版皮肤（如 64×32、128×64，仅头部帽子层生效）。
     *
     * @param maxScale 允许的最大倍率上限
     * @return 合法的分辨率信息，不合法则返回 {@code null}
     */
    default SkinLayout resolveLayout(int maxScale) {
        int w = width();
        int h = height();
        if (w < VoxelSkinConstants.BASE_SKIN_WIDTH || (w % VoxelSkinConstants.BASE_SKIN_WIDTH) != 0) {
            return null;
        }
        int scale = w / VoxelSkinConstants.BASE_SKIN_WIDTH;
        int effectiveMax = Math.max(1, Math.min(VoxelSkinConstants.MAX_SUPPORTED_SCALE, maxScale));
        if (scale < 1 || scale > effectiveMax) {
            return null;
        }
        if (h == w) {
            return new SkinLayout(w, h, scale, false);
        }
        if (h == w / 2) {
            return new SkinLayout(w, h, scale, true);
        }
        return null;
    }

    /**
     * 皮肤贴图布局元数据。
     *
     * @param width   贴图宽度（像素）
     * @param height  贴图高度（像素）
     * @param scale   相对 64px 基准的整数倍率
     * @param legacy  是否为 2:1 旧版皮肤（仅头部有外层）
     */
    record SkinLayout(int width, int height, int scale, boolean legacy) {
    }

    /**
     * 基于内存整型数组的像素网格实现，供单元测试或离线拷贝使用。
     */
    final class ArrayGrid implements SkinPixelGrid {
        private final int width;
        private final int height;
        private final int[] argbPixels;

        public ArrayGrid(int width, int height, int[] argbPixels) {
            if (width <= 0 || height <= 0 || argbPixels == null || (long) width * height > argbPixels.length) {
                throw new IllegalArgumentException("无效的皮肤像素数组尺寸：" + width + "x" + height);
            }
            this.width = width;
            this.height = height;
            this.argbPixels = argbPixels;
        }

        @Override
        public int width() {
            return this.width;
        }

        @Override
        public int height() {
            return this.height;
        }

        @Override
        public int getArgb(int x, int y) {
            return this.argbPixels[y * this.width + x];
        }
    }
}

// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.speechlessmanbilibili.voxelskin.VoxelSkinConstants;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.atomic.AtomicLong;

/**
 * VoxelSkin 客户端配置项与 JSON 持久化管理。
 * <p>
 * 任何影响几何构建的参数改动都会递增 {@link #getGeometryRevision()}，
 * 以便网格缓存按需重建而不必重启游戏。
 */
public final class VoxelSkinConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final AtomicLong GEOMETRY_REVISION = new AtomicLong(1L);

    public static final float MIN_HEAD_THICKNESS = 0.15f;
    public static final float MAX_HEAD_THICKNESS = 0.85f;
    public static final float MIN_BODY_THICKNESS = 0.12f;
    public static final float MAX_BODY_THICKNESS = 0.70f;
    public static final float MIN_SKULL_THICKNESS = 0.12f;
    public static final float MAX_SKULL_THICKNESS = 0.70f;
    public static final int MIN_LOD_DISTANCE = 4;
    public static final int MAX_LOD_DISTANCE = 64;
    public static final int MIN_ALPHA_THRESHOLD = 1;
    public static final int MAX_ALPHA_THRESHOLD = 255;

    /**
     * 高清皮肤外层法向厚度的默认风格预设。
     */
    public enum ThicknessStyle {
        /**
         * 精细浮雕模式：128x 及以上高清皮肤采用贴身精致的浮雕厚度，保留细腻轮廓同时绝不臃肿。
         */
        FINE_RELIEF,
        /**
         * 经典饱满模式：无论 64x 还是 128x 均保持统一的饱满外扩厚度。
         */
        CLASSIC_FULL
    }

    private static volatile VoxelSkinConfig instance = new VoxelSkinConfig();
    private static volatile Path configPath;

    // 总开关与六大外层部位开关
    public boolean enabled = true;
    public boolean enableHat = true;
    public boolean enableJacket = true;
    public boolean enableLeftSleeve = true;
    public boolean enableRightSleeve = true;
    public boolean enableLeftPants = true;
    public boolean enableRightPants = true;

    // 第一人称手臂与玩家头颅开关
    public boolean enableFirstPersonSleeves = true;
    public boolean enableSkullBlocks = true;
    public boolean enableSkullItems = true;

    // 立体厚度与高清分辨率设置
    public ThicknessStyle thicknessStyle = ThicknessStyle.FINE_RELIEF;
    public float headThickness = 0.50f;
    public float bodyThickness = 0.32f;
    public float skullThickness = 0.30f;
    public int maxResolutionScale = 8;

    // 网格优化与透明像素设置
    public boolean greedyMeshing = true;
    public boolean enableTranslucentPixels = true;
    public boolean renderBackfacesOnTransparentInner = true;
    public int alphaThreshold = 1;

    // 性能与 LOD 切换距离（方块）
    public int renderDistanceLod = 20;

    public static VoxelSkinConfig get() {
        return instance;
    }

    public static long getGeometryRevision() {
        return GEOMETRY_REVISION.get();
    }

    /**
     * 标记几何相关配置发生变更，触发后续渲染按需重建 3D 皮肤网格。
     */
    public static void markGeometryDirty() {
        GEOMETRY_REVISION.incrementAndGet();
    }

    public static synchronized void load(Path configDir) {
        configPath = configDir.resolve(VoxelSkinConstants.MOD_ID + ".json");
        VoxelSkinConfig loaded = new VoxelSkinConfig();
        if (Files.isRegularFile(configPath)) {
            try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
                VoxelSkinConfig parsed = GSON.fromJson(reader, VoxelSkinConfig.class);
                if (parsed != null) {
                    loaded = parsed;
                }
            } catch (IOException | JsonParseException ex) {
                VoxelSkinConstants.LOGGER.warn("读取配置文件 {} 失败，已回退至默认配置", configPath, ex);
            }
        }
        loaded.sanitize();
        instance = loaded;
        markGeometryDirty();
        save();
    }

    public static synchronized void save() {
        VoxelSkinConfig current = instance;
        current.sanitize();
        if (configPath == null) {
            return;
        }
        Path tempFile = configPath.resolveSibling(configPath.getFileName() + ".tmp");
        try {
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
                GSON.toJson(current, writer);
            }
            try {
                Files.move(tempFile, configPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicEx) {
                // 部分文件系统不支持 ATOMIC_MOVE，直接将已写好的临时文件执行普通替换
                Files.move(tempFile, configPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
            }
            VoxelSkinConstants.LOGGER.warn("保存配置文件 {} 失败", configPath, ex);
        }
    }

    /**
     * 将当前配置恢复为默认值并通知几何缓存失效。
     */
    public static synchronized void resetToDefaults() {
        instance = new VoxelSkinConfig();
        markGeometryDirty();
        save();
    }

    /**
     * 规范化全部配置字段，防止手改 JSON 引入越界或空枚举值。
     */
    public void sanitize() {
        if (this.thicknessStyle == null) {
            this.thicknessStyle = ThicknessStyle.FINE_RELIEF;
        }
        this.headThickness = clamp(this.headThickness, MIN_HEAD_THICKNESS, MAX_HEAD_THICKNESS);
        this.bodyThickness = clamp(this.bodyThickness, MIN_BODY_THICKNESS, MAX_BODY_THICKNESS);
        this.skullThickness = clamp(this.skullThickness, MIN_SKULL_THICKNESS, MAX_SKULL_THICKNESS);
        this.maxResolutionScale = clampResolutionScale(this.maxResolutionScale);
        this.alphaThreshold = Math.max(MIN_ALPHA_THRESHOLD, Math.min(MAX_ALPHA_THRESHOLD, this.alphaThreshold));
        this.renderDistanceLod = Math.max(MIN_LOD_DISTANCE, Math.min(MAX_LOD_DISTANCE, this.renderDistanceLod));
    }

    /**
     * 计算指定基准厚度在当前厚度预设与皮肤分辨率倍率下的实际法向外扩值（模型单位）。
     *
     * @param baseThickness 配置中的基准外扩值（模型单位，对应 64x 与 128x 的参考尺度）
     * @param scale         皮肤分辨率倍率（1=64x，2=128x，4=256x，8=512x）
     * @return 实际法向外扩量（模型单位）
     */
    public float resolveEffectiveThickness(float baseThickness, int scale) {
        if (this.thicknessStyle == ThicknessStyle.CLASSIC_FULL || scale <= 1) {
            return baseThickness;
        }
        // 精细浮雕模式：128x 保留 92% 厚度（头帽约 0.46 单位，贴近 0.50 立方像素比例）；
        // 256x 与 512x 温和收薄，既凸显高清像素立体感又避免超高分辨率细丝显得过厚。
        if (scale == 2) {
            return Math.max(0.12f, baseThickness * 0.92f);
        }
        float factor = (float) Math.max(0.55, 1.0 / Math.pow(scale, 0.28));
        return Math.max(0.12f, baseThickness * factor);
    }

    /**
     * 供单元测试使用，替换内存中的配置快照且不写磁盘。
     */
    public static void setForTesting(VoxelSkinConfig config) {
        config.sanitize();
        instance = config;
        markGeometryDirty();
    }

    private static float clamp(float value, float min, float max) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    private static int clampResolutionScale(int value) {
        if (value <= 1) {
            return 1;
        }
        if (value <= 2) {
            return 2;
        }
        if (value <= 4) {
            return 4;
        }
        return VoxelSkinConstants.MAX_SUPPORTED_SCALE;
    }
}

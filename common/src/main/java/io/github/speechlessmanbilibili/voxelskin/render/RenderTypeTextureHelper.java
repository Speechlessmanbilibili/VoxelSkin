// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.render;

import io.github.speechlessmanbilibili.voxelskin.duck.VoxelTextureBinding;
import io.github.speechlessmanbilibili.voxelskin.mixin.RenderSetupAccessor;
import io.github.speechlessmanbilibili.voxelskin.mixin.RenderTypeAccessor;
import java.util.Map;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * 从 Minecraft 26.3 {@link RenderType} 中零反射提取主采样器（{@code Sampler0}）绑定的皮肤贴图标识。
 */
public final class RenderTypeTextureHelper {
    private static final String PRIMARY_SAMPLER = "Sampler0";

    private RenderTypeTextureHelper() {
    }

    public static @Nullable Identifier extractPrimaryTexture(@Nullable RenderType renderType) {
        if (renderType == null) {
            return null;
        }
        RenderSetup setup = ((RenderTypeAccessor) (Object) renderType).voxelskin$getState();
        if (setup == null) {
            return null;
        }
        Map<String, ?> textures = ((RenderSetupAccessor) (Object) setup).voxelskin$getTextures();
        if (textures == null) {
            return null;
        }
        Object binding = textures.get(PRIMARY_SAMPLER);
        if (binding instanceof VoxelTextureBinding textureBinding) {
            return textureBinding.voxelskin$location();
        }
        return null;
    }

    /**
     * 过滤掉僵尸、骷髅、苦力怕、猪灵与末影龙等原版非玩家生物头颅贴图，仅放行玩家皮肤与自定义高清皮肤。
     */
    public static boolean isLikelyPlayerSkinTexture(@Nullable Identifier id) {
        if (id == null) {
            return false;
        }
        if ("minecraft".equals(id.getNamespace())) {
            String path = id.getPath();
            if (path.startsWith("textures/entity/") && !path.startsWith("textures/entity/player/")) {
                return false;
            }
        }
        return true;
    }
}

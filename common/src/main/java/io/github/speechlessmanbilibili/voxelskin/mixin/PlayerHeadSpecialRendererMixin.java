// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.speechlessmanbilibili.voxelskin.render.VoxelRenderBridge;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.special.PlayerHeadSpecialRenderer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 以异常安全的 {@code try-finally} 标记玩家头颅物品栏与手持提交上下文，
 * 便于与方块及实体佩戴头颅分别应用开关配置。
 */
@Mixin(PlayerHeadSpecialRenderer.class)
public abstract class PlayerHeadSpecialRendererMixin {
    @Redirect(
            method = "submit(Lnet/minecraft/client/renderer/PlayerSkinRenderCache$RenderInfo;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/blockentity/SkullBlockRenderer;submitSkull(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/model/object/skull/SkullModelBase;Lnet/minecraft/client/renderer/rendertype/RenderType;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private void voxelskin$wrapItemSkullSubmit(
            float animationPos,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            SkullModelBase model,
            RenderType renderType,
            int outlineColor,
            @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        VoxelRenderBridge.enterSkullItemSubmit();
        try {
            SkullBlockRenderer.submitSkull(
                    animationPos, poseStack, collector, packedLight, model, renderType, outlineColor, crumblingOverlay);
        } finally {
            VoxelRenderBridge.exitSkullItemSubmit();
        }
    }
}

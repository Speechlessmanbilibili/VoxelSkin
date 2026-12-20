// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.speechlessmanbilibili.voxelskin.render.VoxelRenderBridge;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 接管本地玩家皮肤状态记录以及第一人称手臂的无状态 3D 袖子提交（完整兼容 Hold My Items）。
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void voxelskin$trackLocalPlayerSkin(
            Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        AvatarRenderer<?> self = (AvatarRenderer<?>) (Object) this;
        boolean slim = ((PlayerModelAccessor) self.getModel()).voxelskin$isSlim();
        VoxelRenderBridge.trackLocalPlayerSkin(entity, state, slim);
    }

    @Redirect(
            method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Lnet/minecraft/client/model/geom/ModelPart;Z)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModelPart(Lnet/minecraft/client/model/geom/ModelPart;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IILnet/minecraft/client/renderer/texture/UvMapping;)V"))
    private void voxelskin$submitFirstPersonHand(
            SubmitNodeCollector collector,
            ModelPart submittedArm,
            PoseStack submittedPoseStack,
            RenderType renderType,
            int submittedLight,
            int submittedOverlay,
            @Nullable UvMapping uvMapping,
            PoseStack handPoseStack,
            SubmitNodeCollector handCollector,
            int handLight,
            Identifier skinTexture,
            ModelPart handArm,
            boolean sleeveVisible) {
        AvatarRenderer<?> self = (AvatarRenderer<?>) (Object) this;
        PlayerModel model = self.getModel();
        boolean slim = ((PlayerModelAccessor) model).voxelskin$isSlim();
        VoxelRenderBridge.submitFirstPersonHand(
                collector,
                model,
                slim,
                submittedArm,
                submittedPoseStack,
                renderType,
                submittedLight,
                submittedOverlay,
                uvMapping,
                skinTexture,
                sleeveVisible);
    }
}

// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import io.github.speechlessmanbilibili.voxelskin.render.VoxelRenderBridge;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在每次玩家模型姿态结算完毕后，为当前 {@link AvatarRenderState} 绑定六个外层部件的 3D 网格。
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Shadow
    @Final
    private boolean slim;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
            at = @At("TAIL"))
    private void voxelskin$bindOuterLayers(AvatarRenderState state, CallbackInfo ci) {
        VoxelRenderBridge.applyPlayerOuterLayers((PlayerModel) (Object) this, this.slim, state);
    }
}

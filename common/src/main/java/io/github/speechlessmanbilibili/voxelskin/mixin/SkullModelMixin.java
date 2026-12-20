// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import io.github.speechlessmanbilibili.voxelskin.render.VoxelRenderBridge;
import net.minecraft.client.model.object.skull.SkullModel;
import net.minecraft.client.model.object.skull.SkullModelBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在头颅模型姿态更新后，将状态对象携带的 3D 帽子网格绑定到头颅 {@code hat} 部件。
 */
@Mixin(SkullModel.class)
public abstract class SkullModelMixin {
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/model/object/skull/SkullModelBase$State;)V",
            at = @At("TAIL"))
    private void voxelskin$applySkullHat(SkullModelBase.State state, CallbackInfo ci) {
        VoxelRenderBridge.applySkullHatLayer((SkullModel) (Object) this, state);
    }
}

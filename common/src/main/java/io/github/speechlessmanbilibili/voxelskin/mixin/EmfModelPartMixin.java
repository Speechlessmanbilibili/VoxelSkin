// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.speechlessmanbilibili.voxelskin.duck.VoxelModelPart;
import io.github.speechlessmanbilibili.voxelskin.mesh.BakedVoxelMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Entity Model Features (EMF) 可选兼容混入（零编译与运行期硬依赖）。
 * <p>
 * EMF 的 {@code EMFModelPart} 自行遍历 {@code cubes} 而不调用父类私有 {@code ModelPart.compile}，
 * 因此在此同步拦截其 {@code compile} 方法，确保安装 EMF 时 3D 皮肤层依然正常渲染。
 */
@Pseudo
@Mixin(targets = "traben.entity_model_features.models.parts.EMFModelPart", priority = 900)
public abstract class EmfModelPartMixin {
    @Inject(
            method = "compile(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void voxelskin$compileEmfInjectedMesh(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color,
            CallbackInfo ci) {
        if ((Object) this instanceof VoxelModelPart voxelPart) {
            BakedVoxelMesh mesh = voxelPart.voxelskin$getInjectedMesh();
            if (mesh != null && voxelPart.voxelskin$getCubes().size() == 1) {
                mesh.render(pose, consumer, packedLight, packedOverlay, color);
                ci.cancel();
            }
        }
    }
}

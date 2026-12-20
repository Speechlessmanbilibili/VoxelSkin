// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.speechlessmanbilibili.voxelskin.duck.VoxelModelPart;
import io.github.speechlessmanbilibili.voxelskin.mesh.BakedVoxelMesh;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截 {@link ModelPart} 的几何编译阶段，用 3D 体素网格无缝替换外层立方体，同时完整保留父子变换与子部件递归。
 */
@Mixin(value = ModelPart.class, priority = 900)
public abstract class ModelPartMixin implements VoxelModelPart {
    @Shadow
    @Final
    private List<ModelPart.Cube> cubes;

    @Shadow
    @Final
    private Map<String, ModelPart> children;

    @Unique
    private @Nullable BakedVoxelMesh voxelskin$injectedMesh;

    @Override
    public void voxelskin$setInjectedMesh(@Nullable BakedVoxelMesh mesh) {
        this.voxelskin$injectedMesh = mesh;
    }

    @Override
    public @Nullable BakedVoxelMesh voxelskin$getInjectedMesh() {
        return this.voxelskin$injectedMesh;
    }

    @Override
    public List<ModelPart.Cube> voxelskin$getCubes() {
        return this.cubes;
    }

    @Override
    public Map<String, ModelPart> voxelskin$getChildren() {
        return this.children;
    }

    @Inject(
            method = "compile(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At("HEAD"),
            cancellable = true)
    private void voxelskin$compileInjectedMesh(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color,
            CallbackInfo ci) {
        // 仅当部件严格为原版单盒外层结构时替换，避免误画护甲空外层或破坏 EMF 与 CEM 自定义多盒资源包模型
        if (this.voxelskin$injectedMesh != null && this.cubes.size() == 1) {
            this.voxelskin$injectedMesh.render(pose, consumer, packedLight, packedOverlay, color);
            ci.cancel();
        }
    }
}

// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.duck;

import io.github.speechlessmanbilibili.voxelskin.mesh.BakedVoxelMesh;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;

/**
 * 注入到 {@link ModelPart} 的扩展接口，用于在绘制单个外层部件时按需替换其立方体编译阶段。
 */
public interface VoxelModelPart {
    void voxelskin$setInjectedMesh(@Nullable BakedVoxelMesh mesh);

    @Nullable
    BakedVoxelMesh voxelskin$getInjectedMesh();

    List<ModelPart.Cube> voxelskin$getCubes();

    Map<String, ModelPart> voxelskin$getChildren();
}

// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.duck;

import io.github.speechlessmanbilibili.voxelskin.mesh.BakedVoxelMesh;
import org.jetbrains.annotations.Nullable;

/**
 * 注入到 {@code SkullModelBase.State} 的扩展接口，为每个头颅提交命令独立携带 3D 帽子网格。
 */
public interface VoxelSkullModelState {
    void voxelskin$setSkullHatMesh(@Nullable BakedVoxelMesh mesh);

    @Nullable
    BakedVoxelMesh voxelskin$getSkullHatMesh();
}

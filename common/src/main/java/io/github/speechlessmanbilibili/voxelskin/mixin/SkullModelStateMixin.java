// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import io.github.speechlessmanbilibili.voxelskin.duck.VoxelSkullModelState;
import io.github.speechlessmanbilibili.voxelskin.mesh.BakedVoxelMesh;
import net.minecraft.client.model.object.skull.SkullModelBase;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 为 {@link SkullModelBase.State} 扩展 3D 帽子网格存储字段。
 */
@Mixin(SkullModelBase.State.class)
public abstract class SkullModelStateMixin implements VoxelSkullModelState {
    @Unique
    private @Nullable BakedVoxelMesh voxelskin$skullHatMesh;

    @Override
    public void voxelskin$setSkullHatMesh(@Nullable BakedVoxelMesh mesh) {
        this.voxelskin$skullHatMesh = mesh;
    }

    @Override
    public @Nullable BakedVoxelMesh voxelskin$getSkullHatMesh() {
        return this.voxelskin$skullHatMesh;
    }
}

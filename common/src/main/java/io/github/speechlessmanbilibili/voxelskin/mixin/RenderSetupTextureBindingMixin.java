// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import io.github.speechlessmanbilibili.voxelskin.duck.VoxelTextureBinding;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 为包私有记录类 {@code RenderSetup$TextureBinding} 暴露只读贴图标识。
 */
@Mixin(targets = "net.minecraft.client.renderer.rendertype.RenderSetup$TextureBinding")
public abstract class RenderSetupTextureBindingMixin implements VoxelTextureBinding {
    @Shadow
    @Final
    private Identifier location;

    @Override
    public Identifier voxelskin$location() {
        return this.location;
    }
}

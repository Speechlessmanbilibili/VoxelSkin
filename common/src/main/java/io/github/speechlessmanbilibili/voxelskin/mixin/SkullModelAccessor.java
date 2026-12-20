// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.skull.SkullModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问 {@link SkullModel} 受保护的 {@code head} 部件。
 */
@Mixin(SkullModel.class)
public interface SkullModelAccessor {
    @Accessor("head")
    ModelPart voxelskin$getHead();
}

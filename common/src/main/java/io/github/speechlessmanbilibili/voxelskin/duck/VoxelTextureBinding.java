// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.duck;

import net.minecraft.resources.Identifier;

/**
 * 注入到包私有类 {@code RenderSetup$TextureBinding} 的只读接口，零反射读取 {@link Identifier}。
 */
public interface VoxelTextureBinding {
    Identifier voxelskin$location();
}

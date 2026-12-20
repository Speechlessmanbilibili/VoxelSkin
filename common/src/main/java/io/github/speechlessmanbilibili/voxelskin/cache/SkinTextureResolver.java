// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.cache;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.speechlessmanbilibili.voxelskin.VoxelSkinConstants;
import io.github.speechlessmanbilibili.voxelskin.mesh.SkinPixelGrid;
import io.github.speechlessmanbilibili.voxelskin.mixin.TextureManagerAccessor;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * 双通道高清皮肤像素读取器。
 * <ul>
 *     <li>通道 A（动态皮肤）：直接从 {@link DynamicTexture#getPixels()} 借用读取 Mojang 与
 *         CustomSkinLoader 下载并注册的高清皮肤（支持 64x、128x、256x、512x），不接管也不关闭外部图像；</li>
 *     <li>通道 B（内置与资源包皮肤）：从 {@link net.minecraft.server.packs.resources.ResourceManager}
 *         临时解码读取，并在 {@link ResolvedSkin#close()} 时立即释放原生内存。</li>
 * </ul>
 */
public final class SkinTextureResolver {
    private SkinTextureResolver() {
    }

    public static ResolvedSkin resolve(Identifier textureId) {
        if (textureId == null) {
            return ResolvedSkin.UNSUPPORTED;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return ResolvedSkin.LOADING;
        }

        // 先通过 TextureManager 内部映射非侵入查询，避免触发对未就绪贴图的隐式注册
        AbstractTexture registered =
                ((TextureManagerAccessor) minecraft.getTextureManager()).voxelskin$getByPath().get(textureId);
        if (registered instanceof DynamicTexture dynamicTexture) {
            NativeImage pixels = dynamicTexture.getPixels();
            if (pixels == null || pixels.isClosed()) {
                return ResolvedSkin.LOADING;
            }
            return new ResolvedSkin(new NativeImagePixelGrid(pixels), false, null);
        }

        // 资源包与原版默认皮肤（Steve 与 Alex 等）走 ResourceManager 读取
        Optional<Resource> resource = minecraft.getResourceManager().getResource(textureId);
        if (resource.isPresent()) {
            try (InputStream stream = resource.get().open()) {
                NativeImage decoded = NativeImage.read(stream);
                return new ResolvedSkin(new NativeImagePixelGrid(decoded), false, decoded);
            } catch (IOException ex) {
                VoxelSkinConstants.LOGGER.debug("读取资源包皮肤 {} 失败", textureId, ex);
                return ResolvedSkin.UNSUPPORTED;
            }
        }

        // 尚未注册到 TextureManager 且不在资源包内，通常表示网络皮肤或 CustomSkinLoader 仍在异步下载中
        if (registered == null) {
            return ResolvedSkin.LOADING;
        }

        // 遇到未知自定义 AbstractTexture 实现且无资源包回退，安全退回原版扁平皮肤
        return ResolvedSkin.UNSUPPORTED;
    }

    /**
     * 解析结果包装；仅当持有临时解码的 {@link NativeImage} 时在 {@link #close()} 中释放。
     */
    public static final class ResolvedSkin implements AutoCloseable {
        public static final ResolvedSkin LOADING = new ResolvedSkin(null, true, null);
        public static final ResolvedSkin UNSUPPORTED = new ResolvedSkin(null, false, null);

        private final SkinPixelGrid grid;
        private final boolean loading;
        private final NativeImage ownedImage;

        ResolvedSkin(SkinPixelGrid grid, boolean loading, NativeImage ownedImage) {
            this.grid = grid;
            this.loading = loading;
            this.ownedImage = ownedImage;
        }

        public SkinPixelGrid grid() {
            return this.grid;
        }

        public boolean isLoading() {
            return this.loading;
        }

        @Override
        public void close() {
            if (this.ownedImage != null && !this.ownedImage.isClosed()) {
                this.ownedImage.close();
            }
        }
    }

    /**
     * 对 Minecraft 26.3 {@link NativeImage} 的零拷贝像素视图。
     * <p>
     * 26.3 的 {@link NativeImage#getPixel(int, int)} 直接返回标准 ARGB（高 8 位为 Alpha）。
     */
    private static final class NativeImagePixelGrid implements SkinPixelGrid {
        private final NativeImage image;

        NativeImagePixelGrid(NativeImage image) {
            this.image = image;
        }

        @Override
        public int width() {
            return this.image.getWidth();
        }

        @Override
        public int height() {
            return this.image.getHeight();
        }

        @Override
        public int getArgb(int x, int y) {
            return this.image.getPixel(x, y);
        }
    }
}

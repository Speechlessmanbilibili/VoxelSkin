// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mixin;

import io.github.speechlessmanbilibili.voxelskin.cache.SkinMeshCache;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 监听贴图注册、释放与重载，使 CustomSkinLoader 动态换肤或 F3+T 资源包重载时自动刷新 3D 网格缓存。
 */
@Mixin(TextureManager.class)
public abstract class TextureManagerMixin {
    @Inject(
            method = "register(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/renderer/texture/AbstractTexture;)V",
            at = @At("TAIL"))
    private void voxelskin$onRegister(Identifier id, AbstractTexture texture, CallbackInfo ci) {
        SkinMeshCache.invalidate(id);
    }

    @Inject(
            method = "registerAndLoad(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/renderer/texture/ReloadableTexture;)V",
            at = @At("TAIL"))
    private void voxelskin$onRegisterAndLoad(Identifier id, ReloadableTexture texture, CallbackInfo ci) {
        SkinMeshCache.invalidate(id);
    }

    @Inject(
            method = "release(Lnet/minecraft/resources/Identifier;)V",
            at = @At("TAIL"))
    private void voxelskin$onRelease(Identifier id, CallbackInfo ci) {
        SkinMeshCache.invalidate(id);
    }

    @Inject(
            method = "reload(Lnet/minecraft/server/packs/resources/PreparableReloadListener$SharedState;Ljava/util/concurrent/Executor;Lnet/minecraft/server/packs/resources/PreparableReloadListener$PreparationBarrier;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;",
            at = @At("RETURN"),
            cancellable = true)
    private void voxelskin$onReload(
            PreparableReloadListener.SharedState sharedState,
            Executor backgroundExecutor,
            PreparableReloadListener.PreparationBarrier barrier,
            Executor gameExecutor,
            CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        CompletableFuture<Void> original = cir.getReturnValue();
        if (original != null) {
            cir.setReturnValue(original.thenRun(SkinMeshCache::clear));
        } else {
            SkinMeshCache.clear();
        }
    }

    @Inject(method = "close()V", at = @At("HEAD"))
    private void voxelskin$onClose(CallbackInfo ci) {
        SkinMeshCache.clear();
    }
}

// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.cache;

import io.github.speechlessmanbilibili.voxelskin.VoxelSkinConstants;
import io.github.speechlessmanbilibili.voxelskin.config.VoxelSkinConfig;
import io.github.speechlessmanbilibili.voxelskin.mesh.BakedVoxelMesh;
import io.github.speechlessmanbilibili.voxelskin.mesh.SkinMeshSet;
import io.github.speechlessmanbilibili.voxelskin.mesh.VoxelMeshBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * 皮肤 3D 网格共享 LRU 缓存。
 * <p>
 * 玩家本体按（贴图 {@link Identifier}、手臂宽细）共享整套六部位网格；
 * 玩家头颅使用独立的轻量单部位缓存，仅烘焙帽子外层，避免装饰性头颅产生多余计算与内存占用。
 */
public final class SkinMeshCache {
    private static final int MAX_PLAYER_ENTRIES = 256;
    private static final int MAX_SKULL_ENTRIES = 256;

    private record CacheKey(Identifier textureId, boolean slim) {
    }

    private record CacheEntry(@Nullable SkinMeshSet meshSet, long geometryRevision, boolean unsupported) {
    }

    private record SkullCacheEntry(@Nullable BakedVoxelMesh skullHat, long geometryRevision, boolean unsupported) {
    }

    private static final Map<CacheKey, CacheEntry> CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CacheKey, CacheEntry> eldest) {
            return size() > MAX_PLAYER_ENTRIES;
        }
    };

    private static final Map<Identifier, SkullCacheEntry> SKULL_CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Identifier, SkullCacheEntry> eldest) {
            return size() > MAX_SKULL_ENTRIES;
        }
    };

    private static volatile @Nullable SkinMeshSet lastLocalPlayerMesh;

    private SkinMeshCache() {
    }

    /**
     * 获取或按需构建指定皮肤贴图的完整玩家 3D 网格集合。
     */
    public static @Nullable SkinMeshSet getOrBuild(@Nullable Identifier textureId, boolean slim) {
        if (textureId == null) {
            return null;
        }
        VoxelSkinConfig config = VoxelSkinConfig.get();
        if (!config.enabled) {
            return null;
        }
        long revision = VoxelSkinConfig.getGeometryRevision();
        CacheKey key = new CacheKey(textureId, slim);

        synchronized (CACHE) {
            CacheEntry existing = CACHE.get(key);
            if (existing != null && existing.geometryRevision == revision) {
                return existing.unsupported ? null : existing.meshSet;
            }
        }

        try (SkinTextureResolver.ResolvedSkin resolved = SkinTextureResolver.resolve(textureId)) {
            if (resolved.isLoading()) {
                return null;
            }
            if (resolved.grid() == null) {
                putPlayerEntry(key, new CacheEntry(null, revision, true));
                return null;
            }
            SkinMeshSet built = VoxelMeshBuilder.buildSkinSet(resolved.grid(), slim, config, revision);
            if (built == null) {
                putPlayerEntry(key, new CacheEntry(null, revision, true));
                return null;
            }
            putPlayerEntry(key, new CacheEntry(built, revision, false));
            // 同步预热同贴图的头颅缓存，减少头颅首次出现时的二次解析
            putSkullEntry(textureId, new SkullCacheEntry(built.skullHat(), revision, false));
            return built;
        } catch (RuntimeException ex) {
            VoxelSkinConstants.LOGGER.warn("构建皮肤 {} 的 3D 网格失败，已安全回退原版渲染", textureId, ex);
            putPlayerEntry(key, new CacheEntry(null, revision, true));
            return null;
        }
    }

    /**
     * 仅为玩家头颅获取或按需构建单个 3D 帽子网格。
     */
    public static @Nullable BakedVoxelMesh getOrBuildSkullHat(@Nullable Identifier textureId) {
        if (textureId == null) {
            return null;
        }
        VoxelSkinConfig config = VoxelSkinConfig.get();
        if (!config.enabled) {
            return null;
        }
        long revision = VoxelSkinConfig.getGeometryRevision();

        synchronized (SKULL_CACHE) {
            SkullCacheEntry existing = SKULL_CACHE.get(textureId);
            if (existing != null && existing.geometryRevision == revision) {
                return existing.unsupported ? null : existing.skullHat;
            }
        }

        // 若该皮肤已存在于玩家缓存中，先释放玩家缓存锁再写入头颅缓存，避免嵌套加锁
        BakedVoxelMesh reusedFromPlayer = null;
        synchronized (CACHE) {
            CacheEntry classic = CACHE.get(new CacheKey(textureId, false));
            if (classic != null && classic.geometryRevision == revision && !classic.unsupported && classic.meshSet != null) {
                reusedFromPlayer = classic.meshSet.skullHat();
            } else {
                CacheEntry slim = CACHE.get(new CacheKey(textureId, true));
                if (slim != null && slim.geometryRevision == revision && !slim.unsupported && slim.meshSet != null) {
                    reusedFromPlayer = slim.meshSet.skullHat();
                }
            }
        }
        if (reusedFromPlayer != null) {
            putSkullEntry(textureId, new SkullCacheEntry(reusedFromPlayer, revision, false));
            return reusedFromPlayer;
        }

        try (SkinTextureResolver.ResolvedSkin resolved = SkinTextureResolver.resolve(textureId)) {
            if (resolved.isLoading()) {
                return null;
            }
            if (resolved.grid() == null) {
                putSkullEntry(textureId, new SkullCacheEntry(null, revision, true));
                return null;
            }
            BakedVoxelMesh skullHat = VoxelMeshBuilder.buildSkullHat(resolved.grid(), config);
            if (skullHat == null) {
                putSkullEntry(textureId, new SkullCacheEntry(null, revision, true));
                return null;
            }
            putSkullEntry(textureId, new SkullCacheEntry(skullHat, revision, false));
            return skullHat;
        } catch (RuntimeException ex) {
            VoxelSkinConstants.LOGGER.warn("构建头颅皮肤 {} 的 3D 帽子网格失败，已安全回退原版渲染", textureId, ex);
            putSkullEntry(textureId, new SkullCacheEntry(null, revision, true));
            return null;
        }
    }

    /**
     * 记录当前本地玩家最近使用的皮肤网格，供配置界面状态栏展示分辨率与面数。
     */
    public static void recordLocalPlayerMesh(@Nullable SkinMeshSet meshSet) {
        lastLocalPlayerMesh = meshSet;
    }

    public static @Nullable SkinMeshSet getLastLocalPlayerMesh() {
        return lastLocalPlayerMesh;
    }

    /**
     * 当贴图被 {@code TextureManager} 重新注册或释放时，立即失效对应缓存条目（兼容 CustomSkinLoader 热重载）。
     */
    public static void invalidate(@Nullable Identifier textureId) {
        if (textureId == null) {
            return;
        }
        synchronized (CACHE) {
            CACHE.remove(new CacheKey(textureId, false));
            CACHE.remove(new CacheKey(textureId, true));
        }
        synchronized (SKULL_CACHE) {
            SKULL_CACHE.remove(textureId);
        }
    }

    public static void clear() {
        synchronized (CACHE) {
            CACHE.clear();
        }
        synchronized (SKULL_CACHE) {
            SKULL_CACHE.clear();
        }
        lastLocalPlayerMesh = null;
    }

    public static CacheStats snapshotStats() {
        long currentRevision = VoxelSkinConfig.getGeometryRevision();
        int validCount = 0;
        int totalQuads = 0;
        synchronized (CACHE) {
            for (CacheEntry entry : CACHE.values()) {
                if (entry.geometryRevision == currentRevision && !entry.unsupported && entry.meshSet != null) {
                    validCount++;
                    totalQuads += entry.meshSet.totalPlayerQuads();
                }
            }
        }
        synchronized (SKULL_CACHE) {
            for (SkullCacheEntry entry : SKULL_CACHE.values()) {
                if (entry.geometryRevision == currentRevision && !entry.unsupported && entry.skullHat != null) {
                    totalQuads += entry.skullHat.quadCount();
                }
            }
        }
        return new CacheStats(validCount, totalQuads);
    }

    public record CacheStats(int cachedSkinCount, int totalBakedQuads) {
    }

    private static void putPlayerEntry(CacheKey key, CacheEntry entry) {
        synchronized (CACHE) {
            CACHE.put(key, entry);
        }
    }

    private static void putSkullEntry(Identifier id, SkullCacheEntry entry) {
        synchronized (SKULL_CACHE) {
            SKULL_CACHE.put(id, entry);
        }
    }
}

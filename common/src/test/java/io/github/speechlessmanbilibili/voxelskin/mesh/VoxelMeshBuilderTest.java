// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.speechlessmanbilibili.voxelskin.config.VoxelSkinConfig;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * VoxelSkin 高清 3D 网格引擎全覆盖几何与配置测试。
 */
class VoxelMeshBuilderTest {

    @Test
    void edgeAdjacencyIsStrictInvolutionAndSharesExact3dEndpoints() {
        SkinPartSpec[] specs = {
            SkinPartSpec.HAT,
            SkinPartSpec.JACKET,
            SkinPartSpec.LEFT_SLEEVE_CLASSIC,
            SkinPartSpec.RIGHT_SLEEVE_SLIM
        };
        for (SkinPartSpec spec : specs) {
            for (int scale : new int[] {1, 2, 4}) {
                int w = spec.width() * scale;
                int h = spec.height() * scale;
                int d = spec.depth() * scale;
                SkinFace.BoxBounds box = new SkinFace.BoxBounds(
                                spec.originX(),
                                spec.originY(),
                                spec.originZ(),
                                spec.originX() + spec.width(),
                                spec.originY() + spec.height(),
                                spec.originZ() + spec.depth())
                        .inflated(0.5f);

                for (SkinFace face : SkinFace.values()) {
                    int gw = face.gridWidth(w, h, d);
                    int gh = face.gridHeight(w, h, d);
                    for (int edge = 0; edge < 4; edge++) {
                        int count = (edge == SkinFace.EDGE_LEFT || edge == SkinFace.EDGE_RIGHT) ? gh : gw;
                        for (int idx = 0; idx < count; idx++) {
                            int gu = switch (edge) {
                                case SkinFace.EDGE_LEFT -> 0;
                                case SkinFace.EDGE_RIGHT -> gw - 1;
                                default -> idx;
                            };
                            int gv = switch (edge) {
                                case SkinFace.EDGE_TOP -> 0;
                                case SkinFace.EDGE_BOTTOM -> gh - 1;
                                default -> idx;
                            };
                            SkinFace.NeighborPixel nb = face.acrossEdge(edge, gu, gv, w, h, d);
                            int ngw = nb.face().gridWidth(w, h, d);
                            int ngh = nb.face().gridHeight(w, h, d);
                            assertTrue(nb.gu() >= 0 && nb.gu() < ngw, "邻接 gu 越界：" + face + " edge=" + edge);
                            assertTrue(nb.gv() >= 0 && nb.gv() < ngh, "邻接 gv 越界：" + face + " edge=" + edge);

                            boolean foundInverse = false;
                            for (int backEdge = 0; backEdge < 4; backEdge++) {
                                boolean onBoundary = switch (backEdge) {
                                    case SkinFace.EDGE_LEFT -> nb.gu() == 0;
                                    case SkinFace.EDGE_RIGHT -> nb.gu() == ngw - 1;
                                    case SkinFace.EDGE_TOP -> nb.gv() == 0;
                                    case SkinFace.EDGE_BOTTOM -> nb.gv() == ngh - 1;
                                    default -> false;
                                };
                                if (!onBoundary) {
                                    continue;
                                }
                                SkinFace.NeighborPixel back = nb.face().acrossEdge(backEdge, nb.gu(), nb.gv(), w, h, d);
                                if (back.face() == face && back.gu() == gu && back.gv() == gv) {
                                    foundInverse = true;
                                    float[] aMid = edgeMidpoint(face, box, edge, gu, gv, gw, gh);
                                    float[] bMid = edgeMidpoint(nb.face(), box, backEdge, nb.gu(), nb.gv(), ngw, ngh);
                                    assertEquals(aMid[0], bMid[0], 1e-4f, "棱边中点 X 不重合");
                                    assertEquals(aMid[1], bMid[1], 1e-4f, "棱边中点 Y 不重合");
                                    assertEquals(aMid[2], bMid[2], 1e-4f, "棱边中点 Z 不重合");
                                    break;
                                }
                            }
                            assertTrue(foundInverse, "棱边映射非互逆：" + face + " edge=" + edge + " -> " + nb);
                        }
                    }
                }
            }
        }
    }

    @Test
    void fullyOpaque128xHatCollapsesToExactlySixQuadsWithGreedyMeshing() {
        int size = 128;
        int[] pixels = new int[size * size];
        Arrays.fill(pixels, 0xFF336699);
        SkinPixelGrid grid = new SkinPixelGrid.ArrayGrid(size, size, pixels);

        VoxelSkinConfig cfg = new VoxelSkinConfig();
        cfg.greedyMeshing = true;
        SkinMeshSet set = VoxelMeshBuilder.buildSkinSet(grid, false, cfg, 1L);
        assertNotNull(set);
        assertEquals(2, set.layout().scale());
        assertEquals(6, set.hat().quadCount(), "全不透明包裹且内层不透明时贪婪合并应只输出 6 个外表面");
        assertEquals(6, set.jacket().quadCount());
        assertEquals(6, set.leftSleeve().quadCount());
        assertEquals(6, set.rightSleeve().quadCount());
        assertEquals(6, set.leftPants().quadCount());
        assertEquals(6, set.rightPants().quadCount());

        // 当头部与头颅厚度一致时应直接复用同一个帽子网格实例
        cfg.skullThickness = cfg.headThickness;
        SkinMeshSet sharedHatSet = VoxelMeshBuilder.buildSkinSet(grid, false, cfg, 2L);
        assertNotNull(sharedHatSet);
        assertSame(sharedHatSet.hat(), sharedHatSet.skullHat());

        // 头颅单部位构建器应输出与完整构建一致的面数与有效几何
        BakedVoxelMesh singleSkull = VoxelMeshBuilder.buildSkullHat(grid, cfg);
        assertNotNull(singleSkull);
        assertEquals(6, singleSkull.quadCount());
        verifyAllQuadsValid(singleSkull);
    }

    @Test
    void supportsAllStandardResolutionsAndRejectsInvalidRatios() {
        VoxelSkinConfig cfg = new VoxelSkinConfig();
        cfg.maxResolutionScale = 8;

        for (int scale : new int[] {1, 2, 4, 8}) {
            int w = 64 * scale;
            int[] px = new int[w * w];
            // 在 64x、128x、256x 与 512x 帽子正面点亮一颗独立像素
            int hatFrontX = (32 + 8) * scale;
            int hatFrontY = 8 * scale;
            px[hatFrontY * w + hatFrontX] = 0xFFFFAA00;
            SkinMeshSet set = VoxelMeshBuilder.buildSkinSet(new SkinPixelGrid.ArrayGrid(w, w, px), true, cfg, 1L);
            assertNotNull(set, "应支持倍率 " + scale);
            assertEquals(scale, set.layout().scale());
            assertTrue(set.hat().quadCount() > 0);
            verifyAllQuadsValid(set.hat());
        }

        // 旧版 2:1 高清皮肤（128×64）：仅头部帽子有效，其余部位为空
        int[] legacy128 = new int[128 * 64];
        legacy128[16 * 128 + 80] = 0xFF00FF88;
        SkinMeshSet legacySet =
                VoxelMeshBuilder.buildSkinSet(new SkinPixelGrid.ArrayGrid(128, 64, legacy128), false, cfg, 1L);
        assertNotNull(legacySet);
        assertTrue(legacySet.layout().legacy());
        assertTrue(legacySet.hat().quadCount() > 0);
        assertTrue(legacySet.jacket().isEmpty());
        verifyAllQuadsValid(legacySet.hat());

        // 非法尺寸应安全返回 null
        assertNull(VoxelMeshBuilder.buildSkinSet(new SkinPixelGrid.ArrayGrid(100, 100, new int[100 * 100]), false, cfg, 1L));
        assertNull(VoxelMeshBuilder.buildSkinSet(new SkinPixelGrid.ArrayGrid(64, 128, new int[64 * 128]), false, cfg, 1L));

        // 超过配置的 maxResolutionScale 上限时应安全跳过
        cfg.maxResolutionScale = 2;
        assertNull(VoxelMeshBuilder.buildSkinSet(new SkinPixelGrid.ArrayGrid(256, 256, new int[256 * 256]), false, cfg, 1L));
    }

    @Test
    void translucentNeighborsAvoidCoplanarZFightingAndRespectInnerTransparency() {
        int size = 128;
        int[] pixels = new int[size * size];
        int faceU = (32 + 8) * 2;
        int faceV = 8 * 2;
        int x = faceU + 4;
        int y = faceV + 4;
        pixels[y * size + x] = 0xFFFF0000;       // 实心红
        pixels[y * size + (x + 1)] = 0x8000FF00; // 半透明绿（alpha=128）
        pixels[y * size + (x + 2)] = 0x800000FF; // 不同色但同 Alpha 半透明蓝（alpha=128）

        VoxelSkinConfig cfg = new VoxelSkinConfig();
        cfg.greedyMeshing = false;
        cfg.enableTranslucentPixels = true;
        cfg.renderBackfacesOnTransparentInner = true;

        SkinMeshSet transparentInner =
                VoxelMeshBuilder.buildSkinSet(new SkinPixelGrid.ArrayGrid(size, size, pixels), false, cfg, 1L);
        assertNotNull(transparentInner);
        // 实心红：外 1 + 底 1 + 4 侧壁（含朝向半透明绿）= 6
        // 半透明绿：外 1 + 底 1 + 上下 2 侧壁（左贴实心剔除、右贴同 Alpha 半透明剔除防 Z-fighting）= 4
        // 半透明蓝：外 1 + 底 1 + 上下右 3 侧壁（左贴同 Alpha 半透明剔除）= 5
        assertEquals(15, transparentInner.hat().quadCount());
        verifyAllQuadsValid(transparentInner.hat());

        // 提高半透明绿的 Alpha 至 200（> 128），相邻共享平面只应由半透明绿单向增加 1 个侧壁（15 -> 16），绝不双面共面
        pixels[y * size + (x + 1)] = 0xC800FF00;
        SkinMeshSet asymmetricTranslucent =
                VoxelMeshBuilder.buildSkinSet(new SkinPixelGrid.ArrayGrid(size, size, pixels), false, cfg, 2L);
        assertNotNull(asymmetricTranslucent);
        assertEquals(16, asymmetricTranslucent.hat().quadCount());
        verifyAllQuadsValid(asymmetricTranslucent.hat());

        // 把对应内层头皮的三个像素填满不透明色，三个底面应全部剔除（16 -> 13）
        int innerU = 8 * 2;
        int innerV = 8 * 2;
        pixels[(innerV + 4) * size + (innerU + 4)] = 0xFFCCCCCC;
        pixels[(innerV + 4) * size + (innerU + 5)] = 0xFFCCCCCC;
        pixels[(innerV + 4) * size + (innerU + 6)] = 0xFFCCCCCC;
        SkinMeshSet opaqueInner =
                VoxelMeshBuilder.buildSkinSet(new SkinPixelGrid.ArrayGrid(size, size, pixels), false, cfg, 3L);
        assertNotNull(opaqueInner);
        assertEquals(13, opaqueInner.hat().quadCount());
        verifyAllQuadsValid(opaqueInner.hat());
    }

    @Test
    void configPersistenceRoundTripAndSanitization(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("voxelskin.json");
        Files.writeString(file, """
                {
                  "enabled": true,
                  "headThickness": 99.0,
                  "bodyThickness": -5.0,
                  "maxResolutionScale": 3,
                  "renderDistanceLod": 999,
                  "alphaThreshold": 0,
                  "thicknessStyle": null
                }
                """);
        VoxelSkinConfig.load(tempDir);
        VoxelSkinConfig cfg = VoxelSkinConfig.get();
        assertEquals(VoxelSkinConfig.MAX_HEAD_THICKNESS, cfg.headThickness, 1e-6f);
        assertEquals(VoxelSkinConfig.MIN_BODY_THICKNESS, cfg.bodyThickness, 1e-6f);
        assertEquals(4, cfg.maxResolutionScale);
        assertEquals(VoxelSkinConfig.MAX_LOD_DISTANCE, cfg.renderDistanceLod);
        assertEquals(VoxelSkinConfig.MIN_ALPHA_THRESHOLD, cfg.alphaThreshold);
        assertEquals(VoxelSkinConfig.ThicknessStyle.FINE_RELIEF, cfg.thicknessStyle);
    }

    @Test
    void syntheticComplex128xSkinCompressesStronglyAndPassesAllGeometricChecks() throws IOException {
        int size = 128;
        int[] pixels = new int[size * size];

        // 填充内层皮肤基础底色
        fillRect(pixels, size, 0, 0, 64, 32, 0xFFE5C1A0);
        fillRect(pixels, size, 0, 32, 128, 32, 0xFF3A4F6B);
        fillRect(pixels, size, 32, 96, 64, 32, 0xFF3A4F6B);

        // 外层：构造包含刘海、耳饰、半透明镜片、条纹外套、袖口与靴子的复杂 128x 图案
        fillRect(pixels, size, 64, 0, 64, 20, 0xFF2B221E);     // 头部帽子主体
        fillRect(pixels, size, 80, 20, 16, 4, 0x9933CCFF);     // 半透明护目镜
        fillRect(pixels, size, 32, 64, 48, 28, 0xFF8C2D19);    // 外套
        fillRect(pixels, size, 80, 64, 32, 24, 0xFF1F6E5C);    // 右袖
        fillRect(pixels, size, 96, 96, 32, 24, 0xFF1F6E5C);    // 左袖
        fillRect(pixels, size, 0, 64, 32, 20, 0xFF222831);     // 右裤腿
        fillRect(pixels, size, 0, 96, 32, 20, 0xFF222831);     // 左裤腿
        // 挖出精细 128x 镂空边缘以测试复杂多边轮廓
        fillRect(pixels, size, 82, 18, 4, 2, 0x00000000);
        fillRect(pixels, size, 44, 74, 8, 6, 0x00000000);

        SkinPixelGrid grid = new SkinPixelGrid.ArrayGrid(size, size, pixels);
        verifyCompressionAndGeometry("合成 128x 皮肤", grid);

        // 若通过系统属性指定外部 PNG，则附加执行真机皮肤实测（不硬编码开发者路径）
        String externalSkin = System.getProperty("voxelskin.test.skin");
        if (externalSkin != null && !externalSkin.isBlank()) {
            Path externalPath = Path.of(externalSkin);
            if (Files.isRegularFile(externalPath)) {
                BufferedImage img = ImageIO.read(externalPath.toFile());
                int w = img.getWidth();
                int h = img.getHeight();
                int[] argb = img.getRGB(0, 0, w, h, null, 0, w);
                verifyCompressionAndGeometry("外部皮肤 " + externalPath.getFileName(), new SkinPixelGrid.ArrayGrid(w, h, argb));
            }
        }
    }

    private static void verifyCompressionAndGeometry(String label, SkinPixelGrid grid) {
        VoxelSkinConfig unmergedCfg = new VoxelSkinConfig();
        unmergedCfg.greedyMeshing = false;
        SkinMeshSet unmerged = VoxelMeshBuilder.buildSkinSet(grid, false, unmergedCfg, 1L);

        VoxelSkinConfig greedyCfg = new VoxelSkinConfig();
        greedyCfg.greedyMeshing = true;
        long t0 = System.nanoTime();
        SkinMeshSet merged = VoxelMeshBuilder.buildSkinSet(grid, false, greedyCfg, 2L);
        long elapsedMicros = (System.nanoTime() - t0) / 1_000L;

        assertNotNull(unmerged);
        assertNotNull(merged);
        assertTrue(merged.hasAnyPlayerMesh());
        assertTrue(
                merged.totalPlayerQuads() < unmerged.totalPlayerQuads(),
                "贪婪合并应显著降低总面数：merged=" + merged.totalPlayerQuads() + ", unmerged=" + unmerged.totalPlayerQuads());

        verifyAllQuadsValid(merged.hat());
        verifyAllQuadsValid(merged.jacket());
        verifyAllQuadsValid(merged.leftSleeve());
        verifyAllQuadsValid(merged.rightSleeve());
        verifyAllQuadsValid(merged.leftPants());
        verifyAllQuadsValid(merged.rightPants());
        verifyAllQuadsValid(merged.skullHat());

        System.out.printf(
                "[VoxelSkin %s] 分辨率=%dx%d，合并前=%d 面，贪婪合并后=%d 面（压缩 %.1f%%），耗时=%d us%n",
                label,
                grid.width(),
                grid.height(),
                unmerged.totalPlayerQuads(),
                merged.totalPlayerQuads(),
                100.0 * (1.0 - (double) merged.totalPlayerQuads() / unmerged.totalPlayerQuads()),
                elapsedMicros);
    }

    private static void fillRect(int[] pixels, int stride, int x0, int y0, int w, int h, int argb) {
        for (int dy = 0; dy < h; dy++) {
            int row = (y0 + dy) * stride + x0;
            for (int dx = 0; dx < w; dx++) {
                pixels[row + dx] = argb;
            }
        }
    }

    private static float[] edgeMidpoint(
            SkinFace face, SkinFace.BoxBounds box, int edge, int gu, int gv, int gw, int gh) {
        float s = switch (edge) {
            case SkinFace.EDGE_LEFT -> (float) gu / gw;
            case SkinFace.EDGE_RIGHT -> (float) (gu + 1) / gw;
            default -> (gu + 0.5f) / gw;
        };
        float t = switch (edge) {
            case SkinFace.EDGE_TOP -> (float) gv / gh;
            case SkinFace.EDGE_BOTTOM -> (float) (gv + 1) / gh;
            default -> (gv + 0.5f) / gh;
        };
        float[] out = new float[3];
        face.mapPoint(box, s, t, out);
        return out;
    }

    private static void verifyAllQuadsValid(BakedVoxelMesh mesh) {
        float[] data = mesh.rawDataForTest();
        int count = mesh.quadCount();
        for (int q = 0; q < count; q++) {
            int base = q * BakedVoxelMesh.FLOATS_PER_QUAD;
            float nx = data[base];
            float ny = data[base + 1];
            float nz = data[base + 2];
            float nLen = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            assertEquals(1.0f, nLen, 1e-4f, "法线必须为单位向量");

            int v0 = base + 3;
            int v1 = base + 8;
            int v2 = base + 13;

            float e1x = data[v1] - data[v0];
            float e1y = data[v1 + 1] - data[v0 + 1];
            float e1z = data[v1 + 2] - data[v0 + 2];
            float e2x = data[v2] - data[v0];
            float e2y = data[v2 + 1] - data[v0 + 1];
            float e2z = data[v2 + 2] - data[v0 + 2];
            float cx = e1y * e2z - e1z * e2y;
            float cy = e1z * e2x - e1x * e2z;
            float cz = e1x * e2y - e1y * e2x;
            float dot = cx * nx + cy * ny + cz * nz;
            assertTrue(dot > 0.0f, "四边形绕序与法线反向，将被背面剔除：quad=" + q + " dot=" + dot);

            for (int i = 0; i < 4; i++) {
                int vo = base + 3 + i * 5;
                for (int k = 0; k < 5; k++) {
                    assertTrue(Float.isFinite(data[vo + k]), "顶点数据出现非法浮点");
                }
                float u = data[vo + 3];
                float v = data[vo + 4];
                assertTrue(u >= -1e-5f && u <= 1.0f + 1e-5f, "U 坐标越界：" + u);
                assertTrue(v >= -1e-5f && v <= 1.0f + 1e-5f, "V 坐标越界：" + v);
            }
        }
    }
}

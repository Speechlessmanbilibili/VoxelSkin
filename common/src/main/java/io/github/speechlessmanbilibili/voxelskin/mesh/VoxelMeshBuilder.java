// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mesh;

import io.github.speechlessmanbilibili.voxelskin.config.VoxelSkinConfig;
import java.util.Arrays;

/**
 * 面向 64x、128x、256x 与 512x 高清皮肤的 3D 外层体素网格构建器。
 * <p>
 * 核心几何特性：
 * <ul>
 *     <li><b>共用双盒体四棱台壳体</b>：外层空间在 6 个面之间按严格互不重叠的四棱台划分，
 *         12 条棱边与 8 个角点自然斜接对齐，任意分辨率与厚度下都不会发生棱边 Z-fighting 或穿模；</li>
 *     <li><b>微缩内底防漏缝</b>：内底面整体向内层盒体回退 {@value #INNER_OVERLAP} 模型单位，
 *         彻底杜绝外层与皮肤内层之间的光栅化裂纹；</li>
 *     <li><b>内层透明度联动底面剔除</b>：仅当对应内层皮肤像素非全不透明时才生成背面底面，兼顾性能与透明皮肤立体观感；</li>
 *     <li><b>2D 贪婪合并 + 1D 同色侧壁条带合并</b>：大幅降低高清皮肤顶点数，并给侧壁施加像素中心 UV 微缩防止光影渗色。</li>
 * </ul>
 */
public final class VoxelMeshBuilder {
    /** 内底面向内层皮肤微嵌入的模型像素距离，防止任意视角下出现亚像素漏缝。 */
    static final float INNER_OVERLAP = 0.015f;

    /** 模型像素坐标到世界渲染单位的缩放比例（Minecraft 标准 1/16 方块）。 */
    static final float MODEL_TO_WORLD_SCALE = 1.0f / 16.0f;

    /** 侧壁 UV 向像素内部收缩的边距比例（0.25 像素），彻底避免抗锯齿与光影采样串色。 */
    private static final float SIDE_UV_INSET = 0.25f;

    private static final byte PIXEL_EMPTY = 0;
    private static final byte PIXEL_SOLID = 1;
    private static final byte PIXEL_TRANSLUCENT = 2;

    private VoxelMeshBuilder() {
    }

    /**
     * 为整套玩家皮肤（含六个外层部位与头颅帽子层）构建 3D 网格集合。
     *
     * @param grid     皮肤像素网格
     * @param slim     是否为细臂模型（Alex）
     * @param config   当前配置快照
     * @param revision 配置几何版本号
     * @return 构建完成的网格集合；若分辨率不受支持则返回 {@code null}
     */
    public static SkinMeshSet buildSkinSet(
            SkinPixelGrid grid, boolean slim, VoxelSkinConfig config, long revision) {
        SkinPixelGrid.SkinLayout layout = grid.resolveLayout(config.maxResolutionScale);
        if (layout == null) {
            return null;
        }
        int scale = layout.scale();
        float headInflate = config.resolveEffectiveThickness(config.headThickness, scale);
        float bodyInflate = config.resolveEffectiveThickness(config.bodyThickness, scale);
        float skullInflate = config.resolveEffectiveThickness(config.skullThickness, scale);

        BakedVoxelMesh hat = buildPart(grid, layout, SkinPartSpec.HAT, headInflate, config);
        BakedVoxelMesh skullHat = Math.abs(headInflate - skullInflate) < 1.0e-5f
                ? hat
                : buildPart(grid, layout, SkinPartSpec.HAT, skullInflate, config);

        if (layout.legacy()) {
            // 2:1 旧版皮肤（如 64×32、128×64）仅包含头部外层，其余部位保持空网格
            return new SkinMeshSet(
                    layout,
                    slim,
                    revision,
                    hat,
                    BakedVoxelMesh.EMPTY,
                    BakedVoxelMesh.EMPTY,
                    BakedVoxelMesh.EMPTY,
                    BakedVoxelMesh.EMPTY,
                    BakedVoxelMesh.EMPTY,
                    skullHat);
        }

        BakedVoxelMesh jacket = buildPart(grid, layout, SkinPartSpec.JACKET, bodyInflate, config);
        BakedVoxelMesh leftSleeve = buildPart(
                grid,
                layout,
                slim ? SkinPartSpec.LEFT_SLEEVE_SLIM : SkinPartSpec.LEFT_SLEEVE_CLASSIC,
                bodyInflate,
                config);
        BakedVoxelMesh rightSleeve = buildPart(
                grid,
                layout,
                slim ? SkinPartSpec.RIGHT_SLEEVE_SLIM : SkinPartSpec.RIGHT_SLEEVE_CLASSIC,
                bodyInflate,
                config);
        BakedVoxelMesh leftPants = buildPart(grid, layout, SkinPartSpec.LEFT_PANTS, bodyInflate, config);
        BakedVoxelMesh rightPants = buildPart(grid, layout, SkinPartSpec.RIGHT_PANTS, bodyInflate, config);

        return new SkinMeshSet(
                layout, slim, revision, hat, jacket, leftSleeve, rightSleeve, leftPants, rightPants, skullHat);
    }

    /**
     * 仅为玩家头颅构建单个帽子外层 3D 网格，避免装饰性头颅重复烘焙身体其余六个部位。
     */
    public static BakedVoxelMesh buildSkullHat(SkinPixelGrid grid, VoxelSkinConfig config) {
        SkinPixelGrid.SkinLayout layout = grid.resolveLayout(config.maxResolutionScale);
        if (layout == null) {
            return null;
        }
        float skullInflate = config.resolveEffectiveThickness(config.skullThickness, layout.scale());
        return buildPart(grid, layout, SkinPartSpec.HAT, skullInflate, config);
    }

    /**
     * 构建单个外层部件的 3D 网格。
     */
    public static BakedVoxelMesh buildPart(
            SkinPixelGrid grid,
            SkinPixelGrid.SkinLayout layout,
            SkinPartSpec spec,
            float inflate,
            VoxelSkinConfig config) {
        int scale = layout.scale();
        int wPx = spec.width() * scale;
        int hPx = spec.height() * scale;
        int dPx = spec.depth() * scale;
        int outerBaseU = spec.outerTexU() * scale;
        int outerBaseV = spec.outerTexV() * scale;
        int innerBaseU = spec.innerTexU() * scale;
        int innerBaseV = spec.innerTexV() * scale;

        int texWidth = layout.width();
        int texHeight = layout.height();

        // 防御性越界保护：任何部件 UV 必须完全落在皮肤贴图内
        if (outerBaseU < 0
                || outerBaseV < 0
                || outerBaseU + 2 * (dPx + wPx) > texWidth
                || outerBaseV + dPx + hPx > texHeight) {
            return BakedVoxelMesh.EMPTY;
        }

        // 先缓存六个面的外层像素类型与 ARGB，以及对应内层是否透明
        FaceData[] faces = new FaceData[SkinFace.values().length];
        boolean hasAnyOuterPixel = false;
        boolean checkInner = config.renderBackfacesOnTransparentInner
                && innerBaseU >= 0
                && innerBaseV >= 0
                && innerBaseU + 2 * (dPx + wPx) <= texWidth
                && innerBaseV + dPx + hPx <= texHeight;

        int alphaThreshold = config.alphaThreshold;
        boolean allowTranslucent = config.enableTranslucentPixels;

        for (SkinFace face : SkinFace.values()) {
            int gw = face.gridWidth(wPx, hPx, dPx);
            int gh = face.gridHeight(wPx, hPx, dPx);
            int faceOuterU = face.texOriginU(outerBaseU, wPx, dPx);
            int faceOuterV = face.texOriginV(outerBaseV, dPx);
            int faceInnerU = face.texOriginU(innerBaseU, wPx, dPx);
            int faceInnerV = face.texOriginV(innerBaseV, dPx);

            byte[] kind = new byte[gw * gh];
            int[] argb = new int[gw * gh];
            boolean[] backfaceNeeded = new boolean[gw * gh];

            for (int gv = 0; gv < gh; gv++) {
                int row = gv * gw;
                for (int gu = 0; gu < gw; gu++) {
                    int pixel = grid.getArgb(faceOuterU + gu, faceOuterV + gv);
                    int alpha = (pixel >>> 24) & 0xFF;
                    if (alpha < alphaThreshold) {
                        continue;
                    }
                    hasAnyOuterPixel = true;
                    argb[row + gu] = pixel;
                    if (alpha >= 255 || !allowTranslucent) {
                        kind[row + gu] = PIXEL_SOLID;
                    } else {
                        kind[row + gu] = PIXEL_TRANSLUCENT;
                    }
                    if (checkInner) {
                        int innerAlpha = grid.getAlpha(faceInnerU + gu, faceInnerV + gv);
                        if (innerAlpha < 255) {
                            backfaceNeeded[row + gu] = true;
                        }
                    }
                }
            }
            faces[face.ordinal()] = new FaceData(face, gw, gh, faceOuterU, faceOuterV, kind, argb, backfaceNeeded);
        }

        if (!hasAnyOuterPixel) {
            return BakedVoxelMesh.EMPTY;
        }

        // 构造共享的内外双盒体：内底向内微缩防缝，外表面精确外扩 inflate
        SkinFace.BoxBounds baseBox = new SkinFace.BoxBounds(
                spec.originX(),
                spec.originY(),
                spec.originZ(),
                spec.originX() + spec.width(),
                spec.originY() + spec.height(),
                spec.originZ() + spec.depth());
        float safeOverlap = Math.min(INNER_OVERLAP, Math.min(spec.width(), Math.min(spec.height(), spec.depth())) * 0.25f);
        SkinFace.BoxBounds innerBox = baseBox.inflated(-safeOverlap);
        SkinFace.BoxBounds outerBox = baseBox.inflated(inflate);

        QuadBuffer buffer = new QuadBuffer(256);
        boolean greedy = config.greedyMeshing;

        for (FaceData fd : faces) {
            emitOuterAndBackSurfaces(fd, outerBox, innerBox, texWidth, texHeight, greedy, buffer);
            emitSideWalls(fd, faces, outerBox, innerBox, wPx, hPx, dPx, texWidth, texHeight, greedy, buffer);
        }

        return buffer.bake();
    }

    /**
     * 生成外表面与按需保留的底面四边形（支持 2D 贪婪矩形合并）。
     */
    private static void emitOuterAndBackSurfaces(
            FaceData fd,
            SkinFace.BoxBounds outerBox,
            SkinFace.BoxBounds innerBox,
            int texW,
            int texH,
            boolean greedy,
            QuadBuffer out) {
        int gw = fd.gw;
        int gh = fd.gh;
        boolean[] visitedOuter = new boolean[gw * gh];
        boolean[] visitedBack = new boolean[gw * gh];

        for (int gv = 0; gv < gh; gv++) {
            for (int gu = 0; gu < gw; gu++) {
                int idx = gv * gw + gu;
                if (fd.kind[idx] != PIXEL_EMPTY && !visitedOuter[idx]) {
                    int rectW = 1;
                    int rectH = 1;
                    if (greedy) {
                        while (gu + rectW < gw
                                && fd.kind[idx + rectW] != PIXEL_EMPTY
                                && !visitedOuter[idx + rectW]) {
                            rectW++;
                        }
                        outerGrow:
                        while (gv + rectH < gh) {
                            int nextRow = (gv + rectH) * gw + gu;
                            for (int dx = 0; dx < rectW; dx++) {
                                if (fd.kind[nextRow + dx] == PIXEL_EMPTY || visitedOuter[nextRow + dx]) {
                                    break outerGrow;
                                }
                            }
                            rectH++;
                        }
                    }
                    markRect(visitedOuter, gw, gu, gv, rectW, rectH);
                    emitSurfaceRect(
                            fd.face,
                            outerBox,
                            gu,
                            gv,
                            rectW,
                            rectH,
                            gw,
                            gh,
                            fd.texU,
                            fd.texV,
                            texW,
                            texH,
                            false,
                            out);
                }

                if (fd.backfaceNeeded[idx] && !visitedBack[idx]) {
                    int rectW = 1;
                    int rectH = 1;
                    if (greedy) {
                        while (gu + rectW < gw
                                && fd.backfaceNeeded[idx + rectW]
                                && !visitedBack[idx + rectW]) {
                            rectW++;
                        }
                        backGrow:
                        while (gv + rectH < gh) {
                            int nextRow = (gv + rectH) * gw + gu;
                            for (int dx = 0; dx < rectW; dx++) {
                                if (!fd.backfaceNeeded[nextRow + dx] || visitedBack[nextRow + dx]) {
                                    break backGrow;
                                }
                            }
                            rectH++;
                        }
                    }
                    markRect(visitedBack, gw, gu, gv, rectW, rectH);
                    emitSurfaceRect(
                            fd.face,
                            innerBox,
                            gu,
                            gv,
                            rectW,
                            rectH,
                            gw,
                            gh,
                            fd.texU,
                            fd.texV,
                            texW,
                            texH,
                            true,
                            out);
                }
            }
        }
    }

    private static void emitSurfaceRect(
            SkinFace face,
            SkinFace.BoxBounds box,
            int gu,
            int gv,
            int rectW,
            int rectH,
            int gw,
            int gh,
            int faceTexU,
            int faceTexV,
            int texW,
            int texH,
            boolean invertedNormal,
            QuadBuffer out) {
        float s0 = (float) gu / gw;
        float s1 = (float) (gu + rectW) / gw;
        float t0 = (float) gv / gh;
        float t1 = (float) (gv + rectH) / gh;

        float[] p00 = new float[3];
        float[] p10 = new float[3];
        float[] p01 = new float[3];
        float[] p11 = new float[3];
        face.mapPoint(box, s0, t0, p00);
        face.mapPoint(box, s1, t0, p10);
        face.mapPoint(box, s0, t1, p01);
        face.mapPoint(box, s1, t1, p11);

        float u0 = (float) (faceTexU + gu) / texW;
        float u1 = (float) (faceTexU + gu + rectW) / texW;
        float v0 = (float) (faceTexV + gv) / texH;
        float v1 = (float) (faceTexV + gv + rectH) / texH;

        float nx = invertedNormal ? -face.nx : face.nx;
        float ny = invertedNormal ? -face.ny : face.ny;
        float nz = invertedNormal ? -face.nz : face.nz;

        // 每个角点始终携带其严格对应的纹理坐标，并由 emitOrientedQuad 保证叉积与法线同向
        out.emitOrientedQuad(
                p10, u1, v0,
                p00, u0, v0,
                p01, u0, v1,
                p11, u1, v1,
                nx, ny, nz);
    }

    /**
     * 生成四个切向方向的挤出侧壁，并执行同面内与跨棱边遮挡剔除及同色 1D 条带合并。
     */
    private static void emitSideWalls(
            FaceData fd,
            FaceData[] allFaces,
            SkinFace.BoxBounds outerBox,
            SkinFace.BoxBounds innerBox,
            int wPx,
            int hPx,
            int dPx,
            int texW,
            int texH,
            boolean greedy,
            QuadBuffer out) {
        int gw = fd.gw;
        int gh = fd.gh;
        float[] normal = new float[3];

        // 垂直侧壁：EDGE_LEFT（固定 s = gu/gw）与 EDGE_RIGHT（固定 s = (gu+1)/gw），沿 t 方向扫描合并
        for (int edge : new int[] {SkinFace.EDGE_LEFT, SkinFace.EDGE_RIGHT}) {
            fd.face.edgeNormal(edge, normal);
            for (int gu = 0; gu < gw; gu++) {
                float s = (float) (edge == SkinFace.EDGE_LEFT ? gu : gu + 1) / gw;
                int gv = 0;
                while (gv < gh) {
                    int idx = gv * gw + gu;
                    if (!needsSideWall(fd, allFaces, gu, gv, edge, wPx, hPx, dPx)) {
                        gv++;
                        continue;
                    }
                    int color = fd.argb[idx];
                    int runLen = 1;
                    if (greedy) {
                        while (gv + runLen < gh
                                && fd.argb[(gv + runLen) * gw + gu] == color
                                && needsSideWall(fd, allFaces, gu, gv + runLen, edge, wPx, hPx, dPx)) {
                            runLen++;
                        }
                    }
                    float t0 = (float) gv / gh;
                    float t1 = (float) (gv + runLen) / gh;
                    float[] o0 = new float[3];
                    float[] o1 = new float[3];
                    float[] i0 = new float[3];
                    float[] i1 = new float[3];
                    fd.face.mapPoint(outerBox, s, t0, o0);
                    fd.face.mapPoint(outerBox, s, t1, o1);
                    fd.face.mapPoint(innerBox, s, t0, i0);
                    fd.face.mapPoint(innerBox, s, t1, i1);

                    // 侧壁只映射单一像素中心安全区域，彻底防止抗锯齿或光影过滤时串色
                    float u0 = (fd.texU + gu + SIDE_UV_INSET) / texW;
                    float u1 = (fd.texU + gu + 1.0f - SIDE_UV_INSET) / texW;
                    float v0 = (fd.texV + gv + SIDE_UV_INSET) / texH;
                    float v1 = (fd.texV + gv + 1.0f - SIDE_UV_INSET) / texH;

                    out.emitOrientedQuad(
                            o0, u0, v0,
                            i0, u1, v0,
                            i1, u1, v1,
                            o1, u0, v1,
                            normal[0], normal[1], normal[2]);
                    gv += runLen;
                }
            }
        }

        // 水平侧壁：EDGE_TOP（固定 t = gv/gh）与 EDGE_BOTTOM（固定 t = (gv+1)/gh），沿 s 方向扫描合并
        for (int edge : new int[] {SkinFace.EDGE_TOP, SkinFace.EDGE_BOTTOM}) {
            fd.face.edgeNormal(edge, normal);
            for (int gv = 0; gv < gh; gv++) {
                float t = (float) (edge == SkinFace.EDGE_TOP ? gv : gv + 1) / gh;
                int gu = 0;
                while (gu < gw) {
                    int idx = gv * gw + gu;
                    if (!needsSideWall(fd, allFaces, gu, gv, edge, wPx, hPx, dPx)) {
                        gu++;
                        continue;
                    }
                    int color = fd.argb[idx];
                    int runLen = 1;
                    if (greedy) {
                        while (gu + runLen < gw
                                && fd.argb[gv * gw + gu + runLen] == color
                                && needsSideWall(fd, allFaces, gu + runLen, gv, edge, wPx, hPx, dPx)) {
                            runLen++;
                        }
                    }
                    float s0 = (float) gu / gw;
                    float s1 = (float) (gu + runLen) / gw;
                    float[] o0 = new float[3];
                    float[] o1 = new float[3];
                    float[] i0 = new float[3];
                    float[] i1 = new float[3];
                    fd.face.mapPoint(outerBox, s0, t, o0);
                    fd.face.mapPoint(outerBox, s1, t, o1);
                    fd.face.mapPoint(innerBox, s0, t, i0);
                    fd.face.mapPoint(innerBox, s1, t, i1);

                    float u0 = (fd.texU + gu + SIDE_UV_INSET) / texW;
                    float u1 = (fd.texU + gu + 1.0f - SIDE_UV_INSET) / texW;
                    float v0 = (fd.texV + gv + SIDE_UV_INSET) / texH;
                    float v1 = (fd.texV + gv + 1.0f - SIDE_UV_INSET) / texH;

                    out.emitOrientedQuad(
                            o0, u0, v0,
                            o1, u1, v0,
                            i1, u1, v1,
                            i0, u0, v1,
                            normal[0], normal[1], normal[2]);
                    gu += runLen;
                }
            }
        }
    }

    /**
     * 判断像素 (gu, gv) 在指定边缘方向上是否需要生成可见侧壁。
     */
    private static boolean needsSideWall(
            FaceData fd,
            FaceData[] allFaces,
            int gu,
            int gv,
            int edge,
            int wPx,
            int hPx,
            int dPx) {
        int selfIdx = gv * fd.gw + gu;
        byte selfKind = fd.kind[selfIdx];
        if (selfKind == PIXEL_EMPTY) {
            return false;
        }
        int selfArgb = fd.argb[selfIdx];

        int nGu = gu + (edge == SkinFace.EDGE_LEFT ? -1 : edge == SkinFace.EDGE_RIGHT ? 1 : 0);
        int nGv = gv + (edge == SkinFace.EDGE_TOP ? -1 : edge == SkinFace.EDGE_BOTTOM ? 1 : 0);

        byte neighborKind;
        int neighborArgb;
        if (nGu >= 0 && nGu < fd.gw && nGv >= 0 && nGv < fd.gh) {
            int nIdx = nGv * fd.gw + nGu;
            neighborKind = fd.kind[nIdx];
            neighborArgb = fd.argb[nIdx];
        } else {
            SkinFace.NeighborPixel np = fd.face.acrossEdge(edge, gu, gv, wPx, hPx, dPx);
            FaceData nFace = allFaces[np.face().ordinal()];
            int nIdx = np.gv() * nFace.gw + np.gu();
            neighborKind = nFace.kind[nIdx];
            neighborArgb = nFace.argb[nIdx];
        }

        if (neighborKind == PIXEL_EMPTY) {
            return true;
        }
        if (selfKind == PIXEL_SOLID) {
            // 实心像素邻接实心像素时完全遮挡；邻接半透明像素时必须保留侧壁
            return neighborKind != PIXEL_SOLID;
        }
        if (neighborKind == PIXEL_SOLID) {
            // 半透明像素邻接实心像素时剔除，避免与实心侧壁共面闪烁
            return false;
        }
        // entityTranslucent 关闭背面剔除：相邻两颗半透明像素仅由更高 Alpha 一侧单向输出至多 1 面，根除共面 Z-fighting
        int selfAlpha = (selfArgb >>> 24) & 0xFF;
        int neighborAlpha = (neighborArgb >>> 24) & 0xFF;
        return selfAlpha > neighborAlpha;
    }

    private static void markRect(boolean[] grid, int stride, int x0, int y0, int w, int h) {
        for (int dy = 0; dy < h; dy++) {
            int row = (y0 + dy) * stride + x0;
            for (int dx = 0; dx < w; dx++) {
                grid[row + dx] = true;
            }
        }
    }

    private record FaceData(
            SkinFace face,
            int gw,
            int gh,
            int texU,
            int texV,
            byte[] kind,
            int[] argb,
            boolean[] backfaceNeeded) {
    }

    /**
     * 轻量原始浮点缓冲区，构建完成后一步切片烘焙为 {@link BakedVoxelMesh}。
     */
    private static final class QuadBuffer {
        private float[] data;
        private int quadCount;

        QuadBuffer(int initialQuads) {
            this.data = new float[initialQuads * BakedVoxelMesh.FLOATS_PER_QUAD];
        }

        /**
         * 写入一个自动校准绕序的四边形，确保几何叉积 {@code (v1 - v0) × (v2 - v0)} 与目标法线严格同向。
         */
        void emitOrientedQuad(
                float[] p0, float u0, float v0,
                float[] p1, float u1, float v1,
                float[] p2, float u2, float v2,
                float[] p3, float u3, float v3,
                float nx, float ny, float nz) {
            float e1x = p1[0] - p0[0];
            float e1y = p1[1] - p0[1];
            float e1z = p1[2] - p0[2];
            float e2x = p2[0] - p0[0];
            float e2y = p2[1] - p0[1];
            float e2z = p2[2] - p0[2];
            float cx = e1y * e2z - e1z * e2y;
            float cy = e1z * e2x - e1x * e2z;
            float cz = e1x * e2y - e1y * e2x;
            float dot = cx * nx + cy * ny + cz * nz;

            // 退化零面积四边形直接跳过
            if (Math.abs(dot) < 1.0e-9f) {
                return;
            }

            ensureCapacity(this.quadCount + 1);
            int base = this.quadCount * BakedVoxelMesh.FLOATS_PER_QUAD;
            this.data[base] = nx;
            this.data[base + 1] = ny;
            this.data[base + 2] = nz;

            if (dot > 0.0f) {
                writeVertex(base + 3, p0, u0, v0);
                writeVertex(base + 8, p1, u1, v1);
                writeVertex(base + 13, p2, u2, v2);
                writeVertex(base + 18, p3, u3, v3);
            } else {
                writeVertex(base + 3, p3, u3, v3);
                writeVertex(base + 8, p2, u2, v2);
                writeVertex(base + 13, p1, u1, v1);
                writeVertex(base + 18, p0, u0, v0);
            }
            this.quadCount++;
        }

        private void writeVertex(int offset, float[] pos, float u, float v) {
            this.data[offset] = pos[0] * MODEL_TO_WORLD_SCALE;
            this.data[offset + 1] = pos[1] * MODEL_TO_WORLD_SCALE;
            this.data[offset + 2] = pos[2] * MODEL_TO_WORLD_SCALE;
            this.data[offset + 3] = u;
            this.data[offset + 4] = v;
        }

        private void ensureCapacity(int requiredQuads) {
            int requiredFloats = requiredQuads * BakedVoxelMesh.FLOATS_PER_QUAD;
            if (requiredFloats > this.data.length) {
                int newLen = Math.max(requiredFloats, this.data.length * 2);
                this.data = Arrays.copyOf(this.data, newLen);
            }
        }

        BakedVoxelMesh bake() {
            if (this.quadCount == 0) {
                return BakedVoxelMesh.EMPTY;
            }
            int exactLen = this.quadCount * BakedVoxelMesh.FLOATS_PER_QUAD;
            return new BakedVoxelMesh(Arrays.copyOf(this.data, exactLen), this.quadCount);
        }
    }
}

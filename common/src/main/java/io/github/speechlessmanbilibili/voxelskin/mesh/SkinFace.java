// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mesh;

/**
 * 玩家皮肤标准立方体部件的六个面定义。
 * <p>
 * 坐标系严格对齐 Minecraft 模型空间（+X 向左臂外侧，+Y 向下，+Z 向背面），
 * 贴图偏移、像素网格朝向与 {@code net.minecraft.client.model.geom.ModelPart.Cube} 逐顶点一致。
 */
public enum SkinFace {
    /** 模型空间顶部（y = minY），例如头顶、肩顶。 */
    DOWN(0, -1, 0, 1, 0, 0, 0, 0, -1),
    /** 模型空间底部（y = maxY），例如下巴、脚底。 */
    UP(0, 1, 0, 1, 0, 0, 0, 0, -1),
    /** 玩家正面（z = minZ）。 */
    NORTH(0, 0, -1, 1, 0, 0, 0, 1, 0),
    /** 玩家背面（z = maxZ）。 */
    SOUTH(0, 0, 1, -1, 0, 0, 0, 1, 0),
    /** 玩家右侧面（x = minX）。 */
    WEST(-1, 0, 0, 0, 0, -1, 0, 1, 0),
    /** 玩家左侧面（x = maxX）。 */
    EAST(1, 0, 0, 0, 0, 1, 0, 1, 0);

    public static final int EDGE_LEFT = 0;   // -s 方向
    public static final int EDGE_RIGHT = 1;  // +s 方向
    public static final int EDGE_TOP = 2;    // -t 方向
    public static final int EDGE_BOTTOM = 3; // +t 方向

    public final float nx;
    public final float ny;
    public final float nz;
    public final float ux;
    public final float uy;
    public final float uz;
    public final float vx;
    public final float vy;
    public final float vz;

    SkinFace(
            float nx,
            float ny,
            float nz,
            float ux,
            float uy,
            float uz,
            float vx,
            float vy,
            float vz) {
        this.nx = nx;
        this.ny = ny;
        this.nz = nz;
        this.ux = ux;
        this.uy = uy;
        this.uz = uz;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
    }

    /**
     * 盒体三维包围边界（模型像素单位）。
     */
    public record BoxBounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        public BoxBounds inflated(float delta) {
            return new BoxBounds(
                    this.minX - delta,
                    this.minY - delta,
                    this.minZ - delta,
                    this.maxX + delta,
                    this.maxY + delta,
                    this.maxZ + delta);
        }
    }

    /**
     * 跨棱边相邻面上的像素坐标。
     */
    public record NeighborPixel(SkinFace face, int gu, int gv) {
    }

    /**
     * 计算本面在指定像素尺寸下的网格宽度（沿 +s 轴）。
     */
    public int gridWidth(int w, int h, int d) {
        return switch (this) {
            case DOWN, UP, NORTH, SOUTH -> w;
            case WEST, EAST -> d;
        };
    }

    /**
     * 计算本面在指定像素尺寸下的网格高度（沿 +t 轴）。
     */
    public int gridHeight(int w, int h, int d) {
        return switch (this) {
            case DOWN, UP -> d;
            case NORTH, SOUTH, WEST, EAST -> h;
        };
    }

    /**
     * 返回本面在贴图上的起始 U（像素坐标）。
     */
    public int texOriginU(int baseU, int w, int d) {
        return switch (this) {
            case WEST -> baseU;
            case DOWN, NORTH -> baseU + d;
            case UP, EAST -> baseU + d + w;
            case SOUTH -> baseU + d + w + d;
        };
    }

    /**
     * 返回本面在贴图上的起始 V（像素坐标）。
     */
    public int texOriginV(int baseV, int d) {
        return switch (this) {
            case DOWN, UP -> baseV;
            case NORTH, SOUTH, WEST, EAST -> baseV + d;
        };
    }

    /**
     * 将归一化面内坐标 (s, t) ∈ [0, 1]² 映射到给定盒体表面上的精确三维点（模型像素单位）。
     */
    public void mapPoint(BoxBounds box, float s, float t, float[] out3) {
        switch (this) {
            case DOWN -> {
                out3[0] = lerp(box.minX, box.maxX, s);
                out3[1] = box.minY;
                out3[2] = lerp(box.maxZ, box.minZ, t);
            }
            case UP -> {
                out3[0] = lerp(box.minX, box.maxX, s);
                out3[1] = box.maxY;
                out3[2] = lerp(box.maxZ, box.minZ, t);
            }
            case NORTH -> {
                out3[0] = lerp(box.minX, box.maxX, s);
                out3[1] = lerp(box.minY, box.maxY, t);
                out3[2] = box.minZ;
            }
            case SOUTH -> {
                out3[0] = lerp(box.maxX, box.minX, s);
                out3[1] = lerp(box.minY, box.maxY, t);
                out3[2] = box.maxZ;
            }
            case WEST -> {
                out3[0] = box.minX;
                out3[1] = lerp(box.minY, box.maxY, t);
                out3[2] = lerp(box.maxZ, box.minZ, s);
            }
            case EAST -> {
                out3[0] = box.maxX;
                out3[1] = lerp(box.minY, box.maxY, t);
                out3[2] = lerp(box.minZ, box.maxZ, s);
            }
        }
    }

    /**
     * 返回指定边缘侧壁的标准轴向外法线，使侧壁明暗阶调与 Minecraft 方向光照保持一致。
     */
    public void edgeNormal(int edge, float[] out3) {
        switch (edge) {
            case EDGE_LEFT -> {
                out3[0] = -this.ux;
                out3[1] = -this.uy;
                out3[2] = -this.uz;
            }
            case EDGE_RIGHT -> {
                out3[0] = this.ux;
                out3[1] = this.uy;
                out3[2] = this.uz;
            }
            case EDGE_TOP -> {
                out3[0] = -this.vx;
                out3[1] = -this.vy;
                out3[2] = -this.vz;
            }
            case EDGE_BOTTOM -> {
                out3[0] = this.vx;
                out3[1] = this.vy;
                out3[2] = this.vz;
            }
            default -> throw new IllegalArgumentException("未知的边缘编号：" + edge);
        }
    }

    /**
     * 查询像素 (gu, gv) 越过本面边界（edge）后在相邻面上的精确对应像素。
     * <p>
     * 全部 24 条跨棱边映射均构成严格互逆双射，且在共用双盒体四棱台壳体上共享同一 3D 斜接面。
     */
    public NeighborPixel acrossEdge(int edge, int gu, int gv, int w, int h, int d) {
        return switch (this) {
            case NORTH -> switch (edge) {
                case EDGE_LEFT -> new NeighborPixel(WEST, d - 1, gv);
                case EDGE_RIGHT -> new NeighborPixel(EAST, 0, gv);
                case EDGE_TOP -> new NeighborPixel(DOWN, gu, d - 1);
                case EDGE_BOTTOM -> new NeighborPixel(UP, gu, d - 1);
                default -> throw new IllegalArgumentException("未知边缘：" + edge);
            };
            case SOUTH -> switch (edge) {
                case EDGE_LEFT -> new NeighborPixel(EAST, d - 1, gv);
                case EDGE_RIGHT -> new NeighborPixel(WEST, 0, gv);
                case EDGE_TOP -> new NeighborPixel(DOWN, w - 1 - gu, 0);
                case EDGE_BOTTOM -> new NeighborPixel(UP, w - 1 - gu, 0);
                default -> throw new IllegalArgumentException("未知边缘：" + edge);
            };
            case WEST -> switch (edge) {
                case EDGE_LEFT -> new NeighborPixel(SOUTH, w - 1, gv);
                case EDGE_RIGHT -> new NeighborPixel(NORTH, 0, gv);
                case EDGE_TOP -> new NeighborPixel(DOWN, 0, gu);
                case EDGE_BOTTOM -> new NeighborPixel(UP, 0, gu);
                default -> throw new IllegalArgumentException("未知边缘：" + edge);
            };
            case EAST -> switch (edge) {
                case EDGE_LEFT -> new NeighborPixel(NORTH, w - 1, gv);
                case EDGE_RIGHT -> new NeighborPixel(SOUTH, 0, gv);
                case EDGE_TOP -> new NeighborPixel(DOWN, w - 1, d - 1 - gu);
                case EDGE_BOTTOM -> new NeighborPixel(UP, w - 1, d - 1 - gu);
                default -> throw new IllegalArgumentException("未知边缘：" + edge);
            };
            case DOWN -> switch (edge) {
                case EDGE_LEFT -> new NeighborPixel(WEST, gv, 0);
                case EDGE_RIGHT -> new NeighborPixel(EAST, d - 1 - gv, 0);
                case EDGE_TOP -> new NeighborPixel(SOUTH, w - 1 - gu, 0);
                case EDGE_BOTTOM -> new NeighborPixel(NORTH, gu, 0);
                default -> throw new IllegalArgumentException("未知边缘：" + edge);
            };
            case UP -> switch (edge) {
                case EDGE_LEFT -> new NeighborPixel(WEST, gv, h - 1);
                case EDGE_RIGHT -> new NeighborPixel(EAST, d - 1 - gv, h - 1);
                case EDGE_TOP -> new NeighborPixel(SOUTH, w - 1 - gu, h - 1);
                case EDGE_BOTTOM -> new NeighborPixel(NORTH, gu, h - 1);
                default -> throw new IllegalArgumentException("未知边缘：" + edge);
            };
        };
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}

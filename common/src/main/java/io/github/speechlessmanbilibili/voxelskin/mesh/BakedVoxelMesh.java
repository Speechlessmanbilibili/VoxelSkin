// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 烘焙完成的零 GC 紧凑体素网格。
 * <p>
 * 每个四边形按固定步长 {@value #FLOATS_PER_QUAD} 连续存放在单一 {@code float[]} 中：
 * {@code [nx, ny, nz, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3]}，
 * 其中顶点坐标已预缩放到 Minecraft 世界模型单位（模型像素 / 16.0f）。
 */
public final class BakedVoxelMesh {
    public static final int FLOATS_PER_QUAD = 23;
    public static final BakedVoxelMesh EMPTY = new BakedVoxelMesh(new float[0], 0);

    private final float[] quadData;
    private final int quadCount;

    public BakedVoxelMesh(float[] quadData, int quadCount) {
        this.quadData = quadData;
        this.quadCount = quadCount;
    }

    public boolean isEmpty() {
        return this.quadCount == 0;
    }

    public int quadCount() {
        return this.quadCount;
    }

    /**
     * 返回只读原始数据长度，仅供几何验证测试使用。
     */
    public float[] rawDataForTest() {
        return this.quadData;
    }

    /**
     * 将全部已烘焙四边形提交至目标 {@link VertexConsumer}，自动承接当前位姿、光照、受击覆层与染色。
     */
    public void render(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color) {
        if (this.quadCount == 0) {
            return;
        }
        Matrix4f matrix = pose.pose();
        Vector3f scratchNormal = new Vector3f();
        Vector3f scratchPos = new Vector3f();
        float[] data = this.quadData;
        int limit = this.quadCount * FLOATS_PER_QUAD;

        for (int base = 0; base < limit; base += FLOATS_PER_QUAD) {
            pose.transformNormal(data[base], data[base + 1], data[base + 2], scratchNormal);
            float tnx = scratchNormal.x;
            float tny = scratchNormal.y;
            float tnz = scratchNormal.z;

            int vOffset = base + 3;
            for (int i = 0; i < 4; i++) {
                float px = data[vOffset];
                float py = data[vOffset + 1];
                float pz = data[vOffset + 2];
                float u = data[vOffset + 3];
                float v = data[vOffset + 4];
                vOffset += 5;

                matrix.transformPosition(px, py, pz, scratchPos);
                consumer.addVertex(
                        scratchPos.x,
                        scratchPos.y,
                        scratchPos.z,
                        color,
                        u,
                        v,
                        packedOverlay,
                        packedLight,
                        tnx,
                        tny,
                        tnz);
            }
        }
    }
}

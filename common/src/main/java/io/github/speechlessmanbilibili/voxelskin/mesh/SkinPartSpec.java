// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mesh;

/**
 * 玩家外层六大部件与头颅帽子层的精确局部几何与贴图映射规格。
 * <p>
 * 局部坐标严格对齐 Minecraft 26.3 {@code HumanoidModel}、{@code PlayerModel} 与 {@code SkullModel}
 * 中各外层 {@code ModelPart} 相对于其父部件（{@code PartPose.ZERO}）的基准盒体定义。
 *
 * @param id          逻辑标识
 * @param originX     内层盒体最小 X（模型单位）
 * @param originY     内层盒体最小 Y（模型单位）
 * @param originZ     内层盒体最小 Z（模型单位）
 * @param width       基准宽度（64x 皮肤像素单位）
 * @param height      基准高度（64x 皮肤像素单位）
 * @param depth       基准深度（64x 皮肤像素单位）
 * @param outerTexU   外层贴图起始 U（64x 基准坐标）
 * @param outerTexV   外层贴图起始 V（64x 基准坐标）
 * @param innerTexU   对应内层贴图起始 U（用于内层不透明底面剔除）
 * @param innerTexV   对应内层贴图起始 V
 */
public record SkinPartSpec(
        String id,
        float originX,
        float originY,
        float originZ,
        int width,
        int height,
        int depth,
        int outerTexU,
        int outerTexV,
        int innerTexU,
        int innerTexV) {

    public static final SkinPartSpec HAT =
            new SkinPartSpec("hat", -4.0f, -8.0f, -4.0f, 8, 8, 8, 32, 0, 0, 0);

    public static final SkinPartSpec JACKET =
            new SkinPartSpec("jacket", -4.0f, 0.0f, -2.0f, 8, 12, 4, 16, 32, 16, 16);

    public static final SkinPartSpec LEFT_SLEEVE_CLASSIC =
            new SkinPartSpec("left_sleeve_classic", -1.0f, -2.0f, -2.0f, 4, 12, 4, 48, 48, 32, 48);

    public static final SkinPartSpec RIGHT_SLEEVE_CLASSIC =
            new SkinPartSpec("right_sleeve_classic", -3.0f, -2.0f, -2.0f, 4, 12, 4, 40, 32, 40, 16);

    public static final SkinPartSpec LEFT_SLEEVE_SLIM =
            new SkinPartSpec("left_sleeve_slim", -1.0f, -2.0f, -2.0f, 3, 12, 4, 48, 48, 32, 48);

    public static final SkinPartSpec RIGHT_SLEEVE_SLIM =
            new SkinPartSpec("right_sleeve_slim", -2.0f, -2.0f, -2.0f, 3, 12, 4, 40, 32, 40, 16);

    public static final SkinPartSpec LEFT_PANTS =
            new SkinPartSpec("left_pants", -2.0f, 0.0f, -2.0f, 4, 12, 4, 0, 48, 16, 48);

    public static final SkinPartSpec RIGHT_PANTS =
            new SkinPartSpec("right_pants", -2.0f, 0.0f, -2.0f, 4, 12, 4, 0, 32, 0, 16);
}

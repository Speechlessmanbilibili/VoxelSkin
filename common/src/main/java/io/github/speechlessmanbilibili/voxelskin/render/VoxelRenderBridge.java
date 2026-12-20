// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.speechlessmanbilibili.voxelskin.cache.SkinMeshCache;
import io.github.speechlessmanbilibili.voxelskin.config.VoxelSkinConfig;
import io.github.speechlessmanbilibili.voxelskin.duck.VoxelModelPart;
import io.github.speechlessmanbilibili.voxelskin.duck.VoxelSkullModelState;
import io.github.speechlessmanbilibili.voxelskin.mesh.BakedVoxelMesh;
import io.github.speechlessmanbilibili.voxelskin.mesh.SkinMeshSet;
import io.github.speechlessmanbilibili.voxelskin.mixin.SkullModelAccessor;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.skull.SkullModel;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jetbrains.annotations.Nullable;

/**
 * 统一协调玩家身体六部位、第一人称手臂与玩家头颅的 3D 皮肤层渲染调度。
 * <p>
 * 严格遵循 Minecraft 26.3 {@link SubmitNodeCollector} 的延迟提交语义：
 * <ul>
 *     <li>共享 {@link PlayerModel} 与 {@link SkullModel} 在每次 {@code renderToBuffer} 返回时立即清空注入网格，
 *         彻底杜绝多人串扰与开关关闭后的残留；</li>
 *     <li>精准区分玩家本体模型与 26.3 护甲模型（同为 {@link PlayerModel} 实例但外层立方体为空），零护甲误注入；</li>
 *     <li>第一人称手臂通过一次性隔离快照统一经由单次 {@code submitModelPart} 提交，完整兼容 Hold My Items、子部件与半透明深度排序。</li>
 * </ul>
 */
public final class VoxelRenderBridge {
    private static final ThreadLocal<Integer> SKULL_ITEM_SUBMIT_DEPTH = ThreadLocal.withInitial(() -> 0);

    private VoxelRenderBridge() {
    }

    /**
     * 在提取本地玩家渲染状态时记录最近使用的皮肤网格，用于配置界面实时显示皮肤分辨率与烘焙面数。
     */
    public static void trackLocalPlayerSkin(Avatar avatar, AvatarRenderState state, boolean modelSlim) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player != avatar || state.skin == null) {
            return;
        }
        Identifier textureId = state.skin.body().texturePath();
        SkinMeshCache.recordLocalPlayerMesh(SkinMeshCache.getOrBuild(textureId, modelSlim));
    }

    /**
     * 在 {@link PlayerModel#setupAnim(AvatarRenderState)} 尾部将当前状态的 3D 外层网格绑定到六个外层部件。
     */
    public static void applyPlayerOuterLayers(PlayerModel model, boolean modelSlim, AvatarRenderState state) {
        if (!isPlayerBodyModel(model)) {
            return;
        }
        clearPlayerOuterLayers(model);

        VoxelSkinConfig config = VoxelSkinConfig.get();
        if (!config.enabled || state == null || state.skin == null) {
            return;
        }
        double maxDistSq = (double) config.renderDistanceLod * config.renderDistanceLod;
        if (state.distanceToCameraSq > maxDistSq) {
            return;
        }

        PlayerSkin skin = state.skin;
        Identifier textureId = skin.body().texturePath();
        // 3D 外层几何尺寸必须严格匹配当前渲染的 PlayerModel 体型，避免宽细臂错配穿模
        SkinMeshSet meshSet = SkinMeshCache.getOrBuild(textureId, modelSlim);
        if (meshSet == null) {
            return;
        }

        boolean legacy = meshSet.layout().legacy();
        if (config.enableHat && isVanillaSingleCubePart(model.hat)) {
            setInjectedMesh(model.hat, meshSet.hat());
        }
        if (!legacy) {
            if (config.enableJacket && isVanillaSingleCubePart(model.jacket)) {
                setInjectedMesh(model.jacket, meshSet.jacket());
            }
            if (config.enableLeftSleeve && isVanillaSingleCubePart(model.leftSleeve)) {
                setInjectedMesh(model.leftSleeve, meshSet.leftSleeve());
            }
            if (config.enableRightSleeve && isVanillaSingleCubePart(model.rightSleeve)) {
                setInjectedMesh(model.rightSleeve, meshSet.rightSleeve());
            }
            if (config.enableLeftPants && isVanillaSingleCubePart(model.leftPants)) {
                setInjectedMesh(model.leftPants, meshSet.leftPants());
            }
            if (config.enableRightPants && isVanillaSingleCubePart(model.rightPants)) {
                setInjectedMesh(model.rightPants, meshSet.rightPants());
            }
        }
    }

    /**
     * 清空共享 {@link PlayerModel} 六个外层部件上的临时注入网格，防止跨玩家或第一人称回退残留。
     */
    public static void clearPlayerOuterLayers(PlayerModel model) {
        setInjectedMesh(model.hat, null);
        setInjectedMesh(model.jacket, null);
        setInjectedMesh(model.leftSleeve, null);
        setInjectedMesh(model.rightSleeve, null);
        setInjectedMesh(model.leftPants, null);
        setInjectedMesh(model.rightPants, null);
    }

    /**
     * 无状态提交第一人称手臂：构造隔离的一次性手臂与袖子 {@link ModelPart} 快照，
     * 仅向隔离袖子快照注入 3D 网格，并统一经由单次 {@link SubmitNodeCollector#submitModelPart} 提交。
     * <p>
     * 完全不改写共享模型的注入字段，完整保留袖子下挂载的子部件与原版半透明绘制顺序，
     * 且与 Hold My Items 的缩放、覆层和第一人称双手同时渲染零冲突。
     */
    public static void submitFirstPersonHand(
            SubmitNodeCollector collector,
            PlayerModel model,
            boolean slim,
            ModelPart arm,
            PoseStack poseStack,
            RenderType renderType,
            int packedLight,
            int packedOverlay,
            @Nullable UvMapping uvMapping,
            Identifier skinTexture,
            boolean sleeveVisible) {
        VoxelSkinConfig config = VoxelSkinConfig.get();
        if (!config.enabled || !config.enableFirstPersonSleeves || !sleeveVisible || uvMapping != null) {
            collector.submitModelPart(arm, poseStack, renderType, packedLight, packedOverlay, uvMapping);
            return;
        }

        boolean isLeftArm = arm == model.leftArm;
        boolean isRightArm = arm == model.rightArm;
        if (!isLeftArm && !isRightArm) {
            collector.submitModelPart(arm, poseStack, renderType, packedLight, packedOverlay, uvMapping);
            return;
        }

        if (isLeftArm ? !config.enableLeftSleeve : !config.enableRightSleeve) {
            collector.submitModelPart(arm, poseStack, renderType, packedLight, packedOverlay, uvMapping);
            return;
        }

        ModelPart sleevePart = isLeftArm ? model.leftSleeve : model.rightSleeve;
        if (!isVanillaSingleCubePart(sleevePart)) {
            collector.submitModelPart(arm, poseStack, renderType, packedLight, packedOverlay, uvMapping);
            return;
        }

        SkinMeshSet meshSet = SkinMeshCache.getOrBuild(skinTexture, slim);
        if (meshSet == null) {
            collector.submitModelPart(arm, poseStack, renderType, packedLight, packedOverlay, uvMapping);
            return;
        }
        SkinMeshCache.recordLocalPlayerMesh(meshSet);
        if (meshSet.layout().legacy()) {
            collector.submitModelPart(arm, poseStack, renderType, packedLight, packedOverlay, uvMapping);
            return;
        }

        BakedVoxelMesh sleeveMesh = isLeftArm ? meshSet.leftSleeve() : meshSet.rightSleeve();
        String sleeveChildKey = isLeftArm ? "left_sleeve" : "right_sleeve";

        Map<String, ModelPart> armChildren = new HashMap<>(((VoxelModelPart) (Object) arm).voxelskin$getChildren());
        if (armChildren.get(sleeveChildKey) != sleevePart) {
            collector.submitModelPart(arm, poseStack, renderType, packedLight, packedOverlay, uvMapping);
            return;
        }
        // 构造一次性隔离快照，完整保留原手臂位姿、袖子位姿与所有下挂子部件
        ModelPart sleeveSnapshot = copyPartSnapshot(sleevePart, ((VoxelModelPart) (Object) sleevePart).voxelskin$getChildren());
        setInjectedMesh(sleeveSnapshot, sleeveMesh);

        armChildren.put(sleeveChildKey, sleeveSnapshot);
        ModelPart armSnapshot = copyPartSnapshot(arm, armChildren);

        collector.submitModelPart(armSnapshot, poseStack, renderType, packedLight, packedOverlay, null);
    }

    public static void enterSkullItemSubmit() {
        SKULL_ITEM_SUBMIT_DEPTH.set(SKULL_ITEM_SUBMIT_DEPTH.get() + 1);
    }

    public static void exitSkullItemSubmit() {
        int next = SKULL_ITEM_SUBMIT_DEPTH.get() - 1;
        if (next <= 0) {
            SKULL_ITEM_SUBMIT_DEPTH.remove();
        } else {
            SKULL_ITEM_SUBMIT_DEPTH.set(next);
        }
    }

    /**
     * 在 {@code SkullBlockRenderer.submitSkull} 提交模型前，为每个玩家头颅独立绑定 3D 帽子网格到其状态对象。
     */
    public static <S> void submitSkullModel(
            SubmitNodeCollector collector,
            Model<? super S> model,
            S state,
            PoseStack poseStack,
            RenderType renderType,
            int packedLight,
            int packedOverlay,
            int outlineColor) {
        if (model instanceof SkullModel skullModel && state instanceof VoxelSkullModelState voxelState) {
            voxelState.voxelskin$setSkullHatMesh(resolveSkullHatMesh(skullModel, renderType));
        }
        collector.submitModel(model, state, poseStack, renderType, packedLight, packedOverlay, outlineColor);
    }

    /**
     * 在 {@link SkullModel#setupAnim(SkullModelBase.State)} 尾部将状态对象携带的 3D 帽子网格绑定到头颅 {@code hat} 部件。
     */
    public static void applySkullHatLayer(SkullModel model, SkullModelBase.State state) {
        ModelPart head = ((SkullModelAccessor) model).voxelskin$getHead();
        if (head == null || !head.hasChild("hat")) {
            return;
        }
        ModelPart hat = head.getChild("hat");
        BakedVoxelMesh mesh = state instanceof VoxelSkullModelState voxelState
                ? voxelState.voxelskin$getSkullHatMesh()
                : null;
        if (mesh != null && isVanillaSingleCubePart(hat)) {
            setInjectedMesh(hat, mesh);
        } else {
            setInjectedMesh(hat, null);
        }
    }

    /**
     * 清空共享 {@link SkullModel} 帽子部件上的临时注入网格。
     */
    public static void clearSkullHatLayer(SkullModel model) {
        ModelPart head = ((SkullModelAccessor) model).voxelskin$getHead();
        if (head != null && head.hasChild("hat")) {
            setInjectedMesh(head.getChild("hat"), null);
        }
    }

    /**
     * 每次 {@link Model#renderToBuffer} 结束后统一释放共享模型上的注入网格引用。
     */
    public static void onModelRenderFinished(Model<?> model) {
        if (model instanceof PlayerModel playerModel) {
            clearPlayerOuterLayers(playerModel);
        } else if (model instanceof SkullModel skullModel) {
            clearSkullHatLayer(skullModel);
        }
    }

    private static @Nullable BakedVoxelMesh resolveSkullHatMesh(SkullModel skullModel, RenderType renderType) {
        VoxelSkinConfig config = VoxelSkinConfig.get();
        if (!config.enabled) {
            return null;
        }
        boolean isItemSkull = SKULL_ITEM_SUBMIT_DEPTH.get() > 0;
        if (isItemSkull ? !config.enableSkullItems : !config.enableSkullBlocks) {
            return null;
        }
        ModelPart head = ((SkullModelAccessor) skullModel).voxelskin$getHead();
        if (head == null || !head.hasChild("hat")) {
            return null;
        }
        if (!isVanillaSingleCubePart(head.getChild("hat"))) {
            return null;
        }
        Identifier textureId = RenderTypeTextureHelper.extractPrimaryTexture(renderType);
        if (!RenderTypeTextureHelper.isLikelyPlayerSkinTexture(textureId)) {
            return null;
        }
        return SkinMeshCache.getOrBuildSkullHat(textureId);
    }

    /**
     * 精准识别玩家本体皮肤模型：排除披风、猫耳等子类以及外层立方体均为空的四件套护甲模型。
     */
    private static boolean isPlayerBodyModel(PlayerModel model) {
        return model.getClass() == PlayerModel.class
                && isVanillaSingleCubePart(model.jacket)
                && isVanillaSingleCubePart(model.leftSleeve)
                && isVanillaSingleCubePart(model.rightSleeve);
    }

    private static void setInjectedMesh(@Nullable ModelPart part, @Nullable BakedVoxelMesh mesh) {
        if ((Object) part instanceof VoxelModelPart voxelPart) {
            voxelPart.voxelskin$setInjectedMesh(mesh);
        }
    }

    /**
     * 原版玩家六大皮肤外层与头颅 {@code hat} 均严格包含 1 个基准立方体；
     * 空容器（0 个立方体）或被自定义资源包改写的多盒模型将被安全跳过。
     */
    private static boolean isVanillaSingleCubePart(@Nullable ModelPart part) {
        return (Object) part instanceof VoxelModelPart voxelPart && voxelPart.voxelskin$getCubes().size() == 1;
    }

    private static ModelPart copyPartSnapshot(ModelPart source, Map<String, ModelPart> children) {
        VoxelModelPart voxelSource = (VoxelModelPart) (Object) source;
        ModelPart snapshot = new ModelPart(voxelSource.voxelskin$getCubes(), children);
        snapshot.x = source.x;
        snapshot.y = source.y;
        snapshot.z = source.z;
        snapshot.xRot = source.xRot;
        snapshot.yRot = source.yRot;
        snapshot.zRot = source.zRot;
        snapshot.xScale = source.xScale;
        snapshot.yScale = source.yScale;
        snapshot.zScale = source.zScale;
        snapshot.visible = source.visible;
        snapshot.skipDraw = source.skipDraw;
        snapshot.setInitialPose(source.getInitialPose());
        return snapshot;
    }
}

// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.gui;

import io.github.speechlessmanbilibili.voxelskin.VoxelSkinConstants;
import io.github.speechlessmanbilibili.voxelskin.VoxelSkinRuntime;
import io.github.speechlessmanbilibili.voxelskin.cache.SkinMeshCache;
import io.github.speechlessmanbilibili.voxelskin.config.VoxelSkinConfig;
import io.github.speechlessmanbilibili.voxelskin.mesh.SkinMeshSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * VoxelSkin 跨 NeoForge 与 Fabric 通用的原生客户端可视化配置界面。
 * <p>
 * 零外部配置库依赖，支持实时调节部位开关、高清立体厚度、玩家头颅开关、LOD 距离与网格合并策略，
 * 改动即时生效并在顶部状态条反馈当前皮肤分辨率与烘焙面数。
 */
public final class VoxelSkinConfigScreen extends Screen {
    private static final int MAX_PANEL_WIDTH = 368;
    private static final int PANEL_PADDING = 10;
    private static final int COL_GAP = 8;

    private static final int COLOR_CARD_BG = 0xB8101624;
    private static final int COLOR_CARD_BORDER = 0xFF2D4161;
    private static final int COLOR_STATUS_BG = 0xA80C121E;
    private static final int COLOR_STATUS_BORDER = 0x99344C70;
    private static final int COLOR_DIVIDER = 0x66445F88;
    private static final int COLOR_TAB_ACCENT = 0xFF64B5F6;
    private static final int COLOR_SECTION_HEADER = 0xFFB8D7FF;
    private static final int COLOR_STATS = 0xFF9AC2EE;
    private static final int COLOR_NOTICE = 0xFFFFE082;
    private static final int COLOR_WARN = 0xFFFF9E80;

    private enum Tab {
        PARTS("voxelskin.gui.tab.parts", "voxelskin.gui.tooltip.tab_parts"),
        GEOMETRY("voxelskin.gui.tab.geometry", "voxelskin.gui.tooltip.tab_geometry"),
        SKULLS_PERF("voxelskin.gui.tab.skulls_perf", "voxelskin.gui.tooltip.tab_skulls_perf");

        final String titleKey;
        final String tooltipKey;

        Tab(String titleKey, String tooltipKey) {
            this.titleKey = titleKey;
            this.tooltipKey = tooltipKey;
        }
    }

    private record SectionLabel(Component text, int x, int y, boolean drawDivider) {
    }

    private final @Nullable Screen parent;
    private final List<SectionLabel> sectionLabels = new ArrayList<>();
    private Tab activeTab = Tab.PARTS;
    private @Nullable Component actionNotice;

    private int panelLeft;
    private int panelRight;
    private int titleY;
    private int statusTop;
    private int statusBottom;
    private int cardTop;
    private int cardBottom;
    private int activeTabLeft;
    private int activeTabRight;
    private int tabBarBottom;

    public VoxelSkinConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("voxelskin.gui.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.sectionLabels.clear();

        int panelW = Math.min(MAX_PANEL_WIDTH, Math.max(248, this.width - 24));
        this.panelLeft = (this.width - panelW) / 2;
        this.panelRight = this.panelLeft + panelW;

        boolean compact = this.height < 276;
        int tabHeight = compact ? 18 : 20;
        int cardHeight = compact ? 140 : 176;
        int statusHeight = compact ? 16 : 20;
        int footerHeight = 20;
        int titleGap = compact ? 12 : 18;
        int blockGap = compact ? 4 : 6;
        // 紧凑高度下总高 214px，兼容 720p 与 GUI Scale 3（240px）且底部不溢出
        int totalH = titleGap + statusHeight + blockGap + tabHeight + cardHeight + blockGap + footerHeight;

        int startY = Math.max(compact ? 2 : 6, (this.height - totalH) / 2);
        this.titleY = startY;
        this.statusTop = this.titleY + titleGap;
        this.statusBottom = this.statusTop + statusHeight;

        int tabY = this.statusBottom + blockGap;
        this.tabBarBottom = tabY + tabHeight;
        this.cardTop = this.tabBarBottom;
        this.cardBottom = this.cardTop + cardHeight;

        // 顶部三标签栏
        Tab[] tabs = Tab.values();
        int tabGap = 4;
        int tabW = (panelW - tabGap * (tabs.length - 1)) / tabs.length;
        this.activeTabLeft = 0;
        this.activeTabRight = 0;
        for (int i = 0; i < tabs.length; i++) {
            Tab tab = tabs[i];
            int tx = this.panelLeft + i * (tabW + tabGap);
            int tw = (i == tabs.length - 1) ? (this.panelRight - tx) : tabW;
            Button tabBtn = Button.builder(Component.translatable(tab.titleKey), btn -> {
                        if (this.activeTab != tab) {
                            this.activeTab = tab;
                            this.actionNotice = null;
                            rebuildWidgets();
                        }
                    })
                    .tooltip(Tooltip.create(Component.translatable(tab.tooltipKey)))
                    .bounds(tx, tabY, tw, tabHeight)
                    .build();
            tabBtn.active = (this.activeTab != tab);
            if (this.activeTab == tab) {
                this.activeTabLeft = tx;
                this.activeTabRight = tx + tw;
            }
            addRenderableWidget(tabBtn);
        }

        // 卡片内部控件
        VoxelSkinConfig cfg = VoxelSkinConfig.get();
        int innerLeft = this.panelLeft + PANEL_PADDING;
        int innerWidth = panelW - PANEL_PADDING * 2;
        int halfW = (innerWidth - COL_GAP) / 2;
        int rightX = innerLeft + halfW + COL_GAP;
        int rightW = innerWidth - halfW - COL_GAP;
        int y = this.cardTop + (compact ? 6 : 10);
        int rowStep = compact ? 22 : 24;

        switch (this.activeTab) {
            case PARTS -> buildPartsTab(cfg, innerLeft, halfW, rightX, rightW, y, rowStep, compact);
            case GEOMETRY -> buildGeometryTab(cfg, innerLeft, halfW, rightX, rightW, y, rowStep, compact);
            case SKULLS_PERF -> buildSkullsPerfTab(cfg, innerLeft, innerWidth, halfW, rightX, rightW, y, rowStep, compact);
        }

        // 底部操作栏：恢复默认与完成
        int footerY = this.cardBottom + blockGap;
        int footerHalf = (panelW - COL_GAP) / 2;
        int footerRightX = this.panelLeft + footerHalf + COL_GAP;
        int footerRightW = panelW - footerHalf - COL_GAP;

        addRenderableWidget(Button.builder(Component.translatable("voxelskin.gui.reset"), btn -> {
                    VoxelSkinConfig.resetToDefaults();
                    SkinMeshCache.clear();
                    this.actionNotice = Component.translatable("voxelskin.gui.notice.reset");
                    rebuildWidgets();
                })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.reset")))
                .bounds(this.panelLeft, footerY, footerHalf, footerHeight)
                .build());

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> onClose())
                .bounds(footerRightX, footerY, footerRightW, footerHeight)
                .build());
    }

    private void buildPartsTab(
            VoxelSkinConfig cfg,
            int innerLeft,
            int halfW,
            int rightX,
            int rightW,
            int y,
            int rowStep,
            boolean compact) {
        int headerStep = compact ? 10 : 13;
        int sectionGap = compact ? 4 : 6;

        this.sectionLabels.add(
                new SectionLabel(Component.translatable("voxelskin.gui.section.master"), innerLeft, y, false));
        y += headerStep;

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.enabled", cfg.enabled), btn -> {
                    cfg.enabled = !cfg.enabled;
                    btn.setMessage(toggleText("voxelskin.gui.enabled", cfg.enabled));
                    VoxelSkinConfig.save();
                })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.enabled")))
                .bounds(innerLeft, y, halfW, 20)
                .build());

        addRenderableWidget(Button.builder(
                        toggleText("voxelskin.gui.first_person", cfg.enableFirstPersonSleeves), btn -> {
                            cfg.enableFirstPersonSleeves = !cfg.enableFirstPersonSleeves;
                            btn.setMessage(toggleText("voxelskin.gui.first_person", cfg.enableFirstPersonSleeves));
                            VoxelSkinConfig.save();
                        })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.first_person")))
                .bounds(rightX, y, rightW, 20)
                .build());
        y += rowStep + sectionGap;

        this.sectionLabels.add(
                new SectionLabel(Component.translatable("voxelskin.gui.section.parts"), innerLeft, y, true));
        y += headerStep;

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.hat", cfg.enableHat), btn -> {
                    cfg.enableHat = !cfg.enableHat;
                    btn.setMessage(toggleText("voxelskin.gui.hat", cfg.enableHat));
                    VoxelSkinConfig.save();
                })
                .bounds(innerLeft, y, halfW, 20)
                .build());

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.jacket", cfg.enableJacket), btn -> {
                    cfg.enableJacket = !cfg.enableJacket;
                    btn.setMessage(toggleText("voxelskin.gui.jacket", cfg.enableJacket));
                    VoxelSkinConfig.save();
                })
                .bounds(rightX, y, rightW, 20)
                .build());
        y += rowStep;

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.left_sleeve", cfg.enableLeftSleeve), btn -> {
                    cfg.enableLeftSleeve = !cfg.enableLeftSleeve;
                    btn.setMessage(toggleText("voxelskin.gui.left_sleeve", cfg.enableLeftSleeve));
                    VoxelSkinConfig.save();
                })
                .bounds(innerLeft, y, halfW, 20)
                .build());

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.right_sleeve", cfg.enableRightSleeve), btn -> {
                    cfg.enableRightSleeve = !cfg.enableRightSleeve;
                    btn.setMessage(toggleText("voxelskin.gui.right_sleeve", cfg.enableRightSleeve));
                    VoxelSkinConfig.save();
                })
                .bounds(rightX, y, rightW, 20)
                .build());
        y += rowStep;

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.left_pants", cfg.enableLeftPants), btn -> {
                    cfg.enableLeftPants = !cfg.enableLeftPants;
                    btn.setMessage(toggleText("voxelskin.gui.left_pants", cfg.enableLeftPants));
                    VoxelSkinConfig.save();
                })
                .bounds(innerLeft, y, halfW, 20)
                .build());

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.right_pants", cfg.enableRightPants), btn -> {
                    cfg.enableRightPants = !cfg.enableRightPants;
                    btn.setMessage(toggleText("voxelskin.gui.right_pants", cfg.enableRightPants));
                    VoxelSkinConfig.save();
                })
                .bounds(rightX, y, rightW, 20)
                .build());
    }

    private void buildGeometryTab(
            VoxelSkinConfig cfg,
            int innerLeft,
            int halfW,
            int rightX,
            int rightW,
            int y,
            int rowStep,
            boolean compact) {
        int headerStep = compact ? 10 : 13;
        int sectionGap = compact ? 4 : 6;

        this.sectionLabels.add(
                new SectionLabel(Component.translatable("voxelskin.gui.section.hd_preset"), innerLeft, y, false));
        y += headerStep;

        addRenderableWidget(Button.builder(styleText(cfg.thicknessStyle), btn -> {
                    cfg.thicknessStyle = cfg.thicknessStyle == VoxelSkinConfig.ThicknessStyle.FINE_RELIEF
                            ? VoxelSkinConfig.ThicknessStyle.CLASSIC_FULL
                            : VoxelSkinConfig.ThicknessStyle.FINE_RELIEF;
                    btn.setMessage(styleText(cfg.thicknessStyle));
                    VoxelSkinConfig.markGeometryDirty();
                    VoxelSkinConfig.save();
                })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.thickness_style")))
                .bounds(innerLeft, y, halfW, 20)
                .build());

        addRenderableWidget(Button.builder(resolutionText(cfg.maxResolutionScale), btn -> {
                    cfg.maxResolutionScale = nextResolutionScale(cfg.maxResolutionScale);
                    btn.setMessage(resolutionText(cfg.maxResolutionScale));
                    VoxelSkinConfig.markGeometryDirty();
                    VoxelSkinConfig.save();
                })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.max_resolution")))
                .bounds(rightX, y, rightW, 20)
                .build());
        y += rowStep + sectionGap;

        this.sectionLabels.add(
                new SectionLabel(Component.translatable("voxelskin.gui.section.thickness"), innerLeft, y, true));
        y += headerStep;

        FloatConfigSlider headSlider = new FloatConfigSlider(
                innerLeft,
                y,
                halfW,
                20,
                "voxelskin.gui.head_thickness",
                VoxelSkinConfig.MIN_HEAD_THICKNESS,
                VoxelSkinConfig.MAX_HEAD_THICKNESS,
                cfg.headThickness,
                val -> {
                    if (Math.abs(cfg.headThickness - val) > 1.0e-5f) {
                        cfg.headThickness = val;
                        VoxelSkinConfig.markGeometryDirty();
                    }
                });
        headSlider.setTooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.head_thickness")));
        addRenderableWidget(headSlider);

        FloatConfigSlider bodySlider = new FloatConfigSlider(
                rightX,
                y,
                rightW,
                20,
                "voxelskin.gui.body_thickness",
                VoxelSkinConfig.MIN_BODY_THICKNESS,
                VoxelSkinConfig.MAX_BODY_THICKNESS,
                cfg.bodyThickness,
                val -> {
                    if (Math.abs(cfg.bodyThickness - val) > 1.0e-5f) {
                        cfg.bodyThickness = val;
                        VoxelSkinConfig.markGeometryDirty();
                    }
                });
        bodySlider.setTooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.body_thickness")));
        addRenderableWidget(bodySlider);
        y += rowStep;

        FloatConfigSlider skullSlider = new FloatConfigSlider(
                innerLeft,
                y,
                halfW,
                20,
                "voxelskin.gui.skull_thickness",
                VoxelSkinConfig.MIN_SKULL_THICKNESS,
                VoxelSkinConfig.MAX_SKULL_THICKNESS,
                cfg.skullThickness,
                val -> {
                    if (Math.abs(cfg.skullThickness - val) > 1.0e-5f) {
                        cfg.skullThickness = val;
                        VoxelSkinConfig.markGeometryDirty();
                    }
                });
        skullSlider.setTooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.skull_thickness")));
        addRenderableWidget(skullSlider);

        addRenderableWidget(Button.builder(
                        toggleText("voxelskin.gui.backfaces", cfg.renderBackfacesOnTransparentInner), btn -> {
                            cfg.renderBackfacesOnTransparentInner = !cfg.renderBackfacesOnTransparentInner;
                            btn.setMessage(toggleText("voxelskin.gui.backfaces", cfg.renderBackfacesOnTransparentInner));
                            VoxelSkinConfig.markGeometryDirty();
                            VoxelSkinConfig.save();
                        })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.backfaces")))
                .bounds(rightX, y, rightW, 20)
                .build());
    }

    private void buildSkullsPerfTab(
            VoxelSkinConfig cfg,
            int innerLeft,
            int innerWidth,
            int halfW,
            int rightX,
            int rightW,
            int y,
            int rowStep,
            boolean compact) {
        int headerStep = compact ? 10 : 13;
        int sectionGap = compact ? 4 : 6;

        this.sectionLabels.add(
                new SectionLabel(Component.translatable("voxelskin.gui.section.skulls"), innerLeft, y, false));
        y += headerStep;

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.skull_blocks", cfg.enableSkullBlocks), btn -> {
                    cfg.enableSkullBlocks = !cfg.enableSkullBlocks;
                    btn.setMessage(toggleText("voxelskin.gui.skull_blocks", cfg.enableSkullBlocks));
                    VoxelSkinConfig.save();
                })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.skull_blocks")))
                .bounds(innerLeft, y, halfW, 20)
                .build());

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.skull_items", cfg.enableSkullItems), btn -> {
                    cfg.enableSkullItems = !cfg.enableSkullItems;
                    btn.setMessage(toggleText("voxelskin.gui.skull_items", cfg.enableSkullItems));
                    VoxelSkinConfig.save();
                })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.skull_items")))
                .bounds(rightX, y, rightW, 20)
                .build());
        y += rowStep + sectionGap;

        this.sectionLabels.add(
                new SectionLabel(Component.translatable("voxelskin.gui.section.perf"), innerLeft, y, true));
        y += headerStep;

        addRenderableWidget(Button.builder(toggleText("voxelskin.gui.greedy", cfg.greedyMeshing), btn -> {
                    cfg.greedyMeshing = !cfg.greedyMeshing;
                    btn.setMessage(toggleText("voxelskin.gui.greedy", cfg.greedyMeshing));
                    VoxelSkinConfig.markGeometryDirty();
                    VoxelSkinConfig.save();
                })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.greedy")))
                .bounds(innerLeft, y, halfW, 20)
                .build());

        addRenderableWidget(Button.builder(
                        toggleText("voxelskin.gui.translucent", cfg.enableTranslucentPixels), btn -> {
                            cfg.enableTranslucentPixels = !cfg.enableTranslucentPixels;
                            btn.setMessage(toggleText("voxelskin.gui.translucent", cfg.enableTranslucentPixels));
                            VoxelSkinConfig.markGeometryDirty();
                            VoxelSkinConfig.save();
                        })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.translucent")))
                .bounds(rightX, y, rightW, 20)
                .build());
        y += rowStep;

        IntConfigSlider lodSlider = new IntConfigSlider(
                innerLeft,
                y,
                halfW,
                20,
                "voxelskin.gui.lod_distance",
                VoxelSkinConfig.MIN_LOD_DISTANCE,
                VoxelSkinConfig.MAX_LOD_DISTANCE,
                cfg.renderDistanceLod,
                val -> cfg.renderDistanceLod = val);
        lodSlider.setTooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.lod_distance")));
        addRenderableWidget(lodSlider);

        IntConfigSlider alphaSlider = new IntConfigSlider(
                rightX,
                y,
                rightW,
                20,
                "voxelskin.gui.alpha_threshold",
                VoxelSkinConfig.MIN_ALPHA_THRESHOLD,
                VoxelSkinConfig.MAX_ALPHA_THRESHOLD,
                cfg.alphaThreshold,
                val -> {
                    if (cfg.alphaThreshold != val) {
                        cfg.alphaThreshold = val;
                        VoxelSkinConfig.markGeometryDirty();
                    }
                });
        alphaSlider.setTooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.alpha_threshold")));
        addRenderableWidget(alphaSlider);
        y += rowStep;

        addRenderableWidget(Button.builder(Component.translatable("voxelskin.gui.rebuild_cache"), btn -> {
                    VoxelSkinRuntime.clearAllMeshes();
                    this.actionNotice = Component.translatable("voxelskin.gui.notice.rebuilt");
                })
                .tooltip(Tooltip.create(Component.translatable("voxelskin.gui.tooltip.rebuild_cache")))
                .bounds(innerLeft, y, innerWidth, 20)
                .build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // 先绘制原版全景或模糊背景，再叠加状态条与主卡片底板，确保控件与面板层级正确不被遮盖
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(this.panelLeft, this.statusTop, this.panelRight, this.statusBottom, COLOR_STATUS_BG);
        drawBorder(graphics, this.panelLeft, this.statusTop, this.panelRight, this.statusBottom, COLOR_STATUS_BORDER);

        graphics.fill(this.panelLeft, this.cardTop, this.panelRight, this.cardBottom, COLOR_CARD_BG);
        drawBorder(graphics, this.panelLeft, this.cardTop, this.panelRight, this.cardBottom, COLOR_CARD_BORDER);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        if (this.activeTabRight > this.activeTabLeft) {
            graphics.fill(
                    this.activeTabLeft + 1,
                    this.tabBarBottom - 2,
                    this.activeTabRight - 1,
                    this.tabBarBottom,
                    COLOR_TAB_ACCENT);
        }

        graphics.centeredText(this.font, this.title, this.width / 2, this.titleY, 0xFFFFFFFF);

        Component statusText = buildStatusText();
        int statusTextY = this.statusTop + (this.statusBottom - this.statusTop - this.font.lineHeight) / 2 + 1;
        int maxStatusWidth = Math.max(80, this.panelRight - this.panelLeft - 12);
        drawCenteredEllipsizedText(graphics, statusText, this.width / 2, statusTextY, maxStatusWidth, COLOR_STATS);

        for (SectionLabel label : this.sectionLabels) {
            if (label.drawDivider()) {
                graphics.fill(
                        this.panelLeft + PANEL_PADDING,
                        label.y() - 4,
                        this.panelRight - PANEL_PADDING,
                        label.y() - 3,
                        COLOR_DIVIDER);
            }
            graphics.text(this.font, label.text(), label.x(), label.y(), COLOR_SECTION_HEADER);
        }

        int noticeY = this.cardBottom - 11;
        int maxNoticeWidth = Math.max(80, this.panelRight - this.panelLeft - PANEL_PADDING * 2);
        if (this.actionNotice != null) {
            drawCenteredEllipsizedText(graphics, this.actionNotice, this.width / 2, noticeY, maxNoticeWidth, COLOR_NOTICE);
        } else if (VoxelSkinRuntime.isLegacySkinLayersDetected()) {
            drawCenteredEllipsizedText(
                    graphics,
                    Component.translatable("voxelskin.gui.notice.legacy_conflict"),
                    this.width / 2,
                    noticeY,
                    maxNoticeWidth,
                    COLOR_WARN);
        }
    }

    @Override
    public void onClose() {
        VoxelSkinConfig.save();
        Minecraft mc = this.minecraft != null ? this.minecraft : Minecraft.getInstance();
        if (mc != null && mc.gui != null) {
            mc.gui.setScreen(this.parent);
        }
    }

    private void drawCenteredEllipsizedText(
            GuiGraphicsExtractor graphics, Component text, int centerX, int y, int maxWidth, int color) {
        if (this.font.width(text) <= maxWidth) {
            graphics.centeredText(this.font, text, centerX, y, color);
            return;
        }
        String ellipsis = "……";
        int ellipsisWidth = this.font.width(ellipsis);
        String trimmed = this.font.plainSubstrByWidth(text.getString(), Math.max(0, maxWidth - ellipsisWidth));
        graphics.centeredText(this.font, Component.literal(trimmed + ellipsis), centerX, y, color);
    }

    private Component buildStatusText() {
        SkinMeshCache.CacheStats stats = SkinMeshCache.snapshotStats();
        SkinMeshSet local = SkinMeshCache.getLastLocalPlayerMesh();
        if (local != null) {
            return Component.translatable(
                    "voxelskin.gui.status.active",
                    local.layout().width(),
                    local.layout().height(),
                    local.layout().scale(),
                    local.totalPlayerQuads(),
                    stats.cachedSkinCount());
        }
        int maxPx = VoxelSkinConstants.BASE_SKIN_WIDTH * VoxelSkinConfig.get().maxResolutionScale;
        return Component.translatable("voxelskin.gui.status.idle", stats.cachedSkinCount(), maxPx, maxPx);
    }

    private static Component toggleText(String key, boolean enabled) {
        return Component.translatable(
                key, enabled ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private static Component styleText(VoxelSkinConfig.ThicknessStyle style) {
        String styleKey = style == VoxelSkinConfig.ThicknessStyle.FINE_RELIEF
                ? "voxelskin.gui.style.fine_relief"
                : "voxelskin.gui.style.classic_full";
        return Component.translatable("voxelskin.gui.thickness_style", Component.translatable(styleKey));
    }

    private static Component resolutionText(int scale) {
        int px = VoxelSkinConstants.BASE_SKIN_WIDTH * scale;
        return Component.translatable("voxelskin.gui.max_resolution", px, scale);
    }

    private static int nextResolutionScale(int current) {
        return switch (current) {
            case 1 -> 2;
            case 2 -> 4;
            case 4 -> 8;
            default -> 1;
        };
    }

    private static void drawBorder(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
        graphics.fill(x0, y0, x1, y0 + 1, color);
        graphics.fill(x0, y1 - 1, x1, y1, color);
        graphics.fill(x0, y0, x0 + 1, y1, color);
        graphics.fill(x1 - 1, y0, x1, y1, color);
    }

    @FunctionalInterface
    private interface FloatConsumer {
        void accept(float value);
    }

    @FunctionalInterface
    private interface IntConsumer {
        void accept(int value);
    }

    private static final class FloatConfigSlider extends AbstractSliderButton {
        private final String labelKey;
        private final float min;
        private final float max;
        private final FloatConsumer onApply;

        FloatConfigSlider(
                int x,
                int y,
                int width,
                int height,
                String labelKey,
                float min,
                float max,
                float initial,
                FloatConsumer onApply) {
            super(x, y, width, height, CommonComponents.EMPTY, (initial - min) / (max - min));
            this.labelKey = labelKey;
            this.min = min;
            this.max = max;
            this.onApply = onApply;
            updateMessage();
        }

        private float currentValue() {
            float raw = this.min + (float) this.value * (this.max - this.min);
            return Math.round(raw * 100.0f) / 100.0f;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(
                    this.labelKey, String.format(Locale.ROOT, "%.2f", currentValue())));
        }

        @Override
        protected void applyValue() {
            this.onApply.accept(currentValue());
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            super.onRelease(event);
            VoxelSkinConfig.save();
        }
    }

    private static final class IntConfigSlider extends AbstractSliderButton {
        private final String labelKey;
        private final int min;
        private final int max;
        private final IntConsumer onApply;

        IntConfigSlider(
                int x,
                int y,
                int width,
                int height,
                String labelKey,
                int min,
                int max,
                int initial,
                IntConsumer onApply) {
            super(x, y, width, height, CommonComponents.EMPTY, (double) (initial - min) / (max - min));
            this.labelKey = labelKey;
            this.min = min;
            this.max = max;
            this.onApply = onApply;
            updateMessage();
        }

        private int currentValue() {
            return (int) Math.round(this.min + this.value * (this.max - this.min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(this.labelKey, currentValue()));
        }

        @Override
        protected void applyValue() {
            this.onApply.accept(currentValue());
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            super.onRelease(event);
            VoxelSkinConfig.save();
        }
    }
}

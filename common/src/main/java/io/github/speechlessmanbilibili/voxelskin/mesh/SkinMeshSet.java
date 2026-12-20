// SPDX-FileCopyrightText: 2026 Speechlessmanbilibili
// SPDX-License-Identifier: LGPL-3.0-or-later

package io.github.speechlessmanbilibili.voxelskin.mesh;

/**
 * 某张皮肤贴图对应的全套 3D 外层网格缓存条目。
 */
public final class SkinMeshSet {
    private final SkinPixelGrid.SkinLayout layout;
    private final boolean slim;
    private final long geometryRevision;
    private final BakedVoxelMesh hat;
    private final BakedVoxelMesh jacket;
    private final BakedVoxelMesh leftSleeve;
    private final BakedVoxelMesh rightSleeve;
    private final BakedVoxelMesh leftPants;
    private final BakedVoxelMesh rightPants;
    private final BakedVoxelMesh skullHat;
    private final int totalPlayerQuads;

    public SkinMeshSet(
            SkinPixelGrid.SkinLayout layout,
            boolean slim,
            long geometryRevision,
            BakedVoxelMesh hat,
            BakedVoxelMesh jacket,
            BakedVoxelMesh leftSleeve,
            BakedVoxelMesh rightSleeve,
            BakedVoxelMesh leftPants,
            BakedVoxelMesh rightPants,
            BakedVoxelMesh skullHat) {
        this.layout = layout;
        this.slim = slim;
        this.geometryRevision = geometryRevision;
        this.hat = hat;
        this.jacket = jacket;
        this.leftSleeve = leftSleeve;
        this.rightSleeve = rightSleeve;
        this.leftPants = leftPants;
        this.rightPants = rightPants;
        this.skullHat = skullHat;
        this.totalPlayerQuads = hat.quadCount()
                + jacket.quadCount()
                + leftSleeve.quadCount()
                + rightSleeve.quadCount()
                + leftPants.quadCount()
                + rightPants.quadCount();
    }

    public SkinPixelGrid.SkinLayout layout() {
        return this.layout;
    }

    public boolean slim() {
        return this.slim;
    }

    public long geometryRevision() {
        return this.geometryRevision;
    }

    public BakedVoxelMesh hat() {
        return this.hat;
    }

    public BakedVoxelMesh jacket() {
        return this.jacket;
    }

    public BakedVoxelMesh leftSleeve() {
        return this.leftSleeve;
    }

    public BakedVoxelMesh rightSleeve() {
        return this.rightSleeve;
    }

    public BakedVoxelMesh leftPants() {
        return this.leftPants;
    }

    public BakedVoxelMesh rightPants() {
        return this.rightPants;
    }

    public BakedVoxelMesh skullHat() {
        return this.skullHat;
    }

    public int totalPlayerQuads() {
        return this.totalPlayerQuads;
    }

    public boolean hasAnyPlayerMesh() {
        return this.totalPlayerQuads > 0;
    }
}

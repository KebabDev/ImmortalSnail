package com.kebab.immortalsnail.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Model geometry transcribed from the project's Blockbench model. */
public final class SnailModel extends EntityModel<SnailRenderState> {
    private final ModelPart house;
    private final ModelPart leftTentacle;
    private final ModelPart rightTentacle;
    private static final float LEFT_TENTACLE_X_ROT = (float) Math.toRadians(6.67262);
    private static final float RIGHT_TENTACLE_X_ROT = (float) Math.toRadians(-5.88037);

    public SnailModel(ModelPart root) {
        super(root);
        house = root.getChild("house");
        ModelPart tentacles = root.getChild("tentacles");
        leftTentacle = tentacles.getChild("left");
        rightTentacle = tentacles.getChild("right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Blockbench Body/Main part: [-8, 0, -5] to [8, 1, 3].
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -1.0F, -5.0F, 16.0F, 1.0F, 8.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        // The two short tail segments extend from the rear edge of the body.
        body.addOrReplaceChild("tail_1", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(8.0F, -1.0F, -4.0F, 2.0F, 1.0F, 6.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("tail_2", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(10.0F, -1.0F, -3.0F, 2.0F, 1.0F, 4.0F),
                PartPose.ZERO);

        // Blockbench House: [0, 1, -5] to [8, 9, 3].
        root.addOrReplaceChild("house", CubeListBuilder.create()
                        .texOffs(0, 9).addBox(0.0F, -9.0F, -5.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        // Blockbench's Y axis points upward; Minecraft model-part Y points downward.
        PartDefinition tentacles = root.addOrReplaceChild("tentacles", CubeListBuilder.create(),
                PartPose.offset(7.0F, 23.0F, 2.0F));
        tentacles.addOrReplaceChild("left", CubeListBuilder.create()
                        .texOffs(0, 25).addBox(-1.0F, -8.0F, -1.0F, 1.0F, 8.0F, 1.0F),
                PartPose.offsetAndRotation(-14.0F, 0.5F, 0.0F,
                        LEFT_TENTACLE_X_ROT, (float) Math.toRadians(0.98883),
                        (float) Math.toRadians(-18.7815)));
        tentacles.addOrReplaceChild("right", CubeListBuilder.create()
                        .texOffs(4, 25).addBox(-1.0F, -8.0F, -1.0F, 1.0F, 8.0F, 1.0F),
                PartPose.offsetAndRotation(-14.0F, 0.5F, -5.0F,
                        RIGHT_TENTACLE_X_ROT, (float) Math.toRadians(2.59908),
                        (float) Math.toRadians(-19.08258)));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(SnailRenderState state) {
        super.setupAnim(state);
        float wiggle = (float) Math.sin(state.ageInTicks * 0.15F) * 0.08F;
        leftTentacle.xRot = LEFT_TENTACLE_X_ROT + wiggle;
        rightTentacle.xRot = RIGHT_TENTACLE_X_ROT - wiggle;
        house.yRot = (float) Math.sin(state.ageInTicks * 0.04F) * 0.025F;
    }
}

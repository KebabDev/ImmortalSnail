package com.kebab.immortalsnail.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class SnailModel extends EntityModel<SnailRenderState> {
    private final ModelPart body;
    private final ModelPart shell;
    private final ModelPart head;
    private final ModelPart leftFeel;
    private final ModelPart rightFeel;

    public SnailModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        shell = root.getChild("shell");
        head = root.getChild("head");
        leftFeel = root.getChild("left_feeler");
        rightFeel = root.getChild("right_feeler");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -1.0F, -3.5F, 4.0F, 1.0F, 7.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        root.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 9).addBox(-2.0F, -5.0F, -3.5F, 4.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(18, 0).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 23.0F, 3.0F));
        root.addOrReplaceChild("left_feeler", CubeListBuilder.create().texOffs(0, 13).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 23.0F, 3.0F, 0.0F, 0.0F, 0.20F));
        root.addOrReplaceChild("right_feeler", CubeListBuilder.create().texOffs(6, 13).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.0F, 23.0F, 3.0F, 0.0F, 0.0F, -0.20F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(SnailRenderState state) {
        super.setupAnim(state);
        float wiggle = (float) Math.sin(state.ageInTicks * 0.15F) * 0.08F;
        leftFeel.xRot = wiggle;
        rightFeel.xRot = -wiggle;
        shell.yRot = (float) Math.sin(state.ageInTicks * 0.04F) * 0.025F;
    }
}

package com.kebab.immortalsnail.client.renderer;

import com.kebab.immortalsnail.client.ImmortalSnailClient;
import com.kebab.immortalsnail.client.model.SnailModel;
import com.kebab.immortalsnail.client.model.SnailRenderState;
import com.kebab.immortalsnail.entity.ImmortalSnailEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import net.minecraft.resources.Identifier;

public final class SnailRenderer extends MobRenderer<ImmortalSnailEntity, SnailRenderState, SnailModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("immortalsnail", "textures/entity/immortal_snail.png");

    public SnailRenderer(EntityRendererProvider.Context context) {
        super(context, new SnailModel(context.bakeLayer(ImmortalSnailClient.SNAIL_LAYER)), 0.25F);
    }

    @Override
    public SnailRenderState createRenderState() {
        return new SnailRenderState();
    }

    @Override
    public Identifier getTextureLocation(SnailRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void setupRotations(SnailRenderState state, PoseStack poseStack, float bodyRot, float scale) {
        super.setupRotations(state, poseStack, bodyRot, scale);
        // The Blockbench model's feelers point along local -X; rotate that axis
        // onto Minecraft's forward (-Z) model axis before entity yaw is applied.
        poseStack.mulPose(new Matrix4f().rotationY((float) Math.PI / 2.0F));
    }
}

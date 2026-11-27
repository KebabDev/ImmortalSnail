package com.kebab.immortalsnail.client.renderer;

import com.kebab.immortalsnail.client.ImmortalSnailClient;
import com.kebab.immortalsnail.client.model.SnailModel;
import com.kebab.immortalsnail.client.model.SnailRenderState;
import com.kebab.immortalsnail.entity.ImmortalSnailEntity;
import net.minecraft.core.Direction;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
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
    public void extractRenderState(ImmortalSnailEntity entity, SnailRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.surfaceNormal = entity.getSurfaceNormal();
    }

    @Override
    public Identifier getTextureLocation(SnailRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void setupRotations(SnailRenderState state, PoseStack poseStack, float bodyRot, float scale) {
        super.setupRotations(state, poseStack, bodyRot, scale);
        Vector3f normal = new Vector3f(state.surfaceNormal.getStepX(), state.surfaceNormal.getStepY(), state.surfaceNormal.getStepZ());
        normal.rotate(new Quaternionf().rotationY((float) Math.toRadians(bodyRot - 180.0F)));
        Quaternionf surfaceRotation = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), normal);
        poseStack.mulPose(new Matrix4f().rotation(surfaceRotation));
        // The model's feelers point along local -X; align that with Minecraft's forward axis.
        poseStack.mulPose(new Matrix4f().rotationY((float) -Math.PI / 2.0F));
    }
}

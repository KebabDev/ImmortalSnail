package com.kebab.immortalsnail.client.renderer;

import com.kebab.immortalsnail.client.ImmortalSnailClient;
import com.kebab.immortalsnail.client.model.SnailModel;
import com.kebab.immortalsnail.client.model.SnailRenderState;
import com.kebab.immortalsnail.entity.ImmortalSnailEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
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
}

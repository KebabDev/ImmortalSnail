package com.kebab.immortalsnail.client;

import com.kebab.immortalsnail.entity.ModEntityTypes;
import com.kebab.immortalsnail.client.model.SnailModel;
import com.kebab.immortalsnail.client.renderer.SnailRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;

public final class ImmortalSnailClient implements ClientModInitializer {
    public static final ModelLayerLocation SNAIL_LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath("immortalsnail", "immortal_snail"), "main");

    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(SNAIL_LAYER, SnailModel::createBodyLayer);
        EntityRenderers.register(ModEntityTypes.IMMORTAL_SNAIL, SnailRenderer::new);
    }
}

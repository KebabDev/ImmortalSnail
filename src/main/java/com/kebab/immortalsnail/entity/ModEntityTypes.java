package com.kebab.immortalsnail.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntityTypes {
    private static final ResourceKey<EntityType<?>> SNAIL_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("immortalsnail", "immortal_snail"));

    public static final EntityType<ImmortalSnailEntity> IMMORTAL_SNAIL = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            SNAIL_KEY,
            EntityType.Builder.<ImmortalSnailEntity>of(ImmortalSnailEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.35F)
                    .clientTrackingRange(10)
                    .updateInterval(3)
                    .build(SNAIL_KEY)
    );

    private ModEntityTypes() { }

    public static void initialize() {
        FabricDefaultAttributeRegistry.register(IMMORTAL_SNAIL, ImmortalSnailEntity.createAttributes());
    }
}

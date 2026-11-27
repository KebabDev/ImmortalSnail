package com.kebab.immortalsnail.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.UUID;

public final class ImmortalSnailEntity extends Mob {
    private static final ResourceKey<DamageType> SNAIL_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("immortalsnail", "snail"));
    private Player target;
    private boolean paused;
    private UUID owner;
    private MoveControl groundMoveControl;
    private SmoothSwimmingMoveControl<ImmortalSnailEntity> swimMoveControl;

    public ImmortalSnailEntity(EntityType<? extends ImmortalSnailEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.groundMoveControl = this.moveControl;
        this.swimMoveControl = new SmoothSwimmingMoveControl<>(this, 85, 10, 0.09F, 0.5F, false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        AmphibiousPathNavigation navigation = new AmphibiousPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.MOVEMENT_SPEED, 0.10)
                .add(Attributes.FOLLOW_RANGE, 128.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FollowPlayerGoal());
    }

    @Override
    public void tick() {
        if (this.isInWater()) {
            this.moveControl = this.swimMoveControl;
            this.setNoGravity(true);
        } else {
            this.moveControl = this.groundMoveControl;
            this.setNoGravity(false);
        }
        super.tick();
        if (!paused && !this.level().isClientSide() && this.tickCount % 4 == 0) {
            ServerLevel level = (ServerLevel) this.level();
            AABB touchBox = this.getBoundingBox().inflate(0.12);
            for (Player player : this.level().getEntitiesOfClass(Player.class, touchBox)) {
                if (player.isAlive() && this.distanceToSqr(player) < 1.0) {
                    var damageType = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(SNAIL_DAMAGE);
                    player.hurtServer(level, new DamageSource(damageType, this), 1_000_000.0F);
                }
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
        if (paused) {
            this.target = null;
            this.getNavigation().stop();
        }
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (owner != null) output.putString("Owner", owner.toString());
        output.putBoolean("Paused", paused);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getString("Owner").ifPresent(value -> {
            try { owner = UUID.fromString(value); } catch (IllegalArgumentException ignored) { owner = null; }
        });
        paused = input.getBooleanOr("Paused", false);
    }

    private final class FollowPlayerGoal extends Goal {
        private int repathDelay;

        private FollowPlayerGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (paused) return false;
            target = owner == null
                    ? level().getNearestPlayer(ImmortalSnailEntity.this, 128.0)
                    : level().getPlayerByUUID(owner);
            if (target != null && ImmortalSnailEntity.this.distanceToSqr(target) > 128.0 * 128.0) target = null;
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !paused && target != null && target.isAlive() && target.level() == level() && distanceToSqr(target) > 0.7;
        }

        @Override
        public void tick() {
            if (paused || target == null) return;
            getLookControl().setLookAt(target, 20.0F, 20.0F);
            if (--repathDelay <= 0) {
                repathDelay = 20;
                PathNavigation navigation = getNavigation();
                navigation.moveTo(target, 1.0);
            }
        }

        @Override
        public void stop() {
            target = null;
            getNavigation().stop();
        }
    }
}

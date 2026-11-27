package com.kebab.immortalsnail.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;

public final class ImmortalSnailEntity extends Mob {
    private Player target;

    public ImmortalSnailEntity(EntityType<? extends ImmortalSnailEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.MOVEMENT_SPEED, 0.035)
                .add(Attributes.FOLLOW_RANGE, 128.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FollowPlayerGoal());
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount % 4 == 0) {
            AABB touchBox = this.getBoundingBox().inflate(0.12);
            for (Player player : this.level().getEntitiesOfClass(Player.class, touchBox)) {
                if (player.isAlive() && this.distanceToSqr(player) < 1.0) {
                    player.kill((ServerLevel) this.level());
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

    private final class FollowPlayerGoal extends Goal {
        private int repathDelay;

        private FollowPlayerGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            target = level().getNearestPlayer(ImmortalSnailEntity.this, 128.0);
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isAlive() && target.level() == level() && distanceToSqr(target) > 0.7;
        }

        @Override
        public void tick() {
            if (target == null) return;
            getLookControl().setLookAt(target, 20.0F, 20.0F);
            if (--repathDelay <= 0) {
                repathDelay = 20;
                PathNavigation navigation = getNavigation();
                navigation.moveTo(target, 0.12);
            }
        }

        @Override
        public void stop() {
            target = null;
            getNavigation().stop();
        }
    }
}

package com.kebab.immortalsnail.entity;

import com.kebab.immortalsnail.SnailConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

import java.util.UUID;

public final class ImmortalSnailEntity extends Mob {
    private static final EntityDataAccessor<Direction> SURFACE_NORMAL = SynchedEntityData.defineId(
            ImmortalSnailEntity.class, EntityDataSerializers.DIRECTION);
    private static final ResourceKey<DamageType> SNAIL_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("immortalsnail", "snail"));
    private static final ResourceKey<DamageType> SNAIL_ARMOR_SAFE_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("immortalsnail", "snail_armor_safe"));

    private Player target;
    private boolean paused;
    private UUID owner;
    private int surfaceTransitionCooldown;

    public ImmortalSnailEntity(EntityType<? extends ImmortalSnailEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SURFACE_NORMAL, Direction.UP);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.MOVEMENT_SPEED, 0.10)
                .add(Attributes.FOLLOW_RANGE, 128.0);
    }

    @Override
    protected void registerGoals() {
        // Surface movement is handled directly so the snail can crawl in any direction.
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;

        ServerLevel level = (ServerLevel) this.level();
        if (surfaceTransitionCooldown > 0) surfaceTransitionCooldown--;
        updateTarget();
        Vec3 velocity = this.getDeltaMovement();
        this.setDeltaMovement(0.0, this.isNoGravity() ? 0.0 : velocity.y, 0.0);

        if (!paused && target != null && target.isAlive()) {
            if (this.isInWater()) {
                Vec3 toTarget = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(centerPosition());
                moveToward(toTarget.normalize(), SnailConfig.getSpeed() * 0.82);
            } else {
                crawlTowardTarget(level);
            }
        } else {
            this.setNoGravity(isSupported(level, getSurfaceNormal()));
        }

        if (!paused && this.tickCount % 4 == 0) {
            AABB touchBox = this.getBoundingBox().inflate(0.12);
            for (Player player : level.getEntitiesOfClass(Player.class, touchBox)) {
                if (player.isAlive() && this.distanceToSqr(player) < 1.0) {
                    ResourceKey<DamageType> damageKey = SnailConfig.shouldBreakArmor()
                            ? SNAIL_DAMAGE : SNAIL_ARMOR_SAFE_DAMAGE;
                    var damageType = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(damageKey);
                    player.hurtServer(level, new DamageSource(damageType, this), 1_000_000.0F);
                }
            }
        }
    }

    private void updateTarget() {
        if (owner == null) {
            target = this.level().getNearestPlayer(this, 128.0);
        } else {
            target = this.level().getPlayerByUUID(owner);
            if (target != null && distanceToSqr(target) > 128.0 * 128.0) target = null;
        }
    }

    private void crawlTowardTarget(ServerLevel level) {
        Direction normal = getSurfaceNormal();
        Vec3 start = centerPosition();
        Vec3 toTarget = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(start);
        SurfaceContact contact = findSupport(level, start, normal);
        if (contact == null) {
            SurfaceContact turn = isWallNormal(normal) && surfaceTransitionCooldown == 0
                    ? findWallTurn(level, normal, toTarget.y >= 0.0 ? Direction.UP : Direction.DOWN) : null;
            if (turn != null) {
                setSurfaceNormal(turn.normal());
                snapToSurface(turn.normal(), turn.hit().getLocation(), turn.anchor());
                normal = turn.normal();
            } else {
                this.setNoGravity(false);
                Vec3 horizontal = toTarget.multiply(1.0, 0.0, 1.0);
                if (horizontal.lengthSqr() > 1.0e-5) moveToward(horizontal.normalize(), SnailConfig.getSpeed() * 0.65);
                return;
            }
        } else {
            snapToSurface(normal, contact.hit().getLocation(), start);
        }

        toTarget = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(centerPosition());
        Vec3 normalVector = normalVec(normal);
        Vec3 tangent = toTarget.subtract(normalVector.scale(toTarget.dot(normalVector)));
        if (tangent.lengthSqr() < 1.0e-5) {
            tangent = normal.getAxis().isVertical() ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        }
        tangent = tangent.normalize();
        Vec3 movement = tangent.scale(SnailConfig.getSpeed());
        start = centerPosition();
        this.move(MoverType.SELF, movement);

        if (centerPosition().distanceToSqr(start) < movement.lengthSqr() * 0.25) {
            BlockHitResult hit = level.clip(new ClipContext(start, start.add(tangent.scale(0.75)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == BlockHitResult.Type.BLOCK
                    && !level.getBlockState(hit.getBlockPos()).getCollisionShape(level, hit.getBlockPos()).isEmpty()) {
                Direction hitNormal = hit.getDirection();
                if (hitNormal != getSurfaceNormal() && surfaceTransitionCooldown == 0) {
                    setSurfaceNormal(hitNormal);
                    snapToSurface(hitNormal, hit.getLocation(), centerPosition());
                    normal = hitNormal;
                }
            }
        }

        normal = getSurfaceNormal();
        Vec3 movedCenter = centerPosition();
        contact = findSupport(level, movedCenter, normal);
        if (contact != null) {
            snapToSurface(normal, contact.hit().getLocation(), movedCenter);
        } else if (isWallNormal(normal) && surfaceTransitionCooldown == 0) {
            Vec3 towardTarget = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(movedCenter);
            SurfaceContact turn = findWallTurn(level, normal, towardTarget.y >= 0.0 ? Direction.UP : Direction.DOWN);
            if (turn != null) {
                setSurfaceNormal(turn.normal());
                snapToSurface(turn.normal(), turn.hit().getLocation(), turn.anchor());
                normal = turn.normal();
            }
        }
        boolean supported = findSupport(level, centerPosition(), normal) != null;
        this.setNoGravity(supported);
        if (supported) this.setDeltaMovement(Vec3.ZERO);
        Vec3 facing = target.position().subtract(centerPosition());
        Vec3 finalNormal = normalVec(getSurfaceNormal());
        facing = facing.subtract(finalNormal.scale(facing.dot(finalNormal)));
        if (facing.horizontalDistanceSqr() > 1.0e-5) {
            this.setYRot((float) Math.toDegrees(Math.atan2(-facing.x, facing.z)));
        }
        this.setYBodyRot(this.getYRot());
    }

    private void moveToward(Vec3 direction, double speed) {
        if (direction.lengthSqr() < 1.0e-6) return;
        this.move(MoverType.SELF, direction.normalize().scale(speed));
        this.setYRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        this.setYBodyRot(this.getYRot());
    }

    private boolean isSupported(ServerLevel level, Direction normal) {
        return findSupport(level, centerPosition(), normal) != null;
    }

    private SurfaceContact findSupport(ServerLevel level, Vec3 center, Direction normal) {
        Vec3 normalVector = normalVec(normal);
        double halfExtent = normal.getAxis().isVertical() ? this.getBbHeight() * 0.5 : this.getBbWidth() * 0.5;
        Vec3 start = center.add(normalVector.scale(0.08));
        Vec3 end = center.subtract(normalVector.scale(halfExtent + 0.12));
        BlockHitResult hit = level.clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == BlockHitResult.Type.BLOCK && hit.getDirection() == normal
                ? new SurfaceContact(normal, hit, center) : null;
    }

    private SurfaceContact findWallTurn(ServerLevel level, Direction wallNormal, Direction preferred) {
        Vec3 anchor = centerPosition().subtract(normalVec(wallNormal).scale(this.getBbWidth() * 0.5 + 0.15));
        Direction otherVertical = preferred == Direction.UP ? Direction.DOWN : Direction.UP;
        for (Direction candidate : new Direction[]{preferred, otherVertical}) {
            double halfExtent = this.getBbHeight() * 0.5;
            Vec3 candidateNormal = normalVec(candidate);
            Vec3 start = anchor.add(candidateNormal.scale(0.08));
            Vec3 end = anchor.subtract(candidateNormal.scale(halfExtent + 0.12));
            BlockHitResult hit = level.clip(new ClipContext(start, end,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == BlockHitResult.Type.BLOCK && hit.getDirection() == candidate) {
                return new SurfaceContact(candidate, hit, anchor);
            }
        }
        return null;
    }

    private static boolean isWallNormal(Direction normal) {
        return normal.getAxis().isHorizontal();
    }

    private void snapToSurface(Direction normal, Vec3 hitLocation, Vec3 anchor) {
        double halfExtent = normal.getAxis().isVertical() ? this.getBbHeight() * 0.5 : this.getBbWidth() * 0.5;
        double surfaceCoordinate = switch (normal.getAxis()) {
            case X -> hitLocation.x;
            case Y -> hitLocation.y;
            case Z -> hitLocation.z;
        };
        double snappedCoordinate = surfaceCoordinate + normal.getAxisDirection().getStep() * (halfExtent + 0.025);
        double x = normal.getAxis() == Direction.Axis.X ? snappedCoordinate : anchor.x;
        double y = normal.getAxis() == Direction.Axis.Y ? snappedCoordinate : anchor.y;
        double z = normal.getAxis() == Direction.Axis.Z ? snappedCoordinate : anchor.z;
        this.setPos(x, y - this.getBbHeight() * 0.5, z);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private Vec3 centerPosition() {
        return this.position().add(0.0, this.getBbHeight() * 0.5, 0.0);
    }

    private static Vec3 normalVec(Direction direction) {
        return new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    private record SurfaceContact(Direction normal, BlockHitResult hit, Vec3 anchor) { }

    public Direction getSurfaceNormal() {
        return this.entityData.get(SURFACE_NORMAL);
    }

    private void setSurfaceNormal(Direction normal) {
        if (this.entityData.get(SURFACE_NORMAL) != normal) surfaceTransitionCooldown = 2;
        this.entityData.set(SURFACE_NORMAL, normal);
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
        if (paused) this.target = null;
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
        output.putString("SurfaceNormal", getSurfaceNormal().name());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getString("Owner").ifPresent(value -> {
            try { owner = UUID.fromString(value); } catch (IllegalArgumentException ignored) { owner = null; }
        });
        paused = input.getBooleanOr("Paused", false);
        input.getString("SurfaceNormal").ifPresent(value -> {
            try { setSurfaceNormal(Direction.valueOf(value)); } catch (IllegalArgumentException ignored) { setSurfaceNormal(Direction.UP); }
        });
    }
}

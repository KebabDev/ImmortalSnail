package com.kebab.immortalsnail.entity;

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

    private Player target;
    private boolean paused;
    private UUID owner;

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
        updateTarget();
        Vec3 velocity = this.getDeltaMovement();
        this.setDeltaMovement(0.0, this.isNoGravity() ? 0.0 : velocity.y, 0.0);

        if (!paused && target != null && target.isAlive()) {
            if (this.isInWater()) {
                Vec3 toTarget = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(centerPosition());
                moveToward(toTarget.normalize(), 0.045);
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
                    var damageType = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(SNAIL_DAMAGE);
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
        if (!isSupported(level, normal)) {
            SurfaceContact nearby = findNearbySurface(level, normal);
            if (nearby != null) {
                setSurfaceNormal(nearby.normal());
                snapToSurface(level, nearby.normal(), nearby.support());
                normal = nearby.normal();
            } else {
                this.setNoGravity(false);
                Vec3 horizontal = target.position().subtract(centerPosition()).multiply(1.0, 0.0, 1.0);
                if (horizontal.lengthSqr() > 1.0e-5) moveToward(horizontal.normalize(), 0.035);
                return;
            }
        }

        Vec3 toTarget = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(centerPosition());
        Vec3 normalVector = normalVec(normal);
        Vec3 tangent = toTarget.subtract(normalVector.scale(toTarget.dot(normalVector)));
        if (tangent.lengthSqr() < 1.0e-5) {
            tangent = normal.getAxis().isVertical() ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        }
        tangent = tangent.normalize();
        Vec3 movement = tangent.scale(0.055);
        Vec3 start = centerPosition();
        this.move(MoverType.SELF, movement);

        if (centerPosition().distanceToSqr(start) < movement.lengthSqr() * 0.25) {
            BlockHitResult hit = level.clip(new ClipContext(start, start.add(tangent.scale(0.75)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == BlockHitResult.Type.BLOCK
                    && !level.getBlockState(hit.getBlockPos()).getCollisionShape(level, hit.getBlockPos()).isEmpty()) {
                setSurfaceNormal(hit.getDirection());
                snapToSurface(level, hit.getDirection(), hit.getBlockPos());
            }
        }

        if (!isSupported(level, getSurfaceNormal())) {
            Direction oldNormal = getSurfaceNormal();
            SurfaceContact nearby = findNearbySurface(level, oldNormal);
            if (nearby != null) {
                setSurfaceNormal(nearby.normal());
                snapToSurface(level, nearby.normal(), nearby.support());
            }
        }
        boolean supported = isSupported(level, getSurfaceNormal());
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
        Vec3 supportPoint = centerPosition().subtract(normalVec(normal).scale(0.55));
        BlockPos supportPos = BlockPos.containing(supportPoint);
        return !level.getBlockState(supportPos).getCollisionShape(level, supportPos).isEmpty();
    }

    private SurfaceContact findNearbySurface(ServerLevel level, Direction current) {
        Vec3 center = centerPosition();
        Vec3 targetDirection = target == null ? Vec3.ZERO : target.position().subtract(center).normalize();
        SurfaceContact best = null;
        double bestScore = -Double.MAX_VALUE;
        for (Direction candidate : Direction.values()) {
            if (candidate == current) continue;
            Vec3 supportPoint = center.subtract(normalVec(candidate).scale(0.55)).subtract(normalVec(current).scale(0.55));
            BlockPos supportPos = BlockPos.containing(supportPoint);
            if (level.getBlockState(supportPos).getCollisionShape(level, supportPos).isEmpty()) continue;
            double score = normalVec(candidate).dot(normalVec(current)) * 2.0 + normalVec(candidate).dot(targetDirection);
            if (score > bestScore) {
                best = new SurfaceContact(candidate, supportPos);
                bestScore = score;
            }
        }
        return best;
    }

    private void snapToSurface(ServerLevel level, Direction normal, BlockPos support) {
        double halfSize = (normal.getAxis().isVertical() ? this.getBbHeight() : this.getBbWidth()) * 0.5;
        Vec3 center = Vec3.atCenterOf(support).add(normalVec(normal).scale(0.5 + halfSize + 0.025));
        this.setPos(center.x, center.y - this.getBbHeight() * 0.5, center.z);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private Vec3 centerPosition() {
        return this.position().add(0.0, this.getBbHeight() * 0.5, 0.0);
    }

    private static Vec3 normalVec(Direction direction) {
        return new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    private record SurfaceContact(Direction normal, BlockPos support) { }

    public Direction getSurfaceNormal() {
        return this.entityData.get(SURFACE_NORMAL);
    }

    private void setSurfaceNormal(Direction normal) {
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

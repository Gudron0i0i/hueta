package com.example.caracal.entity;

import com.example.caracal.CaracalMod;
import com.example.caracal.registry.ModEntities;
import com.example.caracal.registry.ModSounds;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CaracalEntity extends TamableAnimal {
    public static final int FLIP_DURATION_TICKS = 65;
    private static final int EXPLOSION_RADIUS = 50; // 100x100 crater diameter

    private static final EntityDataAccessor<Integer> FLIP_TICKS =
        SynchedEntityData.defineId(CaracalEntity.class, EntityDataSerializers.INT);
    private boolean spawnSoundPlayed = false;
    private boolean oyPlayed = false;
    private boolean landedSoundPlayed = false;

    public CaracalEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 12.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.30D)
            .add(Attributes.ATTACK_DAMAGE, 2.0D)
            .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FLIP_TICKS, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("SpawnSoundPlayed", this.spawnSoundPlayed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("SpawnSoundPlayed")) {
            this.spawnSoundPlayed = compound.getBoolean("SpawnSoundPlayed");
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.15D, 5.0F, 2.0F, false));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!this.isTame() && held.is(Items.BRICK) && this.getFlipTicks() == 0) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            if (!this.level().isClientSide) {
                if (this.random.nextInt(3) == 0) {
                    this.tame(player);
                    this.navigation.stop();
                    this.setOrderedToSit(true);
                    this.level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    this.level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (this.isTame() && this.isOwnedBy(player)) {
            if (!this.level().isClientSide) this.setOrderedToSit(!this.isOrderedToSit());
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isRemoved()) return false;
        boolean wasFlipping = this.getFlipTicks() > 0;
        boolean damaged = super.hurt(source, amount);
        if (damaged && !this.level().isClientSide && this.isAlive() && !wasFlipping) {
            this.entityData.set(FLIP_TICKS, FLIP_DURATION_TICKS);
            this.oyPlayed = false;
            this.landedSoundPlayed = false;
            this.setOrderedToSit(false);
            this.navigation.stop();
            this.setDeltaMovement(0.0D, 0.62D, 0.0D);
            this.hasImpulse = true;
        }
        return damaged;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && !this.spawnSoundPlayed) {
            this.spawnSoundPlayed = true;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                ModSounds.WOW, SoundSource.NEUTRAL, 1.4F, 1.0F);
        }
        int ticks = this.getFlipTicks();
        if (!this.level().isClientSide && ticks > 0) {
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            ticks--;
            this.entityData.set(FLIP_TICKS, ticks);
            int elapsed = FLIP_DURATION_TICKS - ticks;

            if (elapsed == 1 && !this.oyPlayed) {
                this.playSound(ModSounds.OY, 0.9F, 1.0F);
                this.oyPlayed = true;
            }

            if (!this.landedSoundPlayed && elapsed >= 14 && (this.onGround() || elapsed >= 22)) {
                this.playSound(ModSounds.TIMESTOP, 1.5F, 1.0F);
                this.landedSoundPlayed = true;
            }

            if (ticks % 4 == 0 && this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SMOKE,
                    this.getX(), this.getY() + 0.7D, this.getZ(),
                    2, 0.2D, 0.2D, 0.2D, 0.01D);
            }

            if (ticks == 0) {
                this.explodeOptimized(EXPLOSION_RADIUS);
                this.discard();
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            Entity killer = source.getEntity();
            if (killer != null && killer != this) {
                serverLevel.playSound(null, killer.getX(), killer.getY(), killer.getZ(),
                    ModSounds.AWP, SoundSource.WEATHER, 3.0F, 1.0F);
                serverLevel.playSound(null, killer.getX(), killer.getY(), killer.getZ(),
                    ModSounds.BLYAT, SoundSource.WEATHER, 3.5F, 1.0F);
                for (int i = 0; i < 30; i++) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
                    if (bolt != null) {
                        double ox = (this.random.nextDouble() - 0.5D) * 1.2D;
                        double oz = (this.random.nextDouble() - 0.5D) * 1.2D;
                        bolt.moveTo(killer.getX() + ox, killer.getY(), killer.getZ() + oz);
                        serverLevel.addFreshEntity(bolt);
                    }
                }
            }
        }
    }

    private void explodeOptimized(int radius) {
        Level level = this.level();
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
            ModSounds.IMPACT, SoundSource.HOSTILE, 6.0F, 1.0F);

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                this.getX(), this.getY() + 1.0D, this.getZ(), 10, 6.0D, 4.0D, 6.0D, 0.0D);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION,
                this.getX(), this.getY() + 1.0D, this.getZ(), 48, 14.0D, 8.0D, 14.0D, 0.0D);

            for (ServerPlayer player : serverLevel.players()) {
                if (player.distanceToSqr(this.getX(), this.getY(), this.getZ()) <= 220.0D * 220.0D) {
                    FriendlyByteBuf buf = PacketByteBufs.create();
                    buf.writeDouble(this.getX());
                    buf.writeDouble(this.getY());
                    buf.writeDouble(this.getZ());
                    ServerPlayNetworking.send(player, CaracalMod.IMPACT_PACKET_ID, buf);
                }
            }
        }

        double blastRadius = radius + 6.0D;
        AABB area = this.getBoundingBox().inflate(blastRadius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area);
        Vec3 center = this.position();
        for (LivingEntity target : targets) {
            if (target == this || target.ignoreExplosion()) continue;
            double dist = Math.sqrt(target.distanceToSqr(center));
            if (dist > blastRadius) continue;
            double impact = 1.0D - (dist / blastRadius);
            float dmg = (float) ((impact * impact + impact) * 42.0D + 6.0D);
            target.hurt(level.damageSources().explosion(this, this), dmg);
            Vec3 push = target.position().subtract(center);
            double len = push.length();
            Vec3 dir = len > 1.0E-4D ? push.scale(1.0D / len) : new Vec3(0.0D, 1.0D, 0.0D);
            target.setDeltaMovement(target.getDeltaMovement().add(dir.scale(impact * 2.6D).add(0.0D, 0.65D * impact, 0.0D)));
            target.hasImpulse = true;
        }

        if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            BlockPos origin = this.blockPosition();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int rSq = radius * radius;
            int innerRSq = (radius - 1) * (radius - 1);
            int minY = Math.max(level.getMinBuildHeight(), origin.getY() - radius);
            int maxY = Math.min(level.getMaxBuildHeight() - 1, origin.getY() + radius);
            BlockState air = Blocks.AIR.defaultBlockState();
            int innerFlags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
            int outerFlags = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;

            for (int dx = -radius; dx <= radius; dx++) {
                int dxSq = dx * dx;
                int worldX = origin.getX() + dx;
                for (int dz = -radius; dz <= radius; dz++) {
                    int hSq = dxSq + dz * dz;
                    if (hSq > rSq) continue;
                    int worldZ = origin.getZ() + dz;

                    int maxSphereDy = (int) Math.sqrt(rSq - hSq);
                    int colMinY = Math.max(minY, origin.getY() - maxSphereDy);
                    int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ);
                    int colMaxY = Math.min(Math.min(maxY, origin.getY() + maxSphereDy), surfaceY);

                    for (int worldY = colMaxY; worldY >= colMinY; worldY--) {
                        int dy = worldY - origin.getY();
                        int distSq = hSq + dy * dy;
                        if (distSq > innerRSq && this.random.nextInt(4) == 0) continue;
                        pos.set(worldX, worldY, worldZ);
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir()) continue;
                        if (state.getDestroySpeed(level, pos) < 0.0F) continue;
                        if (state.getBlock().getExplosionResistance() >= 100.0F) continue;
                        if (state.hasBlockEntity()) {
                            level.removeBlockEntity(pos);
                        }
                        level.setBlock(pos, air, distSq >= innerRSq ? outerFlags : innerFlags);
                    }
                }
            }
        }
    }

    public int getFlipTicks() { return this.entityData.get(FLIP_TICKS); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return null; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return ModEntities.CARACAL.create(level);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 7) this.level().addParticle(ParticleTypes.HEART, this.getX(), this.getY() + 0.5D, this.getZ(), 0, 0, 0);
        else if (id == 6) this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.5D, this.getZ(), 0, 0, 0);
        else super.handleEntityEvent(id);
    }
}

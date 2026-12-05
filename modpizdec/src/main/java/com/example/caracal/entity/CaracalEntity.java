package com.example.caracal.entity;

import com.example.caracal.registry.ModEntities;
import com.example.caracal.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;

public class CaracalEntity extends TamableAnimal {
    public static final int FLIP_DURATION_TICKS = 72;
    private static final EntityDataAccessor<Integer> FLIP_TICKS =
        SynchedEntityData.defineId(CaracalEntity.class, EntityDataSerializers.INT);
    private boolean oyPlayed = false;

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
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (this.getFlipTicks() > 0 || this.isRemoved()) return false;
        if (!this.level().isClientSide && amount > 0.0F && this.getHealth() - amount <= 0.0F) {
            this.setHealth(amount + 1.0F);
        }
        boolean damaged = super.hurt(source, amount);
        if (damaged && !this.level().isClientSide) {
            this.entityData.set(FLIP_TICKS, FLIP_DURATION_TICKS);
            this.oyPlayed = false;
            this.setOrderedToSit(false);
            this.navigation.stop();
            this.setDeltaMovement(0.0D, 0.48D, 0.0D);
            this.hasImpulse = true;
        }
        return damaged;
    }

    @Override
    public void tick() {
        super.tick();
        int ticks = this.getFlipTicks();
        if (!this.level().isClientSide && ticks > 0) {
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            ticks--;
            this.entityData.set(FLIP_TICKS, ticks);
            if (ticks % 4 == 0 && this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SMOKE,
                    this.getX(), this.getY() + 0.7D, this.getZ(),
                    2, 0.2D, 0.2D, 0.2D, 0.01D);
            }
            if (ticks == 36 && !this.oyPlayed) {
                this.playSound(ModSounds.OY.get(), 1.0F, 1.0F);
                this.oyPlayed = true;
            }
            if (ticks == 0) {
                this.level().explode(this, this.getX(), this.getY(), this.getZ(),
                    300.0F, ExplosionInteraction.MOB);
                this.discard();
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
        return ModEntities.CARACAL.get().create(level);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 7) this.level().addParticle(ParticleTypes.HEART, this.getX(), this.getY() + 0.5D, this.getZ(), 0, 0, 0);
        else if (id == 6) this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.5D, this.getZ(), 0, 0, 0);
        else super.handleEntityEvent(id);
    }
}

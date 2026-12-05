package com.example.caracal.entity;

import com.example.caracal.registry.ModEntities;
import com.example.caracal.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;

public class CaracalEntity extends TamableAnimal {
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
        if (this.getFlipTicks() > 0 || this.isRemoved()) return false;
        boolean damaged = super.hurt(source, amount);
        if (damaged && !this.level().isClientSide) {
            this.entityData.set(FLIP_TICKS, 72); // 36 ticks to flip, 36 ticks for the supplied 1.8 s voice clip.
            this.oyPlayed = false;
            this.setOrderedToSit(false);
            this.setDeltaMovement(Vec3.ZERO);
            this.navigation.stop();
        }
        return damaged;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.getFlipTicks() > 0) {
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            this.entityData.set(FLIP_TICKS, this.getFlipTicks() - 1);
            if (this.getFlipTicks() == 36 && !this.oyPlayed) {
                this.playSound(ModSounds.OY.get(), 1.0F, 1.0F);
                this.oyPlayed = true;
            }
            if (this.getFlipTicks() == 0) {
                // Power 150 produces an enormous blast (roughly the requested 150-block scale).
                this.level().explode(this, this.getX(), this.getY(), this.getZ(),
                    75.0F, ExplosionInteraction.MOB); // vanilla blast reach is approximately power * 2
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

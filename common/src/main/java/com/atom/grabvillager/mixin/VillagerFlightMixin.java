package com.atom.grabvillager.mixin;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.logic.IThrownVillager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.UUID;

@Mixin(LivingEntity.class)
public abstract class VillagerFlightMixin extends Entity implements IThrownVillager {

    @Unique private int grabvillager$thrownTicks = 0;
    @Unique private int grabvillager$flightTotalTicks = 0;
    @Unique private UUID grabvillager$thrower = null;
    @Unique private boolean grabvillager$hasBounced = false;
    @Unique private int grabvillager$bounceGraceTicks = 0;

    protected VillagerFlightMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void grabvillager$setThrownTicks(int ticks) {
        this.grabvillager$thrownTicks = ticks;
        this.grabvillager$flightTotalTicks = 0;
        this.grabvillager$hasBounced = false;
        this.grabvillager$bounceGraceTicks = 0;
        if (ticks <= 0) {
            this.grabvillager$thrower = null;
        }
    }

    @Override
    public int grabvillager$getThrownTicks() {
        return this.grabvillager$thrownTicks;
    }

    @Override
    public void grabvillager$setThrower(UUID uuid) {
        this.grabvillager$thrower = uuid;
    }

    @Override
    public UUID grabvillager$getThrower() {
        return this.grabvillager$thrower;
    }

    @Unique
    private void grabvillager$endFlight() {
        this.grabvillager$thrownTicks = 0;
        this.grabvillager$flightTotalTicks = 0;
        this.grabvillager$hasBounced = false;
        this.grabvillager$bounceGraceTicks = 0;
        this.grabvillager$thrower = null;
    }

    @Unique
    private boolean grabvillager$isSoftBlock(BlockState state, boolean inWater) {
        if (inWater) return true;
        if (state.is(Blocks.HAY_BLOCK)) return true;
        if (state.is(Blocks.MUD)) return true;
        if (state.is(Blocks.SLIME_BLOCK) || state.is(Blocks.HONEY_BLOCK)) return true;
        if (state.is(BlockTags.BEDS)) return true;
        return state.is(BlockTags.WOOL);
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void grabvillager$cancelFallDamage(float fallDistance, float multiplier, DamageSource damageSource, CallbackInfoReturnable<Boolean> cir) {
        if (this.grabvillager$thrownTicks > 0) {
            this.resetFallDistance();
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void grabvillager$onFlightTick(CallbackInfo ci) {
        if (this.grabvillager$thrownTicks <= 0) return;

        this.grabvillager$thrownTicks--;
        this.grabvillager$flightTotalTicks++;

        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        this.resetFallDistance();

        if (this.getVehicle() != null || this.isInLava()) {
            this.grabvillager$endFlight();
            return;
        }

        boolean isBaby = (Object) this instanceof LivingEntity living && living.isBaby();
        boolean inBounceGrace = this.grabvillager$bounceGraceTicks > 0;
        if (inBounceGrace) {
            this.grabvillager$bounceGraceTicks--;
        }

        boolean inWaterNow = this.isInWater() || this.level().getFluidState(this.blockPosition()).is(FluidTags.WATER);

        if (inBounceGrace || (!this.onGround() && !inWaterNow)) {
            // Co-op mid-air catch mechanic
            if (GrabVillagerConfig.allowCatchMechanic && !this.grabvillager$hasBounced && this.grabvillager$flightTotalTicks >= 3) {
                AABB catchBox = this.getBoundingBox().inflate(0.75, 0.5, 0.75);
                List<ServerPlayer> nearbyCatchers = serverLevel.getEntitiesOfClass(ServerPlayer.class, catchBox, p -> {
                    if (!p.isAlive() || p.isSpectator()) return false;
                    if (p.isSleeping() || p.isFallFlying() || p.getVehicle() != null) return false;
                    if (this.grabvillager$thrower != null && p.getUUID().equals(this.grabvillager$thrower)) return false;
                    if (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()) return false;
                    if (!p.getPassengers().isEmpty()) return false;
                    if (!p.hasLineOfSight(this)) return false;
                    return serverLevel.mayInteract(p, p.blockPosition());
                });

                if (!nearbyCatchers.isEmpty()) {
                    ServerPlayer catcher = nearbyCatchers.get(0);
                    this.setDeltaMovement(Vec3.ZERO);
                    if (this.startRiding(catcher, true)) {
                        this.grabvillager$endFlight();
                        serverLevel.getChunkSource().broadcastAndSend(catcher, new ClientboundSetPassengersPacket(catcher));
                        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, catcher.getX(), catcher.getY() + 1.2, catcher.getZ(), 8, 0.25, 0.25, 0.25, 0.05);
                        serverLevel.sendParticles(ParticleTypes.HEART, catcher.getX(), catcher.getY() + 1.5, catcher.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
                        GrabVillagerLogic.playModSound(serverLevel, catcher.getX(), catcher.getY(), catcher.getZ(),
                                SoundEvents.ITEM_PICKUP, catcher.getSoundSource(), 1.0f, 1.2f);
                        GrabVillagerLogic.playMobVoice(serverLevel, catcher.getX(), catcher.getY(), catcher.getZ(),
                                GrabVillagerLogic.getLandingSound(this), this.getSoundSource(), 1.0f, isBaby ? 1.6f : 1.3f);
                        return;
                    }
                }
            }

            serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.4, this.getZ(), 2, 0.08, 0.08, 0.08, 0.01);
            serverLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 0.5, this.getZ(), 1, 0.08, 0.08, 0.08, 0.04);

            if (isBaby && GrabVillagerConfig.babyThrowCelebration) {
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.4, this.getZ(), 2, 0.12, 0.12, 0.12, 0.02);
                if (this.random.nextFloat() < 0.35f) {
                    serverLevel.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.5, this.getZ(), 1, 0.08, 0.08, 0.08, 0.01);
                }
            } else if (this.random.nextFloat() < 0.25f) {
                var pType = (Object) this instanceof ZombieVillager ? ParticleTypes.SMOKE : ParticleTypes.HAPPY_VILLAGER;
                serverLevel.sendParticles(pType, this.getX(), this.getY() + 0.6, this.getZ(), 1, 0.05, 0.05, 0.05, 0.02);
            }

            if (!this.grabvillager$hasBounced && this.grabvillager$thrownTicks % 8 == 0) {
                float pitch = isBaby
                        ? 1.5f + (this.random.nextFloat() * 0.3f)
                        : Math.max(0.55f, 1.4f - (Math.min(1.0f, (100 - this.grabvillager$thrownTicks) / 75.0f) * 0.8f));
                GrabVillagerLogic.playMobVoice(serverLevel, this.getX(), this.getY(), this.getZ(),
                        GrabVillagerLogic.getFlightSound(this), this.getSoundSource(), 0.9f, pitch);
            }

            if (this.grabvillager$thrownTicks == 0 && this.getY() > this.level().getMinBuildHeight() && this.grabvillager$flightTotalTicks < 300) {
                this.grabvillager$thrownTicks = 1;
            }
        } else {
            BlockPos feet = this.blockPosition();
            BlockState stateAt = this.level().getBlockState(feet);
            BlockState stateBelow = this.level().getBlockState(feet.below());
            boolean isSoft = grabvillager$isSoftBlock(stateAt, inWaterNow) || grabvillager$isSoftBlock(stateBelow, inWaterNow);

            if (GrabVillagerConfig.allowSoftBounce && !this.grabvillager$hasBounced && isSoft) {
                this.grabvillager$hasBounced = true;
                this.grabvillager$bounceGraceTicks = 5;
                this.resetFallDistance();

                double bounceY;
                if (stateAt.is(BlockTags.BEDS) || stateBelow.is(BlockTags.BEDS)
                        || stateAt.is(Blocks.SLIME_BLOCK) || stateBelow.is(Blocks.SLIME_BLOCK)) {
                    bounceY = 0.48D;
                    GrabVillagerLogic.playModSound(serverLevel, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_SQUISH, this.getSoundSource(), 1.0f, 1.2f);
                    serverLevel.sendParticles(ParticleTypes.ITEM_SLIME, this.getX(), this.getY() + 0.2, this.getZ(), 8, 0.2, 0.1, 0.2, 0.05);
                } else if (inWaterNow) {
                    bounceY = 0.32D;
                    GrabVillagerLogic.playModSound(serverLevel, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_SPLASH, this.getSoundSource(), 0.9f, 1.2f);
                    serverLevel.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.3, this.getZ(), 10, 0.25, 0.1, 0.25, 0.05);
                    serverLevel.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.2, this.getZ(), 6, 0.2, 0.1, 0.2, 0.02);
                } else if (stateAt.is(Blocks.HAY_BLOCK) || stateBelow.is(Blocks.HAY_BLOCK)) {
                    bounceY = 0.36D;
                    GrabVillagerLogic.playModSound(serverLevel, this.getX(), this.getY(), this.getZ(), SoundEvents.GRASS_FALL, this.getSoundSource(), 1.0f, 1.0f);
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.3, this.getZ(), 6, 0.2, 0.1, 0.2, 0.02);
                    serverLevel.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.2, this.getZ(), 4, 0.15, 0.05, 0.15, 0.02);
                } else if (stateAt.is(Blocks.MUD) || stateBelow.is(Blocks.MUD)) {
                    bounceY = 0.26D;
                    GrabVillagerLogic.playModSound(serverLevel, this.getX(), this.getY(), this.getZ(), SoundEvents.MUD_FALL, this.getSoundSource(), 1.0f, 1.1f);
                    serverLevel.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.2, this.getZ(), 5, 0.15, 0.05, 0.15, 0.02);
                } else {
                    bounceY = 0.34D;
                    GrabVillagerLogic.playModSound(serverLevel, this.getX(), this.getY(), this.getZ(), SoundEvents.WOOL_FALL, this.getSoundSource(), 1.0f, 1.1f);
                    serverLevel.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.2, this.getZ(), 4, 0.15, 0.05, 0.15, 0.02);
                }

                Vec3 motion = this.getDeltaMovement();
                this.setDeltaMovement(motion.x * 0.45D, bounceY, motion.z * 0.45D);
                this.hurtMarked = true;
                this.setOnGround(false);
                serverLevel.getChunkSource().broadcastAndSend(this, new ClientboundSetEntityMotionPacket(this));
                this.grabvillager$thrownTicks = Math.max(this.grabvillager$thrownTicks, 15);
                GrabVillagerLogic.playMobVoice(serverLevel, this.getX(), this.getY(), this.getZ(),
                        GrabVillagerLogic.getLandingSound(this), this.getSoundSource(), 0.9f, isBaby ? 1.65f : 1.15f);
            } else {
                this.resetFallDistance();
                serverLevel.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.2, this.getZ(), 6, 0.2, 0.05, 0.2, 0.03);
                if (isBaby && GrabVillagerConfig.babyThrowCelebration) {
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.3, this.getZ(), 6, 0.15, 0.15, 0.15, 0.02);
                }
                GrabVillagerLogic.playMobVoice(serverLevel, this.getX(), this.getY(), this.getZ(),
                        GrabVillagerLogic.getLandingSound(this), this.getSoundSource(), 1.0f, isBaby ? 1.6f : 1.1f);
                this.grabvillager$endFlight();
            }
        }
    }
}

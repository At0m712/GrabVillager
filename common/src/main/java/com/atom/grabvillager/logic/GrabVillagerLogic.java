package com.atom.grabvillager.logic;

import com.atom.grabvillager.config.GrabVillagerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GrabVillagerLogic {

    public static UUID clientPlayerId = null;
    public static float clientChargeProgress = 0.0f;

    private static final Map<UUID, Long> LAST_ACTION_TIMES = new ConcurrentHashMap<>();

    public static void onPlayerDisconnect(UUID uuid) {
        LAST_ACTION_TIMES.remove(uuid);
    }

    public static final TagKey<EntityType<?>> GRABBABLE_TAG = TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("grabvillager", "grabbable")
    );

    public static boolean isGrabbable(Entity entity) {
        if (entity == null) return false;
        try {
            var registryOpt = entity.level().registryAccess().registry(Registries.ENTITY_TYPE);
            if (registryOpt.isPresent()) {
                var tagOpt = registryOpt.get().getTag(GRABBABLE_TAG);
                if (tagOpt.isPresent()) {
                    return entity.getType().is(GRABBABLE_TAG);
                }
            }
        } catch (Exception ignored) {}
        return entity instanceof Villager || entity instanceof WanderingTrader || entity instanceof ZombieVillager || entity instanceof Llama;
    }

    public static SoundEvent getSurpriseSound(Entity entity) {
        if (entity instanceof LivingEntity living && living.isBaby() && (entity instanceof Villager || entity instanceof ZombieVillager)) {
            return SoundEvents.VILLAGER_CELEBRATE;
        }
        if (entity instanceof Llama) return SoundEvents.LLAMA_AMBIENT;
        if (entity instanceof ZombieVillager) return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
        if (entity instanceof WanderingTrader) return SoundEvents.WANDERING_TRADER_NO;
        return SoundEvents.VILLAGER_NO;
    }

    public static SoundEvent getThrowSound(Entity entity) {
        if (entity instanceof LivingEntity living && living.isBaby() && (entity instanceof Villager || entity instanceof ZombieVillager)) {
            return SoundEvents.VILLAGER_CELEBRATE;
        }
        if (entity instanceof Llama) return SoundEvents.LLAMA_HURT;
        if (entity instanceof ZombieVillager) return SoundEvents.ZOMBIE_VILLAGER_HURT;
        if (entity instanceof WanderingTrader) return SoundEvents.WANDERING_TRADER_HURT;
        return SoundEvents.VILLAGER_NO;
    }

    public static SoundEvent getFlightSound(Entity entity) {
        if (entity instanceof LivingEntity living && living.isBaby() && (entity instanceof Villager || entity instanceof ZombieVillager)) {
            return SoundEvents.VILLAGER_CELEBRATE;
        }
        if (entity instanceof Llama) return SoundEvents.LLAMA_AMBIENT;
        if (entity instanceof ZombieVillager) return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
        if (entity instanceof WanderingTrader) return SoundEvents.WANDERING_TRADER_NO;
        return SoundEvents.VILLAGER_NO;
    }

    public static SoundEvent getLandingSound(Entity entity) {
        if (entity instanceof LivingEntity living && living.isBaby() && (entity instanceof Villager || entity instanceof ZombieVillager)) {
            return SoundEvents.VILLAGER_YES;
        }
        if (entity instanceof Llama) return SoundEvents.LLAMA_AMBIENT;
        if (entity instanceof ZombieVillager) return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
        if (entity instanceof WanderingTrader) return SoundEvents.WANDERING_TRADER_YES;
        return SoundEvents.VILLAGER_YES;
    }

    public static boolean isCarryingVillager(Player player) {
        return !player.getPassengers().isEmpty() && isGrabbable(player.getFirstPassenger());
    }

    public static boolean shouldBlockActions(Player player) {
        return isCarryingVillager(player) && !GrabVillagerConfig.getEffectiveAllowTools();
    }

    public static boolean isOwnPassenger(Player player, Entity target) {
        return player.hasPassenger(target);
    }

    public static InteractionResult tryGrab(Player player, Entity target, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && isGrabbable(target)) {

            // Shift is required to pick up, otherwise allow normal interaction (trading)
            if (!player.isCrouching() && !player.isShiftKeyDown()) {
                return InteractionResult.PASS;
            }

            // Basic safety checks
            if (player.isSpectator() || player.isSleeping() || player.isFallFlying() || player.getVehicle() != null) {
                return InteractionResult.PASS;
            }
            if (target.isRemoved() || !target.isAlive()) {
                return InteractionResult.PASS;
            }
            if (player.distanceToSqr(target) > 25.0) { // Max 5 blocks
                return InteractionResult.PASS;
            }

            // Anti-griefing & claim protection
            if (!player.level().mayInteract(player, target.blockPosition())) {
                return InteractionResult.FAIL;
            }
            if (target.getVehicle() != null && !player.level().mayInteract(player, target.getVehicle().blockPosition())) {
                return InteractionResult.FAIL;
            }

            if (player.getPassengers().isEmpty()) {
                if (!player.level().isClientSide() && target.getVehicle() != null) {
                    target.stopRiding();
                }

                // Extinguish burning zombie villagers immediately
                if (target.isOnFire()) {
                    target.clearFire();
                }

                if (target instanceof Mob mob) {
                    mob.setTarget(null);
                }

                boolean success = target.startRiding(player, true);

                if (success && !player.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                    ClientboundSetPassengersPacket packet = new ClientboundSetPassengersPacket(player);
                    if (serverPlayer.level() instanceof ServerLevel serverLevel) {
                        serverLevel.getChunkSource().broadcastAndSend(player, packet);
                    } else {
                        serverPlayer.connection.send(packet);
                    }

                    float surprisePitch = (target instanceof LivingEntity living && living.isBaby()) ? 1.6f : 1.45f;
                    serverPlayer.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                            getSurpriseSound(target), target.getSoundSource(), 1.0f, surprisePitch);
                }

                return success ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
        }
        return InteractionResult.PASS;
    }

    public static InteractionResult tryPlaceInVehicle(Player player, Entity vehicle, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!isCarryingVillager(player)) {
            return InteractionResult.PASS;
        }
        if (!player.isCrouching() && !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!(vehicle instanceof Boat) && !(vehicle instanceof AbstractMinecart)) {
            return InteractionResult.PASS;
        }
        if (vehicle.isRemoved() || !vehicle.isAlive() || player.distanceToSqr(vehicle) > 25.0) {
            return InteractionResult.PASS;
        }

        // Anti-griefing & claim protection
        if (!player.level().mayInteract(player, vehicle.blockPosition())) {
            return InteractionResult.FAIL;
        }

        Entity passenger = player.getFirstPassenger();
        if (passenger == null) {
            return InteractionResult.PASS;
        }

        // Verify vehicle capacity BEFORE dismounting
        if (vehicle instanceof IEntityPassengerCheck check && !check.grabvillager$canAcceptPassenger(passenger)) {
            return InteractionResult.PASS;
        }

        if (player.level().isClientSide()) {
            player.swing(hand);
            return InteractionResult.SUCCESS;
        }

        passenger.stopRiding();
        boolean success = passenger.startRiding(vehicle, false);

        if (success) {
            if (player instanceof ServerPlayer serverPlayer && serverPlayer.level() instanceof ServerLevel serverLevel) {
                ClientboundSetPassengersPacket playerPacket = new ClientboundSetPassengersPacket(player);
                serverLevel.getChunkSource().broadcastAndSend(player, playerPacket);

                ClientboundSetPassengersPacket vehiclePacket = new ClientboundSetPassengersPacket(vehicle);
                serverLevel.getChunkSource().broadcastAndSend(vehicle, vehiclePacket);

                float pitch = (passenger instanceof LivingEntity living && living.isBaby()) ? 1.65f : 1.0f;
                serverLevel.playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(),
                        getLandingSound(passenger), passenger.getSoundSource(), 1.0f, pitch);
            }
            return InteractionResult.SUCCESS;
        } else {
            // Re-mount passenger onto player and re-sync packet if vehicle rejected
            passenger.startRiding(player, true);
            if (player instanceof ServerPlayer serverPlayer && serverPlayer.level() instanceof ServerLevel serverLevel) {
                ClientboundSetPassengersPacket playerPacket = new ClientboundSetPassengersPacket(player);
                serverLevel.getChunkSource().broadcastAndSend(player, playerPacket);
            }
            return InteractionResult.FAIL;
        }
    }

    public static void handleDropOrThrow(ServerPlayer player, boolean isThrow, float charge) {
        handleDropOrThrow(player, isThrow, charge, GrabVillagerConfig.throwMultiplier);
    }

    public static void handleDropOrThrow(ServerPlayer player, boolean isThrow, float charge, float clientMultiplier) {
        if (!isCarryingVillager(player)) {
            return;
        }

        // Rate-limiting (200ms cooldown)
        long now = System.currentTimeMillis();
        Long lastTime = LAST_ACTION_TIMES.get(player.getUUID());
        if (lastTime != null && now - lastTime < 200) {
            return;
        }
        LAST_ACTION_TIMES.put(player.getUUID(), now);

        charge = Math.max(0.0f, Math.min(1.0f, charge));

        Entity passenger = player.getFirstPassenger();
        Vec3 look = player.getLookAngle();

        passenger.stopRiding();

        ClientboundSetPassengersPacket passPacket = new ClientboundSetPassengersPacket(player);
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcastAndSend(player, passPacket);
        } else {
            player.connection.send(passPacket);
        }

        // Anti-noclip raycast
        Vec3 eyePos = player.getEyePosition();
        Vec3 targetPos = eyePos.add(look.scale(0.8));
        HitResult hit = player.level().clip(new ClipContext(eyePos, targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 dropPos;
        if (hit.getType() != HitResult.Type.MISS) {
            dropPos = hit.getLocation().subtract(look.scale(0.2));
        } else {
            dropPos = targetPos;
        }

        // Claim protection for drop position
        BlockPos dropBlockPos = BlockPos.containing(dropPos);
        if (!player.level().mayInteract(player, dropBlockPos)) {
            passenger.setPos(player.getX(), player.getY(), player.getZ());
            passenger.setDeltaMovement(Vec3.ZERO);
            passenger.hurtMarked = true;
            passenger.setOnGround(true);
            ClientboundSetEntityMotionPacket motionPacket = new ClientboundSetEntityMotionPacket(passenger);
            if (player.level() instanceof ServerLevel serverLevel) {
                serverLevel.getChunkSource().broadcastAndSend(passenger, motionPacket);
            } else {
                player.connection.send(motionPacket);
            }
            return;
        }

        double spawnX = dropPos.x;
        double spawnY = Math.max(player.getY(), dropPos.y - (passenger.getBbHeight() * 0.5));
        double spawnZ = dropPos.z;

        passenger.setPos(spawnX, spawnY, spawnZ);

        // Anti-suffocation check
        if (!player.level().noCollision(passenger, passenger.getBoundingBox())) {
            passenger.setPos(player.getX(), player.getY(), player.getZ());
        }

        passenger.setYRot(player.getYRot());
        passenger.setXRot(player.getXRot());

        if (isThrow) {
            float safeClientMult = Math.max(0.1f, Math.min(3.0f, clientMultiplier));
            float serverCap = Math.max(0.1f, Math.min(3.0f, GrabVillagerConfig.throwMultiplier));
            float multiplier = Math.min(safeClientMult, serverCap);

            float velocity = (0.5f + (charge * 1.2f)) * multiplier;
            BlockPos throwTargetPos = BlockPos.containing(eyePos.add(look.scale(velocity * 3.0)));

            if (!player.level().mayInteract(player, throwTargetPos)) {
                isThrow = false;
            } else {
                Vec3 movement = new Vec3(look.x * velocity, (look.y * velocity) + 0.5D, look.z * velocity);
                passenger.setDeltaMovement(movement);

                if (passenger instanceof IThrownVillager thrownVillager) {
                    thrownVillager.grabvillager$setThrownTicks(100);
                    thrownVillager.grabvillager$setThrower(player.getUUID());
                }

                float throwPitch = (passenger instanceof LivingEntity living && living.isBaby()) ? 1.5f + (charge * 0.3f) : 1.2f + (charge * 0.3f);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        getThrowSound(passenger), passenger.getSoundSource(),
                        1.0f, throwPitch);
            }
        }

        if (!isThrow) {
            passenger.setDeltaMovement(Vec3.ZERO);
        }

        passenger.hurtMarked = true;
        passenger.setOnGround(false);

        ClientboundSetEntityMotionPacket motionPacket = new ClientboundSetEntityMotionPacket(passenger);
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcastAndSend(passenger, motionPacket);
        } else {
            player.connection.send(motionPacket);
        }
    }
}

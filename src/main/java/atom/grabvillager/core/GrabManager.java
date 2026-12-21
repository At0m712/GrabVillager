package atom.grabvillager.core;

import atom.grabvillager.GrabVillager;
import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.duck.IThrownVillager;
import atom.grabvillager.logic.IEntityPassengerCheck;
import atom.grabvillager.network.ModNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GrabManager {

    private static final long ACTION_COOLDOWN_MS = 200L;

    private static final Map<UUID, Long> LAST_ACTION_TIMES = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> CHARGE_PROGRESS = new ConcurrentHashMap<>();

    public static final TagKey<EntityType<?>> GRABBABLE_TAG = TagKey.create(
            Registries.ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(GrabVillager.MOD_ID, "grabbable")
    );

    // --- Charge & Lifecycle State ---

    public static void setChargeProgress(UUID playerId, float progress) {
        if (playerId == null) return;
        float clamped = Math.max(0.0f, Math.min(1.0f, progress));
        if (clamped <= 0.0f) {
            CHARGE_PROGRESS.remove(playerId);
        } else {
            CHARGE_PROGRESS.put(playerId, clamped);
        }
    }

    public static float getChargeProgress(UUID playerId) {
        if (playerId == null) return 0.0f;
        return CHARGE_PROGRESS.getOrDefault(playerId, 0.0f);
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        if (player == null) return;
        UUID uuid = player.getUUID();
        LAST_ACTION_TIMES.remove(uuid);
        CHARGE_PROGRESS.remove(uuid);

        if (GrabVillagerConfig.dismountOnDisconnect && isCarryingVillager(player)) {
            Entity passenger = player.getFirstPassenger();
            if (passenger != null) {
                passenger.stopRiding();
                passenger.setPos(player.getX(), player.getY(), player.getZ());
                passenger.setDeltaMovement(Vec3.ZERO);
                passenger.resetFallDistance();
                passenger.syncVelocity = true;
                player.level().getChunkSource().sendToTrackingPlayersAndSelf(
                        player, new ClientboundSetPassengersPacket(player)
                );
            }
        }
    }

    public static void onPlayerDisconnect(UUID uuid) {
        if (uuid == null) return;
        LAST_ACTION_TIMES.remove(uuid);
        CHARGE_PROGRESS.remove(uuid);
    }

    public static void clearClientState() {
        CHARGE_PROGRESS.clear();
    }

    // --- Entity Queries ---

    public static boolean isGrabbable(Entity entity) {
        if (entity == null) return false;
        try {
            var regOpt = entity.level().registryAccess().lookup(Registries.ENTITY_TYPE);
            if (regOpt.isPresent()) {
                var tagOpt = regOpt.get().get(GRABBABLE_TAG);
                if (tagOpt.isPresent()) {
                    return entity.getType().builtInRegistryHolder().is(GRABBABLE_TAG);
                }
            }
        } catch (Exception ignored) {}
        return entity instanceof Villager
                || entity instanceof WanderingTrader
                || entity instanceof ZombieVillager
                || entity instanceof Llama;
    }

    public static Entity getCarriedEntity(Player player) {
        if (player == null) return null;
        for (Entity passenger : player.getPassengers()) {
            if (isGrabbable(passenger)) {
                return passenger;
            }
        }
        return null;
    }

    public static boolean isCarryingVillager(Player player) {
        return getCarriedEntity(player) != null;
    }

    public static boolean shouldBlockActions(Player player) {
        return isCarryingVillager(player) && !GrabVillagerConfig.allowTools;
    }

    public static boolean isOwnPassenger(Player player, Entity target) {
        return player.hasPassenger(target);
    }

    // --- Audio Helper ---

    public static void playModSound(Level level, double x, double y, double z,
                                    SoundEvent sound, SoundSource source, float volume, float pitch) {
        if (!GrabVillagerConfig.enableSounds || GrabVillagerConfig.soundVolume <= 0.001f || sound == null) {
            return;
        }
        level.playSound(null, x, y, z, sound, source, volume * GrabVillagerConfig.soundVolume, pitch);
    }

    public static void playMobVoice(Level level, double x, double y, double z,
                                    SoundEvent sound, SoundSource source, float volume, float pitch) {
        if (!GrabVillagerConfig.enableMobVoices) {
            return;
        }
        playModSound(level, x, y, z, sound, source, volume, pitch);
    }

    // --- Core Grab, Place & Throw Actions ---

    public static InteractionResult tryGrab(Player player, Entity target, InteractionHand hand) {
        if (!isGrabbable(target)) {
            return InteractionResult.PASS;
        }

        boolean sneakOk = !GrabVillagerConfig.requireSneakToGrab
                || player.isCrouching()
                || player.isShiftKeyDown();

        if (!sneakOk) {
            return InteractionResult.PASS;
        }

        if (player.isSpectator() || player.isSleeping() || player.isFallFlying() || player.getVehicle() != null) {
            return InteractionResult.PASS;
        }
        if (target.isRemoved() || !target.isAlive()) {
            return InteractionResult.PASS;
        }
        if (player.distanceToSqr(target) > 25.0) {
            return InteractionResult.PASS;
        }
        if (!player.getPassengers().isEmpty()) {
            return InteractionResult.PASS;
        }

        // Block off-hand so held items (buckets, torches, food) do not double-trigger when grabbing
        if (hand == InteractionHand.OFF_HAND) {
            return InteractionResult.FAIL;
        }

        // Respect area protection / claims
        if (!player.level().mayInteract(player, target.blockPosition())) {
            return InteractionResult.FAIL;
        }
        if (target.getVehicle() != null && !player.level().mayInteract(player, target.getVehicle().blockPosition())) {
            return InteractionResult.FAIL;
        }

        if (!player.level().isClientSide()) {
            if (target.getVehicle() != null) {
                target.stopRiding();
            }
            if (target instanceof LivingEntity living && living.isSleeping()) {
                living.stopSleeping();
            }
            if (target instanceof Leashable leashable && leashable.isLeashed()) {
                leashable.dropLeash();
            }
        }

        if (target.isOnFire()) {
            target.clearFire();
        }
        if (target instanceof Mob mob) {
            mob.setTarget(null);
        }

        boolean success = target.startRiding(player, true, true);

        if (success && !player.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ClientboundSetPassengersPacket packet = new ClientboundSetPassengersPacket(player);
            serverPlayer.level().getChunkSource().sendToTrackingPlayersAndSelf(player, packet);

            float pitch = isBabyEntity(target) ? 1.6f : 1.45f;
            playMobVoice(serverPlayer.level(), target.getX(), target.getY(), target.getZ(),
                    getSurpriseSound(target), target.getSoundSource(), 1.0f, pitch);
        }

        return success ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public static InteractionResult tryPlaceInVehicle(Player player, Entity vehicle, InteractionHand hand) {
        if (!GrabVillagerConfig.allowVehiclePlacement || !isCarryingVillager(player)) {
            return InteractionResult.PASS;
        }
        if (!player.isCrouching() && !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!(vehicle instanceof AbstractBoat) && !(vehicle instanceof AbstractMinecart)) {
            return InteractionResult.PASS;
        }
        if (vehicle.isRemoved() || !vehicle.isAlive() || player.distanceToSqr(vehicle) > 25.0) {
            return InteractionResult.PASS;
        }

        // Prevent off-hand item activation when seating a villager in a vehicle
        if (hand == InteractionHand.OFF_HAND) {
            return InteractionResult.FAIL;
        }

        if (!player.level().mayInteract(player, vehicle.blockPosition())) {
            return InteractionResult.FAIL;
        }

        Entity passenger = player.getFirstPassenger();
        if (passenger == null) {
            return InteractionResult.PASS;
        }

        // Check vehicle capacity BEFORE dismounting to prevent glitches on ChestMinecarts / full Boats
        if (vehicle instanceof IEntityPassengerCheck check && !check.grabvillager$canAcceptPassenger(passenger)) {
            if (!player.level().isClientSide()) {
                playModSound(player.level(), vehicle.getX(), vehicle.getY(), vehicle.getZ(),
                        SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.5f, 0.7f);
            }
            return InteractionResult.FAIL;
        }

        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        passenger.stopRiding();
        boolean success = passenger.startRiding(vehicle, false, true);

        if (success) {
            if (player instanceof ServerPlayer serverPlayer) {
                ModNetworking.broadcastCharge(serverPlayer, 0.0f);

                serverPlayer.level().getChunkSource().sendToTrackingPlayersAndSelf(
                        player, new ClientboundSetPassengersPacket(player)
                );
                serverPlayer.level().getChunkSource().sendToTrackingPlayersAndSelf(
                        vehicle, new ClientboundSetPassengersPacket(vehicle)
                );

                float pitch = isBabyEntity(passenger) ? 1.65f : 1.0f;
                playMobVoice(serverPlayer.level(), vehicle.getX(), vehicle.getY(), vehicle.getZ(),
                        getLandingSound(passenger), passenger.getSoundSource(), 1.0f, pitch);
            }
            return InteractionResult.SUCCESS;
        }

        // Safety re-attach if seating unexpectedly failed
        passenger.startRiding(player, true, true);
        playModSound(player.level(), vehicle.getX(), vehicle.getY(), vehicle.getZ(),
                SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.5f, 0.7f);
        return InteractionResult.FAIL;
    }

    public static void handleDropOrThrow(ServerPlayer player, boolean isThrow, float charge) {
        handleDropOrThrow(player, isThrow, charge, GrabVillagerConfig.throwMultiplier);
    }

    public static void handleDropOrThrow(ServerPlayer player, boolean isThrow, float charge, float clientMultiplier) {
        if (!isCarryingVillager(player)) {
            return;
        }

        // Rate-limit drop/throw packets
        long now = System.currentTimeMillis();
        Long lastTime = LAST_ACTION_TIMES.get(player.getUUID());
        if (lastTime != null && now - lastTime < ACTION_COOLDOWN_MS) {
            return;
        }
        LAST_ACTION_TIMES.put(player.getUUID(), now);

        if (!GrabVillagerConfig.enableThrowing) {
            isThrow = false;
        }
        charge = Math.max(0.0f, Math.min(1.0f, charge));

        Entity passenger = player.getFirstPassenger();
        Vec3 look = player.getLookAngle();

        passenger.stopRiding();
        player.level().getChunkSource().sendToTrackingPlayersAndSelf(
                player, new ClientboundSetPassengersPacket(player)
        );

        // Raycast ahead to prevent clipping into blocks
        Vec3 eyePos = player.getEyePosition();
        Vec3 targetPos = eyePos.add(look.scale(0.8));
        HitResult hit = player.level().clip(new ClipContext(
                eyePos, targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
        ));
        Vec3 dropPos = hit.getType() != HitResult.Type.MISS
                ? hit.getLocation().subtract(look.scale(0.2))
                : targetPos;

        // Fallback to player position if target block is protected
        BlockPos dropBlockPos = BlockPos.containing(dropPos);
        if (!player.level().mayInteract(player, dropBlockPos)) {
            passenger.setPos(player.getX(), player.getY(), player.getZ());
            passenger.setDeltaMovement(Vec3.ZERO);
            passenger.syncVelocity = true;
            passenger.setOnGround(true);
            player.level().getChunkSource().sendToTrackingPlayersAndSelf(
                    passenger, new ClientboundSetEntityMotionPacket(passenger)
            );
            return;
        }

        double spawnY = Math.max(player.getY(), dropPos.y - (passenger.getBbHeight() * 0.5));
        passenger.setPos(dropPos.x, spawnY, dropPos.z);

        // Fallback to player position if entity would suffocate in a wall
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

                float throwPitch = (isBabyEntity(passenger) ? 1.5f : 1.2f) + (charge * 0.3f);
                playMobVoice(player.level(), player.getX(), player.getY(), player.getZ(),
                        getThrowSound(passenger), passenger.getSoundSource(), 1.0f, throwPitch);

                if (GrabVillagerConfig.enableThrowWhoosh) {
                    playModSound(player.level(), player.getX(), player.getY(), player.getZ(),
                            SoundEvents.WIND_CHARGE_THROW.value(), SoundSource.PLAYERS,
                            0.55f + (0.35f * charge), 0.85f + (0.35f * charge));
                }
            }
        }

        if (!isThrow) {
            passenger.setDeltaMovement(Vec3.ZERO);
            passenger.resetFallDistance();
            playModSound(player.level(), passenger.getX(), passenger.getY(), passenger.getZ(),
                    SoundEvents.WOOL.placeSound().map(Holder::value).orElse(null), SoundSource.PLAYERS, 0.6f, 0.95f);
            float dropPitch = isBabyEntity(passenger) ? 1.5f : 0.95f;
            playMobVoice(player.level(), passenger.getX(), passenger.getY(), passenger.getZ(),
                    getLandingSound(passenger), passenger.getSoundSource(), 0.65f, dropPitch);
        }

        passenger.syncVelocity = true;
        passenger.setOnGround(false);

        player.level().getChunkSource().sendToTrackingPlayersAndSelf(
                passenger, new ClientboundSetEntityMotionPacket(passenger)
        );
    }

    // --- Sound Helpers ---

    private static boolean isBabyEntity(Entity entity) {
        return entity instanceof LivingEntity living && living.isBaby();
    }

    private static boolean isBabyVillager(Entity entity) {
        return GrabVillagerConfig.babyThrowCelebration
                && isBabyEntity(entity)
                && (entity instanceof Villager || entity instanceof ZombieVillager);
    }

    public static SoundEvent getSurpriseSound(Entity entity) {
        if (isBabyVillager(entity)) return SoundEvents.VILLAGER_CELEBRATE;
        if (entity instanceof Llama) return SoundEvents.LLAMA_AMBIENT;
        if (entity instanceof ZombieVillager) return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
        if (entity instanceof WanderingTrader) return SoundEvents.WANDERING_TRADER_NO;
        return SoundEvents.VILLAGER_NO;
    }

    public static SoundEvent getThrowSound(Entity entity) {
        if (isBabyVillager(entity)) return SoundEvents.VILLAGER_CELEBRATE;
        if (entity instanceof Llama) return SoundEvents.LLAMA_HURT;
        if (entity instanceof ZombieVillager) return SoundEvents.ZOMBIE_VILLAGER_HURT;
        if (entity instanceof WanderingTrader) return SoundEvents.WANDERING_TRADER_HURT;
        return SoundEvents.VILLAGER_NO;
    }

    public static SoundEvent getFlightSound(Entity entity) {
        if (isBabyVillager(entity)) return SoundEvents.VILLAGER_CELEBRATE;
        if (entity instanceof Llama) return SoundEvents.LLAMA_AMBIENT;
        if (entity instanceof ZombieVillager) return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
        if (entity instanceof WanderingTrader) return SoundEvents.WANDERING_TRADER_NO;
        return SoundEvents.VILLAGER_NO;
    }

    public static SoundEvent getLandingSound(Entity entity) {
        if (isBabyVillager(entity)) return SoundEvents.VILLAGER_YES;
        if (entity instanceof Llama) return SoundEvents.LLAMA_AMBIENT;
        if (entity instanceof ZombieVillager) return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
        if (entity instanceof WanderingTrader) return SoundEvents.WANDERING_TRADER_YES;
        return SoundEvents.VILLAGER_YES;
    }
}

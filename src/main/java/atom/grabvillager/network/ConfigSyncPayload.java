package atom.grabvillager.network;

import atom.grabvillager.GrabVillager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

// Syncs all 12 authoritative server gameplay rules to connecting clients
public record ConfigSyncPayload(
        float throwMultiplier,
        int chargeTimeTicks,
        boolean allowTools,
        boolean enableThrowing,
        boolean requireSneakToGrab,
        boolean allowVehiclePlacement,
        boolean allowCatchMechanic,
        boolean allowSoftBounce,
        boolean protectCarriedFromAggro,
        boolean dismountOnDisconnect,
        boolean protectZombieSunburn,
        boolean babyThrowCelebration
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ConfigSyncPayload> PACKET_ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(GrabVillager.MOD_ID, "config_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSyncPayload> PACKET_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeFloat(p.throwMultiplier());
                buf.writeVarInt(p.chargeTimeTicks());
                buf.writeBoolean(p.allowTools());
                buf.writeBoolean(p.enableThrowing());
                buf.writeBoolean(p.requireSneakToGrab());
                buf.writeBoolean(p.allowVehiclePlacement());
                buf.writeBoolean(p.allowCatchMechanic());
                buf.writeBoolean(p.allowSoftBounce());
                buf.writeBoolean(p.protectCarriedFromAggro());
                buf.writeBoolean(p.dismountOnDisconnect());
                buf.writeBoolean(p.protectZombieSunburn());
                buf.writeBoolean(p.babyThrowCelebration());
            },
            buf -> new ConfigSyncPayload(
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }
}

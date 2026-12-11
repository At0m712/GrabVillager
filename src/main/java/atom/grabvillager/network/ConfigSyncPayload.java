package atom.grabvillager.network;

import atom.grabvillager.GrabVillager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

// Syncs authoritative server config rules to connecting clients
public record ConfigSyncPayload(boolean allowTools, float throwMultiplier) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ConfigSyncPayload> PACKET_ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(GrabVillager.MOD_ID, "config_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSyncPayload> PACKET_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, ConfigSyncPayload::allowTools,
                    ByteBufCodecs.FLOAT, ConfigSyncPayload::throwMultiplier,
                    ConfigSyncPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }
}
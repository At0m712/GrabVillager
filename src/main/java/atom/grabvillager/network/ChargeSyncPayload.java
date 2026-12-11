package atom.grabvillager.network;

import atom.grabvillager.GrabVillager;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.UUID;

// Syncs charge progress and throw animation trigger across clients
public record ChargeSyncPayload(UUID playerId, float charge, boolean triggerThrow) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ChargeSyncPayload> PACKET_ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(GrabVillager.MOD_ID, "charge_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChargeSyncPayload> PACKET_CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, ChargeSyncPayload::playerId,
                    ByteBufCodecs.FLOAT, ChargeSyncPayload::charge,
                    ByteBufCodecs.BOOL, ChargeSyncPayload::triggerThrow,
                    ChargeSyncPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }
}
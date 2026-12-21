package com.atom.grabvillager.network;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record ChargeSyncPayload(UUID playerId, float charge, boolean triggerThrow) implements CustomPacketPayload {

    public static final Type<ChargeSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("grabvillager", "charge_sync"));

    public static final StreamCodec<FriendlyByteBuf, ChargeSyncPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ChargeSyncPayload::playerId,
            ByteBufCodecs.FLOAT, ChargeSyncPayload::charge,
            ByteBufCodecs.BOOL, ChargeSyncPayload::triggerThrow,
            ChargeSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

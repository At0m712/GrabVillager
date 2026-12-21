package com.atom.grabvillager.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ConfigSyncPayload(
        float throwMultiplier,
        boolean allowTools,
        boolean enableThrowing,
        boolean requireSneakToGrab,
        boolean allowVehiclePlacement,
        boolean allowCatchMechanic,
        boolean allowSoftBounce,
        boolean protectCarriedFromAggro,
        boolean dismountOnDisconnect
) implements CustomPacketPayload {

    public static final Type<ConfigSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("grabvillager", "config_sync"));

    public static final StreamCodec<FriendlyByteBuf, ConfigSyncPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeFloat(p.throwMultiplier());
                buf.writeBoolean(p.allowTools());
                buf.writeBoolean(p.enableThrowing());
                buf.writeBoolean(p.requireSneakToGrab());
                buf.writeBoolean(p.allowVehiclePlacement());
                buf.writeBoolean(p.allowCatchMechanic());
                buf.writeBoolean(p.allowSoftBounce());
                buf.writeBoolean(p.protectCarriedFromAggro());
                buf.writeBoolean(p.dismountOnDisconnect());
            },
            buf -> new ConfigSyncPayload(
                    buf.readFloat(),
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
        return TYPE;
    }
}

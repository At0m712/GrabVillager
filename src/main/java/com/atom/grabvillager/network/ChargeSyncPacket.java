package com.atom.grabvillager.network;

import com.atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;
import java.util.function.Supplier;

public class ChargeSyncPacket {

    public final UUID playerId;
    public final float charge;
    public final boolean triggerThrow;

    public ChargeSyncPacket(UUID playerId, float charge, boolean triggerThrow) {
        this.playerId = playerId;
        this.charge = charge;
        this.triggerThrow = triggerThrow;
    }

    public static void encode(ChargeSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerId);
        buf.writeFloat(msg.charge);
        buf.writeBoolean(msg.triggerThrow);
    }

    public static ChargeSyncPacket decode(FriendlyByteBuf buf) {
        return new ChargeSyncPacket(buf.readUUID(), buf.readFloat(), buf.readBoolean());
    }

    public static void handle(ChargeSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER) {
                ServerPlayer sender = ctx.getSender();
                if (sender != null) {
                    float clamped = Math.max(0.0f, Math.min(1.0f, msg.charge));
                    GrabVillagerLogic.setChargeProgress(sender.getUUID(), clamped);
                    GrabVillagerNetwork.CHANNEL.send(
                            PacketDistributor.TRACKING_ENTITY.with(() -> sender),
                            new ChargeSyncPacket(sender.getUUID(), clamped, false)
                    );
                }
            } else {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        com.atom.grabvillager.client.GrabVillagerClientForge.handleChargeSync(
                                msg.playerId, msg.charge, msg.triggerThrow
                        )
                );
            }
        });
        ctx.setPacketHandled(true);
    }
}

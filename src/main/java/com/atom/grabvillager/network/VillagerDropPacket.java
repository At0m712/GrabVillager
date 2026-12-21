package com.atom.grabvillager.network;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public class VillagerDropPacket {

    private final boolean isThrow;
    private final float charge;
    private final float multiplier;

    public VillagerDropPacket(boolean isThrow, float charge, float multiplier) {
        this.isThrow = isThrow;
        this.charge = charge;
        this.multiplier = multiplier;
    }

    public static void encode(VillagerDropPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.isThrow);
        buf.writeFloat(msg.charge);
        buf.writeFloat(msg.multiplier);
    }

    public static VillagerDropPacket decode(FriendlyByteBuf buf) {
        return new VillagerDropPacket(buf.readBoolean(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(VillagerDropPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender != null) {
                boolean allowedThrow = msg.isThrow && GrabVillagerConfig.enableThrowing;
                boolean canThrow = allowedThrow && GrabVillagerLogic.isCarryingVillager(sender);
                GrabVillagerLogic.handleDropOrThrow(sender, allowedThrow, msg.charge, msg.multiplier);
                GrabVillagerLogic.setChargeProgress(sender.getUUID(), 0.0f);
                GrabVillagerNetwork.CHANNEL.send(
                        PacketDistributor.TRACKING_ENTITY.with(() -> sender),
                        new ChargeSyncPacket(sender.getUUID(), 0.0f, canThrow)
                );
            }
        });
        ctx.setPacketHandled(true);
    }
}

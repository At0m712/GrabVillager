package com.atom.grabvillager.network;

import com.atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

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
                GrabVillagerLogic.handleDropOrThrow(sender, msg.isThrow, msg.charge, msg.multiplier);
            }
        });
        ctx.setPacketHandled(true);
    }
}

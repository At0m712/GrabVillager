package com.atom.grabvillager.network;

import com.atom.grabvillager.client.GrabVillagerClientForge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ConfigSyncPacket {

    private final float throwMultiplier;
    private final boolean allowTools;

    public ConfigSyncPacket(float throwMultiplier, boolean allowTools) {
        this.throwMultiplier = throwMultiplier;
        this.allowTools = allowTools;
    }

    public static void encode(ConfigSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.throwMultiplier);
        buf.writeBoolean(msg.allowTools);
    }

    public static ConfigSyncPacket decode(FriendlyByteBuf buf) {
        return new ConfigSyncPacket(buf.readFloat(), buf.readBoolean());
    }

    public static void handle(ConfigSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                GrabVillagerClientForge.handleConfigSync(msg.throwMultiplier, msg.allowTools)
        ));
        ctx.setPacketHandled(true);
    }
}

package com.atom.grabvillager.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ConfigSyncPacket {

    public final float throwMultiplier;
    public final boolean allowTools;
    public final boolean enableThrowing;
    public final boolean requireSneakToGrab;
    public final boolean allowVehiclePlacement;
    public final boolean allowCatchMechanic;
    public final boolean allowSoftBounce;
    public final boolean protectCarriedFromAggro;
    public final boolean dismountOnDisconnect;

    public ConfigSyncPacket(
            float throwMultiplier, boolean allowTools, boolean enableThrowing,
            boolean requireSneakToGrab, boolean allowVehiclePlacement, boolean allowCatchMechanic,
            boolean allowSoftBounce, boolean protectCarriedFromAggro, boolean dismountOnDisconnect
    ) {
        this.throwMultiplier = throwMultiplier;
        this.allowTools = allowTools;
        this.enableThrowing = enableThrowing;
        this.requireSneakToGrab = requireSneakToGrab;
        this.allowVehiclePlacement = allowVehiclePlacement;
        this.allowCatchMechanic = allowCatchMechanic;
        this.allowSoftBounce = allowSoftBounce;
        this.protectCarriedFromAggro = protectCarriedFromAggro;
        this.dismountOnDisconnect = dismountOnDisconnect;
    }

    public static void encode(ConfigSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.throwMultiplier);
        buf.writeBoolean(msg.allowTools);
        buf.writeBoolean(msg.enableThrowing);
        buf.writeBoolean(msg.requireSneakToGrab);
        buf.writeBoolean(msg.allowVehiclePlacement);
        buf.writeBoolean(msg.allowCatchMechanic);
        buf.writeBoolean(msg.allowSoftBounce);
        buf.writeBoolean(msg.protectCarriedFromAggro);
        buf.writeBoolean(msg.dismountOnDisconnect);
    }

    public static ConfigSyncPacket decode(FriendlyByteBuf buf) {
        return new ConfigSyncPacket(
                buf.readFloat(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    public static void handle(ConfigSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.atom.grabvillager.client.GrabVillagerClientForge.handleConfigSync(msg)
        ));
        ctx.setPacketHandled(true);
    }
}

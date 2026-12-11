package atom.grabvillager.mixin.client;

import atom.grabvillager.core.GrabManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class HideCarriedVillagerMixin {

    // Hide carried grabbable entities in first-person view to keep vision clear
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void grabvillager$hideWhenCarried(Entity entity, Frustum frustum, double x, double y, double z, float partialTick, CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.getCameraType().isFirstPerson() || mc.player == null || !GrabManager.isGrabbable(entity)) {
            return;
        }

        if (entity.getVehicle() == mc.player
                || mc.player.hasPassenger(entity)
                || entity.getVehicle() instanceof LocalPlayer) {
            cir.setReturnValue(false);
        }
    }
}
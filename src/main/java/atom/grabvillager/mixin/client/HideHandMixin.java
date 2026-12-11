package atom.grabvillager.mixin.client;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.core.GrabManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class HideHandMixin {

    // Hide first-person hands and held items while carrying if tools are disabled
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void grabvillager$hideHandWhenCarrying(CallbackInfo ci) {
        if (GrabVillagerConfig.allowTools) {
            return;
        }

        var player = Minecraft.getInstance().player;
        if (player != null && GrabManager.isCarryingVillager(player)) {
            ci.cancel();
        }
    }
}
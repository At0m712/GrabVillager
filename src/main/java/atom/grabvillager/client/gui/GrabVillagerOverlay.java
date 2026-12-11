package atom.grabvillager.client.gui;

import atom.grabvillager.client.ClientChargeHandler;
import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.core.GrabManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

public class GrabVillagerOverlay {

    // Renders the throw charge gauge while carrying a villager
    public static void render(GuiGraphicsExtractor guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !GrabManager.isCarryingVillager(player)) {
            return;
        }

        int ticksHeld = ClientChargeHandler.getTicksHeld();
        if (ticksHeld <= 0 || mc.getWindow() == null) {
            return;
        }

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        float charge = Math.min(ticksHeld / 20.0f, 1.0f);
        boolean isVert = GrabVillagerConfig.barVertical;

        int baseW = isVert ? 5 : 182;
        int baseH = isVert ? 182 : 5;

        // Default horizontal anchor, shifted when vertical
        int baseX = (screenWidth - baseW) / 2;
        int baseY = screenHeight - 39;
        if (isVert) {
            baseX += 200;
            baseY -= 180;
        }

        int x = baseX + GrabVillagerConfig.barOffsetX;
        int y = baseY + GrabVillagerConfig.barOffsetY;

        boolean maxCharge = charge >= 1.0f;
        int topColor = switch (GrabVillagerConfig.barColorIndex) {
            case 1 -> maxCharge ? 0xFF00FFFF : 0xFF0088FF;
            case 2 -> maxCharge ? 0xFFFF4444 : 0xFFFF8888;
            case 3 -> maxCharge ? 0xFFFF00FF : 0xFFAA00AA;
            default -> maxCharge ? 0xFF80FF20 : 0xFFDDDD22;
        };
        int bottomColor = switch (GrabVillagerConfig.barColorIndex) {
            case 1 -> maxCharge ? 0xFF00AAAA : 0xFF0044AA;
            case 2 -> maxCharge ? 0xFFAA0000 : 0xFFAA4444;
            case 3 -> maxCharge ? 0xFFAA00AA : 0xFF550055;
            default -> maxCharge ? 0xFF408010 : 0xFFAA8811;
        };

        // Compute scaled dimensions while keeping the bar centered
        float scale = GrabVillagerConfig.barSize;
        int scaledW = Math.round(baseW * scale);
        int scaledH = Math.round(baseH * scale);
        int drawX = Math.round(x + (baseW / 2.0f) - (scaledW / 2.0f));
        int drawY = Math.round(y + (baseH / 2.0f) - (scaledH / 2.0f));

        // Black border and dark background
        guiGraphics.fill(drawX - 1, drawY - 1, drawX + scaledW + 1, drawY + scaledH + 1, 0xFF000000);
        guiGraphics.fill(drawX, drawY, drawX + scaledW, drawY + scaledH, 0xFF222222);

        // Progressive charge fill
        if (charge > 0) {
            if (isVert) {
                int fillH = Math.round(scaledH * charge);
                int splitW = Math.round((baseW - 2) * scale);
                guiGraphics.fill(drawX, drawY + scaledH - fillH, drawX + splitW, drawY + scaledH, topColor);
                guiGraphics.fill(drawX + splitW, drawY + scaledH - fillH, drawX + scaledW, drawY + scaledH, bottomColor);
            } else {
                int fillW = Math.round(scaledW * charge);
                int splitH = Math.round((baseH - 2) * scale);
                guiGraphics.fill(drawX, drawY, drawX + fillW, drawY + splitH, topColor);
                guiGraphics.fill(drawX, drawY + splitH, drawX + fillW, drawY + scaledH, bottomColor);
            }
        }
    }
}
package com.atom.grabvillager.client;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.WanderingTrader;

public class GrabVillagerOverlay {

    public static int clamp(int val, int min, int max) { return Math.max(min, Math.min(max, val)); }
    public static float clamp(float val, float min, float max) { return Math.max(min, Math.min(max, val)); }
    public static double clamp(double val, double min, double max) { return Math.max(min, Math.min(max, val)); }

    public static void render(GuiGraphics guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) return;

        Entity carried = GrabVillagerLogic.getCarriedEntity(player);
        if (carried == null) return;

        int screenWidth = guiGraphics.guiWidth();
        int screenHeight = guiGraphics.guiHeight();
        if (screenWidth <= 0 || screenHeight <= 0) return;

        int ticksHeld = GrabVillagerClientLogic.getTicksHeld();
        boolean gaugeVisible = GrabVillagerConfig.showChargeBar && GrabVillagerConfig.enableThrowing && ticksHeld > 0;

        if (GrabVillagerConfig.showHudBadge) {
            renderCarriedBadge(guiGraphics, mc.font, carried, screenWidth, screenHeight, gaugeVisible);
        }
        if (gaugeVisible) {
            renderChargeGauge(guiGraphics, mc.font, screenWidth, screenHeight, GrabVillagerClientLogic.getChargeProgress());
        }
    }

    private static void renderCarriedBadge(GuiGraphics guiGraphics, Font font, Entity passenger,
                                           int screenWidth, int screenHeight, boolean gaugeVisible) {
        boolean isBaby = passenger instanceof LivingEntity living && living.isBaby();
        Component label;
        int accentColor;

        if (passenger instanceof ZombieVillager zombieVillager) {
            accentColor = 0xFF55CC55;
            if (isBaby) {
                label = Component.translatable("text.grabvillager.hud.baby_zombie_villager");
            } else {
                VillagerData data = zombieVillager.getVillagerData();
                VillagerProfession prof = data.getProfession();
                Component base = Component.translatable("text.grabvillager.hud.zombie_villager");
                if (prof != VillagerProfession.NONE && prof != VillagerProfession.NITWIT) {
                    label = base.copy()
                            .append(Component.literal(" • ").withStyle(Style.EMPTY.withColor(0x888888)))
                            .append(Component.translatable("entity.minecraft.villager." + prof.name()).withStyle(Style.EMPTY.withColor(0xA5D6A7)));
                } else {
                    label = base;
                }
            }
        } else if (passenger instanceof Villager villager) {
            if (isBaby) {
                label = Component.translatable("text.grabvillager.hud.baby_villager");
                accentColor = 0xFFFFD966;
            } else {
                VillagerData data = villager.getVillagerData();
                VillagerProfession prof = data.getProfession();
                if (prof == VillagerProfession.NONE) {
                    label = Component.translatable("text.grabvillager.hud.unemployed");
                    accentColor = 0xFFBBBBBB;
                } else if (prof == VillagerProfession.NITWIT) {
                    label = Component.translatable("entity.minecraft.villager.nitwit");
                    accentColor = 0xFF55CC55;
                } else {
                    int level = Math.max(1, Math.min(5, data.getLevel()));
                    int tierColor = getVillagerTierColor(level);
                    label = Component.translatable("entity.minecraft.villager." + prof.name()).copy()
                            .append(Component.literal(" • ").withStyle(Style.EMPTY.withColor(0x888888)))
                            .append(Component.translatable("merchant.level." + level).withStyle(Style.EMPTY.withColor(tierColor & 0xFFFFFF)));
                    accentColor = tierColor;
                }
            }
        } else if (passenger instanceof WanderingTrader) {
            label = passenger.getType().getDescription();
            accentColor = 0xFF4FC3F7;
        } else if (isBaby) {
            label = Component.translatable("text.grabvillager.hud.baby_prefix").append(" ").append(passenger.getType().getDescription());
            accentColor = 0xFFFFD966;
        } else {
            label = passenger.getDisplayName();
            accentColor = 0xFFD7CCC8;
        }

        boolean showHealth = false;
        float hpRatio = 1.0f;
        String hpText = null;
        int hpColor = 0xFF66EE77;

        if (passenger instanceof LivingEntity living && GrabVillagerConfig.badgeHealthMode != 2) {
            float health = Math.max(0.0f, living.getHealth());
            float maxHealth = Math.max(1.0f, living.getMaxHealth());
            if (GrabVillagerConfig.badgeHealthMode == 0 || health < maxHealth - 0.05f) {
                showHealth = true;
                hpRatio = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(health / maxHealth, 0.0f, 1.0f);
                hpText = ((int) Math.ceil(health)) + "/" + ((int) Math.ceil(maxHealth));
                hpColor = hpRatio <= 0.35f ? 0xFFFF5555 : (hpRatio <= 0.7f ? 0xFFFFB732 : 0xFF66EE77);
            }
        }

        int cardW = measureBadgeWidth(font, label, hpText);
        int cardH = showHealth ? 18 : 14;
        int x, y;
        switch (GrabVillagerConfig.badgePosition) {
            case 1 -> { x = (screenWidth - cardW) / 2; y = 10; }
            case 2 -> { x = 10; y = 10; }
            case 3 -> { x = screenWidth - cardW - 10; y = 10; }
            default -> {
                x = (screenWidth - cardW) / 2;
                boolean shiftUp = gaugeVisible && GrabVillagerConfig.barAnchor == 0 && !GrabVillagerConfig.barVertical;
                y = screenHeight - (shiftUp ? 80 : 66);
            }
        }
        x = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(x + GrabVillagerConfig.badgeOffsetX, 2, Math.max(2, screenWidth - cardW - 2));
        y = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(y + GrabVillagerConfig.badgeOffsetY, 2, Math.max(2, screenHeight - cardH - 2));

        drawBadgeCard(guiGraphics, font, label, accentColor, hpText, hpColor, hpRatio, x, y);
    }

    public static int measureBadgeWidth(Font font, Component label, String hpText) {
        int healthWidth = hpText != null ? (8 + 8 + 2 + font.width(hpText)) : 0;
        return 10 + font.width(label) + healthWidth + 6;
    }

    public static void drawBadgeCard(GuiGraphics guiGraphics, Font font, Component label,
                                     int accentColor, String hpText, int hpColor, float hpRatio, int pillX, int pillY) {
        boolean hasHealth = hpText != null;
        int pillW = measureBadgeWidth(font, label, hpText);
        int pillH = hasHealth ? 18 : 14;

        guiGraphics.fill(pillX + 1, pillY + 1, pillX + pillW + 1, pillY + pillH + 1, 0x60000000);
        guiGraphics.fill(pillX, pillY, pillX + pillW, pillY + pillH, 0xD812151E);
        guiGraphics.fill(pillX, pillY, pillX + pillW, pillY + 1, 0x55FFFFFF);
        guiGraphics.fill(pillX, pillY + pillH - 1, pillX + pillW, pillY + pillH, 0x40FFFFFF);
        guiGraphics.fill(pillX, pillY + 1, pillX + 1, pillY + pillH - 1, 0x44FFFFFF);
        guiGraphics.fill(pillX + pillW - 1, pillY + 1, pillX + pillW, pillY + pillH - 1, 0x44FFFFFF);
        guiGraphics.fill(pillX + 3, pillY + 3, pillX + 5, pillY + (hasHealth ? pillH - 5 : pillH - 3), accentColor);

        int textX = pillX + 9, textY = pillY + 3;
        guiGraphics.drawString(font, label, textX, textY, 0xFFFFFFFF);

        if (hasHealth) {
            int heartX = textX + font.width(label) + 7;
            int heartColor = hpRatio <= 0.35f ? 0xFFFF4D4D : (hpRatio <= 0.7f ? 0xFFFFAA00 : 0xFFFF5C77);
            drawMiniHeart(guiGraphics, heartX, pillY + 4, heartColor);
            guiGraphics.drawString(font, hpText, heartX + 10, textY, hpColor);

            int barX = pillX + 3, barY = pillY + pillH - 4, barW = pillW - 6;
            guiGraphics.fill(barX, barY, barX + barW, barY + 2, 0xFF282D3A);
            int fillW = Math.round(barW * com.atom.grabvillager.client.GrabVillagerOverlay.clamp(hpRatio, 0.0f, 1.0f));
            if (fillW > 0) guiGraphics.fill(barX, barY, barX + fillW, barY + 2, hpColor);
        }
    }

    private static int getVillagerTierColor(int level) {
        return switch (level) {
            case 2 -> 0xFFE8E8E8;
            case 3 -> 0xFFFFD54F;
            case 4 -> 0xFF55FF55;
            case 5 -> 0xFF55FFFF;
            default -> 0xFFB8B8B8;
        };
    }

    private static void drawMiniHeart(GuiGraphics guiGraphics, int x, int y, int color) {
        int shadow = 0xCC220000;
        guiGraphics.fill(x + 1, y + 1, x + 3, y + 2, shadow);
        guiGraphics.fill(x + 4, y + 1, x + 6, y + 2, shadow);
        guiGraphics.fill(x, y + 2, x + 7, y + 4, shadow);
        guiGraphics.fill(x + 1, y + 4, x + 6, y + 5, shadow);
        guiGraphics.fill(x + 2, y + 5, x + 5, y + 6, shadow);
        guiGraphics.fill(x + 3, y + 6, x + 4, y + 7, shadow);
        guiGraphics.fill(x + 1, y, x + 3, y + 1, color);
        guiGraphics.fill(x + 4, y, x + 6, y + 1, color);
        guiGraphics.fill(x, y + 1, x + 7, y + 3, color);
        guiGraphics.fill(x + 1, y + 3, x + 6, y + 4, color);
        guiGraphics.fill(x + 2, y + 4, x + 5, y + 5, color);
        guiGraphics.fill(x + 3, y + 5, x + 4, y + 6, color);
        guiGraphics.fill(x + 1, y + 1, x + 2, y + 2, 0xFFFFD4DC);
    }

    private static void renderChargeGauge(GuiGraphics guiGraphics, Font font, int screenWidth, int screenHeight, float charge) {
        int style = GrabVillagerConfig.barStyle;
        boolean isVert = GrabVillagerConfig.barVertical && style != 4;
        float scale = GrabVillagerConfig.barSize;

        if (style == 4) {
            int radius = Math.max(9, Math.round(13 * scale));
            int cx, cy;
            switch (GrabVillagerConfig.barAnchor) {
                case 1 -> { cx = screenWidth / 2; cy = screenHeight / 2; }
                case 2 -> { cx = screenWidth / 2; cy = 22 + radius; }
                case 3 -> { cx = 18 + radius; cy = screenHeight / 2; }
                case 4 -> { cx = screenWidth - 18 - radius; cy = screenHeight / 2; }
                case 5 -> { cx = screenWidth - 24 - radius; cy = screenHeight - 24 - radius; }
                default -> { cx = screenWidth / 2; cy = screenHeight - 54 - Math.round(radius * 0.5f); }
            }
            cx = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(cx + GrabVillagerConfig.barOffsetX, radius + 4, Math.max(radius + 4, screenWidth - radius - 4));
            cy = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(cy + GrabVillagerConfig.barOffsetY, radius + 4, Math.max(radius + 4, screenHeight - radius - 4));
            drawRingGauge(guiGraphics, font, cx, cy, radius, charge, GrabVillagerConfig.barColorIndex, GrabVillagerConfig.showChargePercent);
            return;
        }

        int baseW = isVert ? (style == 3 ? 3 : 6) : 148;
        int baseH = isVert ? 120 : (style == 3 ? 3 : 6);
        int w = Math.max(isVert ? 3 : 36, Math.round(baseW * scale));
        int h = Math.max(isVert ? 36 : 3, Math.round(baseH * scale));
        int x, y;
        switch (GrabVillagerConfig.barAnchor) {
            case 1 -> { x = (screenWidth - w) / 2; y = (screenHeight / 2) + 14; }
            case 2 -> { x = (screenWidth - w) / 2; y = 32; }
            case 3 -> { x = 12; y = (screenHeight - h) / 2; }
            case 4 -> { x = screenWidth - w - 12; y = (screenHeight - h) / 2; }
            case 5 -> { x = screenWidth - w - 14; y = screenHeight - h - 18; }
            default -> {
                x = (screenWidth - w) / 2;
                y = screenHeight - 58;
                if (isVert) { x = (screenWidth / 2) + 104; y = screenHeight - h - 16; }
            }
        }
        x = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(x + GrabVillagerConfig.barOffsetX, 4, Math.max(4, screenWidth - w - 4));
        y = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(y + GrabVillagerConfig.barOffsetY, 4, Math.max(4, screenHeight - h - 4));
        drawStyledChargeGauge(guiGraphics, font, x, y, w, h, charge, style, GrabVillagerConfig.barColorIndex, isVert, GrabVillagerConfig.showChargePercent);
    }

    public static void drawStyledChargeGauge(GuiGraphics guiGraphics, Font font, int x, int y, int w, int h,
                                             float charge, int style, int colorIndex, boolean isVert, boolean showPercent) {
        charge = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(charge, 0.0f, 1.0f);
        if (style == 4) {
            drawRingGauge(guiGraphics, font, x + w / 2, y + h / 2, Math.max(9, Math.min(w, h) / 2), charge, colorIndex, showPercent);
            return;
        }
        int[] colors = getThemeColors(colorIndex, charge);
        int topColor = colors[0], bottomColor = colors[1], glowColor = colors[2];
        boolean full = charge >= 0.999f;
        int borderColor = full && ((System.currentTimeMillis() / 160L) % 2L == 0L) ? glowColor : 0xFF0C0E14;

        switch (style) {
            case 1 -> {
                int segs = 10, gap = 2, litCount = (int) Math.ceil(charge * segs - 0.001f);
                if (isVert) {
                    int segH = Math.max(2, (h - (segs - 1) * gap) / segs);
                    int totalH = segs * segH + (segs - 1) * gap;
                    int startY = y + (h - totalH) / 2;
                    for (int i = 0; i < segs; i++) {
                        int sy = startY + totalH - ((i + 1) * segH) - (i * gap);
                        guiGraphics.fill(x - 1, sy - 1, x + w + 1, sy + segH + 1, borderColor);
                        if (i < litCount) {
                            int split = Math.max(1, Math.round(w * 0.55f));
                            guiGraphics.fill(x, sy, x + split, sy + segH, topColor);
                            guiGraphics.fill(x + split, sy, x + w, sy + segH, bottomColor);
                        } else guiGraphics.fill(x, sy, x + w, sy + segH, 0xCC1E222D);
                    }
                } else {
                    int segW = Math.max(2, (w - (segs - 1) * gap) / segs);
                    int totalW = segs * segW + (segs - 1) * gap;
                    int startX = x + (w - totalW) / 2;
                    for (int i = 0; i < segs; i++) {
                        int sx = startX + i * (segW + gap);
                        guiGraphics.fill(sx - 1, y - 1, sx + segW + 1, y + h + 1, borderColor);
                        if (i < litCount) {
                            int split = Math.max(1, Math.round(h * 0.55f));
                            guiGraphics.fill(sx, y, sx + segW, y + split, topColor);
                            guiGraphics.fill(sx, y + split, sx + segW, y + h, bottomColor);
                        } else guiGraphics.fill(sx, y, sx + segW, y + h, 0xCC1E222D);
                    }
                }
            }
            case 2 -> {
                guiGraphics.fill(x + 1, y - 1, x + w - 1, y + h + 1, borderColor);
                guiGraphics.fill(x - 1, y + 1, x + w + 1, y + h - 1, borderColor);
                guiGraphics.fill(x, y, x + w, y + h, borderColor);
                guiGraphics.fill(x + 1, y, x + w - 1, y + h, 0xE01A1E28);
                guiGraphics.fill(x, y + 1, x + w, y + h - 1, 0xE01A1E28);
                if (charge > 0.0f) {
                    if (isVert) {
                        int fh = Math.max(2, Math.round(h * charge)), fy = y + h - fh, split = Math.max(1, Math.round(w * 0.55f));
                        guiGraphics.fill(x, fy, x + split, y + h - 1, topColor);
                        guiGraphics.fill(x + split, fy, x + w, y + h - 1, bottomColor);
                        guiGraphics.fill(x + 1, y + h - 1, x + w - 1, y + h, bottomColor);
                    } else {
                        int fw = Math.max(2, Math.round(w * charge)), split = Math.max(1, Math.round(h * 0.55f));
                        guiGraphics.fill(x + 1, y, x + fw, y + split, topColor);
                        guiGraphics.fill(x + 1, y + split, x + fw, y + h, bottomColor);
                        guiGraphics.fill(x, y + 1, x + 1, y + h - 1, topColor);
                    }
                }
            }
            case 3 -> {
                guiGraphics.fill(x, y + 1, x + w + 1, y + h + 1, 0x60000000);
                guiGraphics.fill(x, y, x + w, y + h, 0x99161922);
                if (charge > 0.0f) {
                    if (isVert) guiGraphics.fill(x, y + h - Math.round(h * charge), x + w, y + h, topColor);
                    else guiGraphics.fill(x, y, x + Math.round(w * charge), y + h, topColor);
                }
            }
            default -> {
                guiGraphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, borderColor);
                guiGraphics.fill(x, y, x + w, y + h, 0xE01A1E28);
                if (charge > 0.0f) {
                    if (isVert) {
                        int fh = Math.round(h * charge), split = Math.max(1, Math.round(w * 0.55f));
                        guiGraphics.fill(x, y + h - fh, x + split, y + h, topColor);
                        guiGraphics.fill(x + split, y + h - fh, x + w, y + h, bottomColor);
                    } else {
                        int fw = Math.round(w * charge), split = Math.max(1, Math.round(h * 0.55f));
                        guiGraphics.fill(x, y, x + fw, y + split, topColor);
                        guiGraphics.fill(x, y + split, x + fw, y + h, bottomColor);
                    }
                }
                for (int q = 1; q <= 3; q++) {
                    if (isVert) { int ty = y + (h * q) / 4; guiGraphics.fill(x, ty, x + w, ty + 1, 0x45000000); }
                    else { int tx = x + (w * q) / 4; guiGraphics.fill(tx, y, tx + 1, y + h, 0x45000000); }
                }
            }
        }

        if (showPercent && font != null) {
            String pct = full ? "MAX!" : (Math.round(charge * 100.0f) + "%");
            int textColor = full ? glowColor : 0xFFFFFFFF;
            if (isVert) guiGraphics.drawString(font, pct, x + w + 5, y + (h / 2) - 4, textColor);
            else guiGraphics.drawCenteredString(font, pct, x + (w / 2), y - 10, textColor);
        }
    }

    private static void drawRingGauge(GuiGraphics guiGraphics, Font font, int cx, int cy, int radius,
                                      float charge, int colorIndex, boolean showPercent) {
        charge = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(charge, 0.0f, 1.0f);
        int[] colors = getThemeColors(colorIndex, charge);
        boolean full = charge >= 0.999f;
        int segments = 16, litCount = (int) Math.ceil(charge * segments - 0.001f), dot = radius >= 18 ? 3 : 2;
        for (int i = 0; i < segments; i++) {
            double angle = (-Math.PI / 2.0) + (2.0 * Math.PI * i / segments);
            int px = cx + (int) Math.round(Math.cos(angle) * radius) - (dot / 2);
            int py = cy + (int) Math.round(Math.sin(angle) * radius) - (dot / 2);
            guiGraphics.fill(px - 1, py - 1, px + dot + 1, py + dot + 1, 0xB00C0E14);
            guiGraphics.fill(px, py, px + dot, py + dot, i < litCount ? (full ? colors[2] : colors[0]) : 0xAA252A38);
        }
        if (showPercent && font != null) {
            guiGraphics.drawCenteredString(font, full ? "MAX" : (Math.round(charge * 100.0f) + "%"), cx, cy + radius + 5, full ? colors[2] : 0xFFFFFFFF);
        }
    }

    public static int[] getThemeColors(int colorIndex, float charge) {
        boolean full = charge >= 0.999f;
        return switch (Math.floorMod(colorIndex, 8)) {
            case 1 -> new int[]{ full ? 0xFF33F5FF : 0xFF2FA8FF, full ? 0xFF009FB8 : 0xFF155E99, 0xFF66FFFF };
            case 2 -> new int[]{ full ? 0xFFFF5E3A : 0xFFFFA033, full ? 0xFFB81D13 : 0xFFB84E10, 0xFFFFC145 };
            case 3 -> new int[]{ full ? 0xFFE866FF : 0xFFA742FF, full ? 0xFF8A1CA8 : 0xFF561B96, 0xFFFF99FF };
            case 4 -> new int[]{ full ? 0xFF5CFFB0 : 0xFF2FD882, full ? 0xFF16A065 : 0xFF137A48, 0xFF99FFD0 };
            case 5 -> new int[]{ full ? 0xFFFFD166 : 0xFFFF7B54, full ? 0xFFD97228 : 0xFFA83E4B, 0xFFFFE599 };
            case 6 -> new int[]{ full ? 0xFFFFFFFF : 0xFF9CE6FF, full ? 0xFF8ED6F5 : 0xFF478CB8, 0xFFE6FAFF };
            case 7 -> {
                float hue = ((System.currentTimeMillis() % 2200L) / 2200.0f);
                yield new int[]{ hsvToArgb(hue, 0.85f, 1.0f), hsvToArgb(hue, 0.90f, 0.72f), hsvToArgb((hue + 0.08f) % 1.0f, 0.55f, 1.0f) };
            }
            default -> new int[]{ full ? 0xFF80FF20 : 0xFFE8D82A, full ? 0xFF3E8C0E : 0xFFAA8412, 0xFFB6FF5E };
        };
    }

    private static int hsvToArgb(float h, float s, float v) {
        int i = (int) Math.floor(h * 6.0f);
        float f = h * 6.0f - i, p = v * (1.0f - s), q = v * (1.0f - f * s), t = v * (1.0f - (1.0f - f) * s);
        float r, g, b;
        switch (Math.floorMod(i, 6)) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }
}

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
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.WanderingTrader;

public class GrabVillagerOverlay {

    public static int clamp(int val, int min, int max) { return Math.max(min, Math.min(max, val)); }
    public static float clamp(float val, float min, float max) { return Math.max(min, Math.min(max, val)); }
    public static double clamp(double val, double min, double max) { return Math.max(min, Math.min(max, val)); }

    public enum PortraitType {
        VILLAGER,
        BABY_VILLAGER,
        ZOMBIE_VILLAGER,
        BABY_ZOMBIE_VILLAGER,
        WANDERING_TRADER,
        LLAMA,
        TRADER_LLAMA,
        GENERIC
    }

    public static void render(GuiGraphics guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;

        if (player == null || mc.options.hideGui) {
            return;
        }

        Entity carried = GrabVillagerLogic.getCarriedEntity(player);
        if (carried == null) {
            return;
        }

        int screenWidth = guiGraphics.guiWidth();
        int screenHeight = guiGraphics.guiHeight();
        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }

        int ticksHeld = GrabVillagerClientLogic.getTicksHeld();
        boolean gaugeVisible = GrabVillagerConfig.showChargeBar
                && GrabVillagerConfig.enableThrowing
                && ticksHeld > 0;
        boolean survivalHud = mc.gameMode != null && mc.gameMode.canHurtPlayer();

        if (GrabVillagerConfig.showHudBadge) {
            renderCarriedBadge(guiGraphics, mc.font, carried, screenWidth, screenHeight, survivalHud);
        }

        if (gaugeVisible) {
            float charge = GrabVillagerClientLogic.getChargeProgress();
            renderChargeGauge(guiGraphics, mc.font, screenWidth, screenHeight, charge, GrabVillagerConfig.showHudBadge);
        }
    }

    private static void renderCarriedBadge(GuiGraphics guiGraphics, Font font, Entity passenger,
                                           int screenWidth, int screenHeight, boolean survivalHud) {
        boolean isBaby = passenger instanceof LivingEntity living && living.isBaby();
        Component label;
        int accentColor;
        PortraitType portrait = PortraitType.GENERIC;
        int hatColor = 0;

        if (passenger instanceof ZombieVillager zombieVillager) {
            accentColor = 0xFF55CC55;
            portrait = isBaby ? PortraitType.BABY_ZOMBIE_VILLAGER : PortraitType.ZOMBIE_VILLAGER;
            VillagerData data = zombieVillager.getVillagerData();
            VillagerProfession prof = data.getProfession();
            hatColor = getProfessionHatColor(prof);
            if (isBaby) {
                label = Component.translatable("text.grabvillager.hud.baby_zombie_villager");
            } else {
                Component base = Component.translatable("text.grabvillager.hud.zombie_villager");
                if (prof != VillagerProfession.NONE && prof != VillagerProfession.NITWIT) {
                    label = base.copy()
                            .append(Component.literal(" • ").withStyle(Style.EMPTY.withColor(0x888888)))
                            .append(Component.translatable("entity.minecraft.villager." + prof.name()).copy().withStyle(Style.EMPTY.withColor(0xA5D6A7)));
                } else {
                    label = base;
                }
            }
        } else if (passenger instanceof Villager villager) {
            portrait = isBaby ? PortraitType.BABY_VILLAGER : PortraitType.VILLAGER;
            if (isBaby) {
                label = Component.translatable("text.grabvillager.hud.baby_villager");
                accentColor = 0xFFFFD966;
            } else {
                VillagerData data = villager.getVillagerData();
                VillagerProfession prof = data.getProfession();
                hatColor = getProfessionHatColor(prof);
                if (prof == VillagerProfession.NONE) {
                    label = Component.translatable("text.grabvillager.hud.unemployed");
                    accentColor = 0xFFBBBBBB;
                } else if (prof == VillagerProfession.NITWIT) {
                    label = Component.translatable("entity.minecraft.villager." + prof.name());
                    accentColor = 0xFF55CC55;
                } else {
                    int level = Math.max(1, Math.min(5, data.getLevel()));
                    int tierColor = getVillagerTierColor(level);
                    Component profName = Component.translatable("entity.minecraft.villager." + prof.name());
                    Component levelName = Component.translatable("merchant.level." + level);
                    label = profName.copy()
                            .append(Component.literal(" • ").withStyle(Style.EMPTY.withColor(0x888888)))
                            .append(levelName.copy().withStyle(Style.EMPTY.withColor(tierColor & 0xFFFFFF)));
                    accentColor = tierColor;
                }
            }
        } else if (passenger instanceof WanderingTrader) {
            portrait = PortraitType.WANDERING_TRADER;
            label = passenger.getType().getDescription();
            accentColor = 0xFF4FC3F7;
        } else if (passenger instanceof TraderLlama) {
            portrait = PortraitType.TRADER_LLAMA;
            label = isBaby
                    ? Component.translatable("text.grabvillager.hud.baby_prefix").append(" ").append(passenger.getType().getDescription())
                    : passenger.getDisplayName();
            accentColor = 0xFF4FC3F7;
        } else if (passenger instanceof Llama) {
            portrait = PortraitType.LLAMA;
            label = isBaby
                    ? Component.translatable("text.grabvillager.hud.baby_prefix").append(" ").append(passenger.getType().getDescription())
                    : passenger.getDisplayName();
            accentColor = 0xFFD7CCC8;
        } else if (isBaby) {
            label = Component.translatable("text.grabvillager.hud.baby_prefix")
                    .append(" ")
                    .append(passenger.getType().getDescription());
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
            boolean injured = health < maxHealth - 0.05f;
            if (GrabVillagerConfig.badgeHealthMode == 0 || injured) {
                showHealth = true;
                hpRatio = clamp(health / maxHealth, 0.0f, 1.0f);
                hpText = ((int) Math.ceil(health)) + "/" + ((int) Math.ceil(maxHealth));
                hpColor = hpRatio <= 0.35f ? 0xFFFF5555 : (hpRatio <= 0.7f ? 0xFFFFB732 : 0xFF66EE77);
            }
        }

        int cardW = measureBadgeWidth(font, label, hpText);
        int cardH = showHealth ? 22 : 18;

        int x;
        int y;
        switch (GrabVillagerConfig.badgePosition) {
            case 1 -> { // Top Center
                x = (screenWidth - cardW) / 2;
                y = 8;
            }
            case 2 -> { // Top Left
                x = 8;
                y = 8;
            }
            case 3 -> { // Top Right
                x = screenWidth - cardW - 8;
                y = 8;
            }
            default -> { // Above Hotbar (strictly above hearts/armor in survival, above XP slot in creative)
                x = (screenWidth - cardW) / 2;
                y = survivalHud ? (screenHeight - 54 - cardH) : (screenHeight - 36 - cardH);
            }
        }

        x = clamp(x + GrabVillagerConfig.badgeOffsetX, 2, Math.max(2, screenWidth - cardW - 2));
        y = clamp(y + GrabVillagerConfig.badgeOffsetY, 2, Math.max(2, screenHeight - cardH - 2));

        drawBadgeCard(guiGraphics, font, portrait, hatColor, label, accentColor, hpText, hpColor, hpRatio, x, y);
    }

    public static int measureBadgeWidth(Font font, Component label, String hpText) {
        int iconArea = 20; // 14px portrait slot + 6px gap
        int labelWidth = font.width(label);
        int healthWidth = hpText != null ? (7 + 10 + font.width(hpText)) : 0;
        return 6 + iconArea + labelWidth + healthWidth + 6;
    }

    public static void drawBadgeCard(GuiGraphics guiGraphics, Font font,
                                     PortraitType portrait, int hatColor, Component label,
                                     int accentColor, String hpText, int hpColor, float hpRatio,
                                     int pillX, int pillY) {
        boolean hasHealth = hpText != null;
        int pillW = measureBadgeWidth(font, label, hpText);
        int pillH = hasHealth ? 22 : 18;

        // Soft drop shadow
        guiGraphics.fill(pillX + 1, pillY + 1, pillX + pillW + 1, pillY + pillH + 1, 0x60000000);

        // Frosted dark card + border
        guiGraphics.fill(pillX, pillY, pillX + pillW, pillY + pillH, 0xDC12151E);
        guiGraphics.fill(pillX, pillY, pillX + pillW, pillY + 1, 0x55FFFFFF);
        guiGraphics.fill(pillX, pillY + pillH - 1, pillX + pillW, pillY + pillH, 0x40FFFFFF);
        guiGraphics.fill(pillX, pillY + 1, pillX + 1, pillY + pillH - 1, 0x44FFFFFF);
        guiGraphics.fill(pillX + pillW - 1, pillY + 1, pillX + pillW, pillY + pillH - 1, 0x44FFFFFF);

        // Left colored accent bar
        guiGraphics.fill(pillX + 2, pillY + 2, pillX + 4, pillY + pillH - 2, accentColor);

        // Mini framed portrait icon (14x14 slot, 12x12 face)
        int slotX = pillX + 6;
        int slotY = pillY + 2;
        guiGraphics.fill(slotX, slotY, slotX + 14, slotY + 14, 0xFF0A0C12);
        guiGraphics.fill(slotX, slotY, slotX + 14, slotY + 1, 0x33FFFFFF);
        guiGraphics.fill(slotX, slotY + 13, slotX + 14, slotY + 14, 0x33FFFFFF);
        drawEntityPortrait(guiGraphics, slotX + 1, slotY + 1, portrait, hatColor, accentColor);

        // Text row
        int textX = slotX + 18;
        int textY = pillY + 5;
        guiGraphics.drawString(font, label, textX, textY, 0xFFFFFFFF);

        // Heart + numeric HP + bottom mini HP bar
        if (hasHealth) {
            int heartX = textX + font.width(label) + 7;
            int heartColor = hpRatio <= 0.35f ? 0xFFFF4D4D : (hpRatio <= 0.7f ? 0xFFFFAA00 : 0xFFFF5C77);
            drawMiniHeart(guiGraphics, heartX, pillY + 6, heartColor);
            guiGraphics.drawString(font, hpText, heartX + 10, textY, hpColor);

            int barX = pillX + 5;
            int barY = pillY + pillH - 4;
            int barW = pillW - 10;
            guiGraphics.fill(barX, barY, barX + barW, barY + 2, 0xFF282D3A);
            int fillW = Math.round(barW * clamp(hpRatio, 0.0f, 1.0f));
            if (fillW > 0) {
                guiGraphics.fill(barX, barY, barX + fillW, barY + 2, hpColor);
            }
        }
    }

    private static void drawEntityPortrait(GuiGraphics g, int x, int y,
                                           PortraitType type, int hatColor, int accentColor) {
        switch (type) {
            case VILLAGER, BABY_VILLAGER -> {
                boolean baby = type == PortraitType.BABY_VILLAGER;
                int fx = baby ? x + 2 : x + 1;
                int fy = baby ? y + 2 : y + 1;
                int fw = baby ? 8 : 10;
                int fh = baby ? 8 : 10;
                g.fill(fx, fy, fx + fw, fy + fh, 0xFFC6977A); // Skin
                g.fill(fx, fy, fx + fw, fy + 2, 0xFF7A5541);  // Forehead shade
                if (hatColor != 0) {
                    g.fill(fx, fy, fx + fw, fy + 2, hatColor);
                    g.fill(fx, fy + 2, fx + fw, fy + 3, darken(hatColor, 0.75f));
                }
                if (baby) {
                    g.fill(fx + 1, fy + 3, fx + 7, fy + 4, 0xFF5B3E2B); // Unibrow
                    g.fill(fx + 1, fy + 4, fx + 3, fy + 5, 0xFFEFEFEF);
                    g.fill(fx + 5, fy + 4, fx + 7, fy + 5, 0xFFEFEFEF);
                    g.fill(fx + 2, fy + 4, fx + 3, fy + 5, 0xFF35A849);
                    g.fill(fx + 5, fy + 4, fx + 6, fy + 5, 0xFF35A849);
                    g.fill(fx + 3, fy + 5, fx + 5, fy + 8, 0xFFB07D60); // Cute nose
                } else {
                    g.fill(fx + 1, fy + 4, fx + 9, fy + 5, 0xFF5B3E2B); // Unibrow
                    g.fill(fx + 1, fy + 5, fx + 4, fy + 6, 0xFFEFEFEF);
                    g.fill(fx + 6, fy + 5, fx + 9, fy + 6, 0xFFEFEFEF);
                    g.fill(fx + 2, fy + 5, fx + 3, fy + 6, 0xFF35A849);
                    g.fill(fx + 7, fy + 5, fx + 8, fy + 6, 0xFF35A849);
                    g.fill(fx + 4, fy + 5, fx + 6, fy + 10, 0xFFB07D60); // Iconic nose
                    g.fill(fx + 4, fy + 9, fx + 6, fy + 10, 0xFF8C5F47);
                }
            }
            case ZOMBIE_VILLAGER, BABY_ZOMBIE_VILLAGER -> {
                boolean baby = type == PortraitType.BABY_ZOMBIE_VILLAGER;
                int fx = baby ? x + 2 : x + 1;
                int fy = baby ? y + 2 : y + 1;
                int fw = baby ? 8 : 10;
                int fh = baby ? 8 : 10;
                g.fill(fx, fy, fx + fw, fy + fh, 0xFF6B9B54); // Zombie skin
                g.fill(fx, fy, fx + fw, fy + 2, hatColor != 0 ? hatColor : 0xFF4F7A3D);
                g.fill(fx + 1, fy + (baby ? 3 : 4), fx + fw - 1, fy + (baby ? 4 : 5), 0xFF3E6330);
                g.fill(fx + 1, fy + (baby ? 4 : 5), fx + 3, fy + (baby ? 5 : 6), 0xFF242B20);
                g.fill(fx + fw - 3, fy + (baby ? 4 : 5), fx + fw - 1, fy + (baby ? 5 : 6), 0xFF242B20);
                g.fill(fx + (fw / 2) - 1, fy + 5, fx + (fw / 2) + 1, fy + fh, 0xFF568042);
            }
            case WANDERING_TRADER -> {
                g.fill(x + 1, y + 1, x + 11, y + 11, 0xFFC6977A); // Face
                g.fill(x, y, x + 12, y + 4, 0xFF2C59B5);           // Royal blue hood top
                g.fill(x, y + 3, x + 2, y + 11, 0xFF2C59B5);       // Hood left
                g.fill(x + 10, y + 3, x + 12, y + 11, 0xFF2C59B5); // Hood right
                g.fill(x + 1, y + 3, x + 11, y + 4, 0xFFE6C245);   // Gold trim
                g.fill(x + 2, y + 5, x + 5, y + 6, 0xFFEFEFEF);
                g.fill(x + 7, y + 5, x + 10, y + 6, 0xFFEFEFEF);
                g.fill(x + 3, y + 5, x + 4, y + 6, 0xFF3B669C);
                g.fill(x + 8, y + 5, x + 9, y + 6, 0xFF3B669C);
                g.fill(x + 5, y + 6, x + 7, y + 10, 0xFFB07D60);
            }
            case LLAMA, TRADER_LLAMA -> {
                g.fill(x + 2, y, x + 4, y + 3, 0xFFDFC8A2);        // Left ear
                g.fill(x + 8, y, x + 10, y + 3, 0xFFDFC8A2);       // Right ear
                g.fill(x + 2, y + 2, x + 10, y + 10, 0xFFDFC8A2);  // Head
                g.fill(x + 3, y + 4, x + 4, y + 6, 0xFF2A221B);    // Eyes
                g.fill(x + 8, y + 4, x + 9, y + 6, 0xFF2A221B);
                g.fill(x + 4, y + 6, x + 8, y + 10, 0xFFEFE0C6);   // Snout
                g.fill(x + 5, y + 7, x + 7, y + 8, 0xFF6B5642);    // Nose
                if (type == PortraitType.TRADER_LLAMA) {
                    g.fill(x + 2, y + 10, x + 10, y + 12, 0xFF2C59B5);
                    g.fill(x + 4, y + 10, x + 8, y + 12, 0xFFE6C245);
                }
            }
            default -> {
                g.fill(x + 2, y + 2, x + 10, y + 10, accentColor);
                g.fill(x + 4, y + 5, x + 5, y + 6, 0xFF1A1D26);
                g.fill(x + 7, y + 5, x + 8, y + 6, 0xFF1A1D26);
            }
        }
    }

    private static int getProfessionHatColor(VillagerProfession prof) {
        if (prof == VillagerProfession.LIBRARIAN) return 0xFFB83232;
        if (prof == VillagerProfession.FARMER) return 0xFFE0BE5A;
        if (prof == VillagerProfession.CARTOGRAPHER) return 0xFFD9A640;
        if (prof == VillagerProfession.CLERIC) return 0xFF7D3CB8;
        if (prof == VillagerProfession.BUTCHER) return 0xFFC44242;
        if (prof == VillagerProfession.FLETCHER) return 0xFF5D9E49;
        if (prof == VillagerProfession.FISHERMAN) return 0xFF8C663F;
        if (prof == VillagerProfession.LEATHERWORKER) return 0xFF9C5B38;
        if (prof == VillagerProfession.MASON) return 0xFFB86A52;
        if (prof == VillagerProfession.SHEPHERD) return 0xFFEAE3D2;
        if (prof == VillagerProfession.ARMORER || prof == VillagerProfession.TOOLSMITH || prof == VillagerProfession.WEAPONSMITH) return 0xFF6B7380;
        if (prof == VillagerProfession.NITWIT) return 0xFF4F9C48;
        return 0;
    }

    private static int darken(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.round(((argb >>> 16) & 0xFF) * factor);
        int g = Math.round(((argb >>> 8) & 0xFF) * factor);
        int b = Math.round((argb & 0xFF) * factor);
        return (a << 24) | (r << 16) | (g << 8) | b;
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

    private static void renderChargeGauge(GuiGraphics guiGraphics, Font font,
                                          int screenWidth, int screenHeight, float charge, boolean badgeVisible) {
        int style = GrabVillagerConfig.barStyle;
        int anchor = GrabVillagerConfig.barAnchor;
        boolean isVert = GrabVillagerConfig.barVertical && style != 4;
        float scale = GrabVillagerConfig.barSize;

        if (style == 4) { // Crosshair Ring with true round dots
            int radius = Math.max(12, Math.round(16 * scale));
            float dotR = clamp(2.2f * scale, 2.0f, 4.2f);
            int cx;
            int cy;
            switch (anchor) {
                case 1 -> { cx = screenWidth / 2; cy = screenHeight / 2; }
                case 2 -> {
                    cx = screenWidth / 2;
                    boolean badgeTopCenter = badgeVisible && GrabVillagerConfig.badgePosition == 1;
                    cy = (badgeTopCenter ? 38 : 16) + radius;
                }
                case 3 -> { cx = 14 + radius; cy = screenHeight / 2; }
                case 4 -> { cx = screenWidth - 14 - radius; cy = screenHeight / 2; }
                case 5 -> { cx = screenWidth - 18 - radius; cy = screenHeight - 18 - radius; }
                default -> { // Dock cleanly right of the 182px hotbar so it never touches hearts/XP/hotbar
                    cx = (screenWidth / 2) + 98 + radius;
                    cy = screenHeight - Math.max(16, radius + 6);
                }
            }
            cx = clamp(cx + GrabVillagerConfig.barOffsetX, radius + 6, Math.max(radius + 6, screenWidth - radius - 6));
            cy = clamp(cy + GrabVillagerConfig.barOffsetY, radius + 6, Math.max(radius + 6, screenHeight - radius - 6));

            drawRingGauge(guiGraphics, font, cx, cy, radius, dotR, charge, GrabVillagerConfig.barColorIndex, GrabVillagerConfig.showChargePercent);
            return;
        }

        int baseW = isVert ? (style == 3 ? 3 : 6) : (anchor == 0 ? 182 : 148);
        int baseH = isVert ? 108 : (style == 3 ? 3 : 5);
        int w = Math.max(isVert ? 3 : 36, Math.round(baseW * scale));
        int h = Math.max(isVert ? 36 : 3, Math.round(baseH * scale));

        // Keep horizontal hotbar bar tucked cleanly inside the XP/Jump slot (never over health/hunger!)
        if (!isVert && anchor == 0 && GrabVillagerConfig.barOffsetY == 0) {
            h = Math.min(h, 7);
        }

        int x;
        int y;
        switch (anchor) {
            case 1 -> { // Under Crosshair
                x = (screenWidth - w) / 2;
                y = (screenHeight / 2) + 14;
            }
            case 2 -> { // Top Center
                x = (screenWidth - w) / 2;
                boolean badgeTopCenter = badgeVisible && GrabVillagerConfig.badgePosition == 1;
                y = badgeTopCenter ? 36 : 12;
            }
            case 3 -> { // Left Side
                x = 10;
                y = (screenHeight - h) / 2;
            }
            case 4 -> { // Right Side
                x = screenWidth - w - 10;
                y = (screenHeight - h) / 2;
            }
            case 5 -> { // Bottom Right
                x = screenWidth - w - 14;
                y = screenHeight - h - 14;
            }
            default -> { // Above Hotbar
                if (isVert) {
                    x = (screenWidth / 2) + 98;
                    y = screenHeight - h - 6;
                } else {
                    x = (screenWidth - w) / 2;
                    y = screenHeight - 24 - h;
                }
            }
        }

        x = clamp(x + GrabVillagerConfig.barOffsetX, 4, Math.max(4, screenWidth - w - 4));
        y = clamp(y + GrabVillagerConfig.barOffsetY, 4, Math.max(4, screenHeight - h - 4));

        // Smart percent label placement to avoid clipping or overlapping hearts
        int pctMode;
        if (isVert) {
            pctMode = (anchor == 4 || anchor == 5) ? 2 : 1;
        } else {
            pctMode = switch (anchor) {
                case 0, 2 -> 1; // right side of bar (clear of hearts & top edge!)
                case 1 -> 3;    // below bar under crosshair
                default -> 4;   // above bar
            };
        }

        drawStyledChargeGauge(guiGraphics, font, x, y, w, h, charge, style, GrabVillagerConfig.barColorIndex,
                isVert, GrabVillagerConfig.showChargePercent, pctMode);
    }

    public static void drawStyledChargeGauge(GuiGraphics guiGraphics, Font font,
                                             int x, int y, int w, int h,
                                             float charge, int style, int colorIndex,
                                             boolean isVert, boolean showPercent) {
        drawStyledChargeGauge(guiGraphics, font, x, y, w, h, charge, style, colorIndex, isVert, showPercent, isVert ? 1 : 4);
    }

    public static void drawStyledChargeGauge(GuiGraphics guiGraphics, Font font,
                                             int x, int y, int w, int h,
                                             float charge, int style, int colorIndex,
                                             boolean isVert, boolean showPercent, int pctMode) {
        charge = clamp(charge, 0.0f, 1.0f);
        if (style == 4) {
            int radius = Math.max(10, Math.min(w, h) / 2);
            drawRingGauge(guiGraphics, font, x + w / 2, y + h / 2, radius, 2.0f, charge, colorIndex, showPercent);
            return;
        }

        int[] colors = getThemeColors(colorIndex, charge);
        int topColor = colors[0];
        int bottomColor = colors[1];
        int glowColor = colors[2];
        boolean full = charge >= 0.999f;
        int borderColor = full && ((System.currentTimeMillis() / 160L) % 2L == 0L) ? glowColor : 0xFF0C0E14;

        switch (style) {
            case 1 -> { // Segmented (10 blocks)
                int segs = 10;
                int gap = 2;
                int litCount = (int) Math.ceil(charge * segs - 0.001f);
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
                        } else {
                            guiGraphics.fill(x, sy, x + w, sy + segH, 0xCC1E222D);
                        }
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
                        } else {
                            guiGraphics.fill(sx, y, sx + segW, y + h, 0xCC1E222D);
                        }
                    }
                }
            }
            case 2 -> { // Pill / Capsule
                guiGraphics.fill(x + 1, y - 1, x + w - 1, y + h + 1, borderColor);
                guiGraphics.fill(x - 1, y + 1, x + w + 1, y + h - 1, borderColor);
                guiGraphics.fill(x, y, x + w, y + h, borderColor);
                guiGraphics.fill(x + 1, y, x + w - 1, y + h, 0xE01A1E28);
                guiGraphics.fill(x, y + 1, x + w, y + h - 1, 0xE01A1E28);
                if (charge > 0.0f) {
                    if (isVert) {
                        int fh = Math.max(2, Math.round(h * charge));
                        int fy = y + h - fh;
                        int split = Math.max(1, Math.round(w * 0.55f));
                        guiGraphics.fill(x, fy, x + split, y + h - 1, topColor);
                        guiGraphics.fill(x + split, fy, x + w, y + h - 1, bottomColor);
                        guiGraphics.fill(x + 1, y + h - 1, x + w - 1, y + h, bottomColor);
                    } else {
                        int fw = Math.max(2, Math.round(w * charge));
                        int split = Math.max(1, Math.round(h * 0.55f));
                        guiGraphics.fill(x + 1, y, x + fw, y + split, topColor);
                        guiGraphics.fill(x + 1, y + split, x + fw, y + h, bottomColor);
                        guiGraphics.fill(x, y + 1, x + 1, y + h - 1, topColor);
                    }
                }
            }
            case 3 -> { // Minimal slim bar
                guiGraphics.fill(x, y + 1, x + w + 1, y + h + 1, 0x60000000);
                guiGraphics.fill(x, y, x + w, y + h, 0x99161922);
                if (charge > 0.0f) {
                    if (isVert) guiGraphics.fill(x, y + h - Math.round(h * charge), x + w, y + h, topColor);
                    else guiGraphics.fill(x, y, x + Math.round(w * charge), y + h, topColor);
                }
            }
            default -> { // Classic beveled bar with tick marks
                guiGraphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, borderColor);
                guiGraphics.fill(x, y, x + w, y + h, 0xE01A1E28);
                if (charge > 0.0f) {
                    if (isVert) {
                        int fh = Math.round(h * charge);
                        int split = Math.max(1, Math.round(w * 0.55f));
                        guiGraphics.fill(x, y + h - fh, x + split, y + h, topColor);
                        guiGraphics.fill(x + split, y + h - fh, x + w, y + h, bottomColor);
                    } else {
                        int fw = Math.round(w * charge);
                        int split = Math.max(1, Math.round(h * 0.55f));
                        guiGraphics.fill(x, y, x + fw, y + split, topColor);
                        guiGraphics.fill(x, y + split, x + fw, y + h, bottomColor);
                    }
                }
                for (int q = 1; q <= 3; q++) {
                    if (isVert) {
                        int ty = y + (h * q) / 4;
                        guiGraphics.fill(x, ty, x + w, ty + 1, 0x45000000);
                    } else {
                        int tx = x + (w * q) / 4;
                        guiGraphics.fill(tx, y, tx + 1, y + h, 0x45000000);
                    }
                }
            }
        }

        if (showPercent && font != null) {
            String pct = full ? "MAX!" : (Math.round(charge * 100.0f) + "%");
            int textColor = full ? glowColor : 0xFFFFFFFF;
            switch (pctMode) {
                case 1 -> guiGraphics.drawString(font, pct, x + w + 5, y + (h - 8) / 2, textColor);
                case 2 -> guiGraphics.drawString(font, pct, x - font.width(pct) - 5, y + (h - 8) / 2, textColor);
                case 3 -> guiGraphics.drawCenteredString(font, pct, x + (w / 2), y + h + 4, textColor);
                default -> guiGraphics.drawCenteredString(font, pct, x + (w / 2), y - 10, textColor);
            }
        }
    }

    private static void drawRingGauge(GuiGraphics guiGraphics, Font font,
                                      int cx, int cy, int radius, float dotRadius,
                                      float charge, int colorIndex, boolean showPercent) {
        charge = clamp(charge, 0.0f, 1.0f);
        int[] colors = getThemeColors(colorIndex, charge);
        int litColor = colors[0];
        int glowColor = colors[2];
        boolean full = charge >= 0.999f;
        int segments = 12;
        int litCount = (int) Math.ceil(charge * segments - 0.001f);

        for (int i = 0; i < segments; i++) {
            double angle = (-Math.PI / 2.0) + (2.0 * Math.PI * i / segments);
            int px = cx + (int) Math.round(Math.cos(angle) * radius);
            int py = cy + (int) Math.round(Math.sin(angle) * radius);
            boolean lit = i < litCount;
            int fill = lit ? (full ? glowColor : litColor) : 0xAA252A38;
            int border = lit && full ? darken(glowColor, 0.45f) : 0xCC0A0C12;
            drawCircleDot(guiGraphics, px, py, dotRadius, fill, border, lit);
        }

        if (showPercent && font != null) {
            String pct = full ? "MAX" : (Math.round(charge * 100.0f) + "%");
            guiGraphics.drawCenteredString(font, pct, cx, cy - 4, full ? glowColor : 0xFFFFFFFF);
        }
    }

    // Crisp scanline rasterized round dot with dark circular border and subtle specular glint
    private static void drawCircleDot(GuiGraphics g, int cx, int cy, float r,
                                      int fillColor, int borderColor, boolean gloss) {
        float outerR = r + 0.85f;
        int oyMax = (int) Math.ceil(outerR);
        for (int dy = -oyMax; dy <= oyMax; dy++) {
            float d2 = outerR * outerR - dy * dy;
            if (d2 >= 0.0f) {
                int hw = (int) Math.floor(Math.sqrt(d2));
                g.fill(cx - hw, cy + dy, cx + hw + 1, cy + dy + 1, borderColor);
            }
        }
        int yMax = (int) Math.ceil(r);
        for (int dy = -yMax; dy <= yMax; dy++) {
            float d2 = r * r - dy * dy;
            if (d2 >= 0.0f) {
                int hw = (int) Math.floor(Math.sqrt(d2));
                g.fill(cx - hw, cy + dy, cx + hw + 1, cy + dy + 1, fillColor);
            }
        }
        if (gloss && r >= 1.9f) {
            g.fill(cx - 1, cy - 1, cx, cy, 0x88FFFFFF);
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

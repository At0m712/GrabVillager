package atom.grabvillager.client.gui;

import atom.grabvillager.client.ClientChargeHandler;
import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.core.GrabManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;

public class GrabVillagerOverlay {

    public static void render(GuiGraphicsExtractor guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;

        if (player == null || mc.gui.hud.isHidden()) {
            return;
        }

        Entity carried = GrabManager.getCarriedEntity(player);
        if (carried == null) {
            return;
        }

        int screenWidth = guiGraphics.guiWidth();
        int screenHeight = guiGraphics.guiHeight();
        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }

        int ticksHeld = ClientChargeHandler.getTicksHeld();
        boolean gaugeVisible = GrabVillagerConfig.showChargeBar
                && GrabVillagerConfig.enableThrowing
                && ticksHeld > 0;

        // 1. Carried Villager HUD Badge with Profession/Type + Health & Mini HP Bar
        if (GrabVillagerConfig.showHudBadge) {
            renderCarriedBadge(guiGraphics, mc.font, carried, screenWidth, screenHeight, gaugeVisible);
        }

        // 2. Styled Throw Charge Gauge
        if (gaugeVisible) {
            float charge = ClientChargeHandler.getChargeProgress();
            renderChargeGauge(guiGraphics, mc.font, screenWidth, screenHeight, charge);
        }
    }

    private static void renderCarriedBadge(GuiGraphicsExtractor guiGraphics, Font font, Entity passenger,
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
                Holder<VillagerProfession> profHolder = data.profession();
                Component base = Component.translatable("text.grabvillager.hud.zombie_villager");
                if (!profHolder.is(VillagerProfession.NONE) && !profHolder.is(VillagerProfession.NITWIT)) {
                    label = base.copy()
                            .append(Component.literal(" • ").withColor(0x888888))
                            .append(profHolder.value().name().copy().withColor(0xA5D6A7));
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
                Holder<VillagerProfession> profHolder = data.profession();
                if (profHolder.is(VillagerProfession.NONE)) {
                    label = Component.translatable("text.grabvillager.hud.unemployed");
                    accentColor = 0xFFBBBBBB;
                } else if (profHolder.is(VillagerProfession.NITWIT)) {
                    label = profHolder.value().name();
                    accentColor = 0xFF55CC55;
                } else {
                    int level = Math.max(1, Math.min(5, data.level()));
                    int tierColor = getVillagerTierColor(level);
                    Component profName = profHolder.value().name();
                    Component levelName = Component.translatable("merchant.level." + level);
                    label = profName.copy()
                            .append(Component.literal(" • ").withColor(0x888888))
                            .append(levelName.copy().withColor(tierColor));
                    accentColor = tierColor;
                }
            }
        } else if (passenger instanceof WanderingTrader) {
            label = passenger.getType().getDescription();
            accentColor = 0xFF4FC3F7;
        } else if (isBaby) {
            label = Component.translatable("text.grabvillager.hud.baby_prefix")
                    .append(" ")
                    .append(passenger.getType().getDescription());
            accentColor = 0xFFFFD966;
        } else {
            label = passenger.getDisplayName();
            accentColor = 0xFFD7CCC8;
        }

        // Health mode: 0 = Always (default), 1 = Injured only, 2 = Off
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
                hpRatio = Math.clamp(health / maxHealth, 0.0f, 1.0f);
                int hp = (int) Math.ceil(health);
                int maxHp = (int) Math.ceil(maxHealth);
                hpText = hp + "/" + maxHp;
                hpColor = hpRatio <= 0.35f ? 0xFFFF5555 : (hpRatio <= 0.7f ? 0xFFFFB732 : 0xFF66EE77);
            }
        }

        int cardW = measureBadgeWidth(font, label, hpText);
        int cardH = showHealth ? 18 : 14;

        int x;
        int y;
        switch (GrabVillagerConfig.badgePosition) {
            case 1 -> { // Top Center
                x = (screenWidth - cardW) / 2;
                y = 10;
            }
            case 2 -> { // Top Left
                x = 10;
                y = 10;
            }
            case 3 -> { // Top Right
                x = screenWidth - cardW - 10;
                y = 10;
            }
            default -> { // Above Hotbar (shift up cleanly if horizontal bar is visible at bottom)
                x = (screenWidth - cardW) / 2;
                boolean shiftUp = gaugeVisible && GrabVillagerConfig.barAnchor == 0 && !GrabVillagerConfig.barVertical;
                y = screenHeight - (shiftUp ? 80 : 66);
            }
        }

        x = Math.clamp(x + GrabVillagerConfig.badgeOffsetX, 2, Math.max(2, screenWidth - cardW - 2));
        y = Math.clamp(y + GrabVillagerConfig.badgeOffsetY, 2, Math.max(2, screenHeight - cardH - 2));

        drawBadgeCard(guiGraphics, font, label, accentColor, hpText, hpColor, hpRatio, x, y);
    }

    public static int measureBadgeWidth(Font font, Component label, String hpText) {
        int labelWidth = font.width(label);
        int healthWidth = hpText != null ? (8 + 8 + 2 + font.width(hpText)) : 0;
        return 10 + labelWidth + healthWidth + 6;
    }

    public static void drawBadgeCard(GuiGraphicsExtractor guiGraphics, Font font, Component label,
                                     int accentColor, String hpText, int hpColor, float hpRatio, int pillX, int pillY) {
        boolean hasHealth = hpText != null;
        int pillW = measureBadgeWidth(font, label, hpText);
        int pillH = hasHealth ? 18 : 14;

        // Soft drop shadow
        guiGraphics.fill(pillX + 1, pillY + 1, pillX + pillW + 1, pillY + pillH + 1, 0x60000000);

        // Frosted dark card + subtle border
        guiGraphics.fill(pillX, pillY, pillX + pillW, pillY + pillH, 0xD812151E);
        guiGraphics.fill(pillX, pillY, pillX + pillW, pillY + 1, 0x55FFFFFF);
        guiGraphics.fill(pillX, pillY + pillH - 1, pillX + pillW, pillY + pillH, 0x40FFFFFF);
        guiGraphics.fill(pillX, pillY + 1, pillX + 1, pillY + pillH - 1, 0x44FFFFFF);
        guiGraphics.fill(pillX + pillW - 1, pillY + 1, pillX + pillW, pillY + pillH - 1, 0x44FFFFFF);

        // Left tier/species accent bar
        guiGraphics.fill(pillX + 3, pillY + 3, pillX + 5, pillY + (hasHealth ? pillH - 5 : pillH - 3), accentColor);

        // Entity label
        int textX = pillX + 9;
        int textY = pillY + 3;
        guiGraphics.text(font, label, textX, textY, 0xFFFFFFFF);

        // Health heart + numeric HP + bottom mini HP bar
        if (hasHealth) {
            int labelWidth = font.width(label);
            int heartX = textX + labelWidth + 7;
            int heartColor = hpRatio <= 0.35f ? 0xFFFF4D4D : (hpRatio <= 0.7f ? 0xFFFFAA00 : 0xFFFF5C77);
            drawMiniHeart(guiGraphics, heartX, pillY + 4, heartColor);
            guiGraphics.text(font, hpText, heartX + 10, textY, hpColor);

            int barX = pillX + 3;
            int barY = pillY + pillH - 4;
            int barW = pillW - 6;
            guiGraphics.fill(barX, barY, barX + barW, barY + 2, 0xFF282D3A);
            int fillW = Math.round(barW * Math.clamp(hpRatio, 0.0f, 1.0f));
            if (fillW > 0) {
                guiGraphics.fill(barX, barY, barX + fillW, barY + 2, hpColor);
            }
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

    private static void drawMiniHeart(GuiGraphicsExtractor guiGraphics, int x, int y, int color) {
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

    private static void renderChargeGauge(GuiGraphicsExtractor guiGraphics, Font font,
                                          int screenWidth, int screenHeight, float charge) {
        int style = GrabVillagerConfig.barStyle;
        boolean isVert = GrabVillagerConfig.barVertical && style != 4;
        float scale = GrabVillagerConfig.barSize;

        if (style == 4) { // Crosshair Ring
            int radius = Math.max(9, Math.round(13 * scale));
            int cx;
            int cy;
            switch (GrabVillagerConfig.barAnchor) {
                case 1 -> { cx = screenWidth / 2; cy = screenHeight / 2; }
                case 2 -> { cx = screenWidth / 2; cy = 22 + radius; }
                case 3 -> { cx = 18 + radius; cy = screenHeight / 2; }
                case 4 -> { cx = screenWidth - 18 - radius; cy = screenHeight / 2; }
                case 5 -> { cx = screenWidth - 24 - radius; cy = screenHeight - 24 - radius; }
                default -> { cx = screenWidth / 2; cy = screenHeight - 54 - Math.round(radius * 0.5f); }
            }
            cx = Math.clamp(cx + GrabVillagerConfig.barOffsetX, radius + 4, Math.max(radius + 4, screenWidth - radius - 4));
            cy = Math.clamp(cy + GrabVillagerConfig.barOffsetY, radius + 4, Math.max(radius + 4, screenHeight - radius - 4));

            drawRingGauge(guiGraphics, font, cx, cy, radius, charge, GrabVillagerConfig.barColorIndex, GrabVillagerConfig.showChargePercent);
            return;
        }

        int baseW = isVert ? (style == 3 ? 3 : 6) : 148;
        int baseH = isVert ? 120 : (style == 3 ? 3 : 6);
        int w = Math.max(isVert ? 3 : 36, Math.round(baseW * scale));
        int h = Math.max(isVert ? 36 : 3, Math.round(baseH * scale));

        int x;
        int y;
        switch (GrabVillagerConfig.barAnchor) {
            case 1 -> { // Under Crosshair
                x = (screenWidth - w) / 2;
                y = (screenHeight / 2) + 14;
            }
            case 2 -> { // Top Center
                x = (screenWidth - w) / 2;
                y = 32;
            }
            case 3 -> { // Left Side
                x = 12;
                y = (screenHeight - h) / 2;
            }
            case 4 -> { // Right Side
                x = screenWidth - w - 12;
                y = (screenHeight - h) / 2;
            }
            case 5 -> { // Bottom Right
                x = screenWidth - w - 14;
                y = screenHeight - h - 18;
            }
            default -> { // Above Hotbar
                x = (screenWidth - w) / 2;
                y = screenHeight - 58;
                if (isVert) {
                    x = (screenWidth / 2) + 104;
                    y = screenHeight - h - 16;
                }
            }
        }

        x = Math.clamp(x + GrabVillagerConfig.barOffsetX, 4, Math.max(4, screenWidth - w - 4));
        y = Math.clamp(y + GrabVillagerConfig.barOffsetY, 4, Math.max(4, screenHeight - h - 4));

        drawStyledChargeGauge(guiGraphics, font, x, y, w, h, charge, style, GrabVillagerConfig.barColorIndex, isVert, GrabVillagerConfig.showChargePercent);
    }

    public static void drawStyledChargeGauge(GuiGraphicsExtractor guiGraphics, Font font,
                                             int x, int y, int w, int h,
                                             float charge, int style, int colorIndex,
                                             boolean isVert, boolean showPercent) {
        charge = Math.clamp(charge, 0.0f, 1.0f);
        if (style == 4) {
            int radius = Math.max(9, Math.min(w, h) / 2);
            drawRingGauge(guiGraphics, font, x + w / 2, y + h / 2, radius, charge, colorIndex, showPercent);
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
            case 2 -> { // Pill / Capsule (chamfered rounded corners)
                // Outer frame
                guiGraphics.fill(x + 1, y - 1, x + w - 1, y + h + 1, borderColor);
                guiGraphics.fill(x - 1, y + 1, x + w + 1, y + h - 1, borderColor);
                guiGraphics.fill(x, y, x + w, y + h, borderColor);
                // Track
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
                    if (isVert) {
                        int fh = Math.round(h * charge);
                        guiGraphics.fill(x, y + h - fh, x + w, y + h, topColor);
                    } else {
                        int fw = Math.round(w * charge);
                        guiGraphics.fill(x, y, x + fw, y + h, topColor);
                    }
                }
            }
            default -> { // Classic beveled bar with subtle tick marks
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
                // Subtle 25 / 50 / 75% notch ticks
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
            int tx;
            int ty;
            if (isVert) {
                tx = x + w + 5;
                ty = y + (h / 2) - 4;
                guiGraphics.text(font, pct, tx, ty, textColor);
            } else {
                tx = x + (w / 2);
                ty = y - 10;
                guiGraphics.centeredText(font, pct, tx, ty, textColor);
            }
        }
    }

    private static void drawRingGauge(GuiGraphicsExtractor guiGraphics, Font font,
                                      int cx, int cy, int radius, float charge,
                                      int colorIndex, boolean showPercent) {
        charge = Math.clamp(charge, 0.0f, 1.0f);
        int[] colors = getThemeColors(colorIndex, charge);
        int litColor = colors[0];
        int glowColor = colors[2];
        boolean full = charge >= 0.999f;
        int segments = 16;
        int litCount = (int) Math.ceil(charge * segments - 0.001f);
        int dot = radius >= 18 ? 3 : 2;

        for (int i = 0; i < segments; i++) {
            double angle = (-Math.PI / 2.0) + (2.0 * Math.PI * i / segments);
            int px = cx + (int) Math.round(Math.cos(angle) * radius) - (dot / 2);
            int py = cy + (int) Math.round(Math.sin(angle) * radius) - (dot / 2);

            guiGraphics.fill(px - 1, py - 1, px + dot + 1, py + dot + 1, 0xB00C0E14);
            if (i < litCount) {
                guiGraphics.fill(px, py, px + dot, py + dot, full ? glowColor : litColor);
            } else {
                guiGraphics.fill(px, py, px + dot, py + dot, 0xAA252A38);
            }
        }

        if (showPercent && font != null) {
            String pct = full ? "MAX" : (Math.round(charge * 100.0f) + "%");
            guiGraphics.centeredText(font, pct, cx, cy + radius + 5, full ? glowColor : 0xFFFFFFFF);
        }
    }

    public static int[] getThemeColors(int colorIndex, float charge) {
        boolean full = charge >= 0.999f;
        return switch (Math.floorMod(colorIndex, 8)) {
            case 1 -> new int[]{ // Ocean
                    full ? 0xFF33F5FF : 0xFF2FA8FF,
                    full ? 0xFF009FB8 : 0xFF155E99,
                    0xFF66FFFF
            };
            case 2 -> new int[]{ // Lava
                    full ? 0xFFFF5E3A : 0xFFFFA033,
                    full ? 0xFFB81D13 : 0xFFB84E10,
                    0xFFFFC145
            };
            case 3 -> new int[]{ // Ender
                    full ? 0xFFE866FF : 0xFFA742FF,
                    full ? 0xFF8A1CA8 : 0xFF561B96,
                    0xFFFF99FF
            };
            case 4 -> new int[]{ // Emerald
                    full ? 0xFF5CFFB0 : 0xFF2FD882,
                    full ? 0xFF16A065 : 0xFF137A48,
                    0xFF99FFD0
            };
            case 5 -> new int[]{ // Sunset
                    full ? 0xFFFFD166 : 0xFFFF7B54,
                    full ? 0xFFD97228 : 0xFFA83E4B,
                    0xFFFFE599
            };
            case 6 -> new int[]{ // Frost
                    full ? 0xFFFFFFFF : 0xFF9CE6FF,
                    full ? 0xFF8ED6F5 : 0xFF478CB8,
                    0xFFE6FAFF
            };
            case 7 -> { // Rainbow (animated)
                float hue = ((System.currentTimeMillis() % 2200L) / 2200.0f);
                int c1 = hsvToArgb(hue, 0.85f, 1.0f);
                int c2 = hsvToArgb(hue, 0.90f, 0.72f);
                int c3 = hsvToArgb((hue + 0.08f) % 1.0f, 0.55f, 1.0f);
                yield new int[]{c1, c2, c3};
            }
            default -> new int[]{ // Vanilla
                    full ? 0xFF80FF20 : 0xFFE8D82A,
                    full ? 0xFF3E8C0E : 0xFFAA8412,
                    0xFFB6FF5E
            };
        };
    }

    private static int hsvToArgb(float h, float s, float v) {
        int i = (int) Math.floor(h * 6.0f);
        float f = h * 6.0f - i;
        float p = v * (1.0f - s);
        float q = v * (1.0f - f * s);
        float t = v * (1.0f - (1.0f - f) * s);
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

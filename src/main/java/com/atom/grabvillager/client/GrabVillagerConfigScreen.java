package com.atom.grabvillager.client;

import com.atom.grabvillager.config.GrabVillagerConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class GrabVillagerConfigScreen extends Screen {

    private static final int TAB_GAMEPLAY = 0;
    private static final int TAB_HUD = 1;
    private static final int TAB_AUDIO = 2;

    private final Screen parent;
    private final GrabVillagerConfig.Snapshot initialSnapshot;
    private int activeTab = TAB_GAMEPLAY;
    private int scrollOffset = 0;
    private int maxScroll = 0;

    private int panelX;
    private int panelW;
    private int viewTop;
    private int viewBottom;
    private int footerY;

    private final List<ScrollEntry> scrollEntries = new ArrayList<>();
    private final List<SectionHeader> sectionHeaders = new ArrayList<>();
    private Button saveButton;

    public GrabVillagerConfigScreen() {
        this(null);
    }

    public GrabVillagerConfigScreen(Screen parent) {
        super(Component.translatable("text.grabvillager.config.title"));
        this.parent = parent;
        this.initialSnapshot = GrabVillagerConfig.Snapshot.capture();
    }

    @Override
    protected void init() {
        this.clearWidgets();
        scrollEntries.clear();
        sectionHeaders.clear();

        panelW = Math.min(372, this.width - 16);
        panelX = (this.width - panelW) / 2;
        footerY = this.height - 26;
        viewTop = 54;
        viewBottom = activeTab == TAB_HUD ? (this.height - 102) : (this.height - 34);

        // Top Tab Strip
        int tabGap = 4;
        int tabW = (panelW - 16 - tabGap * 2) / 3;
        int tabX = panelX + 8;
        addTabButton(tabX, 27, tabW, TAB_GAMEPLAY, "text.grabvillager.config.tab.gameplay");
        addTabButton(tabX + tabW + tabGap, 27, tabW, TAB_HUD, "text.grabvillager.config.tab.hud");
        addTabButton(tabX + (tabW + tabGap) * 2, 27, tabW, TAB_AUDIO, "text.grabvillager.config.tab.audio");

        int innerX = panelX + 10;
        int innerW = panelW - 26; // reserve 6px scrollbar clearance on right
        int contentBottom;

        contentBottom = switch (activeTab) {
            case TAB_HUD -> buildHudTab(innerX, innerW);
            case TAB_AUDIO -> buildAudioTab(innerX, innerW);
            default -> buildGameplayTab(innerX, innerW);
        };

        int viewH = Math.max(40, viewBottom - viewTop);
        int contentH = contentBottom - viewTop;
        maxScroll = Math.max(0, contentH - viewH);
        scrollOffset = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(scrollOffset, 0, maxScroll);
        applyScrollLayout();

        // 4-button Footer
        int fGap = 4;
        int fX = panelX + 8;
        int fW = panelW - 16;
        int wResetTab = (fW - fGap * 3) / 4;
        int wResetAll = wResetTab;
        int wCancel = wResetTab;
        int wSave = fW - (wResetTab + wResetAll + wCancel + fGap * 3);

        Button btnResetTab = Button.builder(Component.translatable("text.grabvillager.config.resetTab"), b -> {
            switch (activeTab) {
                case TAB_HUD -> GrabVillagerConfig.resetHudDefaults();
                case TAB_AUDIO -> GrabVillagerConfig.resetAudioDefaults();
                default -> GrabVillagerConfig.resetGameplayDefaults();
            }
            this.init();
        }).bounds(fX, footerY, wResetTab, 20).build();
        btnResetTab.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.resetTab.tooltip")));
        this.addRenderableWidget(btnResetTab);

        Button btnResetAll = Button.builder(Component.translatable("text.grabvillager.config.reset"), b -> {
            GrabVillagerConfig.resetDefaults();
            this.init();
        }).bounds(fX + wResetTab + fGap, footerY, wResetAll, 20).build();
        btnResetAll.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.reset.tooltip")));
        this.addRenderableWidget(btnResetAll);

        Button btnCancel = Button.builder(Component.translatable("text.grabvillager.config.cancel"), b -> {
            initialSnapshot.restore();
            this.onClose();
        }).bounds(fX + wResetTab + wResetAll + fGap * 2, footerY, wCancel, 20).build();
        btnCancel.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.cancel.tooltip")));
        this.addRenderableWidget(btnCancel);

        saveButton = Button.builder(formatSaveLabel(), b -> {
            GrabVillagerConfig.save();
            this.onClose();
        }).bounds(fX + wResetTab + wResetAll + wCancel + fGap * 3, footerY, wSave, 20).build();
        saveButton.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.save.tooltip")));
        this.addRenderableWidget(saveButton);
    }

    private void addTabButton(int x, int y, int width, int tabIndex, String key) {
        Button btn = Button.builder(Component.translatable(key), b -> {
            activeTab = tabIndex;
            scrollOffset = 0;
            this.init();
        }).bounds(x, y, width, 20).build();
        btn.active = (activeTab != tabIndex);
        this.addRenderableWidget(btn);
    }

    private int buildGameplayTab(int x, int w) {
        boolean locked = GrabVillagerConfig.isServerLocked();
        int colGap = 6;
        int colW = (w - colGap) / 2;
        int rightX = x + colW + colGap;
        int y = viewTop + 4;

        y = addSection(y, "text.grabvillager.config.section.throwing");
        y = addSliderWithSteps(x, y, w, "throwMultiplier", GrabVillagerConfig.throwMultiplier, 0.1, 3.0, SliderFormat.MULTIPLIER,
                val -> GrabVillagerConfig.throwMultiplier = val.floatValue(), 0.1, locked);
        y = addSliderWithSteps(x, y, w, "chargeTimeTicks", GrabVillagerConfig.chargeTimeTicks, 10, 60, SliderFormat.SECONDS,
                val -> GrabVillagerConfig.chargeTimeTicks = (int) Math.round(val), 5, locked);
        addToggle(x, y, colW, "enableThrowing", () -> GrabVillagerConfig.enableThrowing, v -> GrabVillagerConfig.enableThrowing = v, locked);
        addToggle(rightX, y, colW, "allowSoftBounce", () -> GrabVillagerConfig.allowSoftBounce, v -> GrabVillagerConfig.allowSoftBounce = v, locked);
        y += 24;
        addToggle(x, y, colW, "allowCatchMechanic", () -> GrabVillagerConfig.allowCatchMechanic, v -> GrabVillagerConfig.allowCatchMechanic = v, locked);
        addToggle(rightX, y, colW, "babyThrowCelebration", () -> GrabVillagerConfig.babyThrowCelebration, v -> GrabVillagerConfig.babyThrowCelebration = v, locked);
        y += 26;

        y = addSection(y, "text.grabvillager.config.section.carrying");
        addToggle(x, y, colW, "requireSneakToGrab", () -> GrabVillagerConfig.requireSneakToGrab, v -> GrabVillagerConfig.requireSneakToGrab = v, locked);
        addToggle(rightX, y, colW, "allowTools", () -> GrabVillagerConfig.allowTools, v -> GrabVillagerConfig.allowTools = v, locked);
        y += 24;
        addToggle(x, y, colW, "allowVehiclePlacement", () -> GrabVillagerConfig.allowVehiclePlacement, v -> GrabVillagerConfig.allowVehiclePlacement = v, locked);
        y += 26;

        y = addSection(y, "text.grabvillager.config.section.protection");
        addToggle(x, y, colW, "protectCarriedFromAggro", () -> GrabVillagerConfig.protectCarriedFromAggro, v -> GrabVillagerConfig.protectCarriedFromAggro = v, locked);
        addToggle(rightX, y, colW, "protectZombieSunburn", () -> GrabVillagerConfig.protectZombieSunburn, v -> GrabVillagerConfig.protectZombieSunburn = v, locked);
        y += 24;
        addToggle(x, y, w, "dismountOnDisconnect", () -> GrabVillagerConfig.dismountOnDisconnect, v -> GrabVillagerConfig.dismountOnDisconnect = v, locked);
        y += 26;
        return y;
    }

    private int buildHudTab(int x, int w) {
        int colGap = 6;
        int colW = (w - colGap) / 2;
        int rightX = x + colW + colGap;
        int y = viewTop + 4;

        y = addSection(y, "text.grabvillager.config.section.gauge");
        addToggle(x, y, colW, "showChargeBar", () -> GrabVillagerConfig.showChargeBar, v -> GrabVillagerConfig.showChargeBar = v, false);
        addToggle(rightX, y, colW, "showChargePercent", () -> GrabVillagerConfig.showChargePercent, v -> GrabVillagerConfig.showChargePercent = v, false);
        y += 23;
        addToggle(x, y, colW, "showTrajectoryPreview", () -> GrabVillagerConfig.showTrajectoryPreview, v -> GrabVillagerConfig.showTrajectoryPreview = v, false);
        addToggle(rightX, y, colW, "barVertical", () -> GrabVillagerConfig.barVertical, v -> GrabVillagerConfig.barVertical = v, false);
        y += 23;
        addCycle(x, y, colW, "barStyle", STYLE_KEYS, () -> GrabVillagerConfig.barStyle, v -> GrabVillagerConfig.barStyle = v);
        addCycle(rightX, y, colW, "barColorIndex", COLOR_KEYS, () -> GrabVillagerConfig.barColorIndex, v -> GrabVillagerConfig.barColorIndex = v);
        y += 23;
        addCycle(x, y, colW, "barAnchor", ANCHOR_KEYS, () -> GrabVillagerConfig.barAnchor, v -> GrabVillagerConfig.barAnchor = v);
        addAction(rightX, y, colW, "centerBar", () -> {
            GrabVillagerConfig.barOffsetX = 0;
            GrabVillagerConfig.barOffsetY = 0;
            this.init();
        });
        y += 23;
        y = addSliderWithSteps(x, y, w, "barSize", GrabVillagerConfig.barSize, 0.5, 2.0, SliderFormat.MULTIPLIER,
                val -> GrabVillagerConfig.barSize = val.floatValue(), 0.1, false);
        addSlider(x, y, colW, "barOffsetX", GrabVillagerConfig.barOffsetX, -500, 500, SliderFormat.INTEGER,
                val -> GrabVillagerConfig.barOffsetX = (int) Math.round(val));
        addSlider(rightX, y, colW, "barOffsetY", GrabVillagerConfig.barOffsetY, -500, 500, SliderFormat.INTEGER,
                val -> GrabVillagerConfig.barOffsetY = (int) Math.round(val));
        y += 26;

        y = addSection(y, "text.grabvillager.config.section.badge");
        addToggle(x, y, colW, "showHudBadge", () -> GrabVillagerConfig.showHudBadge, v -> GrabVillagerConfig.showHudBadge = v, false);
        addCycle(rightX, y, colW, "badgeHealthMode", HEALTH_MODE_KEYS, () -> GrabVillagerConfig.badgeHealthMode, v -> GrabVillagerConfig.badgeHealthMode = v);
        y += 23;
        addCycle(x, y, colW, "badgePosition", BADGE_POS_KEYS, () -> GrabVillagerConfig.badgePosition, v -> GrabVillagerConfig.badgePosition = v);
        addAction(rightX, y, colW, "resetBadge", () -> {
            GrabVillagerConfig.badgePosition = 0;
            GrabVillagerConfig.badgeOffsetX = 0;
            GrabVillagerConfig.badgeOffsetY = 0;
            this.init();
        });
        y += 23;
        addSlider(x, y, colW, "badgeOffsetX", GrabVillagerConfig.badgeOffsetX, -400, 400, SliderFormat.INTEGER,
                val -> GrabVillagerConfig.badgeOffsetX = (int) Math.round(val));
        addSlider(rightX, y, colW, "badgeOffsetY", GrabVillagerConfig.badgeOffsetY, -400, 400, SliderFormat.INTEGER,
                val -> GrabVillagerConfig.badgeOffsetY = (int) Math.round(val));
        y += 26;
        return y;
    }

    private int buildAudioTab(int x, int w) {
        int colGap = 6;
        int colW = (w - colGap) / 2;
        int rightX = x + colW + colGap;
        int y = viewTop + 4;

        y = addSection(y, "text.grabvillager.config.section.audio");
        addToggle(x, y, w, "enableSounds", () -> GrabVillagerConfig.enableSounds, v -> GrabVillagerConfig.enableSounds = v, false);
        y += 24;
        y = addSliderWithSteps(x, y, w, "soundVolume", GrabVillagerConfig.soundVolume, 0.0, 1.0, SliderFormat.PERCENT,
                val -> GrabVillagerConfig.soundVolume = val.floatValue(), 0.1, false);
        y += 2;

        y = addSection(y, "text.grabvillager.config.section.sfx");
        addToggle(x, y, colW, "enableChargeDing", () -> GrabVillagerConfig.enableChargeDing, v -> GrabVillagerConfig.enableChargeDing = v, false);
        addToggle(rightX, y, colW, "enableThrowWhoosh", () -> GrabVillagerConfig.enableThrowWhoosh, v -> GrabVillagerConfig.enableThrowWhoosh = v, false);
        y += 24;
        addToggle(x, y, colW, "enableMobVoices", () -> GrabVillagerConfig.enableMobVoices, v -> GrabVillagerConfig.enableMobVoices = v, false);
        addAction(rightX, y, colW, "testSound", this::playTestSound);
        y += 28;
        return y;
    }

    private int addSection(int y, String translationKey) {
        sectionHeaders.add(new SectionHeader(Component.translatable(translationKey), y));
        return y + 14;
    }

    private void addScrollWidget(AbstractWidget widget, int baseY) {
        scrollEntries.add(new ScrollEntry(widget, baseY));
        this.addRenderableWidget(widget);
    }

    private void applyScrollLayout() {
        for (ScrollEntry entry : scrollEntries) {
            int y = entry.baseY() - scrollOffset;
            entry.widget().setY(y);
            boolean visible = y >= viewTop && (y + entry.widget().getHeight()) <= viewBottom;
            entry.widget().visible = visible;
        }
    }

    private void addToggle(int x, int y, int width, String key, BooleanSupplier getter, Consumer<Boolean> setter, boolean locked) {
        String fullKey = "text.grabvillager.config." + key;
        Button btn = Button.builder(formatToggleLabel(fullKey, getter.getAsBoolean(), locked), b -> {
            setter.accept(!getter.getAsBoolean());
            b.setMessage(formatToggleLabel(fullKey, getter.getAsBoolean(), locked));
            updateSaveLabel();
        }).bounds(x, y, width, 20).build();
        btn.active = !locked;
        btn.setTooltip(Tooltip.create(Component.translatable(locked ? "text.grabvillager.config.serverLocked.tooltip" : fullKey + ".tooltip")));
        addScrollWidget(btn, y);
    }

    private void addCycle(int x, int y, int width, String key, String[] optionKeys, IntSupplier getter, IntConsumer setter) {
        String fullKey = "text.grabvillager.config." + key;
        Button btn = Button.builder(formatCycleLabel(fullKey, optionKeys, getter.getAsInt()), b -> {
            setter.accept((getter.getAsInt() + 1) % optionKeys.length);
            b.setMessage(formatCycleLabel(fullKey, optionKeys, getter.getAsInt()));
            updateSaveLabel();
        }).bounds(x, y, width, 20).build();
        btn.setTooltip(Tooltip.create(Component.translatable(fullKey + ".tooltip")));
        addScrollWidget(btn, y);
    }

    private void addAction(int x, int y, int width, String key, Runnable action) {
        String fullKey = "text.grabvillager.config." + key;
        Button btn = Button.builder(Component.translatable(fullKey), b -> action.run()).bounds(x, y, width, 20).build();
        btn.setTooltip(Tooltip.create(Component.translatable(fullKey + ".tooltip")));
        addScrollWidget(btn, y);
    }

    private void addSlider(int x, int y, int width, String key, double current, double min, double max,
                           SliderFormat format, Consumer<Double> onApply) {
        String fullKey = "text.grabvillager.config." + key;
        ConfigSlider slider = new ConfigSlider(x, y, width, 20, fullKey, current, min, max, format, val -> {
            onApply.accept(val);
            updateSaveLabel();
        });
        slider.setTooltip(Tooltip.create(Component.translatable(fullKey + ".tooltip")));
        addScrollWidget(slider, y);
    }

    private int addSliderWithSteps(int x, int y, int width, String key, double current, double min, double max,
                                   SliderFormat format, Consumer<Double> onApply, double step, boolean locked) {
        String fullKey = "text.grabvillager.config." + key;
        ConfigSlider slider = new ConfigSlider(x + 22, y, width - 44, 20, fullKey, current, min, max, format, val -> {
            onApply.accept(val);
            updateSaveLabel();
        });
        Button btnMinus = Button.builder(Component.literal("-"), b -> slider.stepBy(-step)).bounds(x, y, 20, 20).build();
        Button btnPlus = Button.builder(Component.literal("+"), b -> slider.stepBy(step)).bounds(x + width - 20, y, 20, 20).build();

        Component tip = Component.translatable(locked ? "text.grabvillager.config.serverLocked.tooltip" : fullKey + ".tooltip");
        slider.setTooltip(Tooltip.create(tip));
        btnMinus.setTooltip(Tooltip.create(tip));
        btnPlus.setTooltip(Tooltip.create(tip));
        slider.active = !locked;
        btnMinus.active = !locked;
        btnPlus.active = !locked;

        addScrollWidget(btnMinus, y);
        addScrollWidget(slider, y);
        addScrollWidget(btnPlus, y);
        return y + 24;
    }

    private void playTestSound() {
        if (this.minecraft == null || this.minecraft.level == null || this.minecraft.player == null) return;
        if (!GrabVillagerConfig.enableSounds || GrabVillagerConfig.soundVolume <= 0.001f) return;
        float vol = GrabVillagerConfig.soundVolume;
        if (GrabVillagerConfig.enableChargeDing) {
            this.minecraft.level.playLocalSound(this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35f * vol, 1.45f, false);
        }
        if (GrabVillagerConfig.enableThrowWhoosh) {
            this.minecraft.level.playLocalSound(this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.65f * vol, 0.95f, false);
        }
        if (GrabVillagerConfig.enableMobVoices) {
            this.minecraft.level.playLocalSound(this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.7f * vol, 1.1f, false);
        }
    }

    private Component formatToggleLabel(String fullKey, boolean enabled, boolean locked) {
        Component state = Component.translatable(enabled ? "text.grabvillager.config.state.yes" : "text.grabvillager.config.state.no")
                .copy().withStyle(Style.EMPTY.withColor(enabled ? 0x55FF55 : 0xFF6666));
        var label = Component.translatable(fullKey).append(": ").append(state);
        if (locked) label = label.append(Component.literal(" *").withStyle(Style.EMPTY.withColor(0xFFAA00)));
        return label;
    }

    private Component formatCycleLabel(String fullKey, String[] optionKeys, int index) {
        int safe = Math.floorMod(index, optionKeys.length);
        return Component.translatable(fullKey).append(": ").append(Component.translatable(optionKeys[safe]).copy().withStyle(Style.EMPTY.withColor(0xFFE082)));
    }

    private Component formatSaveLabel() {
        Component base = Component.translatable("text.grabvillager.config.save");
        return initialSnapshot.hasChanges() ? base.copy().append(Component.literal(" *").withStyle(Style.EMPTY.withColor(0xFFD54F))) : base;
    }

    private void updateSaveLabel() {
        if (saveButton != null) {
            saveButton.setMessage(formatSaveLabel());
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (maxScroll > 0 && mouseX >= panelX && mouseX <= panelX + panelW && mouseY >= viewTop && mouseY <= viewBottom) {
            scrollOffset = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(scrollOffset - (int) Math.round(scrollY * 18.0), 0, maxScroll);
            applyScrollLayout();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        // Framed dark glass panel background
        guiGraphics.fill(panelX, 4, panelX + panelW, this.height - 4, 0xCC11141C);
        guiGraphics.fill(panelX, 4, panelX + panelW, 5, 0x55FFFFFF);
        guiGraphics.fill(panelX, this.height - 5, panelX + panelW, this.height - 4, 0x44FFFFFF);
        guiGraphics.fill(panelX, 5, panelX + 1, this.height - 5, 0x44FFFFFF);
        guiGraphics.fill(panelX + panelW - 1, 5, panelX + panelW, this.height - 5, 0x44FFFFFF);

        // Header bar + status pill
        guiGraphics.drawString(this.font, this.title, panelX + 10, 12, 0xFFFFFFFF);
        boolean locked = GrabVillagerConfig.isServerLocked();
        Component status = Component.translatable(locked ? "text.grabvillager.config.status.server" : "text.grabvillager.config.status.local");
        int sw = this.font.width(status) + 8;
        int sx = panelX + panelW - sw - 8;
        guiGraphics.fill(sx, 10, sx + sw, 22, locked ? 0x66AA6600 : 0x6622AA55);
        guiGraphics.drawCenteredString(this.font, status, sx + sw / 2, 12, locked ? 0xFFFFCC66 : 0xFF88FFAA);

        // Active tab colored underline
        int tabGap = 4;
        int tabW = (panelW - 16 - tabGap * 2) / 3;
        int activeTabX = panelX + 8 + activeTab * (tabW + tabGap);
        guiGraphics.fill(activeTabX, 47, activeTabX + tabW, 49, 0xFF55E68B);

        // Viewport background
        guiGraphics.fill(panelX + 6, viewTop - 2, panelX + panelW - 6, viewBottom + 2, 0x55000000);

        // Scissored section headers inside scrollable viewport
        guiGraphics.enableScissor(panelX + 6, viewTop, panelX + panelW - 6, viewBottom);
        for (SectionHeader header : sectionHeaders) {
            int hy = header.baseY() - scrollOffset;
            if (hy + 12 >= viewTop && hy <= viewBottom) {
                guiGraphics.fill(panelX + 10, hy + 1, panelX + 12, hy + 9, 0xFF55E68B);
                guiGraphics.drawString(this.font, header.title(), panelX + 16, hy + 1, 0xFFBFD4FF);
                guiGraphics.fill(panelX + 10, hy + 11, panelX + panelW - 16, hy + 12, 0x33FFFFFF);
            }
        }
        guiGraphics.disableScissor();

        // Scrollbar
        if (maxScroll > 0) {
            int barX = panelX + panelW - 11;
            int viewH = Math.max(20, viewBottom - viewTop);
            guiGraphics.fill(barX, viewTop, barX + 3, viewBottom, 0x55000000);
            int thumbH = Math.max(16, (viewH * viewH) / (viewH + maxScroll));
            int thumbY = viewTop + Math.round(((float) scrollOffset / maxScroll) * (viewH - thumbH));
            guiGraphics.fill(barX, thumbY, barX + 3, thumbY + thumbH, 0xCC99B4E8);
        }

        // Render widgets (scroll-clipped via setVisible)
        super.render(guiGraphics, mouseX, mouseY, partialTicks);

        // Live preview card pinned on HUD tab
        if (activeTab == TAB_HUD) {
            renderHudPreview(guiGraphics);
        }
    }

    private void renderHudPreview(GuiGraphics guiGraphics) {
        int px = panelX + 8;
        int pw = panelW - 16;
        int pTop = viewBottom + 5;
        int pBot = footerY - 4;
        if (pBot - pTop < 36) return;

        guiGraphics.fill(px, pTop, px + pw, pBot, 0xD00B0E14);
        guiGraphics.fill(px, pTop, px + pw, pTop + 1, 0x44FFFFFF);
        guiGraphics.fill(px, pBot - 1, px + pw, pBot, 0x44FFFFFF);
        guiGraphics.fill(px, pTop + 1, px + 1, pBot - 1, 0x44FFFFFF);
        guiGraphics.fill(px + pw - 1, pTop + 1, px + pw, pBot - 1, 0x44FFFFFF);

        guiGraphics.drawString(this.font, Component.translatable("text.grabvillager.config.preview"), px + 6, pTop + 4, 0xFF9EB0CC);

        int centerX = px + pw / 2;

        // Live Badge preview
        if (GrabVillagerConfig.showHudBadge) {
            Component sampleLabel = Component.translatable("entity.minecraft.villager.librarian").copy()
                    .append(Component.literal(" • ").withStyle(Style.EMPTY.withColor(0x888888)))
                    .append(Component.translatable("merchant.level.5").withStyle(Style.EMPTY.withColor(0x55FFFF)));
            String hpText = GrabVillagerConfig.badgeHealthMode == 2 ? null : "14/20";
            int bw = GrabVillagerOverlay.measureBadgeWidth(this.font, sampleLabel, hpText);
            GrabVillagerOverlay.drawBadgeCard(
                    guiGraphics, this.font, sampleLabel, 0xFF55FFFF,
                    hpText, 0xFFFFB732, 0.7f, centerX - (bw / 2), pTop + 15
            );
        }

        // Live Throw Gauge preview
        if (GrabVillagerConfig.showChargeBar) {
            float previewCharge = Math.min(1.0f, (System.currentTimeMillis() % 2400L) / 1900.0f);
            float scale = Math.min(1.2f, GrabVillagerConfig.barSize);
            int style = GrabVillagerConfig.barStyle;
            if (style == 4) {
                int r = Math.max(9, Math.min(18, Math.round(13 * scale)));
                GrabVillagerOverlay.drawStyledChargeGauge(
                        guiGraphics, this.font, px + pw - r * 2 - 18, pTop + ((pBot - pTop - r * 2) / 2),
                        r * 2, r * 2, previewCharge, 4, GrabVillagerConfig.barColorIndex, false, GrabVillagerConfig.showChargePercent
                );
            } else if (GrabVillagerConfig.barVertical) {
                int bh = Math.max(24, Math.min(pBot - pTop - 10, Math.round(48 * scale)));
                int bw = Math.max(3, Math.round((style == 3 ? 3 : 6) * Math.min(1.4f, scale)));
                GrabVillagerOverlay.drawStyledChargeGauge(
                        guiGraphics, this.font, px + pw - 36, pTop + ((pBot - pTop - bh) / 2),
                        bw, bh, previewCharge, style, GrabVillagerConfig.barColorIndex, true, GrabVillagerConfig.showChargePercent
                );
            } else {
                int bw = Math.max(50, Math.min(pw - 36, Math.round(148 * scale)));
                int bh = Math.max(3, Math.round((style == 3 ? 3 : 6) * Math.min(1.4f, scale)));
                int by = Math.min(pBot - bh - 5, pTop + 44);
                GrabVillagerOverlay.drawStyledChargeGauge(
                        guiGraphics, this.font, centerX - (bw / 2), by,
                        bw, bh, previewCharge, style, GrabVillagerConfig.barColorIndex, false, GrabVillagerConfig.showChargePercent
                );
            }
        }
    }

    private static final String[] STYLE_KEYS = {
            "text.grabvillager.config.style.classic",
            "text.grabvillager.config.style.segmented",
            "text.grabvillager.config.style.pill",
            "text.grabvillager.config.style.minimal",
            "text.grabvillager.config.style.ring"
    };

    private static final String[] COLOR_KEYS = {
            "text.grabvillager.config.color.vanilla",
            "text.grabvillager.config.color.ocean",
            "text.grabvillager.config.color.lava",
            "text.grabvillager.config.color.ender",
            "text.grabvillager.config.color.emerald",
            "text.grabvillager.config.color.sunset",
            "text.grabvillager.config.color.frost",
            "text.grabvillager.config.color.rainbow"
    };

    private static final String[] ANCHOR_KEYS = {
            "text.grabvillager.config.anchor.hotbar",
            "text.grabvillager.config.anchor.crosshair",
            "text.grabvillager.config.anchor.top",
            "text.grabvillager.config.anchor.left",
            "text.grabvillager.config.anchor.right",
            "text.grabvillager.config.anchor.bottomRight"
    };

    private static final String[] BADGE_POS_KEYS = {
            "text.grabvillager.config.anchor.hotbar",
            "text.grabvillager.config.anchor.top",
            "text.grabvillager.config.anchor.topLeft",
            "text.grabvillager.config.anchor.topRight"
    };

    private static final String[] HEALTH_MODE_KEYS = {
            "text.grabvillager.config.healthMode.always",
            "text.grabvillager.config.healthMode.injured",
            "text.grabvillager.config.healthMode.off"
    };

    private record ScrollEntry(AbstractWidget widget, int baseY) {}
    private record SectionHeader(Component title, int baseY) {}

    private enum SliderFormat { MULTIPLIER, INTEGER, PERCENT, SECONDS }

    private static class ConfigSlider extends AbstractSliderButton {
        private final String translationKey;
        private final double min, max;
        private final SliderFormat format;
        private final Consumer<Double> onApply;

        public ConfigSlider(int x, int y, int w, int h, String translationKey, double current, double min, double max,
                            SliderFormat format, Consumer<Double> onApply) {
            super(x, y, w, h, Component.empty(), com.atom.grabvillager.client.GrabVillagerOverlay.clamp((current - min) / (max - min), 0.0, 1.0));
            this.translationKey = translationKey;
            this.min = min;
            this.max = max;
            this.format = format;
            this.onApply = onApply;
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            double current = min + (this.value * (max - min));
            String formattedValue = switch (format) {
                case INTEGER -> String.valueOf((int) Math.round(current));
                case PERCENT -> ((int) Math.round(current * 100.0)) + "%";
                case SECONDS -> String.format(Locale.US, "%.2fs", current / 20.0);
                case MULTIPLIER -> String.format(Locale.US, "x%.1f", current);
            };
            this.setMessage(Component.translatable(this.translationKey).append(": ").append(Component.literal(formattedValue)));
        }

        @Override
        protected void applyValue() {
            onApply.accept(min + (this.value * (max - min)));
        }

        public void stepBy(double delta) {
            double clamped = com.atom.grabvillager.client.GrabVillagerOverlay.clamp(min + (this.value * (max - min)) + delta, min, max);
            this.value = (clamped - min) / (max - min);
            this.applyValue();
            this.updateMessage();
        }
    }
}

package atom.grabvillager.client.gui;

import atom.grabvillager.config.GrabVillagerConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class GrabVillagerConfigScreen extends Screen {

    private static final int TAB_GAMEPLAY = 0;
    private static final int TAB_HUD = 1;
    private static final int TAB_AUDIO = 2;

    private final Screen parent;
    private final GrabVillagerConfig.Snapshot initialSnapshot;
    private int activeTab = TAB_GAMEPLAY;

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
        int midX = this.width / 2;

        // Top tab bar
        int tabW = 98;
        int tabGap = 4;
        int tabsX = midX - ((tabW * 3 + tabGap * 2) / 2);
        addTabButton(tabsX, 24, tabW, TAB_GAMEPLAY, "text.grabvillager.config.tab.gameplay");
        addTabButton(tabsX + tabW + tabGap, 24, tabW, TAB_HUD, "text.grabvillager.config.tab.hud");
        addTabButton(tabsX + (tabW + tabGap) * 2, 24, tabW, TAB_AUDIO, "text.grabvillager.config.tab.audio");

        switch (activeTab) {
            case TAB_GAMEPLAY -> initGameplayTab(midX);
            case TAB_HUD -> initHudTab(midX);
            case TAB_AUDIO -> initAudioTab(midX);
        }

        // Footer buttons
        int footerY = this.height - 26;
        int totalW = 302;
        int startX = midX - (totalW / 2);

        Button btnReset = Button.builder(Component.translatable("text.grabvillager.config.reset"), b -> {
            GrabVillagerConfig.resetDefaults();
            this.init();
        }).bounds(startX, footerY, 96, 20).build();
        btnReset.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.reset.tooltip")));
        this.addRenderableWidget(btnReset);

        Button btnCancel = Button.builder(Component.translatable("text.grabvillager.config.cancel"), b -> {
            initialSnapshot.restore();
            this.onClose();
        }).bounds(startX + 100, footerY, 94, 20).build();
        btnCancel.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.cancel.tooltip")));
        this.addRenderableWidget(btnCancel);

        Button btnSave = Button.builder(Component.translatable("text.grabvillager.config.save"), b -> {
            GrabVillagerConfig.save();
            this.onClose();
        }).bounds(startX + 198, footerY, 104, 20).build();
        btnSave.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.save.tooltip")));
        this.addRenderableWidget(btnSave);
    }

    private void addTabButton(int x, int y, int width, int tabIndex, String key) {
        Component label = Component.translatable(key);
        if (activeTab == tabIndex) {
            label = Component.literal("• ").append(label).append(Component.literal(" •"));
        }
        Button btn = Button.builder(label, b -> {
            activeTab = tabIndex;
            this.init();
        }).bounds(x, y, width, 20).build();
        btn.active = (activeTab != tabIndex);
        this.addRenderableWidget(btn);
    }

    private void initGameplayTab(int midX) {
        boolean locked = GrabVillagerConfig.isServerLocked();
        int leftX = midX - 151;
        int rightX = midX + 3;
        int colW = 148;
        int y = 52;
        int rowStep = 24;

        // Throw distance slider + +/-
        ConfigSlider throwSlider = new ConfigSlider(
                leftX + 24, y, 254, 20,
                "text.grabvillager.config.throwMultiplier",
                GrabVillagerConfig.throwMultiplier, 0.1, 3.0, SliderFormat.MULTIPLIER,
                val -> GrabVillagerConfig.throwMultiplier = val.floatValue()
        );
        Button btnMinus = Button.builder(Component.literal("-"),
                b -> throwSlider.setDirectValue(GrabVillagerConfig.throwMultiplier - 0.1))
                .bounds(leftX, y, 20, 20).build();
        Button btnPlus = Button.builder(Component.literal("+"),
                b -> throwSlider.setDirectValue(GrabVillagerConfig.throwMultiplier + 0.1))
                .bounds(leftX + 282, y, 20, 20).build();

        Component throwTip = locked
                ? Component.translatable("text.grabvillager.config.serverLocked.tooltip")
                : Component.translatable("text.grabvillager.config.throwMultiplier.tooltip");
        throwSlider.setTooltip(Tooltip.create(throwTip));
        btnMinus.setTooltip(Tooltip.create(throwTip));
        btnPlus.setTooltip(Tooltip.create(throwTip));

        throwSlider.active = !locked;
        btnMinus.active = !locked;
        btnPlus.active = !locked;
        this.addRenderableWidget(btnMinus);
        this.addRenderableWidget(throwSlider);
        this.addRenderableWidget(btnPlus);
        y += rowStep;

        // Row 2
        addToggle(leftX, y, colW, "allowTools",
                () -> GrabVillagerConfig.allowTools, v -> GrabVillagerConfig.allowTools = v, locked);
        addToggle(rightX, y, colW, "enableThrowing",
                () -> GrabVillagerConfig.enableThrowing, v -> GrabVillagerConfig.enableThrowing = v, locked);
        y += rowStep;

        // Row 3
        addToggle(leftX, y, colW, "requireSneakToGrab",
                () -> GrabVillagerConfig.requireSneakToGrab, v -> GrabVillagerConfig.requireSneakToGrab = v, locked);
        addToggle(rightX, y, colW, "allowVehiclePlacement",
                () -> GrabVillagerConfig.allowVehiclePlacement, v -> GrabVillagerConfig.allowVehiclePlacement = v, locked);
        y += rowStep;

        // Row 4
        addToggle(leftX, y, colW, "allowCatchMechanic",
                () -> GrabVillagerConfig.allowCatchMechanic, v -> GrabVillagerConfig.allowCatchMechanic = v, locked);
        addToggle(rightX, y, colW, "allowSoftBounce",
                () -> GrabVillagerConfig.allowSoftBounce, v -> GrabVillagerConfig.allowSoftBounce = v, locked);
        y += rowStep;

        // Row 5
        addToggle(leftX, y, colW, "protectCarriedFromAggro",
                () -> GrabVillagerConfig.protectCarriedFromAggro, v -> GrabVillagerConfig.protectCarriedFromAggro = v, locked);
        addToggle(rightX, y, colW, "dismountOnDisconnect",
                () -> GrabVillagerConfig.dismountOnDisconnect, v -> GrabVillagerConfig.dismountOnDisconnect = v, locked);
    }

    private void initHudTab(int midX) {
        int leftX = midX - 151;
        int rightX = midX + 3;
        int colW = 148;
        int y = 52;
        int rowStep = 22;

        // Row 1
        addToggle(leftX, y, colW, "showHudBadge",
                () -> GrabVillagerConfig.showHudBadge, v -> GrabVillagerConfig.showHudBadge = v, false);
        addToggle(rightX, y, colW, "showTrajectoryPreview",
                () -> GrabVillagerConfig.showTrajectoryPreview, v -> GrabVillagerConfig.showTrajectoryPreview = v, false);
        y += rowStep;

        // Row 2
        addToggle(leftX, y, colW, "showChargeBar",
                () -> GrabVillagerConfig.showChargeBar, v -> GrabVillagerConfig.showChargeBar = v, false);
        Button btnColor = Button.builder(formatColorLabel(), b -> {
            GrabVillagerConfig.barColorIndex = (GrabVillagerConfig.barColorIndex + 1) % 4;
            b.setMessage(formatColorLabel());
        }).bounds(rightX, y, colW, 20).build();
        btnColor.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.barColorIndex.tooltip")));
        this.addRenderableWidget(btnColor);
        y += rowStep;

        // Row 3
        Button btnOrient = Button.builder(formatOrientLabel(), b -> {
            GrabVillagerConfig.barVertical = !GrabVillagerConfig.barVertical;
            b.setMessage(formatOrientLabel());
        }).bounds(leftX, y, colW, 20).build();
        btnOrient.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.barVertical.tooltip")));
        this.addRenderableWidget(btnOrient);

        Button btnCenter = Button.builder(Component.translatable("text.grabvillager.config.centerBar"), b -> {
            GrabVillagerConfig.barOffsetX = 0;
            GrabVillagerConfig.barOffsetY = 0;
            this.init();
        }).bounds(rightX, y, colW, 20).build();
        btnCenter.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.centerBar.tooltip")));
        this.addRenderableWidget(btnCenter);
        y += rowStep;

        // Row 4: Gauge Size
        ConfigSlider sizeSlider = new ConfigSlider(
                leftX + 24, y, 254, 20,
                "text.grabvillager.config.barSize",
                GrabVillagerConfig.barSize, 0.1, 1.0, SliderFormat.MULTIPLIER,
                val -> GrabVillagerConfig.barSize = val.floatValue()
        );
        sizeSlider.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.barSize.tooltip")));
        this.addRenderableWidget(Button.builder(Component.literal("-"),
                b -> sizeSlider.setDirectValue(GrabVillagerConfig.barSize - 0.1)).bounds(leftX, y, 20, 20).build());
        this.addRenderableWidget(sizeSlider);
        this.addRenderableWidget(Button.builder(Component.literal("+"),
                b -> sizeSlider.setDirectValue(GrabVillagerConfig.barSize + 0.1)).bounds(leftX + 282, y, 20, 20).build());
        y += rowStep;

        // Row 5: Offset X & Y
        ConfigSlider xSlider = new ConfigSlider(
                leftX, y, colW, 20,
                "text.grabvillager.config.barOffsetX",
                GrabVillagerConfig.barOffsetX, -400, 400, SliderFormat.INTEGER,
                val -> GrabVillagerConfig.barOffsetX = (int) Math.round(val)
        );
        xSlider.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.barOffsetX.tooltip")));
        this.addRenderableWidget(xSlider);

        ConfigSlider ySlider = new ConfigSlider(
                rightX, y, colW, 20,
                "text.grabvillager.config.barOffsetY",
                GrabVillagerConfig.barOffsetY, -400, 400, SliderFormat.INTEGER,
                val -> GrabVillagerConfig.barOffsetY = (int) Math.round(val)
        );
        ySlider.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.barOffsetY.tooltip")));
        this.addRenderableWidget(ySlider);
    }

    private void initAudioTab(int midX) {
        int leftX = midX - 151;
        int rightX = midX + 3;
        int colW = 148;
        int y = 56;
        int rowStep = 26;

        // Row 1: Master sounds toggle
        addToggle(midX - 110, y, 220, "enableSounds",
                () -> GrabVillagerConfig.enableSounds, v -> GrabVillagerConfig.enableSounds = v, false);
        y += rowStep;

        // Row 2: Master Volume slider
        ConfigSlider volSlider = new ConfigSlider(
                leftX + 24, y, 254, 20,
                "text.grabvillager.config.soundVolume",
                GrabVillagerConfig.soundVolume, 0.0, 1.0, SliderFormat.PERCENT,
                val -> GrabVillagerConfig.soundVolume = val.floatValue()
        );
        volSlider.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.soundVolume.tooltip")));
        this.addRenderableWidget(Button.builder(Component.literal("-"),
                b -> volSlider.setDirectValue(GrabVillagerConfig.soundVolume - 0.1)).bounds(leftX, y, 20, 20).build());
        this.addRenderableWidget(volSlider);
        this.addRenderableWidget(Button.builder(Component.literal("+"),
                b -> volSlider.setDirectValue(GrabVillagerConfig.soundVolume + 0.1)).bounds(leftX + 282, y, 20, 20).build());
        y += rowStep;

        // Row 3: Individual SFX toggles
        addToggle(leftX, y, colW, "enableChargeDing",
                () -> GrabVillagerConfig.enableChargeDing, v -> GrabVillagerConfig.enableChargeDing = v, false);
        addToggle(rightX, y, colW, "enableThrowWhoosh",
                () -> GrabVillagerConfig.enableThrowWhoosh, v -> GrabVillagerConfig.enableThrowWhoosh = v, false);
        y += rowStep + 4;

        // Row 4: Test Sound button
        Button btnTest = Button.builder(Component.translatable("text.grabvillager.config.testSound"), b -> playTestSound())
                .bounds(midX - 90, y, 180, 20).build();
        btnTest.setTooltip(Tooltip.create(Component.translatable("text.grabvillager.config.testSound.tooltip")));
        this.addRenderableWidget(btnTest);
    }

    private void playTestSound() {
        if (this.minecraft == null || this.minecraft.level == null || this.minecraft.player == null) {
            return;
        }
        if (!GrabVillagerConfig.enableSounds || GrabVillagerConfig.soundVolume <= 0.001f) {
            return;
        }
        float vol = GrabVillagerConfig.soundVolume;
        if (GrabVillagerConfig.enableChargeDing) {
            this.minecraft.level.playLocalSound(
                    this.minecraft.player, SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.35f * vol, 1.45f
            );
        }
        if (GrabVillagerConfig.enableThrowWhoosh) {
            this.minecraft.level.playLocalSound(
                    this.minecraft.player, SoundEvents.WIND_CHARGE_THROW,
                    SoundSource.PLAYERS, 0.65f * vol, 1.05f
            );
        }
        this.minecraft.level.playLocalSound(
                this.minecraft.player, SoundEvents.VILLAGER_YES,
                SoundSource.NEUTRAL, 0.7f * vol, 1.1f
        );
    }

    private void addToggle(int x, int y, int width, String key,
                           BooleanSupplier getter, Consumer<Boolean> setter, boolean locked) {
        String fullKey = "text.grabvillager.config." + key;
        Button btn = Button.builder(formatToggleLabel(fullKey, getter.getAsBoolean(), locked), b -> {
            setter.accept(!getter.getAsBoolean());
            b.setMessage(formatToggleLabel(fullKey, getter.getAsBoolean(), locked));
        }).bounds(x, y, width, 20).build();
        btn.active = !locked;
        Component tip = locked
                ? Component.translatable("text.grabvillager.config.serverLocked.tooltip")
                : Component.translatable(fullKey + ".tooltip");
        btn.setTooltip(Tooltip.create(tip));
        this.addRenderableWidget(btn);
    }

    private Component formatToggleLabel(String fullKey, boolean enabled, boolean locked) {
        Component state = Component.translatable(enabled ? "text.grabvillager.config.state.yes" : "text.grabvillager.config.state.no")
                .copy().withColor(enabled ? 0x55FF55 : 0xFF6666);
        var label = Component.translatable(fullKey).append(": ").append(state);
        if (locked) {
            label = label.append(Component.literal(" *").withColor(0xFFAA00));
        }
        return label;
    }

    private Component formatColorLabel() {
        String[] colorKeys = {
                "text.grabvillager.config.color.vanilla",
                "text.grabvillager.config.color.ocean",
                "text.grabvillager.config.color.lava",
                "text.grabvillager.config.color.ender"
        };
        return Component.translatable("text.grabvillager.config.barColorIndex")
                .append(": ")
                .append(Component.translatable(colorKeys[GrabVillagerConfig.barColorIndex]));
    }

    private Component formatOrientLabel() {
        Component state = Component.translatable(
                GrabVillagerConfig.barVertical ? "text.grabvillager.config.state.vertical" : "text.grabvillager.config.state.horizontal"
        );
        return Component.translatable("text.grabvillager.config.barVertical").append(": ").append(state);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        guiGraphics.centeredText(this.font, this.title, this.width / 2, 9, 0xFFFFFFFF);

        if (activeTab == TAB_GAMEPLAY && GrabVillagerConfig.isServerLocked()) {
            guiGraphics.centeredText(
                    this.font,
                    Component.translatable("text.grabvillager.config.serverLocked.banner"),
                    this.width / 2,
                    174,
                    0xFFFFAA00
            );
        }

        if (activeTab == TAB_HUD) {
            renderHudPreview(guiGraphics);
        }
    }

    private void renderHudPreview(GuiGraphicsExtractor guiGraphics) {
        int boxW = 302;
        int boxX = (this.width / 2) - (boxW / 2);
        int boxTop = 166;
        int boxBottom = this.height - 32;
        if (boxBottom - boxTop < 38) {
            return;
        }

        guiGraphics.fill(boxX, boxTop, boxX + boxW, boxBottom, 0x88000000);
        guiGraphics.fill(boxX, boxTop, boxX + boxW, boxTop + 1, 0x44FFFFFF);
        guiGraphics.fill(boxX, boxBottom - 1, boxX + boxW, boxBottom, 0x44FFFFFF);
        guiGraphics.fill(boxX, boxTop + 1, boxX + 1, boxBottom - 1, 0x44FFFFFF);
        guiGraphics.fill(boxX + boxW - 1, boxTop + 1, boxX + boxW, boxBottom - 1, 0x44FFFFFF);

        guiGraphics.text(
                this.font,
                Component.translatable("text.grabvillager.config.preview"),
                boxX + 6,
                boxTop + 4,
                0xFFBBBBBB
        );

        int centerX = this.width / 2;
        if (GrabVillagerConfig.showHudBadge) {
            Component sampleLabel = Component.translatable("entity.minecraft.villager.librarian")
                    .copy()
                    .append(Component.literal(" • ").withColor(0x888888))
                    .append(Component.translatable("merchant.level.5").withColor(0x55FFFF));
            GrabVillagerOverlay.drawBadgePill(
                    guiGraphics, this.font, sampleLabel, 0xFF55FFFF, "14/20", 0xFFFFAA00, centerX, boxTop + 16
            );
        }

        if (GrabVillagerConfig.showChargeBar) {
            long cycle = System.currentTimeMillis() % 2400L;
            float previewCharge = Math.min(1.0f, cycle / 1900.0f);
            float scale = GrabVillagerConfig.barSize;

            if (GrabVillagerConfig.barVertical) {
                int barH = Math.max(12, Math.min(boxBottom - boxTop - 10, Math.round(48 * scale)));
                int barW = Math.max(4, Math.round(6 * scale));
                int barX = boxX + boxW - 22;
                int barY = boxTop + ((boxBottom - boxTop - barH) / 2);
                GrabVillagerOverlay.drawChargeBar(
                        guiGraphics, barX, barY, barW, barH, previewCharge, GrabVillagerConfig.barColorIndex, true
                );
            } else {
                int barW = Math.max(20, Math.round(182 * scale));
                int barH = Math.max(4, Math.round(5 * scale));
                int barY = Math.min(boxBottom - barH - 6, boxTop + 36);
                GrabVillagerOverlay.drawChargeBar(
                        guiGraphics, centerX - (barW / 2), barY, barW, barH, previewCharge,
                        GrabVillagerConfig.barColorIndex, false
                );
            }
        }
    }

    private enum SliderFormat {
        MULTIPLIER,
        INTEGER,
        PERCENT
    }

    private static class ConfigSlider extends AbstractSliderButton {
        private final String translationKey;
        private final double min, max;
        private final SliderFormat format;
        private final Consumer<Double> onApply;

        public ConfigSlider(int x, int y, int w, int h, String translationKey,
                            double current, double min, double max, SliderFormat format, Consumer<Double> onApply) {
            super(x, y, w, h, Component.empty(), Math.max(0.0, Math.min(1.0, (current - min) / (max - min))));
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
                case MULTIPLIER -> String.format(Locale.US, "x%.1f", current);
            };
            this.setMessage(Component.translatable(this.translationKey).append(": ").append(Component.literal(formattedValue)));
        }

        @Override
        protected void applyValue() {
            onApply.accept(min + (this.value * (max - min)));
        }

        public void setDirectValue(double val) {
            double clamped = Math.max(min, Math.min(max, val));
            this.value = (clamped - min) / (max - min);
            this.applyValue();
            this.updateMessage();
        }
    }
}

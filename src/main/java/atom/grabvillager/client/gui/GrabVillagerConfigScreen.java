package atom.grabvillager.client.gui;

import atom.grabvillager.config.GrabVillagerConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Consumer;

public class GrabVillagerConfigScreen extends Screen {
    private final Screen parent;
    private Button btnTools, btnColor, btnOrient;

    public GrabVillagerConfigScreen() {
        this(null);
    }

    public GrabVillagerConfigScreen(Screen parent) {
        super(Component.translatable("text.grabvillager.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int midX = this.width / 2;
        int y = 40;
        int spacing = 24;
        boolean locked = GrabVillagerConfig.isServerLocked();

        // Throw distance slider (server-controlled in multiplayer)
        ConfigSlider throwSlider = new ConfigSlider(
                midX - 75, y, 150, 20,
                "text.grabvillager.config.throwMultiplier",
                GrabVillagerConfig.throwMultiplier, 0.1, 3.0, false,
                val -> GrabVillagerConfig.throwMultiplier = val.floatValue()
        );
        Button btnThrowMinus = Button.builder(Component.literal("-"), b -> throwSlider.setDirectValue(GrabVillagerConfig.throwMultiplier - 0.1))
                .bounds(midX - 100, y, 20, 20).build();
        Button btnThrowPlus = Button.builder(Component.literal("+"), b -> throwSlider.setDirectValue(GrabVillagerConfig.throwMultiplier + 0.1))
                .bounds(midX + 80, y, 20, 20).build();

        throwSlider.active = !locked;
        btnThrowMinus.active = !locked;
        btnThrowPlus.active = !locked;

        this.addRenderableWidget(btnThrowMinus);
        this.addRenderableWidget(throwSlider);
        this.addRenderableWidget(btnThrowPlus);
        y += spacing;

        // Option toggles (tools is server-controlled in multiplayer)
        btnTools = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GrabVillagerConfig.allowTools = !GrabVillagerConfig.allowTools;
            updateLabels();
        }).bounds(midX - 100, y, 200, 20).build());
        btnTools.active = !locked;
        y += spacing;

        btnColor = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GrabVillagerConfig.barColorIndex = (GrabVillagerConfig.barColorIndex + 1) % 4;
            updateLabels();
        }).bounds(midX - 100, y, 200, 20).build());
        y += spacing;

        btnOrient = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GrabVillagerConfig.barVertical = !GrabVillagerConfig.barVertical;
            updateLabels();
        }).bounds(midX - 100, y, 200, 20).build());
        y += spacing;

        // HUD bar size slider
        ConfigSlider sizeSlider = new ConfigSlider(
                midX - 75, y, 150, 20,
                "text.grabvillager.config.barSize",
                GrabVillagerConfig.barSize, 0.1, 1.0, false,
                val -> GrabVillagerConfig.barSize = val.floatValue()
        );
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> sizeSlider.setDirectValue(GrabVillagerConfig.barSize - 0.1)).bounds(midX - 100, y, 20, 20).build());
        this.addRenderableWidget(sizeSlider);
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> sizeSlider.setDirectValue(GrabVillagerConfig.barSize + 0.1)).bounds(midX + 80, y, 20, 20).build());
        y += spacing;

        // HUD X offset slider
        ConfigSlider xSlider = new ConfigSlider(
                midX - 75, y, 150, 20,
                "text.grabvillager.config.barOffsetX",
                GrabVillagerConfig.barOffsetX, -1000, 1000, true,
                val -> GrabVillagerConfig.barOffsetX = val.intValue()
        );
        this.addRenderableWidget(Button.builder(Component.literal("<"), b -> xSlider.setDirectValue(GrabVillagerConfig.barOffsetX - 10)).bounds(midX - 100, y, 20, 20).build());
        this.addRenderableWidget(xSlider);
        this.addRenderableWidget(Button.builder(Component.literal(">"), b -> xSlider.setDirectValue(GrabVillagerConfig.barOffsetX + 10)).bounds(midX + 80, y, 20, 20).build());
        y += spacing;

        // HUD Y offset slider
        ConfigSlider ySlider = new ConfigSlider(
                midX - 75, y, 150, 20,
                "text.grabvillager.config.barOffsetY",
                GrabVillagerConfig.barOffsetY, -1000, 1000, true,
                val -> GrabVillagerConfig.barOffsetY = val.intValue()
        );
        this.addRenderableWidget(Button.builder(Component.literal("^"), b -> ySlider.setDirectValue(GrabVillagerConfig.barOffsetY - 10)).bounds(midX - 100, y, 20, 20).build());
        this.addRenderableWidget(ySlider);
        this.addRenderableWidget(Button.builder(Component.literal("v"), b -> ySlider.setDirectValue(GrabVillagerConfig.barOffsetY + 10)).bounds(midX + 80, y, 20, 20).build());
        y += spacing + 10;

        // Save and return to parent screen
        this.addRenderableWidget(Button.builder(Component.translatable("text.grabvillager.config.save"), b -> {
            GrabVillagerConfig.save();
            this.onClose();
        }).bounds(midX - 100, y, 200, 20).build());

        updateLabels();
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }

    private void updateLabels() {
        Component toolsState = Component.translatable(GrabVillagerConfig.allowTools ? "text.grabvillager.config.state.yes" : "text.grabvillager.config.state.no");
        var toolsLabel = Component.translatable("text.grabvillager.config.allowTools").append(" : ").append(toolsState);
        if (GrabVillagerConfig.isServerLocked()) {
            toolsLabel = toolsLabel.append(Component.literal(" [Server]"));
        }
        btnTools.setMessage(toolsLabel);

        String[] colorKeys = {
                "text.grabvillager.config.color.vanilla",
                "text.grabvillager.config.color.ocean",
                "text.grabvillager.config.color.lava",
                "text.grabvillager.config.color.ender"
        };
        btnColor.setMessage(Component.translatable("text.grabvillager.config.barColorIndex").append(" : ").append(Component.translatable(colorKeys[GrabVillagerConfig.barColorIndex])));

        Component orientState = Component.translatable(GrabVillagerConfig.barVertical ? "text.grabvillager.config.state.vertical" : "text.grabvillager.config.state.horizontal");
        btnOrient.setMessage(Component.translatable("text.grabvillager.config.barVertical").append(" : ").append(orientState));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        guiGraphics.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFF);
    }

    private static class ConfigSlider extends AbstractSliderButton {
        private final String translationKey;
        private final double min, max;
        private final boolean isInt;
        private final Consumer<Double> onApply;

        public ConfigSlider(int x, int y, int w, int h, String translationKey, double current, double min, double max, boolean isInt, Consumer<Double> onApply) {
            super(x, y, w, h, Component.empty(), (current - min) / (max - min));
            this.translationKey = translationKey;
            this.min = min;
            this.max = max;
            this.isInt = isInt;
            this.onApply = onApply;
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            double current = min + (this.value * (max - min));
            String formattedValue = isInt ? String.valueOf((int) Math.round(current)) : String.format(Locale.US, "x%.1f", current);
            this.setMessage(Component.translatable(this.translationKey).append(" : ").append(Component.literal(formattedValue)));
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
package dev.hazedd.blackhole;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Lightweight in-game editor for the local SpaceEngine-inspired render controls. */
public final class BlackHoleSettingsScreen extends Screen {
    private final Screen parent;
    private final List<Button> controls = new ArrayList<>();
    private int page = 0;

    public BlackHoleSettingsScreen(Screen parent) {
        super(Component.literal("Black Hole — SpaceEngine-style settings"));
        this.parent = parent;
    }

    @Override protected void init() { rebuild(); }

    private void rebuild() {
        clearWidgets(); controls.clear();
        int left = width / 2 - 150;
        addButton(left, 48, 300, "Preset: " + BlackHoleSettings.preset, b -> {
            String[] presets = {"Schwarzschild", "Kerr", "Supermassive", "Stellar-mass", "Custom"};
            int i = 0; for (int n = 0; n < presets.length; n++) if (presets[n].equals(BlackHoleSettings.preset)) i = n;
            BlackHoleSettings.preset = presets[(i + 1) % presets.length]; applyPreset(); rebuild();
        });
        addButton(left, 74, 146, "Page: " + (page == 0 ? "Black hole / Disk" : "Relativity / Quality"), b -> { page = 1 - page; rebuild(); });
        addButton(left + 154, 74, 146, "Show locally: " + (BlackHoleSettings.showBlackHoles ? "ON" : "OFF"), b -> { BlackHoleSettings.showBlackHoles = !BlackHoleSettings.showBlackHoles; rebuild(); });

        if (page == 0) {
            row(left, 112, "Spin", () -> BlackHoleSettings.spin, v -> BlackHoleSettings.spin = clamp(v, 0, 0.998), 0.05);
            row(left, 146, "Event horizon scale", () -> BlackHoleSettings.eventHorizonScale, v -> BlackHoleSettings.eventHorizonScale = clamp(v, 0.25, 4), 0.1);
            row(left, 180, "Disk inner radius", () -> BlackHoleSettings.diskInnerRadius, v -> BlackHoleSettings.diskInnerRadius = clamp(v, 0.5, 8), 0.1);
            row(left, 214, "Disk outer radius", () -> BlackHoleSettings.diskOuterRadius, v -> BlackHoleSettings.diskOuterRadius = clamp(v, 1, 16), 0.25);
            row(left, 248, "Disk thickness", () -> BlackHoleSettings.diskThickness, v -> BlackHoleSettings.diskThickness = clamp(v, 0.02, 1.5), 0.02);
            row(left, 282, "Disk brightness", () -> BlackHoleSettings.diskBrightness, v -> BlackHoleSettings.diskBrightness = clamp(v, 0, 4), 0.1);
            row(left, 316, "Turbulence", () -> BlackHoleSettings.turbulence, v -> BlackHoleSettings.turbulence = clamp(v, 0, 2), 0.05);
        } else {
            row(left, 112, "Gravitational lens strength", () -> BlackHoleSettings.lensStrength, v -> BlackHoleSettings.lensStrength = clamp(v, 0, 3), 0.1);
            row(left, 146, "Doppler beaming", () -> BlackHoleSettings.dopplerBeaming, v -> BlackHoleSettings.dopplerBeaming = clamp(v, 0, 2), 0.05);
            row(left, 180, "Photon ring intensity", () -> BlackHoleSettings.photonRingIntensity, v -> BlackHoleSettings.photonRingIntensity = clamp(v, 0, 4), 0.1);
            row(left, 214, "Exposure", () -> BlackHoleSettings.exposure, v -> BlackHoleSettings.exposure = clamp(v, 0.1, 3), 0.1);
            row(left, 248, "Rotation speed", () -> BlackHoleSettings.rotationSpeed, v -> BlackHoleSettings.rotationSpeed = clamp(v, 0, 4), 0.1);
            addButton(left, 282, 300, "Render quality: " + new String[]{"Performance", "Balanced", "High"}[BlackHoleSettings.quality], b -> { BlackHoleSettings.quality = (BlackHoleSettings.quality + 1) % 3; rebuild(); });
        }
        addButton(left, height - 48, 146, "Done", b -> { BlackHoleSettings.save(); minecraft.setScreen(parent); });
        addButton(left + 154, height - 48, 146, "Reset defaults", b -> { reset(); rebuild(); });
    }

    private void row(int x, int y, String name, java.util.function.DoubleSupplier get, java.util.function.DoubleConsumer set, double step) {
        addButton(x, y, 34, "−", b -> { set.accept(get.getAsDouble() - step); rebuild(); });
        addButton(x + 40, y, 220, name + ": " + String.format(java.util.Locale.ROOT, "%.2f", get.getAsDouble()), b -> {});
        addButton(x + 266, y, 34, "+", b -> { set.accept(get.getAsDouble() + step); rebuild(); });
    }

    private void addButton(int x, int y, int w, String label, java.util.function.Consumer<Button> action) {
        Button b = Button.builder(Component.literal(label), button -> action.accept(button)).bounds(x, y, w, 20).build(); addRenderableWidget(b); controls.add(b);
    }
    private static double clamp(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }
    private static void reset() {
        BlackHoleSettings.showBlackHoles = true; BlackHoleSettings.preset = "Kerr"; BlackHoleSettings.spin = 0.82;
        BlackHoleSettings.eventHorizonScale = 1; BlackHoleSettings.diskInnerRadius = 1.25; BlackHoleSettings.diskOuterRadius = 3.2;
        BlackHoleSettings.diskThickness = 0.16; BlackHoleSettings.diskBrightness = 1; BlackHoleSettings.turbulence = 0.55;
        BlackHoleSettings.lensStrength = 1; BlackHoleSettings.dopplerBeaming = 0.8; BlackHoleSettings.photonRingIntensity = 1;
        BlackHoleSettings.exposure = 1; BlackHoleSettings.rotationSpeed = 1; BlackHoleSettings.quality = 1;
    }
    private static void applyPreset() {
        switch (BlackHoleSettings.preset) {
            case "Schwarzschild" -> { BlackHoleSettings.spin = 0; BlackHoleSettings.dopplerBeaming = 0.35; }
            case "Kerr" -> { BlackHoleSettings.spin = 0.82; BlackHoleSettings.dopplerBeaming = 0.8; }
            case "Supermassive" -> { BlackHoleSettings.spin = 0.94; BlackHoleSettings.diskOuterRadius = 4.5; BlackHoleSettings.diskBrightness = 1.2; }
            case "Stellar-mass" -> { BlackHoleSettings.spin = 0.65; BlackHoleSettings.diskOuterRadius = 2.7; BlackHoleSettings.diskBrightness = 1.5; }
            default -> { }
        }
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, "These controls are client-local; hiding is not sent to other players.", width / 2, height - 20, 0xA0A0A0);
    }
    @Override public void onClose() { BlackHoleSettings.save(); minecraft.setScreen(parent); }
}

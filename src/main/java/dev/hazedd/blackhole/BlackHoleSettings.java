package dev.hazedd.blackhole;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Client-local visual settings. These values are deliberately not sent to the server. */
public final class BlackHoleSettings {
    // Resolve the config directory lazily through Fabric Loader. Do not call
    // Minecraft.getInstance() from a static initializer: the client singleton
    // may not be ready when Fabric loads this class.
    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("blackhole-client.properties");
    }

    public static boolean showBlackHoles = true;
    public static String preset = "Kerr";
    public static double spin = 0.82;
    public static double eventHorizonScale = 1.0;
    public static double diskInnerRadius = 1.25;
    public static double diskOuterRadius = 3.2;
    public static double diskThickness = 0.16;
    public static double diskBrightness = 1.0;
    public static double turbulence = 0.55;
    public static double lensStrength = 1.0;
    public static double dopplerBeaming = 0.8;
    public static double photonRingIntensity = 1.0;
    public static double exposure = 1.0;
    public static double rotationSpeed = 1.0;
    public static int quality = 1; // 0 performance, 1 balanced, 2 high

    public static void load() {
        try {
            Path file = configFile();
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) { save(); return; }
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(file)) { p.load(in); }
            showBlackHoles = bool(p, "showBlackHoles", showBlackHoles);
            preset = p.getProperty("preset", preset);
            spin = number(p, "spin", spin); eventHorizonScale = number(p, "eventHorizonScale", eventHorizonScale);
            diskInnerRadius = number(p, "diskInnerRadius", diskInnerRadius); diskOuterRadius = number(p, "diskOuterRadius", diskOuterRadius);
            diskThickness = number(p, "diskThickness", diskThickness); diskBrightness = number(p, "diskBrightness", diskBrightness);
            turbulence = number(p, "turbulence", turbulence); lensStrength = number(p, "lensStrength", lensStrength);
            dopplerBeaming = number(p, "dopplerBeaming", dopplerBeaming); photonRingIntensity = number(p, "photonRingIntensity", photonRingIntensity);
            exposure = number(p, "exposure", exposure); rotationSpeed = number(p, "rotationSpeed", rotationSpeed);
            quality = Math.max(0, Math.min(2, (int) number(p, "quality", quality)));
        } catch (Exception e) { System.err.println("[Black Hole] Could not load client settings: " + e); }
    }

    public static void save() {
        try {
            Path file = configFile();
            Files.createDirectories(file.getParent());
            Properties p = new Properties();
            p.setProperty("showBlackHoles", Boolean.toString(showBlackHoles)); p.setProperty("preset", preset);
            p.setProperty("spin", Double.toString(spin)); p.setProperty("eventHorizonScale", Double.toString(eventHorizonScale));
            p.setProperty("diskInnerRadius", Double.toString(diskInnerRadius)); p.setProperty("diskOuterRadius", Double.toString(diskOuterRadius));
            p.setProperty("diskThickness", Double.toString(diskThickness)); p.setProperty("diskBrightness", Double.toString(diskBrightness));
            p.setProperty("turbulence", Double.toString(turbulence)); p.setProperty("lensStrength", Double.toString(lensStrength));
            p.setProperty("dopplerBeaming", Double.toString(dopplerBeaming)); p.setProperty("photonRingIntensity", Double.toString(photonRingIntensity));
            p.setProperty("exposure", Double.toString(exposure)); p.setProperty("rotationSpeed", Double.toString(rotationSpeed));
            p.setProperty("quality", Integer.toString(quality));
            try (OutputStream out = Files.newOutputStream(file)) { p.store(out, "Black Hole client-only visual settings"); }
        } catch (Exception e) { System.err.println("[Black Hole] Could not save client settings: " + e); }
    }

    private static boolean bool(Properties p, String key, boolean fallback) { return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(fallback))); }
    private static double number(Properties p, String key, double fallback) {
        try { return Double.parseDouble(p.getProperty(key, Double.toString(fallback))); } catch (Exception ignored) { return fallback; }
    }
    private BlackHoleSettings() {}
}

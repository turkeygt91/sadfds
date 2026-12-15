package dev.hazedd.blackhole;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class BlackHoleRenderer {
    private static final int SEGMENTS = 96;

    public static void render(WorldRenderContext context) {
        Vec3 center = BlackHoleClient.holePosition;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.level == null || minecraft.gameRenderer == null) return;
        if (!BlackHoleSettings.showBlackHoles || center == null) return;

        // World render contexts may not expose a consumer or matrix stack in
        // every rendering pass. Skipping that pass is safer than crashing it.
        if (context == null || context.matrices() == null || context.consumers() == null) return;

        Vec3 camera = minecraft.gameRenderer.getMainCamera().position();
        PoseStack pose = context.matrices();
        pose.pushPose();
        try {
        pose.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);

        Matrix4f matrix = pose.last().pose();
        VertexConsumer lines = context.consumers().getBuffer(RenderTypes.LINES);

        // Event horizon: a spherical 3D wire mesh, not a camera-facing sprite.
        drawSphere(lines, matrix, 0.82f * (float) BlackHoleSettings.eventHorizonScale, 18, 28, 0.015f, 0.02f, 0.035f, 1.0f);

        // Photon-ring approximation: three close, bright spherical rings.
        drawCircle(lines, matrix, 0.98f * (float) BlackHoleSettings.eventHorizonScale, 1.0f, 0.75f, 0.25f, (float) Math.min(1.0, BlackHoleSettings.photonRingIntensity));
        drawCircle(lines, matrix, 1.04f * (float) BlackHoleSettings.eventHorizonScale, 1.0f, 0.45f, 0.12f, (float) Math.min(1.0, BlackHoleSettings.photonRingIntensity * 0.6));

        // Three concentric, tilted disk layers give the disk actual depth and thickness.
        long elapsed = System.currentTimeMillis() - BlackHoleClient.spawnTime;
        float spin = elapsed * 0.00022f * (float) BlackHoleSettings.rotationSpeed;
        for (int layer = 0; layer < 7; layer++) {
            float radius = (float) BlackHoleSettings.diskInnerRadius + layer * ((float) (BlackHoleSettings.diskOuterRadius - BlackHoleSettings.diskInnerRadius) / 6.0f);
            float y = (layer - 3) * 0.045f * (float) (BlackHoleSettings.diskThickness / 0.16);
            float alpha = (float) Math.min(1.0, (0.95f - layer * 0.075f) * BlackHoleSettings.diskBrightness);
            drawDiskRing(lines, matrix, radius, y, spin + layer * 0.13f,
                    1.0f, 0.38f + layer * 0.045f, 0.10f, alpha);
        }

        // Sparse orbiting clump paths add a first hint of uneven, dusty structure.
        for (int i = 0; i < 14; i++) {
            double a = spin * (1.0 + (i % 4) * 0.12) + i * 2.399;
            float r = 1.35f + (i % 7) * 0.27f;
            float y = (float) Math.sin(a * 1.7) * 0.12f;
            float x = (float) Math.cos(a) * r;
            float z = (float) Math.sin(a) * r;
            drawDustSpark(lines, matrix, x, y, z, 0.035f + (i % 3) * 0.012f);
        }

        } finally {
            pose.popPose();
        }
    }

    private static void drawSphere(VertexConsumer out, Matrix4f m, float r,
                                   int latitudes, int longitudes,
                                   float red, float green, float blue, float alpha) {
        for (int lat = 1; lat < latitudes; lat += 2) {
            double phi = Math.PI * (-0.5 + (double) lat / latitudes);
            double nextPhi = Math.PI * (-0.5 + (double) (lat + 1) / latitudes);
            for (int lon = 0; lon < longitudes; lon += 2) {
                double theta = 2.0 * Math.PI * lon / longitudes;
                double nextTheta = 2.0 * Math.PI * (lon + 1) / longitudes;
                vertex(out, m, (float) (r * Math.cos(phi) * Math.cos(theta)),
                        r * (float) Math.sin(phi), (float) (r * Math.cos(phi) * Math.sin(theta)),
                        red, green, blue, alpha);
                vertex(out, m, (float) (r * Math.cos(phi) * Math.cos(nextTheta)),
                        r * (float) Math.sin(phi), (float) (r * Math.cos(phi) * Math.sin(nextTheta)),
                        red, green, blue, alpha);
                vertex(out, m, (float) (r * Math.cos(phi) * Math.cos(theta)),
                        r * (float) Math.sin(phi), (float) (r * Math.cos(phi) * Math.sin(theta)),
                        red, green, blue, alpha);
                vertex(out, m, (float) (r * Math.cos(nextPhi) * Math.cos(theta)),
                        r * (float) Math.sin(nextPhi), (float) (r * Math.cos(nextPhi) * Math.sin(theta)),
                        red, green, blue, alpha);
            }
        }
    }

    private static void drawCircle(VertexConsumer out, Matrix4f m, float radius,
                                   float red, float green, float blue, float alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            double a = Math.PI * 2.0 * i / SEGMENTS;
            double b = Math.PI * 2.0 * (i + 1) / SEGMENTS;
            vertex(out, m, (float) Math.cos(a) * radius, 0, (float) Math.sin(a) * radius,
                    red, green, blue, alpha);
            vertex(out, m, (float) Math.cos(b) * radius, 0, (float) Math.sin(b) * radius,
                    red, green, blue, alpha);
        }
    }

    private static void drawDiskRing(VertexConsumer out, Matrix4f m, float radius,
                                     float y, float rotation,
                                     float red, float green, float blue, float alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            double a = Math.PI * 2.0 * i / SEGMENTS + rotation;
            double b = Math.PI * 2.0 * (i + 1) / SEGMENTS + rotation;
            float x1 = (float) Math.cos(a) * radius;
            float z1 = (float) Math.sin(a) * radius;
            float x2 = (float) Math.cos(b) * radius;
            float z2 = (float) Math.sin(b) * radius;
            vertex(out, m, x1, y, z1, red, green, blue, alpha);
            vertex(out, m, x2, y, z2, red, green, blue, alpha);
        }
    }

    private static void drawDustSpark(VertexConsumer out, Matrix4f m,
                                      float x, float y, float z, float size) {
        vertex(out, m, x - size, y, z, 1.0f, 0.78f, 0.46f, 0.9f);
        vertex(out, m, x + size, y, z, 1.0f, 0.78f, 0.46f, 0.9f);
        vertex(out, m, x, y - size, z, 1.0f, 0.78f, 0.46f, 0.9f);
        vertex(out, m, x, y + size, z, 1.0f, 0.78f, 0.46f, 0.9f);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z,
                               float r, float g, float b, float a) {
        out.addVertex(m, x, y, z).setColor(r, g, b, a).setNormal(0.0f, 1.0f, 0.0f);
    }

    private BlackHoleRenderer() {}
}

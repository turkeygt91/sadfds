package dev.hazedd.blackhole;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class BlackHoleClient implements ClientModInitializer {
    private static KeyMapping toggleKey;
    private static KeyMapping settingsKey;
    static Vec3 holePosition = null;
    static long spawnTime = 0L;

    @Override
    public void onInitializeClient() {
        BlackHoleSettings.load();
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.blackhole.toggle",
                GLFW.GLFW_KEY_G,
                KeyMapping.Category.MISC
        ));

        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.blackhole.settings", GLFW.GLFW_KEY_H, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (settingsKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new BlackHoleSettingsScreen(null));
            }
            while (toggleKey.consumeClick()) {
                LocalPlayer player = client.player;
                if (player == null || client.level == null) continue;

                if (holePosition != null) {
                    holePosition = null;
                } else {
                    Vec3 look = player.getLookAngle();
                    holePosition = player.position()
                            .add(look.scale(9.0))
                            .add(0.0, 1.2, 0.0);
                    spawnTime = System.currentTimeMillis();
                }
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(BlackHoleRenderer::render);
    }

    // Fabric instantiates client entrypoints reflectively; this must be public.
    public BlackHoleClient() {}
}

package io.github.saviugulosobut.freecam;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class FreecamClient implements ClientModInitializer {
    private static final FreecamController FREECAM = new FreecamController();

    public static FreecamController freecam() {
        return FREECAM;
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("freecam2pro", "main"));
        KeyMapping toggle = register("toggle", GLFW.GLFW_KEY_F6, category);
        KeyMapping control = register("control_player", GLFW.GLFW_KEY_V, category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            FREECAM.tick(client);
            while (toggle.consumeClick()) {
                FREECAM.toggle(client);
            }
            while (control.consumeClick()) {
                FREECAM.toggleControlPlayer(client);
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> FREECAM.disable(client)));
    }

    private static KeyMapping register(String name, int key, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.freecam2pro." + name, InputConstants.Type.KEYSYM, key, category));
    }
}

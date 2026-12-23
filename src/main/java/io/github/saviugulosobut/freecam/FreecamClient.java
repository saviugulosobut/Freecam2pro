package io.github.saviugulosobut.freecam;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.saviugulosobut.freecam.config.FreecamConfig;
import io.github.saviugulosobut.freecam.container.BaseFinder;
import io.github.saviugulosobut.freecam.container.ContainerCache;
import io.github.saviugulosobut.freecam.gui.ConfigScreen;
import io.github.saviugulosobut.freecam.radar.RadarRenderer;
import io.github.saviugulosobut.freecam.render.ContainerEspRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

public final class FreecamClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("freecam2pro");
    private static final FreecamController FREECAM = new FreecamController();
    private static final ContainerCache CONTAINERS = new ContainerCache();
    private static final BaseFinder BASES = new BaseFinder();
    private static FreecamConfig config = new FreecamConfig();
    private static KeyMapping slow;

    public static FreecamController freecam() {
        return FREECAM;
    }

    public static FreecamConfig config() {
        return config;
    }

    public static boolean slowDown() {
        return slow != null && slow.isDown();
    }

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("freecam2pro.json");
    }

    public static void saveConfig() {
        try {
            config.save(configFile());
        } catch (IOException e) {
            LOGGER.error("Não foi possível salvar a configuração", e);
        }
    }

    @Override
    public void onInitializeClient() {
        try {
            config = FreecamConfig.load(configFile());
        } catch (IOException e) {
            LOGGER.error("Não foi possível carregar a configuração; usando padrões", e);
        }
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("freecam2pro", "main"));
        KeyMapping toggle = register("toggle", GLFW.GLFW_KEY_F6, category);
        KeyMapping openConfig = register("config", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        KeyMapping esp = register("esp", GLFW.GLFW_KEY_J, category);
        KeyMapping radar = register("radar", GLFW.GLFW_KEY_N, category);
        KeyMapping control = register("control_player", GLFW.GLFW_KEY_V, category);
        slow = register("slow", GLFW.GLFW_KEY_LEFT_ALT, category);
        CONTAINERS.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            FREECAM.tick(client);
            while (toggle.consumeClick()) {
                FREECAM.toggle(client);
            }
            while (control.consumeClick()) {
                FREECAM.toggleControlPlayer(client);
            }
            while (esp.consumeClick()) {
                config.espEnabled = !config.espEnabled;
                saveConfig();
            }
            while (radar.consumeClick()) {
                config.radarEnabled = !config.radarEnabled;
                saveConfig();
            }
            while (openConfig.consumeClick()) {
                client.setScreen(new ConfigScreen(client.screen));
            }
            CONTAINERS.tick(client);
            BASES.tick(client);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            FREECAM.disable(client);
            CONTAINERS.clear();
        }));
        LevelRenderEvents.BEFORE_GIZMOS.register(context ->
                ContainerEspRenderer.renderWorld(CONTAINERS.entries()));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("freecam2pro", "hud"),
                (graphics, delta) -> renderHud(graphics));
    }

    private static KeyMapping register(String name, int key, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.freecam2pro." + name, InputConstants.Type.KEYSYM, key, category));
    }

    private static void renderHud(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (client.options.hideGui || client.level == null) {
            return;
        }
        ContainerEspRenderer.renderLabels(graphics, CONTAINERS.entries());
        RadarRenderer.render(graphics, CONTAINERS.entries());
        BASES.render(client, graphics);
        if (FREECAM.isActive() && config.showHud) {
            String mode = FREECAM.isControllingPlayer() ? "personagem" : "câmera";
            graphics.text(client.font,
                    String.format("Freecam • %s • %.1f blocos/s", mode, config.speed), 4, 4, 0xFFFFFFFF);
        }
    }
}

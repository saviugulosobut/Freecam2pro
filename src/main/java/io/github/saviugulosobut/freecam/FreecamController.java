package io.github.saviugulosobut.freecam;

import io.github.saviugulosobut.freecam.config.FreecamConfig;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Só a câmera se move; o personagem fica onde está. */
public final class FreecamController {
    private boolean active;
    private boolean controllingPlayer;
    private boolean holdSneak;
    private Vec3 position = Vec3.ZERO;
    private Vec3 velocity = Vec3.ZERO;
    private float yaw;
    private float pitch;
    private long lastFrame;
    private ClientLevel level;
    private LocalPlayer player;
    private CameraType previousCameraType;
    private boolean previousSmartCull;

    public boolean isActive() { return active; }
    public boolean isControllingPlayer() { return controllingPlayer; }
    public boolean holdSneak() { return holdSneak; }
    public Vec3 position() { return position; }
    public float yaw() { return yaw; }
    public float pitch() { return pitch; }

    public void toggle(Minecraft client) {
        if (active) {
            disable(client);
        } else {
            enable(client);
        }
    }

    private void enable(Minecraft client) {
        if (client.player == null || client.level == null || !client.player.isAlive()) {
            return;
        }
        player = client.player;
        level = client.level;
        position = player.getEyePosition();
        velocity = Vec3.ZERO;
        yaw = player.getYRot();
        pitch = player.getXRot();
        holdSneak = player.isShiftKeyDown();
        controllingPlayer = false;
        lastFrame = System.nanoTime();
        previousCameraType = client.options.getCameraType();
        client.options.setCameraType(CameraType.FIRST_PERSON);
        previousSmartCull = client.smartCull;
        client.smartCull = false;
        client.levelRenderer.allChanged();
        active = true;
        message(client, "Freecam ativado");
    }

    public void disable(Minecraft client) {
        if (!active) {
            return;
        }
        active = false;
        controllingPlayer = false;
        client.options.setCameraType(previousCameraType);
        client.smartCull = previousSmartCull;
        if (client.level != null && client.level == level) {
            client.levelRenderer.allChanged();
        }
        level = null;
        player = null;
        message(client, "Freecam desativado");
    }

    public void toggleControlPlayer(Minecraft client) {
        if (active) {
            controllingPlayer = !controllingPlayer;
            velocity = Vec3.ZERO;
            message(client, controllingPlayer ? "Controlando o personagem" : "Controlando a câmera");
        }
    }

    public void tick(Minecraft client) {
        if (!active) {
            return;
        }
        boolean invalid = client.level != level || client.player != player || !player.isAlive();
        if (invalid || (FreecamClient.config().disableOnDamage && player.hurtTime > 0)) {
            disable(client);
        }
    }

    public void look(double deltaYaw, double deltaPitch) {
        double sensitivity = FreecamClient.config().sensitivity * 0.15;
        yaw += (float) (deltaYaw * sensitivity);
        pitch = Mth.clamp(pitch + (float) (deltaPitch * sensitivity), -90f, 90f);
    }

    public void adjustSpeed(Minecraft client, double scroll) {
        FreecamConfig config = FreecamClient.config();
        config.speed = Mth.clamp(config.speed * Math.pow(1.15, scroll), 1.0, 100.0);
        message(client, String.format("Velocidade: %.1f blocos/s", config.speed));
        FreecamClient.saveConfig();
    }

    public void updateMovement(Minecraft client) {
        long now = System.nanoTime();
        double seconds = Math.min((now - lastFrame) / 1.0e9, 0.1);
        lastFrame = now;
        if (client.isPaused()) {
            return;
        }
        if (client.screen != null || controllingPlayer) {
            velocity = Vec3.ZERO;
            return;
        }
        FreecamConfig config = FreecamClient.config();
        Options o = client.options;
        double forward = axis(o.keyUp.isDown(), o.keyDown.isDown());
        double left = axis(o.keyLeft.isDown(), o.keyRight.isDown());
        double up = axis(o.keyJump.isDown(), o.keyShift.isDown());
        double rad = Math.toRadians(yaw);
        Vec3 direction = new Vec3(
                -Math.sin(rad) * forward + Math.cos(rad) * left,
                up,
                Math.cos(rad) * forward + Math.sin(rad) * left).normalize();

        double speed = config.speed;
        if (o.keySprint.isDown()) {
            speed *= config.boostMultiplier;
        }
        if (FreecamClient.slowDown()) {
            speed *= config.slowMultiplier;
        }
        Vec3 target = new Vec3(direction.x * speed, direction.y * speed * config.verticalSpeed, direction.z * speed);
        velocity = config.acceleration
                ? velocity.lerp(target, 1 - Math.exp(-config.accelerationRate * seconds))
                : target;
        position = position.add(velocity.scale(seconds));
    }

    private static double axis(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }

    private static void message(Minecraft client, String text) {
        if (client.player != null) {
            client.player.sendOverlayMessage(Component.literal(text));
        }
    }
}

package io.github.saviugulosobut.freecam.render;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Projeta pontos do mundo na tela a partir da posição, rotação e FOV da câmera. */
public final class ScreenProjector {
    private ScreenProjector() {
    }

    public static Vec3 camera() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().position();
    }

    private static Vector3f toView(Vec3 point) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 d = point.subtract(camera.position());
        Vector3f v = new Vector3f((float) d.x, (float) d.y, (float) d.z);
        return new Quaternionf(camera.rotation()).conjugate().transform(v);
    }

    public static boolean project(Vec3 point, int width, int height, float[] out) {
        Vector3f v = toView(point);
        if (v.z >= -0.05f) {
            return false;
        }
        double fov = Math.toRadians(Minecraft.getInstance().options.fov().get());
        float focal = (float) (height / 2.0 / Math.tan(fov / 2));
        out[0] = width / 2f + v.x / -v.z * focal;
        out[1] = height / 2f - v.y / -v.z * focal;
        return true;
    }

    public static void viewDirection(Vec3 point, float[] out) {
        Vector3f v = toView(point);
        out[0] = v.x;
        out[1] = v.y;
    }
}

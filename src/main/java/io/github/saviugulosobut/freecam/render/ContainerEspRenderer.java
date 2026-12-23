package io.github.saviugulosobut.freecam.render;

import io.github.saviugulosobut.freecam.FreecamClient;
import io.github.saviugulosobut.freecam.config.FreecamConfig;
import io.github.saviugulosobut.freecam.container.ContainerEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class ContainerEspRenderer {
    private static final int MAX_LABELS = 40;

    private ContainerEspRenderer() {
    }

    private static boolean shown(ContainerEntry e, FreecamConfig config, Vec3 camera) {
        double max = config.espMaxDistance;
        return config.espCategories[e.type().ordinal()] && e.box().getCenter().distanceToSqr(camera) <= max * max;
    }

    public static void renderWorld(List<ContainerEntry> entries) {
        FreecamConfig config = FreecamClient.config();
        if (!config.espEnabled) {
            return;
        }
        Vec3 camera = ScreenProjector.camera();
        for (ContainerEntry entry : entries) {
            if (!shown(entry, config, camera)) {
                continue;
            }
            int rgb = config.colors[entry.type().ordinal()];
            int line = argb(rgb, config.lineOpacity);
            GizmoStyle style = !config.outlineOnly && config.fillOpacity > 0
                    ? GizmoStyle.strokeAndFill(line, config.lineThickness, argb(rgb, config.fillOpacity))
                    : GizmoStyle.stroke(line, config.lineThickness);
            var gizmo = Gizmos.cuboid(entry.box(), style);
            if (config.throughWalls) {
                gizmo.setAlwaysOnTop();
            }
        }
    }

    private static int argb(int rgb, float alpha) {
        return (Math.round(alpha * 255) << 24) | (rgb & 0xFFFFFF);
    }

    public static void renderLabels(GuiGraphicsExtractor graphics, List<ContainerEntry> entries) {
        FreecamConfig config = FreecamClient.config();
        if (!config.espEnabled || !(config.showNames || config.showDistances)) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        Vec3 camera = ScreenProjector.camera();
        float scale = config.textScale;
        float[] point = new float[2];
        List<float[]> placed = new ArrayList<>();
        for (ContainerEntry entry : entries) {
            if (placed.size() >= MAX_LABELS) {
                break;
            }
            if (!shown(entry, config, camera) || (!config.throughWalls && !entry.visible())) {
                continue;
            }
            Vec3 top = new Vec3(entry.box().getCenter().x, entry.box().maxY + 0.2, entry.box().getCenter().z);
            if (!ScreenProjector.project(top, graphics.guiWidth(), graphics.guiHeight(), point)) {
                continue;
            }
            String label = config.showNames ? entry.name() : "";
            if (config.showDistances) {
                label += (label.isEmpty() ? "" : " ") + Math.round(entry.box().getCenter().distanceTo(camera)) + "m";
            }
            float w = client.font.width(label) * scale;
            float h = 9 * scale;
            float x = point[0] - w / 2;
            float y = point[1] - h;
            if (x + w < 0 || x > graphics.guiWidth() || y + h < 0 || y > graphics.guiHeight()
                    || placed.stream().anyMatch(r -> x < r[0] + r[2] && x + w > r[0]
                    && y < r[1] + r[3] && y + h > r[1])) {
                continue;
            }
            placed.add(new float[]{x, y, w, h});
            graphics.pose().pushMatrix();
            graphics.pose().translate(x, y);
            graphics.pose().scale(scale, scale);
            graphics.text(client.font, label, 0, 0, 0xFF000000 | config.colors[entry.type().ordinal()]);
            graphics.pose().popMatrix();
        }
    }
}

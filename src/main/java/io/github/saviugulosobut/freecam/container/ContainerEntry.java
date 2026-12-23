package io.github.saviugulosobut.freecam.container;

import net.minecraft.world.phys.AABB;

public record ContainerEntry(ContainerType type, String name, AABB box, boolean visible) {
}

package io.github.saviugulosobut.freecam.container;

import io.github.saviugulosobut.freecam.config.FreecamConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.stream.IntStream;

/** Procura os blocos escolhidos aos poucos, com orçamento por tick. */
final class BlockScanner {
    private static final int SECTIONS_PER_TICK = 8;
    private static final int CHUNKS_PER_TICK = 32;
    private static final int MAX_PER_CHUNK = 128;

    private final Map<ChunkPos, List<ContainerEntry>> results = new HashMap<>();
    private final ArrayDeque<ChunkPos> queue = new ArrayDeque<>();
    private final Set<Block> targets = new HashSet<>();
    private List<String> selected = List.of();
    private Level lastLevel;

    void clear() {
        results.clear();
        queue.clear();
        targets.clear();
        selected = List.of();
        lastLevel = null;
    }

    void tick(Level level, Map<ChunkPos, LevelChunk> chunks, FreecamConfig config, Vec3 eye, double range) {
        if (level != lastLevel || !selected.equals(config.customBlocks)) {
            clear();
            lastLevel = level;
            selected = List.copyOf(config.customBlocks);
            for (String id : selected) {
                Identifier key = Identifier.tryParse(id);
                if (key != null) {
                    BuiltInRegistries.BLOCK.getOptional(key).ifPresent(targets::add);
                }
            }
        }
        if (targets.isEmpty()) {
            return;
        }
        if (queue.isEmpty()) {
            results.keySet().retainAll(chunks.keySet());
            chunks.values().stream()
                    .filter(chunk -> distanceSq(chunk, eye) <= range * range)
                    .sorted(Comparator.comparingDouble(chunk -> distanceSq(chunk, eye)))
                    .forEach(chunk -> queue.add(chunk.getPos()));
        }
        int sections = 0;
        for (int i = 0; i < CHUNKS_PER_TICK && sections < SECTIONS_PER_TICK && !queue.isEmpty(); i++) {
            LevelChunk chunk = chunks.get(queue.poll());
            if (chunk != null && chunk.getLevel() == level) {
                sections += scan(level, chunk, config, eye.y);
            }
        }
    }

    private int scan(Level level, LevelChunk chunk, FreecamConfig config, double eyeY) {
        List<ContainerEntry> found = new ArrayList<>();
        LevelChunkSection[] sections = chunk.getSections();
        int[] order = IntStream.range(0, sections.length)
                .boxed()
                .sorted(Comparator.comparingDouble((Integer s) -> Math.abs(
                        SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(s)) + 8 - eyeY)))
                .mapToInt(Integer::intValue)
                .toArray();
        int scanned = 0;
        for (int n = 0; n < order.length && found.size() < MAX_PER_CHUNK; n++) {
            int index = order[n];
            LevelChunkSection section = sections[index];
            if (section.hasOnlyAir() || !section.maybeHas(state -> targets.contains(state.getBlock()))) {
                continue;
            }
            scanned++;
            int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
            for (int i = 0; i < 4096 && found.size() < MAX_PER_CHUNK; i++) {
                int x = i & 15;
                int z = (i >> 4) & 15;
                int y = i >> 8;
                BlockState state = section.getBlockState(x, y, z);
                if (!targets.contains(state.getBlock())) {
                    continue;
                }
                BlockPos pos = new BlockPos(chunk.getPos().getMinBlockX() + x, baseY + y,
                        chunk.getPos().getMinBlockZ() + z);
                if (!alreadyContainer(level, chunk, pos, state, config)) {
                    found.add(new ContainerEntry(ContainerType.BLOCK, state.getBlock().getName().getString(),
                            new AABB(pos), true));
                }
            }
        }
        results.put(chunk.getPos(), found);
        return scanned;
    }

    private static boolean alreadyContainer(Level level, LevelChunk chunk, BlockPos pos, BlockState state,
                                            FreecamConfig config) {
        if (!state.hasBlockEntity()) {
            return false;
        }
        BlockEntity blockEntity = chunk.getBlockEntities().get(pos);
        ContainerEntry entry = blockEntity == null ? null : ContainerDetector.detect(level, blockEntity);
        return entry != null && (config.espCategories[entry.type().ordinal()]
                || config.radarCategories[entry.type().ordinal()]);
    }

    List<ContainerEntry> nearest(Vec3 eye, double range, int limit) {
        List<ContainerEntry> list = new ArrayList<>();
        for (List<ContainerEntry> chunkResults : results.values()) {
            for (ContainerEntry entry : chunkResults) {
                if (entry.box().getCenter().distanceToSqr(eye) <= range * range) {
                    list.add(entry);
                }
            }
        }
        list.sort(Comparator.comparingDouble(e -> e.box().getCenter().distanceToSqr(eye)));
        return list.size() > limit ? list.subList(0, limit) : list;
    }

    private static double distanceSq(LevelChunk chunk, Vec3 eye) {
        double dx = chunk.getPos().getMiddleBlockX() - eye.x;
        double dz = chunk.getPos().getMiddleBlockZ() - eye.z;
        double d = Math.max(0, Math.sqrt(dx * dx + dz * dz) - 12);
        return d * d;
    }
}

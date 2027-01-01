package de.lyserra.zahnmark.tube;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Finds the stations a station's tubes lead to. Tubes only count while they run through loaded chunks. */
public final class TubeNetwork {
    public static final int MAX_TUBES = 2048;
    public static final int MAX_STATIONS = 8;

    private TubeNetwork() {
    }

    /** Other stations reachable from the one at {@code station}, with the number of tube pieces in between. */
    public static Map<BlockPos, Integer> reachable(ServerLevel level, BlockPos station) {
        Map<BlockPos, Integer> found = new LinkedHashMap<>();
        BlockPos start = station.above();
        if (!level.isLoaded(start) || !(level.getBlockState(start).getBlock() instanceof PneumaticTubeBlock)) {
            return found;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        ArrayDeque<Integer> distances = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        distances.add(1);
        while (!queue.isEmpty() && seen.size() <= MAX_TUBES && found.size() < MAX_STATIONS) {
            BlockPos tube = queue.poll();
            int distance = distances.poll();
            BlockPos below = tube.below();
            if (!below.equals(station) && level.isLoaded(below) && level.getBlockEntity(below) instanceof TubeStationBlockEntity) {
                found.putIfAbsent(below, distance);
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = tube.relative(direction);
                if (level.isLoaded(next) && level.getBlockState(next).getBlock() instanceof PneumaticTubeBlock && seen.add(next)) {
                    queue.add(next.immutable());
                    distances.add(distance + 1);
                }
            }
        }
        return found;
    }
}

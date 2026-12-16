package dev.lightoftheworld.faith;

import dev.lightoftheworld.Config;
import dev.lightoftheworld.LightOfTheWorld;
import dev.lightoftheworld.block.ModBlocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.Structure;

/**
 * Where the churches are. A place counts as "inside a church" when a Church Altar is close by
 * (every generated church has one, and players can build their own church around a crafted altar).
 */
public final class Church {

    /** All church structures (stone church, timber church, desert church, cathedral). */
    public static final TagKey<Structure> TAG = TagKey.of(RegistryKeys.STRUCTURE, LightOfTheWorld.id("churches"));

    private Church() {
    }

    /** The nearest Church Altar, or null. */
    public static BlockPos findAltar(ServerWorld w, BlockPos at) {
        int r = Config.get().churchRadius;
        int ry = Math.max(6, r / 2);
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -ry; dy <= ry; dy++) {
                    m.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
                    if (!w.isChunkLoaded(m.getX() >> 4, m.getZ() >> 4)) continue;
                    if (w.getBlockState(m).isOf(ModBlocks.CHURCH_ALTAR)) {
                        double d = m.getSquaredDistance(at);
                        if (d < bestD) {
                            bestD = d;
                            best = m.toImmutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    public static boolean isInChurch(ServerWorld w, BlockPos at) {
        return findAltar(w, at) != null;
    }

    /** The nearest generated church (searches about 1000 blocks around), or null. */
    public static BlockPos locate(ServerWorld w, BlockPos from) {
        try {
            return w.locateStructure(TAG, from, 64, false);
        } catch (Throwable t) {
            LightOfTheWorld.LOG.warn("Could not search for churches", t);
            return null;
        }
    }
}

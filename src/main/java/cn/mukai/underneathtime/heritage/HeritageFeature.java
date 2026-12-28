package cn.mukai.underneathtime.heritage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Each call is bounded to the central chunk. No cross-chunk loads, tickets or delayed rebuilds. */
final class HeritageFeature extends Feature<NoneFeatureConfiguration> {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    HeritageFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel world = context.level();
        // A command or a live-world invocation must never paste an entire old district.
        if (!(world instanceof WorldGenRegion region)) return false;
        int id = Heritage.city(world.getLevel());
        if (id == 0) return false;
        var origin = region.getCenter();
        TownPlan.Parcel parcel = TownPlan.get(id).chunks.get(origin.toLong());
        if (parcel == null) return false;
        if (!(world.getChunk(origin.x, origin.z) instanceof ProtoChunk chunk)) return false;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (TownPlan.Column column : parcel.columns) {
            if (column == null) continue;
            int x = column.x(), z = column.z();
            int high = column.top();
            if (column.clearTo() > high) {
                // Only the decks are open to the sky. The station and meeting room are sealed
                // volumes at 193 and 12, respectively, with the ordinary landscape intact.
                int surface = world.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                high = Math.max(high, Math.min(column.clearTo(), surface));
            }
            high = Math.min(high, world.getMaxBuildHeight() - 1);
            for (int y = Math.max(column.bottom(), world.getMinBuildHeight()); y <= high; y++) {
                pos.set(x, y, z);
                BlockState wanted = y <= column.top() ? column.states()[y - column.bottom()] : AIR;
                BlockState present = chunk.getBlockState(pos);
                if (present == wanted || (wanted.isAir() && present.isAir())) continue;
                world.setBlock(pos, wanted, FLAGS);
            }
        }
        // Replace the temporary DUMMY tags installed by WorldGenRegion with ordinary waxed
        // vanilla signs. No network callbacks or ServerLevel mutations on the generation thread.
        for (TownPlan.Notice notice : parcel.signs.values()) {
            if (chunk.getBlockState(notice.pos()).hasBlockEntity()) {
                chunk.setBlockEntityNbt(notice.tag().copy());
            }
        }
        return true;
    }
}

package cn.mukai.underneathtime.heritage;

import cn.mukai.underneathtime.Transit;
import cn.mukai.underneathtime.UnderneathTime;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Entry points for the travel book and for tools which must respect the historic districts. */
public final class Heritage {
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, UnderneathTime.ID);

    private Heritage() {}

    public static void init(IEventBus modBus) {
        FEATURES.register("heritage", HeritageFeature::new);
        FEATURES.register(modBus);
        MinecraftForge.EVENT_BUS.register(CityProtection.class);
        MinecraftForge.EVENT_BUS.register(NoticeBoard.class);
    }

    static int city(Level level) {
        var key = level.dimension().location();
        if (!UnderneathTime.ID.equals(key.getNamespace())) return 0;
        return switch (key.getPath()) {
            case "world" -> 1;
            case "world_normal" -> 2;
            case "world_dev" -> 3;
            default -> 0;
        };
    }

    public static boolean protectedAt(Level level, BlockPos pos) {
        int id = city(level);
        return id != 0 && TownPlan.get(id).protects(pos);
    }

    /**
     * Only load the landing chunk. The other pieces are generated as each chunk reaches FEATURES.
     * Never paste the city over an old save, an administrator's edits or a player's builds.
     */
    public static BlockPos prepare(ServerLevel level, int city) {
        if (city(level) != city) throw new IllegalArgumentException("Mismatched city and dimension");
        var spawn = TownPlan.get(city).arrival;
        level.getChunkAt(spawn);
        if (!level.getBlockState(spawn.below(2)).is(Blocks.LODESTONE)) {
            UnderneathTime.LOG.warn("No original landing marker at {} in {}. Existing terrain left intact.",
                    spawn, level.dimension().location());
        }
        BlockPos safe = Transit.safe(level, spawn);
        // The book performs the last collision check before payment, also in a pre-existing world.
        return safe == null ? spawn : safe;
    }
}

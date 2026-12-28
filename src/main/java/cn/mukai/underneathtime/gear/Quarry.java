package cn.mukai.underneathtime.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * MineBlock runs on the real item before removal. Vanilla then generates drops with
 * a copy. Pair these by player/level/tick/position/state, once, and ignore simulated
 * loot tables (e.g. recipe viewers). Neighbours run through vanilla and Forge again.
 */
final class Quarry {
    record Strike(ServerPlayer player, ServerLevel level, long tick, ItemStack pick,
                  BlockState state, BlockPos pos, Direction.Axis axis, boolean extra) {}
    private static final Map<ServerPlayer, Strike> ATTEMPTS = new HashMap<>();
    private static final ArrayDeque<Strike> PENDING = new ArrayDeque<>();
    private static boolean expanding;

    private Quarry() {}

    static void afterMine(ServerPlayer player, ItemStack stack, BlockState state, BlockPos pos) {
        if (player instanceof FakePlayer || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL
                || player.getMainHandItem() != stack || !state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || state.hasBlockEntity() || Dial.wornOut(stack)) return;
        ServerLevel level = player.serverLevel();
        if (!level.getServer().isSameThread()) return;
        Vec3 look = player.getLookAngle();
        Direction.Axis axis = Direction.getNearest(look.x, look.y, look.z).getAxis();
        ATTEMPTS.put(player, new Strike(player, level, level.getGameTime(), stack, state, pos.immutable(), axis, expanding));
    }

    static Strike claim(LootContext context) {
        if (!context.getLevel().getServer().isSameThread() ||
                !(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player)) return null;
        Strike strike = ATTEMPTS.get(player);
        if (strike == null || context.getLevel() != strike.level || strike.tick != strike.level.getGameTime()
                || strike.pick != player.getMainHandItem()
                || context.getParamOrNull(LootContextParams.BLOCK_STATE) != strike.state) return null;
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        if (origin == null || !strike.pos.equals(BlockPos.containing(origin))
                || tool == null || Dial.mount(tool) != Mount.PICKAXE) return null;
        ATTEMPTS.remove(player);
        if (!strike.extra && !player.isShiftKeyDown() && Dial.powered(strike.pick)
                && Dial.circuit(strike.pick).has(Rune.WIDTH)) PENDING.addLast(strike);
        return strike;
    }

    static void flush(MinecraftServer server) {
        expanding = true;
        try {
            while (!PENDING.isEmpty()) {
                Strike strike = PENDING.removeFirst();
                if (strike.level.getServer() == server) expand(strike);
            }
        } finally {
            clear();
        }
    }

    static void clear() {
        expanding = false;
        ATTEMPTS.clear();
        PENDING.clear();
    }

    private static void expand(Strike hit) {
        ServerPlayer player = hit.player;
        ServerLevel level = hit.level;
        ItemStack pick = hit.pick;
        if (!player.isAlive() || player.isRemoved() || player.serverLevel() != level || player.isShiftKeyDown()
                || !level.isLoaded(hit.pos) || level.getBlockState(hit.pos) == hit.state) return;
        int grade = Dial.circuit(pick).grade(Rune.WIDTH);
        if (grade == 0) return;
        for (int d = grade == 3 ? -1 : 0; d <= (grade == 3 ? 1 : 0); d++) {
            for (int u = grade > 1 ? -1 : 0; u <= (grade > 1 ? 1 : 0); u++) {
                for (int v = -1; v <= 1; v++) {
                    if (d == 0 && u == 0 && v == 0) continue;
                    if (!Dial.powered(pick) || player.getMainHandItem() != pick || Dial.charge(pick) < 5
                            || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) return;
                    BlockPos pos = switch (hit.axis) {
                        case X -> hit.pos.offset(d, v, u);
                        case Y -> hit.pos.offset(u, d, v);
                        case Z -> hit.pos.offset(u, v, d);
                    };
                    if (!level.isLoaded(pos) || !player.canReach(pos, 1.0)
                            || !level.mayInteract(player, pos) || !level.getWorldBorder().isWithinBounds(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state != hit.state || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0
                            || !state.canHarvestBlock(level, pos, player)) continue;
                    if (!Dial.spend(pick, 5)) return;
                    if (!player.gameMode.destroyBlock(pos) || level.getBlockState(pos) == state) {
                        Dial.earn(pick, 5);
                        if (!Dial.powered(pick) && !Dial.wornOut(pick)) Dial.toggle(pick);
                    }
                }
            }
        }
    }
}

package cn.mukai.underneathtime.test;

import cn.mukai.underneathtime.Market;
import cn.mukai.underneathtime.Story;
import cn.mukai.underneathtime.Transit;
import cn.mukai.underneathtime.UnderneathTime;
import cn.mukai.underneathtime.heritage.Heritage;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static cn.mukai.underneathtime.TimeLedger.balance;
import static cn.mukai.underneathtime.TimeLedger.data;

/** Exercises real generated signs through ServerPlayerGameMode and Forge's interaction hooks. */
@GameTestHolder(UnderneathTime.ID)
@PrefixGameTestTemplate(false)
public final class TownTests {
    private static final class Visitor extends FakePlayer {
        BlockPos requested;

        Visitor(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "TownVisitor"));
            gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
            data(this).putInt("role", 1);
            data(this).putLong("balance", 40000);
        }

        @Override
        public void teleportTo(ServerLevel level, double x, double y, double z, float yaw, float pitch) {
            // Forge FakePlayerNetHandler drops the teleport packet. Capture its server destination.
            requested = BlockPos.containing(x, y, z);
            super.teleportTo(level, x, y, z, yaw, pitch);
        }
    }

    private static void use(GameTestHelper h, Visitor p, BlockPos sign, Direction face) {
        var level = p.serverLevel();
        h.assertTrue(level.getBlockEntity(sign) instanceof SignBlockEntity s && s.isWaxed(),
                "Missing or editable city sign at " + sign);
        h.assertTrue(Heritage.protectedAt(level, sign), "Sign outside protected footprint");
        var hit = new BlockHitResult(Vec3.atCenterOf(sign), face, sign, false);
        var result = p.gameMode.useItemOn(p, level, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(result.consumesAction(), "No board handler at " + sign);
    }

    @GameTest(template = "empty", timeoutTicks = 3000, batch = "towns")
    public static void posted_prices_and_confirmation(GameTestHelper h) {
        var level = h.getLevel().getServer().getLevel(Transit.WORLDS.get(1));
        var p = new Visitor(level);
        var buy = new BlockPos(26, 110, 378);
        var sell = new BlockPos(0, 110, 372);
        p.setPos(Vec3.atBottomCenterOf(buy.west(2).below()));
        use(h, p, buy, Direction.WEST);
        h.assertTrue(balance(p) == 40000 && p.getInventory().countItem(Items.COBBLESTONE) == 0,
                "A quote must not charge the player");
        h.runAfterDelay(8, () -> {
            use(h, p, buy, Direction.WEST);
            h.assertTrue(balance(p) == 40000 - 732 && p.getInventory().countItem(Items.COBBLESTONE) == 64,
                    "Historic cobblestone receipt must be 64 for 12m12s");
            h.assertTrue(Story.has(data(p), "buy") && Story.has(data(p), "trade"), "Missing buy progress");
            p.setPos(Vec3.atBottomCenterOf(sell.east(2).below()));
            p.getInventory().setItem(1, new ItemStack(Items.COAL, 7));
            p.getInventory().setItem(2, new ItemStack(Items.COAL, 9));
            int quota = Market.quota(data(p));
            use(h, p, sell, Direction.EAST);
            h.runAfterDelay(8, () -> {
                use(h, p, sell, Direction.EAST);
                h.assertTrue(balance(p) == 40000 - 732 + 180 && p.getInventory().countItem(Items.COAL) == 0,
                        "Two coal stacks should settle once");
                h.assertTrue(Story.has(data(p), "sell") && Market.quota(data(p)) == quota - 180,
                        "Resale must share the market budget");
                data(p).putLong("balance", 732);
                p.setPos(Vec3.atBottomCenterOf(buy.west(2).below()));
                use(h, p, buy, Direction.WEST);
                h.runAfterDelay(8, () -> {
                    use(h, p, buy, Direction.WEST);
                    h.assertTrue(balance(p) == 732 && p.getInventory().countItem(Items.COBBLESTONE) == 64,
                            "The last second must be retained at a historic shop");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 3000, batch = "towns")
    public static void orbital_board_round_trip(GameTestHelper h) {
        var level = h.getLevel().getServer().getLevel(Transit.WORLDS.get(3));
        var p = new Visitor(level);
        var gate = new BlockPos(609, 109, 278);
        var dock = new BlockPos(779, 194, 198);
        p.setPos(Vec3.atBottomCenterOf(gate));
        use(h, p, new BlockPos(611, 110, 278), Direction.WEST);
        h.assertTrue(dock.equals(p.requested) && balance(p) == 40000, "Station hop did not land at its free dock");
        h.assertTrue(dock.equals(Transit.safe(level, dock)), "Unsafe pressure cabin");
        p.setPos(Vec3.atBottomCenterOf(dock));
        use(h, p, new BlockPos(781, 195, 200), Direction.NORTH);
        h.assertTrue(dock.equals(p.requested), "Local cooldown was bypassed");
        h.runAfterDelay(24, () -> {
            use(h, p, new BlockPos(781, 195, 200), Direction.NORTH);
            h.assertTrue(gate.equals(p.requested) && balance(p) == 40000, "East-gate round trip must be free");
            h.succeed();
        });
    }
}

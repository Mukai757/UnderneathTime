package cn.mukai.underneathtime.heritage;

import cn.mukai.underneathtime.Story;
import cn.mukai.underneathtime.Transit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import static cn.mukai.underneathtime.TimeLedger.*;

public final class NoticeBoard {
    private record Reading(String name, int tick) {}
    // Server-thread input state only. No per-session cooldowns in the player's saved account.
    private static final Set<ServerPlayer> ON_PLATE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<ServerPlayer, Reading> LAST_READING = new WeakHashMap<>();

    private NoticeBoard() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void read(PlayerInteractEvent.RightClickBlock e) {
        var level = e.getLevel();
        int id = Heritage.city(level);
        if (id == 0) return;
        TownPlan.Notice sign = TownPlan.get(id).sign(e.getPos());
        if (sign == null || !(level.getBlockEntity(e.getPos()) instanceof SignBlockEntity)) return;
        // The vanilla server packet is still sent when a player holds a block in the main hand.
        if (level.isClientSide) {
            e.setUseItem(Event.Result.DENY);
            e.setUseBlock(Event.Result.ALLOW);
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p)
                || !p.isAlive() || p.isSpectator() || !e.getPos().closerToCenterThan(p.position(), 7)) return;

        String[] args = sign.action();
        switch (args[0]) {
            case "travel" -> Transit.open(p);
            case "field" -> wilderness(p, id);
            case "to_two" -> LegacyMarket.portal(p, sign.pos());
            case "buy", "sell" -> LegacyMarket.trade(p, sign);
            case "jump" -> local(p, args);
            case "" -> {}
            default -> memory(p, args[0]);
        }
    }

    private static boolean canMove(ServerPlayer p) {
        if (p.isPassenger() || p.isSleeping() || p.isChangingDimension()) return false;
        return p.serverLevel().getGameTime() >= data(p).getLong("utLocalCooldown");
    }

    private static void cool(ServerPlayer p) {
        data(p).putLong("utLocalCooldown", p.serverLevel().getGameTime() + 20);
    }

    private static void local(ServerPlayer p, String[] args) {
        if (!canMove(p)) return;
        BlockPos dest = new BlockPos(Integer.parseInt(args[1]), Integer.parseInt(args[2]), Integer.parseInt(args[3]));
        ServerLevel l = p.serverLevel();
        l.getChunkAt(dest);
        // Do not use the book's natural-surface fallback to leave a sealed lab or enter a mountain.
        if (!dest.equals(Transit.safe(l, dest))) {
            tell(p, "接驳点被挡住了。请从中转站返回。");
            return;
        }
        float yaw = dest.getX() == 609 ? -90 : dest.getX() == 856 ? 90 : 0;
        if (!Transit.move(p, l, dest, yaw)) return;
        cool(p);
        if (args.length > 4 && !args[4].isBlank()) memory(p, args[4]);
    }

    /** One guaranteed nearby chunk, plus already loaded alternatives. No cross-world ticket loop. */
    private static void wilderness(ServerPlayer p, int id) {
        if (!canMove(p)) return;
        ServerLevel level = p.serverLevel();
        BlockPos start = TownPlan.get(id).arrival;
        int radius = switch (id) { case 1 -> 66; case 2 -> 68; default -> 89; };
        BlockPos water = null;
        boolean loaded = false;
        for (Direction d : new Direction[]{Direction.NORTH, Direction.EAST, Direction.WEST, Direction.SOUTH}) {
            BlockPos probe = start.relative(d, radius);
            if (!level.getWorldBorder().isWithinBounds(probe)) continue;
            int cx = probe.getX() >> 4, cz = probe.getZ() >> 4;
            if (loaded && !level.hasChunk(cx, cz)) continue;
            level.getChunkAt(probe);
            loaded = true;
            for (int i = 1; i < 16; i += 3) for (int j = 1; j < 16; j += 3) {
                BlockPos dest = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        new BlockPos((cx << 4) + i, 0, (cz << 4) + j));
                if (Heritage.protectedAt(level, dest) || !level.getWorldBorder().isWithinBounds(dest)
                        || !level.getBlockState(dest).isAir() || !level.getBlockState(dest.above()).isAir()) continue;
                var floor = level.getBlockState(dest.below());
                if (floor.getFluidState().is(FluidTags.WATER) && level.getFluidState(dest.below(2)).is(FluidTags.WATER)) {
                    if (water == null) water = dest;
                    continue;
                }
                if (!floor.isFaceSturdy(level, dest.below(), Direction.UP) || floor.is(Blocks.CACTUS)
                        || floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)) continue;
                if (!Transit.move(p, level, dest, 0)) continue;
                cool(p);
                tell(p, "§a已免费抵达城外 " + dest.toShortString() + "。可用时之书返城。");
                return;
            }
        }
        // Ocean seeds need a safe exit as well. Only open air above two water blocks qualifies.
        if (water != null) {
            p.teleportTo(level, water.getX() + .5, water.getY() + .05, water.getZ() + .5, 0, 0);
            p.fallDistance = 0;
            p.setDeltaMovement(0, 0, 0);
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 900, 0, false, false));
            cool(p);
            tell(p, "§b附近是海洋。已抵达水面，获得 45 秒水下呼吸。可用时之书返城。");
        } else {
            tell(p, "野外暂未找到安全落点。请稍后重试，或从时之书折返。");
        }
    }

    @SubscribeEvent
    public static void plate(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (!p.isAlive() || p.isSpectator() || Heritage.city(p.level()) != 3) {
            if (!ON_PLATE.isEmpty()) ON_PLATE.remove(p);
            return;
        }
        BlockPos pos = p.blockPosition();
        String action = TownPlan.get(3).plates.get(pos);
        if (action == null || !p.level().getBlockState(pos).is(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE)) {
            if (!ON_PLATE.isEmpty()) ON_PLATE.remove(p);
            return;
        }
        if (ON_PLATE.add(p)) memory(p, action);
    }

    private static void memory(ServerPlayer p, String name) {
        // Repeated use packets while holding the button should not flood chat or play a chime loop.
        if (!name.equals("old_plate")) {
            Reading prior = LAST_READING.put(p, new Reading(name, p.tickCount));
            if (prior != null && prior.name().equals(name) && p.tickCount - prior.tick() < 8) return;
        }
        String text = switch (name) {
            case "old_plate" -> "§6旧影 Ⅰ · 东门踏板§r\n2018 年 7 月 9 日，14:24:45。一个人站在 615,66,263，手里还拿着木牌。这次换你踩了。";
            case "old_station" -> "§b旧影 Ⅱ · 空间站会议室§r\n小地图只留下这一处具名坐标，411,13,176。会议已散，靠门的椅子一直没有归位。";
            case "old_balloon" -> "§d旧影 Ⅲ · 黑紫伞下§r\n2018 年 7 月 8 日，22:34:20。海晶灯照着砂地，矿车停在格子伞下。有人站在四格外，按下了截图键。";
            case "plate_hint" -> "§e东门旧照§r\n沿着蓝道走到东门，进入拱门前向左转。贴着砖墙找那块金色踏板。";
            case "receipt" -> "§6旧账册 · 2018 年 7 月 9 日§r\n圆石一组 12 分 12 秒，原木一组 15 小时，骨头一组 1 天 1 小时，末影珍珠 16 颗 5 天。旧账只写 LOG_2，两种原木沿用同价。";
            case "archive_two" -> "§b传送牌存根§r\n旧渡口的目的地写着 world_normal 和 -134,71,189。城随岩台升高了 38 格，脚下的横纵坐标仍和从前一样。";
            case "mine_story" -> "§6矿港剪报§r\n2017 年 5 月的更新日志说，一世界主城即将拆除。矿工们于是商量好，把最后一班运矿车留在这里。";
            case "port_story" -> "§6驳船日志§r\n船员按秒领薪。最后一位领航员把发条多拧了一圈，够这艘船在港里悬到今天。";
            case "glass_story" -> "§d温室手记§r\n试着在白昼标下晶簇的影子。入夜后，月光会在同一道刻槽上留下第二道影子。";
            case "clock_story" -> "§6授时员手记§r\n有人领了八小时，从矿洞出来时还剩七小时五十九分。他说第一分钟最值钱，那时他连明天都还没有。";
            case "clock_end" -> "§6钟楼夹页§r\n关服前，有人连着地图把整台世界寄了出去。他写道，等你再开一次服，我们总还有一次天亮。";
            case "sundial" -> "§e日晷碑铭§r\n太阳走过一小格，背包里的钟就少一秒。等矿车卸完货，你会知道这一秒究竟值多少。";
            case "toll_story", "time_fare" -> "§b渡船存根§r\n旧牌上写 6:0:0。站在传送牌上方两格，就能用六小时换一次抵达。现在先看资格，免票时不扣款。";
            case "law" -> "§6旧城公约 · 2017 年 7 月§r\n旧规则把时间和建筑都看作财产。三座主城沿用公共设施保护，城外可以搭建自己的工坊。";
            case "vessel" -> "§e储存器说明§r\n早年的商店出售容量一天的时间储存器。把它与工具合成，就能把口袋里的时间交给一把镐。";
            case "six_mines" -> "§6六矿加工间§r\n矿样按颜色排列。交货只收未改名的普通物资，回收额度在线时慢慢恢复。";
            case "compass" -> "§b四相环城§r\n金路向西，沿街是紫珀商行。蓝路向东，过门前看左手的踏板，右手两块牌子是免费接驳。绿路指北，红路指南。";
            case "orbit_story", "east_story" -> "§b星港值班簿§r\n东门内，612,109,278 通轨道站，从主舱换乘会议室。再往南五格，是去沙庭东农庄的快线。";
            case "torch_story" -> "§6西归炬§r\n旧城的灯一共亮过多少次，谁也不知道。只有最后一次亮灯的人记得在哪里取下火把。";
            case "green_story", "north_story" -> "§a北径记§r\n同一条光线，昨天先经过翠绿的塔，今天先经过你。用脚步记录它，就有了第一份时刻表。";
            case "rail_story" -> "§a绿轨末班车§r\n去往昨天的车已停驶。时刻表上只剩下一行，写着明天的车票可以今天买吗？";
            case "workshop", "tiny_harbor" -> "§e行匠笔记§r\n工匠沿着红路来，沿着金路走。想从矿石里榨出几分钟，先把普通货物和有名字的纪念品分开。";
            case "lab_story" -> "§d研究所摘录§r\n旧设想里，科学家把世界抽象成可改写的数据。时空越不稳定，前方的收获与代价就越难预料。";
            case "model_story" -> "§e模型馆§r\n眼前的展台沿用了旧地图里的木地板与五处基座。等你亲自走到东门，试着找出它们的原型。";
            case "station_story", "science_story" -> "§b轨道站§r\n十字主舱仍在原来的高空。回主舱中央，面向南侧，在两块发光的牌子中选择下一站。";
            case "star_view" -> "§b北观景窗§r\n雪落在石英外壳上，盖住一排设备。再高一点，连风都听不见了。";
            case "launch" -> "§b发射井§r\n最后一次点火倒数至三秒时，控制员忽然问，谁愿意替大家支付这三秒？";
            case "farm_story", "tea_story" -> "§6沙庭来信§r\n夜里来吧。屋脊下没有月亮，却有海晶灯照着旧砂地。别错过西南角那把黑紫格子伞。";
            default -> "";
        };
        if (text.isEmpty()) return;
        p.sendSystemMessage(Component.literal(text));
        boolean souvenir = name.equals("old_station") || name.equals("old_plate") || name.equals("old_balloon");
        if (souvenir && isActive(p)) Story.signal(p, name);
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .65F, souvenir ? 1.15F : .8F);
        if (souvenir) p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1,
                p.getZ(), 45, .65, .65, .65, .04);
    }
}

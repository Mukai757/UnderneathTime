package cn.mukai.underneathtime.heritage;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.BonemealEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** City rules do not apply outside the archived volume, to flight paths or to normal dimensions. */
public final class CityProtection {
    private CityProtection() {}

    private static boolean admin(Entity actor) {
        return actor instanceof Player p && p.isCreative() && p.hasPermissions(2);
    }

    private static boolean inside(LevelAccessor world, BlockPos p) {
        return world instanceof Level level && Heritage.protectedAt(level, p);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void breaking(BlockEvent.BreakEvent e) {
        if (inside(e.getLevel(), e.getPos()) && !admin(e.getPlayer())) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void placing(BlockEvent.EntityPlaceEvent e) {
        if (admin(e.getEntity()) || !(e.getLevel() instanceof Level level) || Heritage.city(level) == 0) return;
        if (Heritage.protectedAt(level, e.getPos())) {
            e.setCanceled(true);
        } else if (e instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (var snapshot : multi.getReplacedBlockSnapshots()) {
                if (Heritage.protectedAt(level, snapshot.getPos())) {
                    e.setCanceled(true);
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public static void explosion(ExplosionEvent.Detonate e) {
        int id = Heritage.city(e.getLevel());
        if (id != 0) e.getAffectedBlocks().removeIf(TownPlan.get(id)::protects);
    }

    @SubscribeEvent
    public static void piston(PistonEvent.Pre e) {
        if (!(e.getLevel() instanceof Level level)) return;
        int id = Heritage.city(level);
        if (id == 0) return;
        TownPlan plan = TownPlan.get(id);
        var head = e.getFaceOffsetPos();
        var dir = e.getDirection();
        if (plan.protects(head) || plan.protects(e.getPos())) {
            e.setCanceled(true);
            return;
        }
        // A vanilla piston cannot reach more than twelve blocks. Skip remote machinery.
        if (plan.parcel(head) == null && plan.parcel(head.relative(dir, 12)) == null) return;
        var helper = e.getStructureHelper();
        if (helper == null || !helper.resolve()) return;
        var shift = e.getPistonMoveType() == PistonEvent.PistonMoveType.EXTEND ? dir : dir.getOpposite();
        for (BlockPos pos : helper.getToPush()) {
            if (plan.protects(pos) || plan.protects(pos.relative(shift))) {
                e.setCanceled(true);
                return;
            }
        }
        if (helper.getToDestroy().stream().anyMatch(plan::protects)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void molten(BlockEvent.FluidPlaceBlockEvent e) {
        if (inside(e.getLevel(), e.getPos())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void bucket(FillBucketEvent e) {
        if (e.getTarget() instanceof BlockHitResult hit && !admin(e.getEntity())
                && (inside(e.getLevel(), hit.getBlockPos()) ||
                    inside(e.getLevel(), hit.getBlockPos().relative(hit.getDirection())))) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void crops(BlockEvent.FarmlandTrampleEvent e) {
        if (inside(e.getLevel(), e.getPos())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void fertilizer(BonemealEvent e) {
        if (!admin(e.getEntity()) && inside(e.getLevel(), e.getPos())) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void toolUse(PlayerInteractEvent.RightClickBlock e) {
        if (!inside(e.getLevel(), e.getPos()) || admin(e.getEntity())) return;
        if (e.getLevel().getBlockEntity(e.getPos()) instanceof net.minecraft.world.level.block.entity.SignBlockEntity) return;
        Item item = e.getItemStack().getItem();
        if (item instanceof BucketItem || item instanceof AxeItem || item instanceof HoeItem ||
            item instanceof ShovelItem || item instanceof ShearsItem || item instanceof FlintAndSteelItem ||
            item instanceof FireChargeItem || item instanceof HoneycombItem || item instanceof HangingEntityItem ||
            item instanceof ArmorStandItem || item instanceof BoatItem || item instanceof MinecartItem ||
            item instanceof DyeItem || item instanceof BoneMealItem || item instanceof BlockItem) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void griefing(EntityMobGriefingEvent e) {
        Entity mob = e.getEntity();
        if (mob != null && inside(mob.level(), mob.blockPosition())) e.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void spawn(MobSpawnEvent.PositionCheck e) {
        if (!(e.getEntity() instanceof Enemy)) return;
        MobSpawnType reason = e.getSpawnType();
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.PATROL &&
                reason != MobSpawnType.CHUNK_GENERATION && reason != MobSpawnType.REINFORCEMENT) return;
        if (Heritage.protectedAt(e.getLevel().getLevel(), BlockPos.containing(e.getX(), e.getY(), e.getZ())))
            e.setResult(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void peacefulExchange(LivingAttackEvent e) {
        if (e.getEntity() instanceof Player target && e.getSource().getEntity() instanceof Player attacker
                && target != attacker && (inside(target.level(), target.blockPosition())
                || inside(attacker.level(), attacker.blockPosition()))) e.setCanceled(true);
    }
}

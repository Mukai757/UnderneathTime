package cn.mukai.underneathtime.gear;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.GrindstoneEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** All state-changing hooks run on the logical server. BreakSpeed is predictive on both sides. */
public final class GearEvents {
    private GearEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player
                && !player.isSpectator() && player.isAlive() && player.tickCount % 20 == 0) {
            Armour.pulse(player);
        }
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Quarry.flush(event.getServer());
            Melee.echoes(event.getServer());
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        Melee.clear();
        Armour.clear();
        Quarry.clear();
    }

    @SubscribeEvent
    public static void speed(PlayerEvent.BreakSpeed event) {
        ItemStack pick = event.getEntity().getMainHandItem();
        if (Dial.mount(pick) == Mount.PICKAXE && Dial.powered(pick)
                && pick.isCorrectToolForDrops(event.getState())) {
            event.setNewSpeed((float) (event.getNewSpeed() * Dial.circuit(pick).miningBoost()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0) return;
        if (event.getEntity() instanceof ServerPlayer player) Armour.defend(player, event);
        else Melee.strengthen(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0) return;
        if (event.getEntity() instanceof ServerPlayer player) Armour.convert(player, event);
        else Melee.onDamage(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void kill(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide) Melee.onKill(event);
    }

    @SubscribeEvent
    public static void xp(PlayerXpEvent.XpChange event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isShiftKeyDown() && event.getAmount() > 0)
            Armour.knowledge(player, event);
    }

    @SubscribeEvent
    public static void jump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isShiftKeyDown()) Armour.jump(player);
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Armour.cushion(player, event);
    }

    @SubscribeEvent
    public static void anvil(AnvilUpdateEvent event) {
        if (Gear.isGear(event.getRight()) && Gear.isGear(event.getLeft())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void grind(GrindstoneEvent.OnPlaceItem event) {
        if (Gear.isGear(event.getBottomItem()) && Gear.isGear(event.getTopItem())) event.setCanceled(true);
    }
}

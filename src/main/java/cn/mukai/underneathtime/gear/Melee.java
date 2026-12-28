package cn.mukai.underneathtime.gear;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.UUID;
import java.util.WeakHashMap;

final class Melee {
    private record Chain(ItemStack item, long tick, int streak) {}
    private record Echo(int due, ResourceKey<Level> world, UUID player, UUID target, ItemStack item, float hit) {}
    private enum Strike { DIRECT, RIFT, FIELD }

    private static final WeakHashMap<ServerPlayer, Chain> CHAINS = new WeakHashMap<>();
    private static final ArrayDeque<Echo> QUEUE = new ArrayDeque<>();
    private static Strike strike = Strike.DIRECT;

    private Melee() {}

    static void clear() {
        CHAINS.clear();
        QUEUE.clear();
        strike = Strike.DIRECT;
    }

    /** Only hostile, direct PvE hits count. Dispensers, sweep victims of our own field, and PvP never recurse. */
    private static ServerPlayer attacker(DamageSource source, LivingEntity victim) {
        if (!(victim instanceof Enemy) || !source.is(DamageTypes.PLAYER_ATTACK)
                || !(source.getDirectEntity() instanceof ServerPlayer player)
                || player instanceof FakePlayer || player.isSpectator()) return null;
        ItemStack blade = player.getMainHandItem();
        Mount mount = Dial.mount(blade);
        return mount != null && mount.blade() && !Dial.wornOut(blade) ? player : null;
    }

    static void strengthen(LivingHurtEvent event) {
        if (strike != Strike.DIRECT) return;
        ServerPlayer player = attacker(event.getSource(), event.getEntity());
        if (player == null) return;
        ItemStack blade = player.getMainHandItem();
        if (!Dial.powered(blade)) return;
        Circuit circuit = Dial.circuit(blade);
        double multiplier = circuit.bladeBoost();
        if (circuit.has(Rune.COMBO) && Dial.spend(blade, circuit.grade(Rune.COMBO))) {
            Chain last = CHAINS.get(player);
            long now = player.serverLevel().getGameTime();
            boolean follow = last != null && last.item == blade && now >= last.tick && now - last.tick <= 60;
            int count = !follow ? 0 : Math.min(10, last.streak + (now - last.tick >= 6 ? 1 : 0));
            if (!follow || now - last.tick >= 6) CHAINS.put(player, new Chain(blade, now, count));
            multiplier *= .70 + .10 * count * (.5 + .5 * circuit.level(Rune.COMBO));
            if (count > 0 && (count == 5 || count == 10)) player.displayClientMessage(Implements.text("streak", count), true);
        }
        event.setAmount((float) (event.getAmount() * multiplier));
    }

    static void onDamage(LivingDamageEvent event) {
        if (strike != Strike.DIRECT) return;
        LivingEntity enemy = event.getEntity();
        ServerPlayer player = attacker(event.getSource(), enemy);
        if (player == null) return;
        ItemStack blade = player.getMainHandItem();
        Circuit circuit = Dial.circuit(blade);
        float amount = Math.min(event.getAmount(), Math.max(0, enemy.getHealth()));
        if (amount <= 0) return;
        if (Dial.mount(blade) == Mount.RIFT_DAGGER) {
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), player);
            enemy.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 0), player);
        }
        if (circuit.has(Rune.GREED)) {
            double perPoint = Math.pow(3, circuit.level(Rune.GREED) - 1);
            Dial.earn(blade, (int) Math.min(180, Math.round(Math.min(amount, 20) * perPoint)));
        }
        if (!Dial.powered(blade)) return;

        int launch = circuit.grade(Rune.LAUNCH);
        if (launch > 0 && Dial.spend(blade, launch * 15)) {
            enemy.push(0, .33 + .14 * launch, 0);
            enemy.hurtMarked = true;
        }
        int corrosion = circuit.grade(Rune.CORROSION);
        if (corrosion > 0 && Dial.spend(blade, corrosion * 10)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60 + 20 * corrosion, corrosion - 1), player);
        }
        double fissure = circuit.level(Rune.RIFT);
        if (fissure > 0 && amount < enemy.getHealth() && player.getRandom().nextDouble() < fissure / 3
                && Dial.spend(blade, 1 << (2 * circuit.grade(Rune.RIFT)))) {
            QUEUE.addLast(new Echo(player.serverLevel().getServer().getTickCount() + 12,
                    player.level().dimension(), player.getUUID(), enemy.getUUID(), blade,
                    (float) (amount * .25 * fissure)));
            flash(enemy);
        }

        int field = circuit.grade(Rune.AURA);
        if (field > 0) {
            double radius = field + 1;
            var targets = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                    enemy.getBoundingBox().inflate(radius),
                    e -> e != enemy && e instanceof Enemy && e.isAlive() && !e.isAlliedTo(player)
                            && enemy.distanceToSqr(e) <= radius * radius && player.hasLineOfSight(e));
            targets.sort(Comparator.comparingDouble(other -> other.distanceToSqr(enemy)));
            for (int i = 0; i < Math.min(targets.size(), 5); i++) {
                if (!Dial.spend(blade, 1 << field)) break;
                splash(player, targets.get(i), amount * (.2f + field * .2f), Strike.FIELD);
            }
        }
    }

    static void echoes(MinecraftServer server) {
        int tick = server.getTickCount();
        while (!QUEUE.isEmpty() && tick >= QUEUE.peekFirst().due) {
            Echo echo = QUEUE.removeFirst();
            ServerLevel level = server.getLevel(echo.world);
            ServerPlayer player = server.getPlayerList().getPlayer(echo.player);
            if (level != null && player != null && player.isAlive() && player.serverLevel() == level
                    && !player.isSpectator() && player.getMainHandItem() == echo.item
                    && level.getEntity(echo.target) instanceof LivingEntity enemy && enemy.isAlive()
                    && enemy.distanceToSqr(player) <= 32 * 32) {
                splash(player, enemy, echo.hit, Strike.RIFT);
            }
        }
    }

    private static void splash(ServerPlayer player, LivingEntity target, float damage, Strike kind) {
        Strike saved = strike;
        strike = kind;
        try {
            if (target.hurt(player.damageSources().playerAttack(player), damage)) flash(target);
        } finally {
            strike = saved;
        }
    }

    private static void flash(LivingEntity target) {
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY() + target.getBbHeight() * .5,
                    target.getZ(), 14, .32, .4, .32, .05);
        }
    }

    static void onKill(LivingDeathEvent event) {
        if (strike == Strike.FIELD) return;
        ServerPlayer player = attacker(event.getSource(), event.getEntity());
        if (player == null) return;
        ItemStack blade = player.getMainHandItem();
        Circuit layout = Dial.circuit(blade);
        if (layout.has(Rune.EXECUTION)) {
            Dial.earn(blade, (int) Math.round(layout.level(Rune.EXECUTION) * 40 - 20));
        }
        double tier = layout.level(Rune.CHALLENGE);
        if (tier <= 0) return;
        LivingEntity enemy = event.getEntity();
        boolean boss = enemy instanceof WitherBoss || enemy instanceof EnderDragon;
        if (boss || player.getRandom().nextDouble() < .008) {
            int bonus = Math.min(7200, (int) Math.round(tier * Math.min(1200, enemy.getMaxHealth() * 4)));
            int before = Dial.charge(blade);
            Dial.earn(blade, bonus);
            if (before < Dial.charge(blade)) {
                player.displayClientMessage(Implements.text("bounty", Dial.duration(Dial.charge(blade) - before)), true);
            }
        }
    }
}

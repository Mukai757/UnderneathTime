package cn.mukai.underneathtime.gear;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;

import java.util.WeakHashMap;

final class Armour {
    private static final WeakHashMap<ServerPlayer, Long> RESCUE = new WeakHashMap<>();

    private Armour() {}

    static void clear() { RESCUE.clear(); }

    static void pulse(ServerPlayer player) {
        int pieces = Dial.pieces(player);
        ItemStack main = player.getMainHandItem();
        Mount mount = Dial.mount(main);
        if (mount != null && !mount.armour()) tickDevice(player, main, pieces, false);
        for (ItemStack stack : player.getArmorSlots()) {
            if (Gear.isGear(stack)) tickDevice(player, stack, pieces, true);
        }
        if (pieces == 4 && player.getHealth() <= 6) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            long now = player.serverLevel().getGameTime();
            if (Dial.powered(chest) && now >= RESCUE.getOrDefault(player, 0L) && Dial.spend(chest, 60)) {
                RESCUE.put(player, now + 1800);
                buff(player, MobEffects.REGENERATION, 120, 1);
                buff(player, MobEffects.DAMAGE_RESISTANCE, 120, 0);
                flourish(player);
                player.displayClientMessage(Implements.text("last_light"), true);
            }
        }
    }

    private static void tickDevice(ServerPlayer player, ItemStack item, int pieces, boolean worn) {
        if (!Dial.powered(item)) return;
        Circuit circuit = Dial.circuit(item);
        int price = circuit.cost(item.isEnchanted(), pieces);
        if (!Dial.spend(item, price)) {
            Dial.toggle(item);
            player.displayClientMessage(Implements.text("depleted", item.getHoverName()), true);
            return;
        }
        if (circuit.has(Rune.REPAIR) && item.isDamaged()) {
            int level = circuit.grade(Rune.REPAIR);
            int delay = level == 1 ? 10 : level == 2 ? 5 : 3;
            if (player.tickCount / 20 % delay == 0 && Dial.spend(item, 25 - 5 * level)) {
                item.setDamageValue(Math.max(0, item.getDamageValue() - 1));
            }
        }
        if (!worn) return;
        if (circuit.has(Rune.HASTE)) buff(player, MobEffects.DIG_SPEED, 45, circuit.grade(Rune.HASTE) - 1);
        if (player.isSprinting() && circuit.has(Rune.SPEED))
            buff(player, MobEffects.MOVEMENT_SPEED, 35, circuit.grade(Rune.SPEED) - 1);
        if (player.isShiftKeyDown() && circuit.has(Rune.LANTERN))
            buff(player, MobEffects.NIGHT_VISION, 300, 0);
        if (circuit.has(Rune.PURGE) && player.getRandom().nextDouble() < .08 * circuit.level(Rune.PURGE)) {
            var debuff = player.getActiveEffects().stream()
                    .map(MobEffectInstance::getEffect)
                    .filter(effect -> effect.getCategory() == MobEffectCategory.HARMFUL)
                    .findFirst();
            if (debuff.isPresent() && Dial.spend(item, 9)) player.removeEffect(debuff.get());
        }
        if (circuit.has(Rune.MAGNET)) attract(player, item, 2 * circuit.level(Rune.MAGNET));
    }

    private static void buff(ServerPlayer player, MobEffect effect, int ticks, int amplifier) {
        MobEffectInstance existing = player.getEffect(effect);
        if (existing != null && (existing.getAmplifier() > amplifier
                || existing.getAmplifier() == amplifier && (existing.isInfiniteDuration()
                || existing.getDuration() > ticks - 20))) return;
        player.addEffect(new MobEffectInstance(effect, ticks, amplifier, true, false, false));
    }

    private static void attract(ServerPlayer player, ItemStack chest, double radius) {
        int remaining = 10;
        for (ItemEntity item : player.serverLevel().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(radius), drop -> drop.isAlive() && !drop.hasPickUpDelay())) {
            if (item.getOwner() instanceof Player owner && owner != player) continue;
            if (!player.hasLineOfSight(item) || item.distanceToSqr(player) < 1.0) continue;
            if (!Dial.spend(chest, 3)) break;
            Vec3 direction = player.position().add(0, .7, 0).subtract(item.position());
            item.setDeltaMovement(direction.normalize().scale(Math.min(1.15, .22 + direction.length() * .17)));
            item.hurtMarked = true;
            if (--remaining == 0) break;
        }
    }

    static void defend(ServerPlayer player, LivingHurtEvent event) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        double damage = event.getAmount();
        for (ItemStack item : player.getArmorSlots()) {
            if (!Gear.isGear(item) || !Dial.powered(item)) continue;
            Circuit circuit = Dial.circuit(item);
            boolean dodge = event.getSource().is(DamageTypeTags.IS_PROJECTILE)
                    && circuit.has(Rune.EVADE) && player.getRandom().nextDouble() < .15 * circuit.level(Rune.EVADE)
                    && Dial.spend(item, 10 * circuit.grade(Rune.EVADE));
            boolean shield = !dodge && circuit.has(Rune.SHIELD)
                    && player.getRandom().nextDouble() < .03 * circuit.level(Rune.SHIELD)
                    && Dial.spend(item, 20);
            if (dodge || shield) {
                event.setCanceled(true);
                flourish(player);
                return;
            }
            damage *= 1 - circuit.armourFraction();
        }
        event.setAmount((float) damage);
    }

    static void convert(ServerPlayer player, LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Enemy)) return;
        for (ItemStack item : player.getArmorSlots()) {
            if (!Gear.isGear(item) || Dial.wornOut(item)) continue;
            double level = Dial.circuit(item).level(Rune.CONVERT);
            if (level > 0) Dial.earn(item, (int) Math.round(Math.min(20, event.getAmount()) * Math.pow(2, level)));
        }
    }

    static void knowledge(ServerPlayer player, PlayerXpEvent.XpChange event) {
        int available = event.getAmount();
        for (ItemStack item : player.getArmorSlots()) {
            if (!Gear.isGear(item) || Dial.wornOut(item)) continue;
            double level = Dial.circuit(item).level(Rune.KNOWLEDGE);
            if (level <= 0) continue;
            int perXp = (int) Math.round(3 * Math.pow(2, level));
            int amount = Math.min(available, (Circuit.CAP - Dial.charge(item)) / perXp);
            if (amount > 0) {
                Dial.earn(item, amount * perXp);
                available -= amount;
            }
            if (available == 0) break;
        }
        if (available != event.getAmount()) event.setAmount(available);
    }

    static void jump(ServerPlayer player) {
        ItemStack shoes = player.getItemBySlot(EquipmentSlot.FEET);
        if (Dial.mount(shoes) != Mount.BOOTS || !Dial.powered(shoes)) return;
        Circuit circuit = Dial.circuit(shoes);
        if (circuit.has(Rune.JUMP) && Dial.spend(shoes, 8 * circuit.grade(Rune.JUMP))) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, .15 + .075 * circuit.level(Rune.JUMP), 0));
            player.hurtMarked = true;
        }
    }

    static void cushion(ServerPlayer player, LivingFallEvent event) {
        ItemStack shoes = player.getItemBySlot(EquipmentSlot.FEET);
        if (Dial.mount(shoes) != Mount.BOOTS || !Dial.powered(shoes)) return;
        double level = Dial.circuit(shoes).level(Rune.JUMP);
        if (level > 0) event.setDistance(Math.max(0, event.getDistance() - (float) (1.5 * level)));
    }

    private static void flourish(ServerPlayer player) {
        player.serverLevel().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1, player.getZ(),
                28, .55, .65, .55, .12);
    }
}

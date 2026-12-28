package cn.mukai.underneathtime.gear;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All persistent equipment state lives on the stack, never on the menu or player. */
final class Dial {
    private static final String ROOT = "UTAbyssDial";
    private static final String SLOTS = "Inlays";
    private static final String TIME = "Seconds";
    private static final String ACTIVE = "Pulse";
    private static final String DEPTH = "Depth";
    private static final Map<String, Rune> BY_NAME = new HashMap<>();
    static {
        for (Rune rune : Rune.values()) BY_NAME.put(Gear.ID + ":" + rune.id, rune);
    }

    private Dial() {}

    static Mount mount(ItemStack stack) {
        return stack.getItem() instanceof Implements.Hardware gear ? gear.mount() : null;
    }

    static Rune module(ItemStack stack) {
        return stack.getItem() instanceof Implements.Glyph item ? item.rune : null;
    }

    static int charge(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT);
        return root == null ? 0 : Math.max(0, Math.min(root.getInt(TIME), Circuit.CAP));
    }

    static void setCharge(ItemStack stack, int value) {
        CompoundTag root = stack.getOrCreateTagElement(ROOT);
        root.putInt(TIME, Math.max(0, Math.min(Circuit.CAP, value)));
        if (value <= 0) root.remove(ACTIVE);
    }

    static boolean spend(ItemStack stack, int amount) {
        int available = charge(stack);
        if (amount <= 0 || available < amount) return false;
        setCharge(stack, available - amount);
        return true;
    }

    static void earn(ItemStack stack, int amount) {
        int value = charge(stack);
        if (amount > 0 && value < Circuit.CAP) {
            setCharge(stack, value + Math.min(amount, Circuit.CAP - value));
        }
    }

    static boolean wornOut(ItemStack stack) {
        return stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    static boolean powered(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT);
        return root != null && root.getBoolean(ACTIVE) && root.getInt(TIME) > 0 && !wornOut(stack);
    }

    static void toggle(ItemStack stack) {
        boolean on = !powered(stack) && charge(stack) > 0 && !wornOut(stack);
        stack.getOrCreateTagElement(ROOT).putBoolean(ACTIVE, on);
    }

    static int depth(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT);
        return root == null ? 0 : Math.max(0, Math.min(2, root.getByte(DEPTH)));
    }

    static void upgrade(ItemStack stack) {
        int next = Math.min(2, depth(stack) + 1);
        stack.getOrCreateTagElement(ROOT).putByte(DEPTH, (byte) next);
    }

    /** Read-only access. Mutations use the copy-on-write operations below. */
    static ListTag entries(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT);
        return root == null ? new ListTag() : root.getList(SLOTS, Tag.TAG_COMPOUND);
    }

    static List<Rune> sequence(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT);
        if (root == null || !root.contains(SLOTS, Tag.TAG_LIST)) return List.of();
        ListTag list = root.getList(SLOTS, Tag.TAG_COMPOUND);
        if (list.isEmpty()) return List.of();
        Mount mount = mount(stack);
        List<Rune> runes = new ArrayList<>(Circuit.MAX);
        for (int i = 0; i < Math.min(Circuit.MAX, list.size()); i++) {
            Rune rune = BY_NAME.get(list.getCompound(i).getString("id"));
            if (rune != null && rune.accepts(mount)) runes.add(rune);
        }
        return runes;
    }

    static Circuit circuit(ItemStack stack) {
        List<Rune> runes = sequence(stack);
        if (runes.isEmpty()) return Circuit.EMPTY;
        int allowed = Circuit.capacity(depth(stack), runes.contains(Rune.AMPLIFY));
        return Circuit.evaluate(runes.subList(0, Math.min(allowed, runes.size())));
    }

    static void install(ItemStack gear, ItemStack module) {
        ItemStack one = module.copy();
        one.setCount(1);
        ListTag list = entries(gear).copy();
        list.add(one.save(new CompoundTag()));
        gear.getOrCreateTagElement(ROOT).put(SLOTS, list);
        module.shrink(1);
    }

    static void remove(ItemStack gear, int slot) {
        ListTag list = entries(gear).copy();
        list.remove(slot);
        gear.getOrCreateTagElement(ROOT).put(SLOTS, list);
    }

    static void swap(ItemStack gear, int a, int b) {
        ListTag list = entries(gear).copy();
        Tag first = list.get(a);
        list.set(a, list.get(b));
        list.set(b, first);
        gear.getOrCreateTagElement(ROOT).put(SLOTS, list);
    }

    static int pieces(Player player) {
        int pieces = 0;
        for (ItemStack item : player.getArmorSlots()) {
            Mount mount = mount(item);
            if (mount != null && mount.armour() && !wornOut(item)) pieces++;
        }
        return pieces;
    }

    static double armourSum(Player player, Rune effect) {
        double value = 0;
        for (ItemStack item : player.getArmorSlots()) {
            Mount mount = mount(item);
            if (mount != null && mount.armour() && !wornOut(item)) value += circuit(item).level(effect);
        }
        return value;
    }

    static String duration(int seconds) {
        return (seconds / 3600) + ":" + twoDigits(seconds / 60 % 60) + ":" + twoDigits(seconds % 60);
    }

    private static String twoDigits(int n) {
        return n < 10 ? "0" + n : Integer.toString(n);
    }
}

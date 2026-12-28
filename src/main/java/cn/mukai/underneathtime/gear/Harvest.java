package cn.mukai.underneathtime.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.Map;

final class Harvest extends LootModifier {
    static final Codec<Harvest> CODEC = RecordCodecBuilder.create(instance ->
            codecStart(instance).apply(instance, Harvest::new));
    private static final Map<Item, Item> METALS = Map.of(
            Items.RAW_IRON, Items.IRON_INGOT,
            Items.RAW_COPPER, Items.COPPER_INGOT,
            Items.RAW_GOLD, Items.GOLD_INGOT);

    private Harvest(LootItemCondition[] conditions) { super(conditions); }

    @Override public Codec<? extends IGlobalLootModifier> codec() { return CODEC; }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!context.hasParam(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_STATE)) return loot;
        Quarry.Strike strike = Quarry.claim(context);
        if (strike == null || loot.isEmpty()) return loot;
        ItemStack pick = strike.pick();
        Circuit layout = Dial.circuit(pick);
        ServerPlayer player = strike.player();
        BlockState state = strike.state();
        boolean naturalDrop = state.is(Tags.Blocks.ORES)
                && pick.getEnchantmentLevel(Enchantments.SILK_TOUCH) == 0
                && loot.stream().noneMatch(item -> item.is(state.getBlock().asItem()));
        if (naturalDrop && layout.has(Rune.REVERSAL)
                && player.getRandom().nextDouble() < .12 * layout.level(Rune.REVERSAL)) {
            // Rewind wear, not the block. No silk-touch replacement loop or fake block placement.
            pick.setDamageValue(Math.max(0, pick.getDamageValue() - 1));
            Dial.earn(pick, 20);
            strike.level().sendParticles(ParticleTypes.REVERSE_PORTAL, strike.pos().getX() + .5,
                    strike.pos().getY() + .5, strike.pos().getZ() + .5, 8, .24, .24, .24, .02);
        }
        if (!Dial.powered(pick)) return loot;
        if (layout.has(Rune.CRUSH) && (state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.DEEPSLATE) || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.NETHERRACK) || state.is(Blocks.END_STONE))) {
            boolean removed = loot.removeIf(item -> !item.hasTag() && (item.is(Items.STONE)
                    || item.is(Items.COBBLESTONE) || item.is(Items.DEEPSLATE) || item.is(Items.COBBLED_DEEPSLATE)
                    || item.is(Items.NETHERRACK) || item.is(Items.END_STONE)));
            if (removed) Dial.earn(pick, (int) Math.round(Math.pow(3, layout.level(Rune.CRUSH) - 1)));
        }
        if (naturalDrop && layout.has(Rune.BYPRODUCT)
                && player.getRandom().nextDouble() < .25 * layout.level(Rune.BYPRODUCT) && Dial.spend(pick, 5)) {
            loot.add(new ItemStack(player.getRandom().nextBoolean() ? Items.GOLD_NUGGET : Items.IRON_NUGGET));
        }
        if (layout.has(Rune.HEAT)) {
            int price = 20 - 5 * layout.grade(Rune.HEAT);
            for (int i = 0; i < loot.size(); i++) {
                ItemStack item = loot.get(i);
                Item result = METALS.get(item.getItem());
                if (result != null && !item.hasTag() && Dial.spend(pick, price)) {
                    loot.set(i, new ItemStack(result, item.getCount()));
                }
            }
        }
        if (layout.has(Rune.TRANSPORT)) {
            int price = 10 - 2 * layout.grade(Rune.TRANSPORT);
            for (ItemStack item : loot) {
                int amount = Math.min(item.getCount(), Dial.charge(pick) / price);
                if (amount <= 0) break;
                ItemStack part = item.copy();
                part.setCount(amount);
                ItemStack remainder = player.getEnderChestInventory().addItem(part);
                int moved = amount - remainder.getCount();
                if (moved > 0) {
                    item.shrink(moved);
                    Dial.spend(pick, moved * price);
                }
            }
            loot.removeIf(ItemStack::isEmpty);
        }
        return loot;
    }
}

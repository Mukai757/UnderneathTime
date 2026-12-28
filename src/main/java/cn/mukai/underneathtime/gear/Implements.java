package cn.mukai.underneathtime.gear;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.extensions.IForgeItem;

import java.util.List;
import java.util.function.Consumer;

final class Implements {
    private Implements() {}

    interface Hardware extends IForgeItem {
        Mount mount();

        /** Charging changes NBT every second. It must not interrupt a block break. */
        @Override
        default boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean swapped) {
            return swapped || !ItemStack.isSameItem(before, after);
        }

        @Override
        default boolean shouldCauseBlockBreakReset(ItemStack before, ItemStack after) {
            return !ItemStack.isSameItem(before, after) || Dial.wornOut(before) != Dial.wornOut(after);
        }

        /** Leaving one point for recovery must not create an infinite netherite tool or diamond suit. */
        @Override
        default Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
            return Dial.wornOut(stack) ? ImmutableMultimap.of() : IForgeItem.super.getAttributeModifiers(slot, stack);
        }

        /** A dead mechanism stays intact so the player can always recover the inlays. */
        @Override
        default <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T owner, Consumer<T> onBroken) {
            if (amount <= 0) return amount;
            return Math.min(amount, Math.max(0, stack.getMaxDamage() - 1 - stack.getDamageValue()));
        }
    }

    static MutableComponent text(String id, Object... args) {
        return Component.translatable("dial." + Gear.ID + "." + id, args);
    }

    static Component moduleName(Rune rune) {
        return Component.translatable("item." + Gear.ID + "." + rune.id);
    }

    static final class Part extends Item {
        Part(Properties properties) { super(properties); }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> out, TooltipFlag flag) {
            out.add(Component.translatable(getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY));
        }
    }

    static final class Glyph extends Item {
        final Rune rune;
        Glyph(Rune rune) {
            super(new Properties().fireResistant().rarity(switch (rune) {
                case AMPLIFY, LOOP, INVERSION -> Rarity.EPIC;
                case COPY, REGROW, AURA, SHIELD, WIDTH, CHALLENGE -> Rarity.RARE;
                default -> Rarity.UNCOMMON;
            }));
            this.rune = rune;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> out, TooltipFlag flag) {
            out.add(text("family." + rune.family()).withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("  /  ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(text(rune.passive() ? "passive" : "accelerated")
                            .withStyle(rune.passive() ? ChatFormatting.GREEN : ChatFormatting.AQUA)));
            out.add(Component.translatable(getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY));
            if (rune.heat > 0) out.add(text("heat", rune.heat).withStyle(ChatFormatting.GOLD));
            Rune other = rune.opposite();
            if (other != null) out.add(text("conflict", moduleName(other)).withStyle(ChatFormatting.LIGHT_PURPLE));
            out.add(text("inlay_hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static void tooltip(ItemStack stack, List<Component> out) {
        Mount mount = Dial.mount(stack);
        if (mount == null) return;
        if (mount == Mount.VOID_DAGGER || mount == Mount.RIFT_DAGGER) {
            out.add(Component.translatable(stack.getDescriptionId() + ".tip").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (Dial.wornOut(stack)) out.add(text("worn").withStyle(ChatFormatting.RED));
        List<Rune> sequence = Dial.sequence(stack);
        boolean on = Dial.powered(stack);
        int capacity = Circuit.capacity(Dial.depth(stack), sequence.contains(Rune.AMPLIFY));
        out.add(text(on ? "on" : "off").withStyle(on ? ChatFormatting.AQUA : ChatFormatting.GRAY)
                .append(text("line", Dial.duration(Dial.charge(stack)), sequence.size(), capacity)
                        .withStyle(ChatFormatting.GOLD)));
        if (!sequence.isEmpty()) {
            Circuit circuit = Circuit.evaluate(sequence);
            MutableComponent row = Component.empty();
            for (int i = 0; i < sequence.size(); i++) {
                if (i > 0 && i % 3 == 0) {
                    out.add(row);
                    row = Component.empty();
                }
                if (i % 3 != 0) row.append(Component.literal(" › ").withStyle(ChatFormatting.DARK_GRAY));
                row.append(moduleName(sequence.get(i)).copy().withStyle(circuit.note(i) == Circuit.Note.OK
                        ? ChatFormatting.AQUA : ChatFormatting.RED));
            }
            out.add(row);
        }
        if (mount.armour()) out.add(text("suit").withStyle(ChatFormatting.BLUE));
        out.add(text("open_hint").withStyle(ChatFormatting.DARK_AQUA));
    }

    private static InteractionResultHolder<ItemStack> open(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(held);
        }
        if (player instanceof ServerPlayer server && !server.isSpectator()) DialMenu.open(server);
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    static final class Blade extends SwordItem implements Hardware {
        private final Mount mount;
        Blade(Mount mount, Properties properties) {
            super(Tiers.NETHERITE, mount == Mount.SWORD ? 3 : 1, mount == Mount.SWORD ? -2.4f : -1.8f, properties);
            this.mount = mount;
        }

        @Override public Mount mount() { return mount; }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return Dial.wornOut(stack) ? 1 : super.getDestroySpeed(stack, state);
        }

        @Override
        public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
            return !Dial.wornOut(stack) && super.isCorrectToolForDrops(stack, state);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (hand == InteractionHand.MAIN_HAND && mount == Mount.VOID_DAGGER && !player.isShiftKeyDown()) {
                ItemStack held = player.getItemInHand(hand);
                if (player instanceof ServerPlayer server) Blink.attempt(server, held);
                return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
            }
            return open(level, player, hand);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> out, TooltipFlag flag) {
            tooltip(stack, out);
        }
    }

    static final class Pick extends PickaxeItem implements Hardware {
        Pick(Properties properties) { super(Tiers.NETHERITE, 1, -2.8f, properties); }

        @Override public Mount mount() { return Mount.PICKAXE; }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return Dial.wornOut(stack) ? 0 : super.getDestroySpeed(stack, state);
        }

        @Override
        public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
            return !Dial.wornOut(stack) && super.isCorrectToolForDrops(stack, state);
        }

        @Override
        public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
            // Also prevent instant mining or a stale break packet from silently deleting an ore.
            return (player.isCreative() || !Dial.wornOut(player.getMainHandItem()))
                    && super.canAttackBlock(state, level, pos, player);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return open(level, player, hand);
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
            boolean result = super.mineBlock(stack, level, state, pos, miner);
            if (result && miner instanceof ServerPlayer player) Quarry.afterMine(player, stack, state, pos);
            return result;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> out, TooltipFlag flag) {
            tooltip(stack, out);
        }
    }

    static final class Suit extends ArmorItem implements Hardware {
        private final Mount mount;
        Suit(Mount mount, Type type, Properties properties) {
            super(ArmorMaterials.DIAMOND, type, properties);
            this.mount = mount;
        }

        @Override public Mount mount() { return mount; }

        @Override
        public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String layer) {
            return Gear.ID + ":textures/models/armor/gear_layer_" + (slot == EquipmentSlot.LEGS ? 2 : 1)
                    + (Dial.powered(stack) ? "_active" : "") + ".png";
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return player.isShiftKeyDown() ? open(level, player, hand) : super.use(level, player, hand);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> out, TooltipFlag flag) {
            tooltip(stack, out);
        }
    }
}

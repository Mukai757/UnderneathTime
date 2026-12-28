package cn.mukai.underneathtime.test;

import cn.mukai.underneathtime.TimeLedger;
import cn.mukai.underneathtime.UnderneathTime;
import cn.mukai.underneathtime.gear.Gear;
import cn.mukai.underneathtime.gear.GearEvents;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Objects;
import java.util.UUID;

@GameTestHolder(UnderneathTime.ID)
@PrefixGameTestTemplate(false)
public final class GearGameTests {
    private static ItemStack make(String id) {
        return new ItemStack(Objects.requireNonNull(ForgeRegistries.ITEMS.getValue(UnderneathTime.id(id))));
    }

    private static ServerPlayer wearer(GameTestHelper helper, String equipment) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "dial-test"));
        player.getInventory().selected = 0;
        player.setItemInHand(InteractionHand.MAIN_HAND, make(equipment));
        TimeLedger.data(player).putInt("role", 1);
        TimeLedger.data(player).putLong("balance", 1200);
        var type = Objects.requireNonNull(ForgeRegistries.MENU_TYPES.getValue(UnderneathTime.id("gear_dial")));
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeByte(0);
            player.containerMenu = type.create(1, player.getInventory(), buffer);
        } finally {
            buffer.release();
        }
        helper.assertTrue(player.containerMenu.stillValid(player), "Dial did not bind to the main hand");
        return player;
    }

    private static void fit(GameTestHelper h, ServerPlayer player, String id) {
        player.getInventory().setItem(1, make(id));
        h.assertTrue(player.containerMenu.clickMenuButton(player, 1), "Installation failed: " + id);
        h.assertTrue(player.getInventory().getItem(1).isEmpty(), "Material unexpectedly retained");
    }

    @GameTest(template = "empty")
    public static void gear_inventory_transactions(GameTestHelper h) {
        ServerPlayer p = wearer(h, "gear_sword");
        AbstractContainerMenu menu = p.containerMenu;
        ItemStack named = make("module_greed");
        named.setHoverName(Component.literal("Test inlay"));
        ItemStack expected = named.copy();
        p.getInventory().setItem(1, named);
        h.assertTrue(menu.clickMenuButton(p, 1), "Did not install");
        h.assertTrue(TimeLedger.data(p).getBoolean("f_socket"), "Missing socket story signal");
        h.assertFalse(menu.clickMenuButton(p, 1), "A repeated click installed an empty slot");
        p.getInventory().setItem(1, make("module_width"));
        h.assertFalse(menu.clickMenuButton(p, 1), "Sword accepted mining inlay");
        p.getInventory().setItem(1, make("module_greed"));
        h.assertFalse(menu.clickMenuButton(p, 1), "Duplicate installed");
        for (int i = 1; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        h.assertFalse(menu.clickMenuButton(p, 36), "Full inventory accepted an extraction");
        p.getInventory().setItem(12, ItemStack.EMPTY);
        h.assertTrue(menu.clickMenuButton(p, 36), "Could not recover module");
        h.assertTrue(ItemStack.matches(expected, p.getInventory().getItem(12)), "Inlay NBT was not preserved");
        h.assertFalse(menu.clickMenuButton(p, 36), "Second extraction duplicated the item");
        menu.clicked(0, 1, ClickType.SWAP, p);
        h.assertTrue(menu.stillValid(p), "Read-only inventory allowed swapping");
        p.setItemInHand(InteractionHand.MAIN_HAND, p.getMainHandItem().copy());
        h.assertFalse(menu.stillValid(p), "Old menu accepted another stack");
        h.assertFalse(menu.clickMenuButton(p, 61), "Stale menu transferred seconds");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void gear_balance_and_limits(GameTestHelper h) {
        ServerPlayer p = wearer(h, "gear_pickaxe");
        var menu = p.containerMenu;
        ItemStack pick = p.getMainHandItem();
        h.assertFalse(menu.clickMenuButton(p, 60), "Empty device accelerated");
        h.assertTrue(menu.clickMenuButton(p, 62), "Ten-minute transfer failed");
        h.assertTrue(TimeLedger.balance(p) == 600 && Gear.charge(pick) == 600, "Unbalanced time transfer");
        h.assertFalse(menu.clickMenuButton(p, 62), "Unsafe final minute consumed");
        h.assertTrue(menu.clickMenuButton(p, 64), "Could not return reserve");
        h.assertTrue(TimeLedger.balance(p) == 1200 && Gear.charge(pick) == 0, "Time not fully returned");
        Gear.setCharge(pick, Integer.MAX_VALUE);
        h.assertTrue(Gear.charge(pick) == 86400, "One-day cap not enforced");
        Gear.setCharge(pick, -100);
        h.assertTrue(Gear.charge(pick) == 0, "Negative reserve");
        fit(h, p, "module_overclock");
        fit(h, p, "module_amplify");
        p.getInventory().setItem(1, make("module_inversion"));
        h.assertFalse(menu.clickMenuButton(p, 1), "Amplification did not halve capacity");
        fit(h, p, "gear_extension");
        fit(h, p, "module_inversion");
        fit(h, p, "gear_ascension");
        fit(h, p, "module_stability");
        h.assertFalse(menu.clickMenuButton(p, -1), "Negative button accepted");
        h.assertFalse(menu.clickMenuButton(p, 128), "Invalid button accepted");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void gear_order_and_persistence(GameTestHelper h) {
        ServerPlayer p = wearer(h, "gear_pickaxe");
        fit(h, p, "module_overclock");
        fit(h, p, "module_inversion");
        fit(h, p, "module_loop");
        Gear.setCharge(p.getMainHandItem(), 100);
        h.assertTrue(p.containerMenu.clickMenuButton(p, 60), "Did not activate");
        p.tickCount = 20;
        GearEvents.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        h.assertTrue(Gear.charge(p.getMainHandItem()) == 99, "Inversion failed to absorb heat");
        var speed = new PlayerEvent.BreakSpeed(p, Blocks.STONE.defaultBlockState(), 10, BlockPos.ZERO);
        GearEvents.speed(speed);
        h.assertTrue(Math.abs(speed.getNewSpeed() - 34.2f) < .01, "Unexpected mining bonus");
        h.assertTrue(p.containerMenu.clickMenuButton(p, 71), "First two slots did not swap");
        GearEvents.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        h.assertTrue(Gear.charge(p.getMainHandItem()) == 94, "Reordered chain did not retain 4 heat");
        var pick = ItemStack.of(p.getMainHandItem().save(new CompoundTag()));
        h.assertTrue(Gear.charge(pick) == 94, "Time lost in NBT round trip");
        p.setItemInHand(InteractionHand.MAIN_HAND, pick);
        GearEvents.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        h.assertTrue(Gear.charge(pick) == 89, "Sequence lost in NBT round trip");
        pick.setDamageValue(pick.getMaxDamage() - 2);
        pick.hurtAndBreak(5, p, actor -> {});
        h.assertFalse(pick.isEmpty(), "Last durability point destroyed the dial");
        var ore = Blocks.IRON_ORE.defaultBlockState();
        h.assertTrue(pick.getAttributeModifiers(EquipmentSlot.MAINHAND).isEmpty()
                && !pick.isCorrectToolForDrops(ore) && pick.getDestroySpeed(ore) == 0,
                "A broken pick remained effective");
        var repair = wearer(h, "gear_pickaxe");
        var restored = repair.getMainHandItem();
        restored.setDamageValue(restored.getMaxDamage() - 1);
        fit(h, repair, "gear_socket");
        h.assertTrue(restored.getDamageValue() == restored.getMaxDamage() - 513
                && !restored.getAttributeModifiers(EquipmentSlot.MAINHAND).isEmpty()
                && restored.isCorrectToolForDrops(ore) && restored.getDestroySpeed(ore) > 1,
                "A Dial Plate did not restore tool properties");
        ServerPlayer wearer = wearer(h, "gear_helmet");
        fit(h, wearer, "module_preservation");
        fit(h, wearer, "module_copy");
        fit(h, wearer, "module_loop");
        wearer.setItemSlot(EquipmentSlot.HEAD, wearer.getMainHandItem().copy());
        h.assertTrue(Gear.preservation(wearer) == 4, "Death-loss reduction not applied");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void gear_quarry_and_harvest(GameTestHelper h) {
        ServerPlayer player = actor(h, "dial-miner");
        var pick = active(h, "gear_pickaxe", "module_crush", "module_width");
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        BlockPos pos = h.absolutePos(new BlockPos(5, 4, 5));
        player.moveTo(pos.getX() + .5, pos.getY() - 1, pos.getZ() - 2.5, 0, 0);
        for (int y = 3; y <= 5; y++) h.setBlock(5, y, 5, Blocks.STONE);
        h.assertTrue(player.gameMode.destroyBlock(pos), "Central stone could not be mined");
        h.assertTrue(Gear.charge(pick) == 101, "Pulverize did not transform stone into one second");
        h.runAfterDelay(2, () -> {
            for (int y = 3; y <= 5; y++) h.assertBlockPresent(Blocks.AIR, 5, y, 5);
            h.assertTrue(Gear.charge(pick) == 93, "Neighbour mining charged or paid an incorrect amount");
            h.succeed();
        });
    }

    private static ServerPlayer actor(GameTestHelper h, String name) {
        // A loopback-only player exercises the vanilla attack and block-loot paths.
        // No network connection is made and it never enters the server player list.
        var level = h.getLevel();
        var p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), name));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), p);
        if (p.gameMode.getGameModeForPlayer() != GameType.SURVIVAL)
            p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        return p;
    }

    private static ItemStack active(GameTestHelper h, String gear, String... modules) {
        ServerPlayer crafter = wearer(h, gear);
        for (String module : modules) fit(h, crafter, module);
        Gear.setCharge(crafter.getMainHandItem(), 100);
        h.assertTrue(crafter.containerMenu.clickMenuButton(crafter, 60), "Activation failed for " + gear);
        return crafter.getMainHandItem().copy();
    }

    @GameTest(template = "empty")
    public static void gear_hostile_combat(GameTestHelper h) {
        var player = actor(h, "dial-duelist");
        ItemStack weapon = active(h, "gear_rift_dagger", "module_greed", "module_execution",
                "module_overclock", "module_inversion");
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        var strike = player.damageSources().playerAttack(player);
        var enemy = Objects.requireNonNull(EntityType.ZOMBIE.create(h.getLevel()));
        var hit = new LivingHurtEvent(enemy, strike, 10);
        GearEvents.hurt(hit);
        h.assertTrue(Math.abs(hit.getAmount() - 19.2f) < .01, "Unexpected overclock/inversion damage");
        GearEvents.damage(new LivingDamageEvent(enemy, strike, 9));
        h.assertTrue(Gear.charge(weapon) == 109, "Greed must use final damage");
        h.assertTrue(enemy.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                && enemy.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 2
                && enemy.hasEffect(MobEffects.DIG_SLOWDOWN), "Rift dagger debuff missing");
        GearEvents.kill(new LivingDeathEvent(enemy, strike));
        h.assertTrue(Gear.charge(weapon) == 129, "Execution bounty missing");
        var passive = Objects.requireNonNull(EntityType.COW.create(h.getLevel()));
        var ignored = new LivingHurtEvent(passive, strike, 10);
        GearEvents.hurt(ignored);
        GearEvents.damage(new LivingDamageEvent(passive, strike, 5));
        GearEvents.kill(new LivingDeathEvent(passive, strike));
        h.assertTrue(ignored.getAmount() == 10 && Gear.charge(weapon) == 129
                && !passive.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Passive mob counted as hostile");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void gear_suit_rescue(GameTestHelper h) {
        ServerPlayer p = actor(h, "dial-guard");
        var head = active(h, "gear_helmet", "module_knowledge", "module_convert");
        var chest = active(h, "gear_chestplate");
        p.setItemSlot(EquipmentSlot.HEAD, head);
        p.setItemSlot(EquipmentSlot.CHEST, chest);
        p.setItemSlot(EquipmentSlot.LEGS, active(h, "gear_leggings"));
        p.setItemSlot(EquipmentSlot.FEET, active(h, "gear_boots"));
        var enemy = Objects.requireNonNull(EntityType.ZOMBIE.create(h.getLevel()));
        var source = p.damageSources().mobAttack(enemy);
        var hit = new LivingHurtEvent(p, source, 100);
        GearEvents.hurt(hit);
        h.assertTrue(Math.abs(hit.getAmount() - 40.96f) < .01, "Suit damage reduction must be multiplicative");
        p.setShiftKeyDown(true);
        var xp = new PlayerXpEvent.XpChange(p, 2);
        GearEvents.xp(xp);
        h.assertTrue(xp.getAmount() == 0 && Gear.charge(head) == 112, "XP conversion was not balanced");
        GearEvents.damage(new LivingDamageEvent(p, source, 5));
        h.assertTrue(Gear.charge(head) == 122, "Post-armour damage not converted");
        p.setHealth(6);
        p.tickCount = 20;
        GearEvents.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        h.assertTrue(Gear.charge(chest) == 39 && p.hasEffect(MobEffects.REGENERATION)
                && p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Four-piece rescue did not trigger");
        Gear.setCharge(chest, 100);
        p.tickCount = 40;
        GearEvents.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        h.assertTrue(Gear.charge(chest) == 99, "Four-piece rescue ignored cooldown");
        Gear.setCharge(head, 86_395);
        xp = new PlayerXpEvent.XpChange(p, 2);
        GearEvents.xp(xp);
        h.assertTrue(xp.getAmount() == 2 && Gear.charge(head) == 86_395, "Partial XP disappeared at the cap");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void gear_smelting_and_transport(GameTestHelper h) {
        ServerPlayer player = actor(h, "dial-post");
        var pick = active(h, "gear_pickaxe", "module_heat", "module_transport");
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        var ender = player.getEnderChestInventory();
        BlockPos pos = h.absolutePos(new BlockPos(5, 4, 5));
        player.moveTo(pos.getX() + .5, pos.getY() - 1, pos.getZ() - 2.5, 0, 0);
        h.setBlock(5, 4, 5, Blocks.IRON_ORE);
        h.assertTrue(player.gameMode.destroyBlock(pos), "First ore not broken");
        h.assertTrue(ender.countItem(Items.IRON_INGOT) == 1 && Gear.charge(pick) == 77,
                "Smelting and transport must cost 15 + 8 seconds");
        for (int i = 0; i < ender.getContainerSize(); i++) ender.setItem(i, new ItemStack(Items.DIRT, 64));
        h.setBlock(5, 4, 5, Blocks.IRON_ORE);
        h.assertTrue(player.gameMode.destroyBlock(pos), "Second ore not broken");
        h.assertTrue(Gear.charge(pick) == 62 && ender.countItem(Items.IRON_INGOT) == 0,
                "Transport charged for a full ender chest");
        h.assertItemEntityCountIs(Items.IRON_INGOT, new BlockPos(5, 4, 5), 1, 1);
        h.succeed();
    }
}

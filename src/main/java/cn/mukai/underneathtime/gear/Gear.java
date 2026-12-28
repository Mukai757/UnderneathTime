package cn.mukai.underneathtime.gear;

import com.mojang.serialization.Codec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;

/** Public interface of the modular equipment system. */
public final class Gear {
    static final String ID = "underneathtime";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ID);
    static final RegistryObject<MenuType<DialMenu>> MENU =
            MENUS.register("gear_dial", () -> IForgeMenuType.create(DialMenu::fromNetwork));

    static final RegistryObject<Item> SOCKET = part("gear_socket", Rarity.UNCOMMON);
    static final RegistryObject<Item> EXTENSION = part("gear_extension", Rarity.RARE);
    static final RegistryObject<Item> ASCENSION = part("gear_ascension", Rarity.EPIC);

    private Gear() {}

    private static RegistryObject<Item> part(String name, Rarity rarity) {
        return ITEMS.register(name, () -> new Implements.Part(new Item.Properties().rarity(rarity).fireResistant()));
    }

    private static Item.Properties base() {
        // A plain 2-item repair recipe would discard both dials. Repair via the dial or an anvil instead.
        return new Item.Properties().setNoRepair().fireResistant().rarity(Rarity.RARE);
    }

    static final EnumMap<Rune, RegistryObject<Item>> GLYPHS = new EnumMap<>(Rune.class);

    public static void init(IEventBus modBus) {
        ITEMS.register("gear_sword", () -> new Implements.Blade(Mount.SWORD, base()));
        ITEMS.register("gear_pickaxe", () -> new Implements.Pick(base()));
        ITEMS.register("gear_void_dagger", () -> new Implements.Blade(Mount.VOID_DAGGER, base()));
        ITEMS.register("gear_rift_dagger", () -> new Implements.Blade(Mount.RIFT_DAGGER, base()));
        ITEMS.register("gear_helmet", () -> new Implements.Suit(Mount.HELMET, ArmorItem.Type.HELMET, base()));
        ITEMS.register("gear_chestplate", () -> new Implements.Suit(Mount.CHESTPLATE, ArmorItem.Type.CHESTPLATE, base()));
        ITEMS.register("gear_leggings", () -> new Implements.Suit(Mount.LEGGINGS, ArmorItem.Type.LEGGINGS, base()));
        ITEMS.register("gear_boots", () -> new Implements.Suit(Mount.BOOTS, ArmorItem.Type.BOOTS, base()));
        for (Rune rune : Rune.values()) {
            GLYPHS.put(rune, ITEMS.register(rune.id, () -> new Implements.Glyph(rune)));
        }
        LOOT.register("gear_harvest", () -> Harvest.CODEC);
        LOOT.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        MinecraftForge.EVENT_BUS.register(GearEvents.class);
    }

    public static boolean isGear(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof Implements.Hardware;
    }

    public static int charge(ItemStack stack) {
        return isGear(stack) ? Dial.charge(stack) : 0;
    }

    public static void setCharge(ItemStack stack, int seconds) {
        if (isGear(stack)) Dial.setCharge(stack, seconds);
    }

    /** Each full level reduces the percentage death penalty by 15%, up to 60%. */
    public static int preservation(Player player) {
        return Math.min(4, (int) (Dial.armourSum(player, Rune.PRESERVATION) + 1e-6));
    }

    /** Only for the once-per-second survival clock, never for purchases, travel or death. */
    public static boolean staticTime(Player player) {
        double level = Math.min(3, Dial.armourSum(player, Rune.STATIC_TIME));
        if (level <= 0) return false;
        double chance = level <= 1 ? level / 4 : level <= 2
                ? .25 + (level - 1) / 12 : 1.0 / 3 + (level - 2) / 6;
        return player.getRandom().nextDouble() < chance;
    }
}

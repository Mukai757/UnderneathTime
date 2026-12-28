package cn.mukai.underneathtime;

import cn.mukai.underneathtime.industry.Workshop;
import cn.mukai.underneathtime.magic.Celestial;
import cn.mukai.underneathtime.magic.Lumen;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.fluids.FluidType;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.*;
import java.util.*;
import java.util.function.Supplier;
import static cn.mukai.underneathtime.UnderneathTime.ID;

public final class Registry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, ID);
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, ID);
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT = DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ID);
    public static final RegistryObject<FluidType> TYPE = TYPES.register("chronoplasm", Lumen::new);
    public static final RegistryObject<ForgeFlowingFluid.Source> PLASMA = FLUIDS.register("chronoplasm", () -> new ForgeFlowingFluid.Source(fluidProps()));
    public static final RegistryObject<ForgeFlowingFluid.Flowing> FLOWING = FLUIDS.register("flowing_chronoplasm", () -> new ForgeFlowingFluid.Flowing(fluidProps()));
    public static final RegistryObject<LiquidBlock> LIQUID = BLOCKS.register("chronoplasm", () ->
        new Lumen.Pool(PLASMA, BlockBehaviour.Properties.copy(Blocks.WATER).lightLevel(s -> 10)));
    public static final RegistryObject<Item> BUCKET = ITEMS.register("chronoplasm_bucket", () ->
        new BucketItem(PLASMA, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).rarity(Rarity.UNCOMMON)));
    private static ForgeFlowingFluid.Properties fluidProps() {
        return new ForgeFlowingFluid.Properties(TYPE, PLASMA, FLOWING).block(LIQUID).bucket(BUCKET).tickRate(16).slopeFindDistance(3).levelDecreasePerBlock(2);
    }
    public static <T extends Block> RegistryObject<T> block(String name, Supplier<T> b) {
        var reg = BLOCKS.register(name, b);
        ITEMS.register(name, () -> new BlockItem(reg.get(), new Item.Properties()));
        return reg;
    }
    public static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().instrument(NoteBlockInstrument.CHIME).mapColor(MapColor.COLOR_CYAN)
            .requiresCorrectToolForDrops().strength(3.5F, 9F).sound(SoundType.COPPER);
    }
    public static final RegistryObject<Block> SAND_ORE = block("timesand_ore", () -> new DropExperienceBlock(BlockBehaviour.Properties.copy(Blocks.GOLD_ORE), UniformInt.of(1,3)));
    public static final RegistryObject<Block> DEEP_ORE = block("deep_time_ore", () -> new DropExperienceBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_DIAMOND_ORE).lightLevel(s -> 4), UniformInt.of(3,6)));
    public static final RegistryObject<Block> VOID_ORE = block("void_ore", () -> new DropExperienceBlock(BlockBehaviour.Properties.copy(Blocks.END_STONE).requiresCorrectToolForDrops().lightLevel(s -> 4), UniformInt.of(2,5)));
    public static final RegistryObject<Block> FLOWER = block("chronostice", Relics.Bloom::new);
    public static final RegistryObject<Block> GLASS = block("rift_glass", () -> new GlassBlock(BlockBehaviour.Properties.copy(Blocks.GLASS).strength(2.5f,8f).lightLevel(s->4).noOcclusion()));
    public static final RegistryObject<Block> BRICK = block("obsidian_bricks", () -> new Block(metal().strength(4.5F, 100F).sound(SoundType.DEEPSLATE_BRICKS)));
    public static final RegistryObject<Block> CASING = block("brass_casing", () -> new Block(metal()));
    public static final RegistryObject<Block> INLAY = block("star_inlay", () -> new Block(metal().sound(SoundType.AMETHYST).lightLevel(s->9)));
    public static final RegistryObject<Block> SEAL = block("station_clock", () -> new Block(metal().lightLevel(s->15)));
    public static final RegistryObject<Item> LIBER = ITEMS.register("liber", () -> new Relics.Artifact("liber",1));
    public static final RegistryObject<Item> GLASSES = ITEMS.register("spectacles", () -> new ArmorItem(ArmorMaterials.LEATHER, ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.RARE)) {
        @Override public String getArmorTexture(ItemStack stack, net.minecraft.world.entity.Entity entity,
                                                net.minecraft.world.entity.EquipmentSlot slot, String layer) {
            return UnderneathTime.ID+":textures/models/armor/spectacles.png";
        }
    });
    public static final RegistryObject<Codec<Relics.Cache>> CACHE=LOOT.register("relics",Relics.Cache.CODEC);
    public static void init(IEventBus bus) {
        for (String name : List.of("time_sand","space_dust","brass_plate","space_coil","time_crystal","space_alloy","chrono_ingot","moon_lens","void_pearl","star_core","spacetime_alloy","orbital_gear","zenith_prism","horizon_plate","yesterday","tomorrow","midnight","eternity","quiet_dial","dawn_dial","dusk_dial","echo_seal","umbra_seal","abyss_seal","void_crystal","resonant_wire","light_spool","memory_foil","void_frame","prismatic_dust","paradox_dust")) {
            Rarity rarity = switch (name) {
                case "spacetime_alloy","eternity","midnight" -> Rarity.EPIC;
                case "void_pearl","star_core","chrono_ingot","zenith_prism","horizon_plate","yesterday","tomorrow" -> Rarity.RARE;
                case "moon_lens","time_crystal","space_alloy","orbital_gear","void_crystal" -> Rarity.UNCOMMON;
                default -> Rarity.COMMON;
            };
            ITEMS.register(name, () -> new Item(new Item.Properties().rarity(rarity)));
        }
        for (String name : List.of("time_fragment","time_diamond","chronostice_petals","time_capsule","stasis_pearl","dawn_scroll","vigil_scroll","return_scroll","dispatch"))
            ITEMS.register(name, () -> new Relics.Artifact(name,64));
        for (String name : List.of("hourglass_1","hourglass_2","hourglass_3","wristwatch","grand_watch","fate_pocket_watch","backtrack_compass","astrolabe","rift_key","anchor","remote","time_wand","phase_wand","eternal_watch","memory_locket"))
            ITEMS.register(name, () -> new Relics.Artifact(name,1));
        for (String name : List.of("time_wings","space_wings","spacetime_wings"))
            ITEMS.register(name, () -> new Relics.Wing(name));
        TABS.register("atlas", () -> CreativeModeTab.builder().title(Component.translatable("tab.underneathtime"))
                .icon(() -> LIBER.get().getDefaultInstance())
                .displayItems((params,out)-> {
                    out.accept(LIBER.get());
                    ForgeRegistries.ITEMS.getEntries().stream()
                        .filter(e->ID.equals(e.getKey().location().getNamespace()) && e.getValue()!=LIBER.get())
                        .sorted(Comparator.comparing(e->e.getKey().location().getPath()))
                        .forEach(e->out.accept(e.getValue()));
                }).build());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FLUIDS.register(bus);
        TYPES.register(bus);
        TABS.register(bus);
        LOOT.register(bus);
    }
}

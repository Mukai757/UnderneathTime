package cn.mukai.underneathtime.compat;

import cn.mukai.underneathtime.Market;
import cn.mukai.underneathtime.Relics;
import cn.mukai.underneathtime.UnderneathTime;
import cn.mukai.underneathtime.client.EngineScreen;
import cn.mukai.underneathtime.gear.Gear;
import cn.mukai.underneathtime.industry.Kind;
import cn.mukai.underneathtime.industry.Plans;
import cn.mukai.underneathtime.magic.Rites;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.*;

import static cn.mukai.underneathtime.UnderneathTime.id;
import static cn.mukai.underneathtime.UnderneathTime.item;
import static cn.mukai.underneathtime.compat.Card.text;

/**
 * Only JEI discovers this entry point. There is deliberately no reference from common
 * initialization, screens, registry classes or events. The base mod runs without JEI.
 */
@JeiPlugin
public final class AbyssJei implements IModPlugin {
    private static final EnumMap<Kind, RecipeType<Plans.Plan>> WORK = new EnumMap<>(Kind.class);
    static final RecipeType<Rites.Rite> RITES = type("stellar_ritual", Rites.Rite.class);
    static final RecipeType<Atlas.Frame> FRAMES = type("structures", Atlas.Frame.class);
    static final RecipeType<Atlas.Find> FINDS = type("discoveries", Atlas.Find.class);
    static final RecipeType<Atlas.Binding> BINDING = type("bind_tool", Atlas.Binding.class);
    static final RecipeType<Atlas.Trial> TRIALS = type("rift_trials", Atlas.Trial.class);
    static final RecipeType<Kind> SUPPLY = type("production", Kind.class);
    static final RecipeType<Market.Lot> TRADES = type("market_orders", Market.Lot.class);

    static {
        for (Kind k : Atlas.processors()) WORK.put(k, type(k.id, Plans.Plan.class));
    }

    private static <T> RecipeType<T> type(String name, Class<T> record) {
        return RecipeType.create(UnderneathTime.ID, name, record);
    }

    @Override public ResourceLocation getPluginUid() { return id("jei"); }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        for (var pair : WORK.entrySet()) {
            registration.addRecipeCategories(new ProcessCard(gui,pair.getValue(),pair.getKey()));
        }
        registration.addRecipeCategories(new RiteCard(gui), new FrameCard(gui), new FieldCard(gui),
                new BindingCard(gui), new TrialCard(gui), new SupplyCard(gui), new TradeCard(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        WORK.forEach((kind,type) -> registration.addRecipes(type, List.copyOf(Plans.of(kind))));
        registration.addRecipes(RITES, Rites.ALL);
        registration.addRecipes(FRAMES, Atlas.frames());
        registration.addRecipes(FINDS, Atlas.finds());
        registration.addRecipes(BINDING, Atlas.bindings());
        registration.addRecipes(TRIALS, Atlas.trials());
        registration.addRecipes(SUPPLY, Atlas.producers());
        registration.addRecipes(TRADES, Atlas.trades());
        info(registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        WORK.forEach((kind,type) -> registration.addRecipeCatalysts(type,item(kind.id)));
        registration.addRecipeCatalysts(RITES, item("time_altar"),item("pedestal"),item("astrolabe"));
        registration.addRecipeCatalysts(FRAMES, item("liber"));
        registration.addRecipeCatalysts(BINDING, item("time_binder"));
        registration.addRecipeCatalysts(TRIALS, item("rift_key"));
        registration.addRecipeCatalysts(TRADES, item("liber"),item("time_shop"));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(EngineScreen.class, new IGuiContainerHandler<EngineScreen>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(EngineScreen screen, double mouseX, double mouseY) {
                Kind kind = screen.getMenu().engine.kind;
                List<RecipeType<?>> pages = new ArrayList<>();
                if (WORK.containsKey(kind)) pages.add(WORK.get(kind));
                if (kind.large()) pages.add(FRAMES);
                if (kind.producer()) pages.add(SUPPLY);
                if (kind==Kind.TIME_BINDER) pages.add(BINDING);
                if (kind==Kind.TIME_SHOP) pages.add(TRADES);
                if (pages.isEmpty()) return List.of();
                boolean panel = kind.emitsTime() || kind==Kind.METRONOME || kind==Kind.CLOCK_TOWER;
                return List.of(IGuiClickableArea.createBasic(panel ? 12 : 98, 44, panel ? 181 : 41, 17,
                        pages.toArray(RecipeType<?>[]::new)));
            }
        });
    }

    private static void info(IRecipeRegistration reg) {
        for (var entry : Gear.ITEMS.getEntries()) {
            String name = entry.getId().getPath();
            if (name.startsWith("module_")) {
                reg.addItemStackInfo(new ItemStack(entry.get()),
                        Component.translatable(entry.get().getDescriptionId()+".tip"),text("info.inlay"));
            } else if (Gear.isGear(new ItemStack(entry.get()))) {
                reg.addItemStackInfo(new ItemStack(entry.get()),text("info.gear"),text("info.order"));
            }
        }
        for (String name : List.of("hourglass_1","hourglass_2","hourglass_3","wristwatch","grand_watch")) {
            ItemStack stack = Atlas.stack(name);
            reg.addItemStackInfo(stack,text("info.storage",Card.time(Relics.capacity(stack))));
        }
        for (String name : List.of("liber","astrolabe","conduit","time_altar","pedestal","time_binder",
                "relay_station","clock_tower","time_shop","chronoplasm_bucket","rift_key","fate_pocket_watch",
                "eternal_watch","backtrack_compass","memory_locket","time_wand","phase_wand","stasis_pearl",
                "time_wings","space_wings","spacetime_wings","spectacles","chronostice","dawn_scroll","vigil_scroll",
                "time_fragment","time_diamond","time_capsule","metronome","sundial")) {
            reg.addItemStackInfo(Atlas.stack(name),text("info." + name));
        }
        for (Kind kind : Kind.values()) {
            if (kind.power()) {
                reg.addItemStackInfo(Atlas.stack(kind.id),text("info.fuel",kind.flux(),Card.units(kind.energyMax())));
            } else if (kind.time()) {
                reg.addItemStackInfo(Atlas.stack(kind.id),text("info.gather",Card.units(kind.rate),
                        Card.units(kind.timeMax())), text(kind.tier>0?"info.moon":"info.producer"));
            } else if (WORK.containsKey(kind)) {
                reg.addItemStackInfo(Atlas.stack(kind.id),text("info.machine"),text(kind.large()?"info.frame"
                        :kind==Kind.PARADOX_FURNACE?"process.loss"
                        :kind==Kind.REVERSE_FURNACE?"info.reverse":"info.redstone"));
            }
        }
    }
}

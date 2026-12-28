package cn.mukai.underneathtime;

import cn.mukai.underneathtime.gear.Gear;
import cn.mukai.underneathtime.heritage.Heritage;
import cn.mukai.underneathtime.industry.Workshop;
import cn.mukai.underneathtime.magic.Celestial;
import cn.mukai.underneathtime.magic.Eclipses;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

@Mod(UnderneathTime.ID)
public class UnderneathTime {
    public static final String ID = "underneathtime";
    public static final Logger LOG = LogUtils.getLogger();
    public static ResourceLocation id(String name) {
        return new ResourceLocation(ID, name);
    }
    public static Item item(String name) {
        var id = name.contains(":") ? new ResourceLocation(name) : id(name);
        var item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null) throw new IllegalArgumentException("Unknown item " + id);
        return item;
    }
    public UnderneathTime() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        IEventBus game = MinecraftForge.EVENT_BUS;
        Registry.init(modBus);
        modBus.addListener(EmptyVessel::register);
        Workshop.init(modBus);
        Celestial.init(modBus);
        Eclipses.init(modBus);
        Heritage.init(modBus);
        Gear.init(modBus);
        Relay.init();
        game.register(TimeLedger.class);
        game.register(Transit.class);
        game.register(Story.class);
        game.register(Relics.class);
        game.register(UTCommands.class);
    }
}

package cn.mukai.underneathtime.preview;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.Registry;
import cn.mukai.underneathtime.client.*;
import cn.mukai.underneathtime.heritage.Heritage;
import cn.mukai.underneathtime.industry.*;
import cn.mukai.underneathtime.magic.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.core.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;
import java.nio.file.*;
import java.util.function.Consumer;
import static cn.mukai.underneathtime.UnderneathTime.*;

/** Only included in the -Ppreview development source set. Uses a fresh throwaway save under the dev game directory. */
@Mod.EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class ClientAudit {
    private static final Minecraft mc=Minecraft.getInstance();
    private static int stage,wait,elapsed;
    private static String screen="";
    private static boolean launched,started;
    private static final String save="UT-Playtest-"+Long.toUnsignedString(System.currentTimeMillis(),36);
    private static void capture(String name) {
        Path dest=mc.gameDirectory.toPath().resolve("inspection").resolve(save);
        try(var image=Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dest);
            image.writeToFile(dest.resolve(name+".png"));
            LOG.info("PLAYTEST recorded {}/{} stage={} screen={}",save,name,stage,screen);
        }catch(Exception ex){LOG.error("PLAYTEST snapshot failed",ex);}
    }
    private static void onServer(Consumer<ServerPlayer> task) {
        var server=mc.getSingleplayerServer();
        if(server==null || mc.player==null)return;
        var uuid=mc.player.getUUID();
        server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);if(p!=null)task.accept(p);});
    }
    private static void camera(int city,double x,double y,double z,float yaw,float pitch) {
        mc.setScreen(null);mc.options.hideGui=true;
        onServer(p->{
            p.setGameMode(GameType.SPECTATOR);
            var l=p.serverLevel().getServer().getLevel(Transit.WORLDS.get(city));
            Heritage.prepare(l,city);
            p.teleportTo(l,x,y,z,yaw,pitch);
            l.getServer().overworld().setDayTime(1300);
            l.getServer().overworld().setWeatherParameters(6000,0,false,false);
        });
    }
    private static boolean show(String key) {
        try {
            return (boolean)Class.forName("cn.mukai.underneathtime.preview.JeiAudit").getMethod("show",String.class).invoke(null,key);
        } catch (ClassNotFoundException noJei) {return false;}
        catch (Exception issue) {LOG.error("JEI display",issue);return false;}
    }
    private static void equip(String id) {
        onServer(p->{
            p.setGameMode(GameType.CREATIVE);
            p.teleportTo(p.serverLevel(),1500.5,185,1508.2,180,6);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item(id)));
        });
    }
    private static void viewpoint(double x,double y,double z,float yaw,float pitch,long time) {
        onServer(p->{
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(p.serverLevel(),x,y,z,yaw,pitch);
            p.serverLevel().getServer().overworld().setDayTime(time);
        });
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END)return;
        String s=mc.screen==null?"none":mc.screen.getClass().getSimpleName();
        if(!s.equals(screen)){screen=s;LOG.info("PLAYTEST screen={} stage={}",screen,stage);}
        if (++elapsed>7600) {capture("timeout");LOG.warn("PLAYTEST timed out");mc.stop();return;}
        if(mc.getOverlay()!=null)return;
        if(!launched) {
            if(!(mc.screen instanceof TitleScreen) || ++wait<22)return;
            launched=true;wait=0;
            var settings=new LevelSettings(save,GameType.SURVIVAL,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(save,settings,new WorldOptions(741832913L,true,false),WorldPresets::createNormalWorldDimensions);
            return;
        }
        if(mc.level==null || mc.player==null || mc.getSingleplayerServer()==null || mc.screen instanceof ReceivingLevelScreen) return;
        if (stage>=1 && stage<15 || stage>=28)mc.getToasts().clear();
        if(wait-->0)return;
        wait=18;
        switch(stage++) {
            case 0 -> {LOG.info("PLAYTEST player joined");wait=72;}
            case 1 -> {capture("00_spawn");Relay.request(Relay.OPEN,0);}
            case 2 -> {capture("01_intro");Relay.request(Relay.SIGN,1);wait=115;}
            case 3 -> {mc.setScreen(new Journal(0));}
            case 4 -> {capture("02_journal");mc.setScreen(new Journal(1));}
            case 5 -> {capture("03_bank");mc.setScreen(new Journal(2));}
            case 6 -> {capture("04_travel");mc.setScreen(new Journal(3));}
            case 7 -> {capture("05_shop");mc.setScreen(new Journal(4));}
            case 8 -> {capture("06_atlas");mc.setScreen(new Journal(5));}
            case 9 -> {capture("07_rites");mc.setScreen(new Journal(6));}
            case 10 -> {capture("08_sky");mc.setScreen(new Journal(7));}
            case 11 -> {capture("09_memory");mc.setScreen(new Journal(8));}
            case 12 -> {capture("10_settings");mc.setScreen(new Journal(Kind.STAR_LOOM));}
            case 13 -> {capture("11_machine_page");mc.setScreen(null);wait=60;}
            case 14 -> {capture("12_landing");camera(1,66,151,418,135,34);wait=180;}
            case 15 -> {capture("13_port");camera(2,-65,159,251,132,34);wait=200;}
            case 16 -> {capture("14_terrace");camera(3,643,188,366,135,33);wait=230;}
            case 17 -> {capture("15_ring");camera(3,816,231,246,143,31);wait=200;}
            case 18 -> {
                capture("16_station");
                mc.options.hideGui=false;
                onServer(p->{
                    ServerLevel l=p.serverLevel().getServer().overworld();
                    var center=new BlockPos(1500,185,1500);
                    l.getChunkAt(center);
                    for (int x=-14;x<=14;x++) for(int z=-10;z<=9;z++)
                        l.setBlockAndUpdate(center.offset(x,-1,z),((Math.abs(x)%3==0 && Math.abs(z)%3==0)?Registry.INLAY.get():Registry.BRICK.get()).defaultBlockState());
                    for(int m=0;m<Kind.values().length;m++) {
                        BlockPos pos=center.offset((m%13-6)*2,0,m/13*3);
                        l.setBlockAndUpdate(pos,Workshop.ENGINES.get(Kind.values()[m]).get().defaultBlockState().setValue(EngineBlock.FACING,Direction.SOUTH));
                    }
                    l.setBlockAndUpdate(center.offset(-2,0,6),Celestial.ALTAR.get().defaultBlockState());
                    int n=0;
                    for(Direction dir:Direction.Plane.HORIZONTAL) {
                        BlockPos spot=center.offset(-2,0,6).relative(dir,2);
                        l.setBlockAndUpdate(spot,Celestial.PEDESTAL.get().defaultBlockState());
                        ((Pedestal)l.getBlockEntity(spot)).put(p,new ItemStack(item(new String[]{"star_core","yesterday","tomorrow","light_spool"}[n++])));
                    }
                    Chronarch boss=Eclipses.ARCHON.get().create(l);
                    boss.moveTo(1503.5,185.5,1506.5,0,0);
                    boss.configure(2,p);boss.setNoAi(true);l.addFreshEntity(boss);
                    p.teleportTo(l,1500.5,187,1511,180,19);
                    p.setGameMode(GameType.CREATIVE);
                    p.setNoGravity(true);
                });wait=165;
            }
            case 19 -> {mc.options.hideGui=true;wait=22;}
            case 20 -> {
                capture("17_lab");mc.options.hideGui=false;
                onServer(p->{
                    p.teleportTo(1500.5,185,1506.5);
                    var engine=(Engine)p.serverLevel().getBlockEntity(new BlockPos(1498,185,1503));
                    if(engine!=null) NetworkHooks.openScreen(p,engine,engine.getBlockPos());
                });wait=34;
            }
            case 21 -> {
                capture("18_workshop");mc.player.closeContainer();
                onServer(p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("gear_sword")));p.setShiftKeyDown(true);p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND);p.setShiftKeyDown(false);});
                wait=31;
            }
            case 22 -> {capture("19_socket");mc.player.closeContainer();mc.setScreen(new InventoryScreen(mc.player));wait=60;}
            case 23 -> {capture("20_inventory");mc.setScreen(null);wait=18;}
            case 24 -> {mc.setScreen(new InventoryScreen(mc.player));if(!show("stellar_ritual"))stage=28;}
            case 25 -> {capture("21_jei_ritual");show("structures");}
            case 26 -> {capture("22_jei_frames");show("paradox_furnace");}
            case 27 -> {capture("23_jei_machine");mc.setScreen(null);}
            case 28 -> {mc.options.hideGui=false;mc.setScreen(new Cabinet());wait=35;}
            case 29 -> {capture("24_cabinet");mc.setScreen(null);equip("liber");wait=38;}
            case 30 -> {capture("25_codex");equip("astrolabe");}
            case 31 -> {capture("26_armillary");equip("time_wand");}
            case 32 -> {capture("27_wand");equip("phase_wand");}
            case 33 -> {capture("28_scepter");equip("hourglass_3");}
            case 34 -> {capture("29_glass");equip("gear_sword");
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                onServer(p->{
                    p.teleportTo(p.serverLevel(),1497.5,185,1508.4,155,1);
                    p.setGameMode(GameType.SURVIVAL);
                    p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(item("spectacles")));
                    p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(item("spacetime_wings")));
                    p.inventoryMenu.broadcastFullState();
                });wait=35;}
            case 35 -> {LOG.info("PLAYTEST equipped {} and {}",mc.player.getItemBySlot(EquipmentSlot.HEAD),mc.player.getItemBySlot(EquipmentSlot.CHEST));capture("30_mantle");mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);wait=25;}
            case 36 -> {capture("31_shades");mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui=true;
                viewpoint(1498.5,186.15,1510.6,180,17,17000);wait=46;}
            case 37 -> {capture("32_altar");
                viewpoint(1503.5,186.66,1510.1,180,2,17900);wait=29;}
            case 38 -> {capture("33_regent");
                viewpoint(1496.18,186.17,1509.65,216,19,18250);wait=38;}
            case 39 -> {capture("34_constellation");
                viewpoint(1487.7,187.1,1507,214,14,7400);wait=31;}
            case 40 -> {capture("35_lapidary");
                viewpoint(1507.1,187.39,1509,155,19,17900);wait=37;}
            case 41 -> {capture("36_works");
                mc.options.hideGui=false;
                mc.options.guiScale().set(3);mc.resizeDisplay();mc.setScreen(new Journal(6));wait=35;}
            case 42 -> {capture("37_small");
                mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new Journal(0));wait=28;}
            case 43 -> {capture("38_folio");
                if(mc.screen instanceof Journal j) {
                    int w=mc.getWindow().getGuiScaledWidth(),h=mc.getWindow().getGuiScaledHeight();
                    int left=(w-314+162)/2;
                    j.mouseClicked(left-84+2*124/6,(h-220)/2+9+185,0);
                }wait=18;}
            case 44 -> {capture("39_leaf");mc.setScreen(null);mc.options.hideGui=true;
                camera(3,621,131,347,137,-9);wait=150;}
            case 45 -> {onServer(p->p.serverLevel().getServer().overworld().setDayTime(18200));wait=70;}
            case 46 -> {capture("40_stars");viewpoint(561.5,115.5,287.5,129,-16,17500);wait=48;}
            case 47 -> {capture("41_crown");camera(2,-120,110,190.1,-89,-10);wait=125;}
            case 48 -> {viewpoint(-120,110,190.1,-89,-10,17600);wait=37;}
            case 49 -> {capture("42_gate");camera(1,13,111,358,0,-24);wait=128;}
            case 50 -> {viewpoint(13.5,111,358,0,-24,17300);wait=44;}
            case 51 -> {capture("43_meridian");
                onServer(p->{
                    var l=p.serverLevel().getServer().overworld();
                    p.teleportTo(l,1506.5,185.2,1510.8,180,-2);
                    for(int i=0;i<2;i++){
                        Chronarch boss=Eclipses.ARCHON.get().create(l);
                        boss.moveTo(1506.5+3.0*i,185,1506.5,0,0);
                        boss.configure(i,p);boss.setNoAi(true);l.addFreshEntity(boss);
                    }
                });wait=113;}
            case 52 -> {viewpoint(1506.5,185.15,1511.9,180,2,17800);wait=32;}
            case 53 -> {capture("44_triad");viewpoint(1506.5,185.15,1511.9,180,2,8400);wait=33;}
            case 54 -> {capture("45_keepers");viewpoint(1501,185.4,1509.52,142,8,17100);wait=28;}
            case 55 -> {capture("46_halo");viewpoint(1495,185.8,1508.82,237,9,18400);wait=31;}
            case 56 -> {capture("47_vow");mc.options.hideGui=false;LOG.info("PLAYTEST COMPLETE {}",save);mc.stop();}
        }
    }
}

package cn.mukai.underneathtime;

import cn.mukai.underneathtime.heritage.Heritage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.List;
import static cn.mukai.underneathtime.TimeLedger.*;
import static cn.mukai.underneathtime.UnderneathTime.id;

public final class Transit {
    public static final List<ResourceKey<Level>> WORLDS=List.of(Level.OVERWORLD,
            ResourceKey.create(Registries.DIMENSION,id("world")),
            ResourceKey.create(Registries.DIMENSION,id("world_normal")),
            ResourceKey.create(Registries.DIMENSION,id("world_dev")));
    public static final String[] NAMES={"原点 · 零世界","一世界 · 资源","二世界 · 城邦","三世界 · 开发","折返 · 上次出发点","归家 · 私人锚点"};
    public static int which(ServerPlayer p) {
        return Math.max(0,WORLDS.indexOf(p.level().dimension()));
    }
    public static void open(ServerPlayer p) { Relay.sync(p,2); }
    public static void save(CompoundTag d,String key,ServerPlayer p) {
        save(d,key,p.serverLevel(),p.blockPosition(),p.getYRot());
    }
    public static void save(CompoundTag d,String key,ServerLevel l,BlockPos pos,float yaw) {
        d.putString(key+"Dim",l.dimension().location().toString());
        d.putLong(key+"Pos",pos.asLong());
        d.putFloat(key+"Yaw",yaw);
    }
    public static String format(CompoundTag d,String key) {
        BlockPos pos=BlockPos.of(d.getLong(key+"Pos"));
        return d.getString(key+"Dim")+"  "+pos.toShortString();
    }
    public static boolean near(ServerPlayer p,CompoundTag d,String key,double r) {
        return p.level().dimension().location().toString().equals(d.getString(key+"Dim"))
                && BlockPos.of(d.getLong(key+"Pos")).closerToCenterThan(p.position(),r);
    }
    private static boolean floor(ServerLevel l,BlockPos pos) {
        if (l.isOutsideBuildHeight(pos.below()) || l.isOutsideBuildHeight(pos.above()) || !l.getWorldBorder().isWithinBounds(pos)) return false;
        var b=l.getBlockState(pos.below());
        return b.isFaceSturdy(l,pos.below(),Direction.UP) && !b.is(Blocks.MAGMA_BLOCK)
            && !b.is(Blocks.CACTUS) && !b.is(Blocks.CAMPFIRE) && !b.is(Blocks.SOUL_CAMPFIRE)
            && empty(l,pos) && empty(l,pos.above());
    }
    private static boolean empty(ServerLevel l,BlockPos pos) {
        var s=l.getBlockState(pos);
        return s.getCollisionShape(l,pos).isEmpty() && s.getFluidState().isEmpty()
            && !s.is(Blocks.SWEET_BERRY_BUSH) && !s.is(Blocks.WITHER_ROSE) && !s.is(Blocks.END_PORTAL) && !s.is(Blocks.END_GATEWAY)
            && !s.is(Blocks.FIRE) && !s.is(Blocks.SOUL_FIRE) && !s.is(Blocks.POWDER_SNOW) && !s.is(Blocks.NETHER_PORTAL);
    }
    public static BlockPos safe(ServerLevel level,BlockPos pos) {
        if (!level.getWorldBorder().isWithinBounds(pos)) return null;
        level.getChunkAt(pos);
        for (BlockPos at:BlockPos.withinManhattan(pos,3,5,3)) if (floor(level,at)) return at.immutable();
        if (!level.dimensionType().hasCeiling()) {
            BlockPos top=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,pos);
            if (top.getY()>level.getMinBuildHeight() && floor(level,top)) return top;
        }
        return null;
    }
    public static boolean move(ServerPlayer p,ServerLevel l,BlockPos pos,float yaw) {
        BlockPos dest=safe(l,pos);
        if (dest==null) return false;
        p.stopRiding();
        p.closeContainer();
        p.teleportTo(l,dest.getX()+0.5,dest.getY()+0.05,dest.getZ()+0.5,yaw,0);
        p.fallDistance=0;
        p.setDeltaMovement(0,0,0);
        p.invulnerableTime=40;
        l.sendParticles(ParticleTypes.REVERSE_PORTAL,p.getX(),p.getY()+1,p.getZ(),36,0.6,0.9,0.6,0.04);
        l.playSound(null,dest,SoundEvents.CHORUS_FRUIT_TELEPORT,SoundSource.PLAYERS,0.7F,0.85F);
        return true;
    }
    public static boolean recall(ServerPlayer p,CompoundTag d,String key) {
        var dim=ResourceLocation.tryParse(d.getString(key+"Dim"));
        if (dim==null || !d.contains(key+"Pos")) return false;
        ServerLevel l=p.serverLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,dim));
        if (l==null) return false;
        BlockPos position=BlockPos.of(d.getLong(key+"Pos"));
        return move(p,l,position,d.getFloat(key+"Yaw"));
    }
    static boolean safeReturn(ServerPlayer p,CompoundTag d) {
        if (recall(p,d,"body")) return true;
        if (recall(p,d,"origin") || recall(p,d,"city1")) {
            tell(p,"§6肉身所在处已不安全，改在已登记的安全位置回归。");
            return true;
        }
        var l=p.serverLevel().getServer().overworld();
        var spawn=l.getSharedSpawnPos();
        // Search just the spawn neighborhood. A loaded chunk alone is no guarantee of solid ground.
        for (int r=0;r<=32;r+=7) {
            for(int x=-r;x<=r;x+=7)for(int z=-r;z<=r;z+=7) {
                if (Math.max(Math.abs(x),Math.abs(z))!=r) continue;
                if(move(p,l,spawn.offset(x,0,z),l.getSharedSpawnAngle())) {
                    tell(p,"§6已在主世界出生地附近重新找到安全落点。");
                    return true;
                }
            }
        }
        return false;
    }
    public static void arrival(ServerPlayer p,boolean challenge) {
        ServerLevel dest=p.serverLevel().getServer().getLevel(WORLDS.get(1));
        if (dest==null) { tell(p,"没有找到资源世界，请重新载入维度数据。"); return; }
        BlockPos spawn=Heritage.prepare(dest,1);
        save(data(p),"city1",dest,spawn,0);
        if (challenge) {
            for (int attempt=0;attempt<8;attempt++) {
                var rnd=p.getRandom();
                int x=spawn.getX()+rnd.nextInt(257)+170;
                int z=spawn.getZ()+rnd.nextInt(320)-160;
                BlockPos at=dest.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,new BlockPos(x,0,z));
                if (move(p,dest,at,0)) return;
            }
        }
        if (!move(p,dest,spawn,0)) tell(p,"城镇落点受阻，请从时之书重试。");
    }
    public static boolean cleared(CompoundTag d) {
        return d.getInt("role")!=3 || d.getInt("mined")>=32 || d.getInt("kills")>=3 || d.getInt("highest")>0;
    }
    /** 同一世界内的本地航线用原版单价格数，跨界使用起点锚定费。 */
    public static long fare(int w,double distance) {
        return switch(w) {
            case 2 -> (long)Math.ceil(Math.max(1,distance)*3);
            case 3 -> (long)Math.ceil(Math.max(1,distance)*10);
            default -> 180;
        };
    }
    public static long price(ServerPlayer p,int route) {
        CompoundTag d=data(p);
        if (d.getInt("ending")==2 || route==0 || (route==1 && d.getInt("highest")==0) || (route==2 && d.getInt("pass")>0)) return 0;
        if (route>=1 && route<=3) {
            if (which(p)==route && d.contains("city"+route+"Pos")) {
                double r=Math.sqrt(p.blockPosition().distSqr(BlockPos.of(d.getLong("city"+route+"Pos"))));
                return fare(route,r);
            }
            return route==1?180:route==2?21600:43200;
        }
        String key=route==4?"last":"home";
        if (p.level().dimension().location().toString().equals(d.getString(key+"Dim")))
            return fare(which(p),Math.sqrt(p.blockPosition().distSqr(BlockPos.of(d.getLong(key+"Pos")))));
        return route==4?300:600;
    }
    public static String lock(CompoundTag d,int route) {
        if (route<0 || route>=NAMES.length || d.getInt("role")==0) return "未签约";
        if (!cleared(d)) return "挖石 32 次或击杀 3 只敌怪";
        if (route==2 && d.getInt("pass")==0 && d.getInt("highest")<2 && !Story.has(d,"echo")) return "击败回声卫士或使用免票";
        if (route==3 && d.getInt("highest")<3 && !Story.has(d,"umbra")) return "击败无影列车长";
        if (route==4 && !d.contains("lastDim")) return "尚无出发记录";
        if (route==5 && !d.contains("homeDim")) return "潜行使用坐标锚定器";
        return "";
    }
    public static boolean travel(ServerPlayer p,int route) { return travel(p,route,false); }
    static boolean travelWithTicket(ServerPlayer p) { return travel(p,1,true); }
    private static boolean travel(ServerPlayer p,int route,boolean ticket) {
        if (!isActive(p) || !p.isAlive() || p.isSpectator() || p.isPassenger() || p.isSleeping() || p.isChangingDimension()) return false;
        var d=data(p);
        String reason=lock(d,route);
        if (!reason.isBlank()) { tell(p,"§e"+reason); return false; }
        long now=p.serverLevel().getServer().overworld().getGameTime();
        if (now<d.getLong("routeCooldown")) { tell(p,"坐标仍在校准，请稍等。"); return false; }
        long cost=ticket && route==1?0:price(p,route);
        if (balance(p)<=cost) { tell(p,"航程需要 "+words(cost)+" 并保留一秒。原点免票。"); return false; }
        var from=new CompoundTag();
        save(from,"last",p);
        boolean success;
        if (route>=1 && route<=3) {
            ServerLevel l=p.serverLevel().getServer().getLevel(WORLDS.get(route));
            if (l==null) { tell(p,"目的地维度未加载。"); return false; }
            var spawn=Heritage.prepare(l,route);
            save(d,"city"+route,l,spawn,0);
            success=move(p,l,spawn,0);
        } else {
            success=recall(p,d,route==0?"origin":route==4?"last":"home");
            if (!success && route==0) {
                ServerLevel l=p.serverLevel().getServer().overworld();
                success=move(p,l,l.getSharedSpawnPos(),l.getSharedSpawnAngle());
            }
        }
        if (!success) { tell(p,"附近没有安全的落脚点。没有扣费。"); return false; }
        d.merge(from);
        spend(p,cost);
        if (route==2 && cost==0 && d.getInt("pass")>0) { d.putInt("pass",0); Story.signal(p,"free_pass"); }
        d.putLong("routeCooldown",now+80);
        Story.signal(p,"travel");
        if (route==1 && role(p)==3) Story.signal(p,"awaken");
        tell(p,"§a抵达"+NAMES[route]+" §7· "+(cost==0?"免票":words(cost)));
        Relay.sync(p,-1);
        return true;
    }
    @SubscribeEvent public static void changed(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || role(p)==0) return;
        if (e.getTo()==Level.NETHER) Story.signal(p,"nether");
        if (e.getTo()==Level.END) Story.signal(p,"end");
        int w=which(p);
        if (w>0) {
            data(p).putInt("highest",Math.max(w,data(p).getInt("highest")));
            Story.signal(p,"city"+w);
        }
    }
}

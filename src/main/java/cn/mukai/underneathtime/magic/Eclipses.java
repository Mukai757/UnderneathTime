package cn.mukai.underneathtime.magic;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.Registry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import java.util.*;
import static cn.mukai.underneathtime.TimeLedger.*;
import static cn.mukai.underneathtime.UnderneathTime.*;

public final class Eclipses {
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,ID);
    public static final RegistryObject<EntityType<Chronarch>> ARCHON=TYPES.register("chronarch",()->EntityType.Builder.of(Chronarch::new,MobCategory.MONSTER)
            .sized(.98f,2.68f).clientTrackingRange(12).updateInterval(2).fireImmune().build(id("chronarch").toString()));
    public static final String[] NAMES={"回声卫士","无影列车长","第十三刻 · 守夜人"};
    public static final String[] FLAGS={"echo","umbra","abyss"};
    public static final String[] SEALS={"echo_seal","umbra_seal","abyss_seal"};
    public static void init(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(Eclipses::attributes);
    }
    private static void attributes(EntityAttributeCreationEvent ev) {
        ev.put(ARCHON.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,120).add(Attributes.ATTACK_DAMAGE,6)
                .add(Attributes.MOVEMENT_SPEED,.25).add(Attributes.FOLLOW_RANGE,40).add(Attributes.ARMOR,4)
                .add(Attributes.KNOCKBACK_RESISTANCE,.65).build());
    }
    public static void invoke(ServerPlayer p) {
        var l=p.serverLevel();
        var off=p.getOffhandItem();
        int stage=Transit.which(p)-1;
        if (stage<0 || stage>2) {tell(p,"请在一、二、三世界的野外使用裂隙钥匙。");return;}
        if (!p.getMainHandItem().is(item("rift_key")) || !off.is(item(SEALS[stage]))) {
            tell(p,"主手持裂隙钥匙，副手持"+item(SEALS[stage]).getDescription().getString()+"。");return;
        }
        if (stage>0 && !Story.has(data(p),FLAGS[stage-1])) {tell(p,"上一道裂隙尚未闭合。");return;}
        if (l.getDifficulty()==Difficulty.PEACEFUL) {tell(p,"和平模式不能唤醒守门者，请在简单或以上难度挑战。");return;}
        if (!l.getEntitiesOfClass(Chronarch.class,p.getBoundingBox().inflate(96)).isEmpty()) {tell(p,"附近已有裂隙。");return;}
        if (!p.onGround() || !l.canSeeSky(p.blockPosition().above()) || p.isInWater() || !l.mayInteract(p,p.blockPosition())) {
            tell(p,"寻找城外露天、平坦的实地。");return;
        }
        BlockPos origin=p.blockPosition(),at=null;
        int[] xs={13,-134,543},zs={364,189,271};
        if (Math.hypot(origin.getX()-xs[stage],origin.getZ()-zs[stage])<112) {
            tell(p,"请远离主城中心至少 112 格。可从城门出发寻找空地。");return;
        }
        for (int i=0;i<12;i++) {
            double r=i*Math.PI/6;
            BlockPos pos=origin.offset((int)Math.round(Math.cos(r)*6),0,(int)Math.round(Math.sin(r)*6));
            var test=Transit.safe(l,pos);
            if (test!=null && Math.abs(test.getY()-origin.getY())<=3 && l.getBlockState(test.above(2)).isAir() &&
                    l.noCollision(new AABB(test).inflate(.1,0,.1).expandTowards(0,2,0))) {at=test;break;}
        }
        if (at==null) {tell(p,"周围没有足够的空间，请清出一片平地。");return;}
        Chronarch entity=ARCHON.get().create(l);
        if (entity==null) return;
        entity.moveTo(at.getX()+.5,at.getY()+.05,at.getZ()+.5,p.getYRot()+180,0);
        entity.configure(stage,p);
        if (!l.addFreshEntity(entity)) return;
        if (!p.isCreative()) off.shrink(1);
        p.getCooldowns().addCooldown(item("rift_key"),200);
        l.playSound(null,at,SoundEvents.WARDEN_EMERGE,SoundSource.HOSTILE,1.3f,1.3f);
        l.sendParticles(ParticleTypes.REVERSE_PORTAL,at.getX(),at.getY()+1,at.getZ(),100,1.2,1.2,1.2,.18);
        tell(p,"§d"+NAMES[stage]+"醒来。红圈要离开，蓝圈要靠近，金线向侧面闪避。");
    }
    public static void finish(ServerPlayer p,int stage) {
        boolean first=!Story.has(data(p),FLAGS[stage]);
        Story.signal(p,FLAGS[stage]);
        if (first) {
            credit(p,new long[]{25200,48600,86400}[stage]);
            give(p,item(new String[]{"chrono_ingot","star_core","midnight"}[stage]),stage==0?2:1);
            tell(p,new String[]{"§6卫士交出一张旧车票和七小时生命。二世界的轨道已经接通。",
                    "§6列车在无人站台停靠。你获得十三个半小时和通往三世界的坐标。",
                    "§6所有停住的钟终于走过了十二点。翻开时之书，选择要留下的未来。"}[stage]);
        } else give(p,item("time_fragment"),4*(stage+1));
    }
}

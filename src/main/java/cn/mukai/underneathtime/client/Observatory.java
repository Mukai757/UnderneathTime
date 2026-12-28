package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.*;
import cn.mukai.underneathtime.industry.*;
import cn.mukai.underneathtime.magic.*;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import java.util.*;
import static java.lang.Math.*;
import static cn.mukai.underneathtime.client.StarBrush.*;

/** Client-only celestial layer. A nearby altar is an ordinary block, even in an older save. */
final class Observatory {
    private Observatory(){}
    private static ClientLevel level;
    private static final Map<BlockPos,Integer> altars=new LinkedHashMap<>();
    private static final Map<BlockPos,Kind> machines=new LinkedHashMap<>();
    private static final int NEAR=24,MAX_CENTERS=36;
    private static int cursor,ticks;
    private static final int[] ORDER={0,1,-1};
    private static final Direction[] SIDES={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};

    static void clear(){Armillary.clear();RiteBloom.clear();level=null;altars.clear();machines.clear();cursor=0;ticks=0;}
    private static boolean close(BlockPos p,BlockPos camera){
        return camera.distSqr(p)<NEAR*NEAR && level.hasChunkAt(p);
    }
    static void track(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getInstance();
        if(level!=mc.level){clear();level=mc.level;}
        if(level==null || mc.player==null || mc.isPaused())return;
        RiteBloom.tick(level);
        BlockPos cp=mc.gameRenderer.getMainCamera().getBlockPosition().immutable();
        ++ticks;
        if(ticks%5==0)Armillary.reset(level,cp);
        altars.keySet().removeIf(p->!close(p,cp) || !level.getBlockState(p).is(Celestial.ALTAR.get()));
        if ((ticks%10)==0) machines.keySet().removeIf(p->!close(p,cp) || !(level.getBlockEntity(p) instanceof Engine));
        if(mc.hitResult instanceof BlockHitResult hit && level.getBlockState(hit.getBlockPos()).is(Celestial.ALTAR.get()))
            altars.put(hit.getBlockPos().immutable(),0);
        // No chunk tickets. Inspect a single section's palette per client tick. A full walk
        // only occurs if this palette actually contains the otherwise entity-less altar.
        int index=cursor++%27;
        int sx=(cp.getX()>>4)+ORDER[index%3],sz=(cp.getZ()>>4)+ORDER[(index/3)%3];
        int sy=(cp.getY()>>4)+ORDER[index/9];
        var chunk=level.getChunkSource().getChunk(sx,sz,ChunkStatus.FULL,false);
        if(chunk!=null) {
            if (index<9 && machines.size()<96) for(var be:chunk.getBlockEntities().values()) {
                if(!close(be.getBlockPos(),cp))continue;
                if(be instanceof Engine engine && (engine.kind.large() || engine.kind.tier>=3 || engine.kind==Kind.STAR_LOOM))
                    machines.put(be.getBlockPos(),engine.kind);
                if(be instanceof Pedestal) for(Direction dir:SIDES) {
                    BlockPos origin=be.getBlockPos().relative(dir,2);
                    if(level.hasChunkAt(origin) && level.getBlockState(origin).is(Celestial.ALTAR.get()))altars.put(origin,0);
                }
            }
            int i=level.getSectionIndexFromSectionY(sy);
            if(i>=0 && i<chunk.getSections().length && altars.size()<MAX_CENTERS){
                var section=chunk.getSection(i);
                var altar=Celestial.ALTAR.get();
                if(section.maybeHas(state->state.is(altar))) {
                    for(int k=0;k<4096 && altars.size()<MAX_CENTERS;k++){
                        int x=k&15,z=(k>>4)&15,y=k>>8;
                        if(section.getBlockState(x,y,z).is(altar)){
                            BlockPos p=new BlockPos(sx*16+x,sy*16+y,sz*16+z);
                            if(close(p,cp)) altars.put(p,0);
                        }
                    }
                }
            }
        }
        altars.replaceAll((p,mask)->{
            int count=0;
            for (int i=0;i<4;i++) {
                BlockPos side=p.relative(SIDES[i],2);
                if (level.hasChunkAt(side) && level.getBlockEntity(side) instanceof Pedestal offer){
                    count|=1<<i;
                    if(!offer.stack().isEmpty())count|=1<<(i+4);
                }
            }
            if(ticks%5==0)Armillary.discover(level,p,count);
            return count;
        });
    }
    static void draw(RenderLevelStageEvent e) {
        Minecraft mc=Minecraft.getInstance();
        if(level==null || mc.level!=level || mc.player==null)return;
        float dt=e.getPartialTick();
        double t=(level.getGameTime()%216000+dt)/20.;
        if(e.getStage()==RenderLevelStageEvent.Stage.AFTER_SKY){
            int city=Transit.WORLDS.indexOf(level.dimension());
            if(city<0)return;
            boolean observing=mc.player.isHolding(UnderneathTime.item("astrolabe"));
            if(city==0 && !(observing || !altars.isEmpty() || !Armillary.idle()))return;
            float intensity=Mth.clamp(level.getStarBrightness(dt)*2F,0,1)*(1-level.getRainLevel(dt));
            if(intensity>.03 || observing)sky(e,t,city,intensity,observing);
            return;
        }
        if(e.getStage()==RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES){
            RiteBloom.models(e,mc,level);
            return;
        }
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var cam=e.getCamera().getPosition();
        boolean detailed=mc.options.particles().get()!=ParticleStatus.MINIMAL;
        int district=Transit.WORLDS.indexOf(level.dimension());
        boolean showCity=district>0 && detailed && activeCity(district,cam);
        if(altars.isEmpty() && machines.isEmpty() && Armillary.idle() && RiteBloom.idle() && OmenPainter.idle() && !showCity)return;
        StarBrush pen=new StarBrush(e,false,true);
        try {
            if(detailed)Armillary.draw(pen,e,level,t);
            OmenPainter.draw(pen,level,dt,detailed);
            RiteBloom.draw(pen,level,dt,detailed);
            if(showCity)landmarks(pen,district,t,dt);
            int visible=0;
            boolean guide=detailed && mc.player.isHolding(Registry.INLAY.get().asItem());
            for (var entry:altars.entrySet()) {
                BlockPos p=entry.getKey();
                if(guide && (entry.getValue()&15)==15 && p.distToCenterSqr(cam)<16*16 && visible<5)
                    Armillary.guide(pen,level,p,t);
                if(!e.getFrustum().isVisible(new AABB(p).inflate(2.5)))continue;
                if(visible++>=16)break;
                drawAltar(pen,p,entry.getValue(),t,detailed && cam.distanceToSqr(Vec3.atCenterOf(p))<256 && visible<=6);
            }
            if(detailed) {
                int count=0;
                for(var entry:machines.entrySet()){
                    BlockPos p=entry.getKey();
                    if(!e.getFrustum().isVisible(new AABB(p).inflate(.58)) || !level.hasChunkAt(p))continue;
                    var state=level.getBlockState(p);
                    if(!(state.getBlock() instanceof EngineBlock) || !state.getValue(EngineBlock.LIT) ||
                        !level.getBlockState(p.above()).isAir())continue;
                    if(count++>=18)break;
                    Kind k=entry.getValue();
                    Vec3 o=Vec3.atBottomCenterOf(p).add(0,1.095,0);
                    if(cam.distanceToSqr(o)>169)continue;
                    int tone=k.power()?GOLD:k.large()?VIOLET:ICE;
                    double phase=t+p.getZ()*.3+p.getX()*.7;
                    pen.disc(o,.36,phase*.55,DIAL,tone,.63);
                    for(int j=0;j<4;j++){
                        double a=phase*.8+j*PI/2;
                        pen.light(o.add(.24*cos(a),.06+.064*sin(a*3),.24*sin(a)),.102,STAR,tone,.87);
                    }
                }
            }
        }finally{pen.finish();}
    }
    private static final BlockPos[] PORTS={BlockPos.ZERO,new BlockPos(13,107,364),
            new BlockPos(-134,107,189),new BlockPos(543,107,271)};
    private static boolean activeCity(int id,Vec3 cam) {
        BlockPos marker=PORTS[id];
        return cam.distanceToSqr(Vec3.atCenterOf(marker))<16384 && level.hasChunkAt(marker)
            && level.getBlockState(marker).is(Blocks.LODESTONE);
    }
    /** Read-only landmarks. In older or custom saves the original arrival marker must still exist.
     * The effects live entirely above the street, apart from a small compass laid on its surface. */
    private static void landmarks(StarBrush b,int city,double time,float dt) {
        Vec3 center=Vec3.atBottomCenterOf(PORTS[city]).add(0,2.024,0);
        int tint=city==1?GOLD:city==2?ICE:VIOLET;
        double visibility=Mth.clamp((128.-center.distanceTo(b.eye))/28.,0.,1.);
        double dark=Mth.clamp(level.getStarBrightness(dt)*2.,0.,1.);
        double power=visibility*(.36+.64*dark);
        double angle=time*PI/18;
        b.disc(center,city==2?1.52:2.3,angle*.4,DIAL,tint,.76*power);
        b.disc(center.add(0,.013,0),1.19,-angle,MAP,WHITE,.65*power);
        for (int i=0;i<12;i++){
            double a=angle*.5+i*PI/6,u=(time*.27+i*.618)%1;
            b.light(center.add(cos(a)*1.19,.13+u*1.37,sin(a)*1.19),.075,STAR,tint,sin(u*PI)*.88*power);
        }
        if (city==1) {
            // The stopped hands stay exactly where the port's builders left them.
            double nearZ=b.eye.z<401?389.6:413.4;
            Vec3 hub=vec(13.5,133.5,nearZ);
            b.ring(hub,17.4,PI/2,0,angle*.14,DIAL,GOLD,power*.72);
            b.ring(hub,15.8,PI/2,0,-angle*.22,CIRCLE,ICE,power*.73);
            b.light(hub,3.8,STAR,GOLD,power*.76);
            for(int i=0;i<12;i++){
                double a=i*PI/6+angle*.14;
                Vec3 point=hub.add(16.37*cos(a),16.37*sin(a),0);
                b.light(point,i%3==0?1.93:1.14,STAR,i%3==0?WHITE:GOLD,power*.98);
            }
        } else if (city==2) {
            Vec3 hub=vec(-107.5,113.9,190.5);
            b.ring(hub,3.65,PI/2,PI/2,angle*.4,DIAL,WHITE,.6*power);
            b.ring(hub,3.28,PI/2,PI/2,-angle*.71,CIRCLE,ICE,.92*power);
            b.shaft(hub.add(0,-4.7,0),hub.add(0,4.7,0),2.8,ICE,power*.15);
            for(int i=0;i<18;i++){
                double u=(time*.23+i*.618034)%1;
                b.light(hub.add(.45*sin(angle*i),u*7.-3.5,2.85*cos(i*1.349)),.18,STAR,ICE,sin(u*PI)*power);
            }
        } else {
            // The four historic beacons keep their own hues. A suspended, non-solid
            // miniature of the ring is visible only above the central rotunda.
            Vec3 hub=center.add(0,15.6+.29*sin(angle*2),0);
            b.gem(hub,.75,2.48,angle*1.5,ICE,.94*power);
            b.light(hub,5.21,GLOW,ICE,power*.46);
            b.ring(hub,3.37,PI*.22,angle,-angle,DIAL,WHITE,.89*power);
            b.ring(hub,4.1,PI*.4,-angle*.75,angle*.5,CIRCLE,GOLD,.9*power);
            b.ring(hub,4.6,PI*.14,angle*.58,angle*.84,DIAL,VIOLET,.72*power);
            b.shaft(hub.add(0,-2.33,0),hub.add(0,12.1,0),.9,ICE,power*.42);
            beacon(b,491,118,250,ICE,time,power);
            beacon(b,527,117,229,0x85ffc6,time,power);
            beacon(b,587,116,258,VIOLET,time,power);
            beacon(b,528,115,303,0xffb386,time,power);
        }
    }
    private static void beacon(StarBrush b,int x,int y,int z,int col,double t,double brightness) {
        var tip=new BlockPos(x,y-1,z);
        if(!level.hasChunkAt(tip) || !level.getBlockState(tip).is(Blocks.LIGHTNING_ROD))return;
        Vec3 p=vec(x+.5,y+.2,z+.5);
        b.light(p,.99,STAR,col,brightness*.91);
        b.shaft(p,p.add(0,9,0),.52,col,brightness*.38);
        b.disc(p.add(0,.5,0),1.54,t*PI/6,DIAL,col,.87*brightness);
    }
    private static void drawAltar(StarBrush b,BlockPos pos,int mask,double t,boolean detailed) {
        Vec3 base=Vec3.atBottomCenterOf(pos);
        int on=Integer.bitCount(mask>>4);
        boolean linked=(mask&15)==15,ready=on==4;
        double pulse=.5+.5*sin(PI*t),angle=t*PI/8;
        Vec3 center=base.add(0,1.39+.055*sin(t*PI/2),0);
        int color=ready?0xaaf5ff:ICE;
        b.disc(base.add(0,.925,0),.515,angle*.5,MAP,WHITE,.88);
        b.light(center,.68,GLOW,color,.47+.12*pulse);
        b.shaft(base.add(0,.87,0),center.add(0,.31,0),.21,color,.54);
        b.gem(center,.144,.359,t*PI/3,ICE,1);
        b.ring(center,.44,PI*.10,angle,-angle*2,DIAL,GOLD,.99);
        b.ring(center,.50,PI*.42,angle+1,angle,CIRCLE,ICE,.82);
        if(detailed) {
            b.ring(center,.41,PI*.26,-angle+1,-angle,CIRCLE,WHITE,.7);
            b.light(center,.20,STAR,WHITE,.92);
            for(int j=0;j<10;j++){
                double f=(j*.618034+t/4)%1;
                double a=j*2.25+angle*2;
                b.light(base.add(.4*cos(a),.93+f*1.12,.4*sin(a)),.026+.068*(j%3==0?1:.35),
                        STAR,j%3==0?GOLD:ICE,sin(f*PI));
            }
        }
        if(linked) {
            b.disc(base.add(0,.901,0),1.91,-angle*.43,DIAL,ICE,ready?.71:.28);
            if (ready) {
                b.disc(base.add(0,.915,0),1.69,angle*.32,MAP,WHITE,.6);
                b.shaft(base.add(0,.91,0),base.add(0,4.42,0),.32,color,.32);
                b.light(center.add(0,.40,0),.41,STAR,WHITE,.76+.2*pulse);
            }
        }
        for(int i=0;i<4;i++) {
            if((mask&(1<<i))==0)continue;
            Direction direction=SIDES[i];
            int x=direction.getStepX(),z=direction.getStepZ();
            Vec3 foot=base.add(2*x,.93,2*z),p=base.add(2*x,1.21,2*z);
            boolean offering=(mask&(16<<i))!=0;
            b.disc(foot,.416,angle,DIAL,offering?GOLD:LAPIS,offering?.95:.51);
            if(!offering)continue;
            b.light(p,.31,GLOW,GOLD,.5);
            Vec3 last=p;
            int steps=detailed?14:5;
            for(int j=1;j<=steps;j++){
                double f=j/(double)steps;
                Vec3 next=p.lerp(center,f).add(0,.27*sin(f*PI),0);
                b.thread(last,next,.0065,GOLD,.92);
                if(detailed)b.thread(last.add(0,.04,0),next.add(0,.04,0),.0027,ICE,.65);
                last=next;
            }
            if(detailed)for(int n=0;n<2;n++) {
                double s=(t*.5+n*.5+i*.25)%1;
                b.light(p.lerp(center,s).add(0,.27*sin(s*PI),0),.124,STAR,n==0?WHITE:GOLD,.96);
            }
        }
    }
    static final int[][][] GLYPHS={
        {{-15,-3},{-9,6},{-3,3},{0,11},{6,4},{12,8},{16,-2},{6,-5},{-5,-6},{-15,-3}},
        {{-17,7},{-10,5},{-6,-3},{2,-6},{11,-4},{16,2},{7,1},{-1,5},{-10,5}},
        {{-14,6},{-8,10},{-2,4},{6,7},{12,3},{6,-4},{-1,-10},{-8,-5},{-2,4}}
    };
    private static final Vec3[][] SIGNS={pattern(-41,31,GLYPHS[0]),pattern(77,28,GLYPHS[1]),pattern(196,33,GLYPHS[2])};
    private static Vec3 direction(double x,double y) {
        double u=toRadians(x),v=toRadians(y),r=36*cos(v);
        return vec(r*sin(u),36*sin(v),r*cos(u));
    }
    private static Vec3[] pattern(double x,double y,int[][] points) {
        var result=new Vec3[points.length];
        for(int i=0;i<points.length;i++)result[i]=direction(x+points[i][0],y+points[i][1]);
        return result;
    }
    private static final int H=32,V=9;
    private static final Vec3[][] DOME=new Vec3[H+1][V+1];
    static {
        for(int i=0;i<=H;i++)for(int j=0;j<=V;j++)
            DOME[i][j]=direction(-110.+360.*i/H,93.-108.*j/V);
    }
    private static void sky(RenderLevelStageEvent e,double t,int city,float alpha,boolean holding) {
        if(alpha>.03){
            StarBrush curve=new StarBrush(e,true,false);
            int tint=city==1?0xf0efff:city==2?0xbdf5ff:city==3?0xe4d6ff:0xc8ddff;
            try{
                for(int i=0;i<H;i++)for(int j=0;j<V;j++)
                    curve.belt(DOME[i][j],DOME[i+1][j],DOME[i+1][j+1],DOME[i][j+1],
                            i/(float)H,j/(float)V,(i+1)/(float)H,(j+1)/(float)V,tint,.93*alpha);
            }finally{curve.finish();}
        }
        StarBrush stars=new StarBrush(e,true,true);
        try {
            for(int i=0;i<SIGNS.length;i++) {
                int tint=i==0?GOLD:i==1?ICE:VIOLET;
                int study=ClientBridge.state.getInt("study");
                double a=holding && i==study?1:alpha*.78;
                if(a<.02)continue;
                Vec3 prev=null;
                for(int j=0;j<SIGNS[i].length;j++){
                    Vec3 p=SIGNS[i][j];
                    double glow=.8+.16*sin(t*PI*.5+j*1.72);
                    if(prev!=null)stars.thread(prev,p,.014,tint,a*(holding?.81:.49));
                    stars.light(p,j%3==0?1.72:.95,STAR,tint,a*glow);
                    stars.light(p,.103,FLARE,WHITE,a);
                    prev=p;
                }
            }
            if (alpha>.2) {
                double phase=t%19;
                if (phase<2.4) {
                    double u=(int)(t/19)*139+phase*25;
                    Vec3 head=direction(u,42-phase*11);
                    double f=sin(PI*phase/2.4)*alpha;
                    stars.light(head,1.7,STAR,WHITE,f);
                    for(int i=1;i<=13;i++){
                        Vec3 q=direction(u-i*.6,42-phase*11+i*.27);
                        stars.thread(head,q,.018,ICE,f*(1-i/14.));
                        head=q;
                    }
                }
            }
        }finally{stars.finish();}
    }
}

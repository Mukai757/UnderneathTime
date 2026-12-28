package cn.mukai.underneathtime.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import static java.lang.Math.*;

/** A dedicated batch with no depth writes. Cards and fine strands share one texture,
 * use the world's depth buffer, and have no effect on a subsequent mod's batch. */
public final class StarBrush implements AutoCloseable {
    public static final int WHITE=0xf4fbff,ICE=0x72ddff,LAPIS=0x6995fc,GOLD=0xffcf86,VIOLET=0xc599ff;
    public static final int MAP=0,DIAL=1,GLOW=2,STAR=3,SHAFT=4,SOLID=5,FLARE=6,JEWEL=7,VORTEX=8,CIRCLE=9;
    static final double TAU=PI*2;
    static Vec3 vec(double x,double y,double z){return new Vec3(x,y,z);}
    private static class Pass extends RenderType {
        private Pass(){super("ut_air",DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,4096,false,false,()->{},()->{});}
        static RenderType layer(ResourceLocation tex,boolean sky) {
            var state=CompositeState.builder()
                    .setShaderState(POSITION_COLOR_TEX_SHADER)
                    .setTextureState(new TextureStateShard(tex,true,false))
                    .setDepthTestState(sky?NO_DEPTH_TEST:LEQUAL_DEPTH_TEST)
                    .setTransparencyState(sky && !tex.equals(ATLAS)?LIGHTNING_TRANSPARENCY:TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL)
                    .setOutputState(sky?MAIN_TARGET:PARTICLES_TARGET).createCompositeState(false);
            return create("underneathtime:"+(sky?"sky_":"air_")+tex.getPath().hashCode(),
                    DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,65536,false,false,state);
        }
    }
    private static final ResourceLocation ATLAS=Ink.page("effigy");
    private static final RenderType AIR=Pass.layer(ATLAS,false),SKY=Pass.layer(ATLAS,true),
            BELT=Pass.layer(Ink.page("astral_belt"),true);
    private static final MultiBufferSource.BufferSource PAINT=MultiBufferSource.immediate(new BufferBuilder(196608));
    private final Matrix4f pose;
    private final VertexConsumer pen;
    final Vec3 right,up,eye;
    final Camera camera;
    StarBrush(RenderLevelStageEvent event,boolean sky,boolean stars) {
        camera=event.getCamera();
        eye=sky?Vec3.ZERO:camera.getPosition();
        var left=camera.getLeftVector();
        var above=camera.getUpVector();
        right=vec(-left.x(),-left.y(),-left.z());
        up=vec(above.x(),above.y(),above.z());
        pose=event.getPoseStack().last().pose();
        pen=PAINT.getBuffer(sky?stars?SKY:BELT:AIR);
    }
    /** Open a batch for one AFTER_PARTICLES callback. Use try-with-resources.
     * The caller owns the batch exclusively and must finish before returning. */
    public static StarBrush begin(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)
            throw new IllegalArgumentException("StarBrush is available after particles");
        return new StarBrush(event,false,true);
    }
    @Override public void close(){finish();}
    void finish(){PAINT.endBatch();}
    private void pixel(Vec3 pt,float u,float v,int col,int alpha) {
        pen.vertex(pose,(float)(pt.x-eye.x),(float)(pt.y-eye.y),(float)(pt.z-eye.z))
                .color((col>>16)&255,(col>>8)&255,col&255,alpha).uv(u,v).endVertex();
    }
    private static int opacity(double a){return Mth.clamp((int)(a*255+.5),0,255);}
    void belt(Vec3 ll,Vec3 lr,Vec3 ur,Vec3 ul,float x0,float y0,float x1,float y1,int color,double a) {
        int alpha=opacity(a);
        pixel(ll,x0,y0,color,alpha);pixel(lr,x1,y0,color,alpha);
        pixel(ur,x1,y1,color,alpha);pixel(ul,x0,y1,color,alpha);
    }
    void face(Vec3 ll,Vec3 lr,Vec3 ur,Vec3 ul,int tex,int col,double a) {
        float u=tex<2?tex*.5f:(tex-2)%4*.25f;
        float v=tex<2?0:tex<6?.5f:.75f;
        float span=tex<2?.5f:.25f;
        float gap=tex==SOLID?.08f:.001f;
        belt(ll,lr,ur,ul,u+gap,v+span-gap,u+span-gap,v+gap,col,a);
    }
    public void sheet(Vec3 pos,Vec3 u,Vec3 v,int tex,int col,double alpha) {
        if (alpha<=.0039)return;
        Vec3 a=pos.subtract(u),b=pos.add(u);
        face(a.subtract(v),b.subtract(v),b.add(v),a.add(v),tex,col,alpha);
    }
    public void light(Vec3 p,double radius,int tex,int col,double alpha) {
        sheet(p,right.scale(radius),up.scale(radius),tex,col,alpha);
    }
    public void thread(Vec3 a,Vec3 b,double width,int col,double alpha) {
        Vec3 cross=a.subtract(eye).cross(b.subtract(a));
        if (cross.lengthSqr()<1E-12)return;
        Vec3 normal=cross.scale(width/sqrt(cross.lengthSqr()));
        face(a.add(normal),a.subtract(normal),b.subtract(normal),b.add(normal),SOLID,col,alpha);
    }
    public void shaft(Vec3 a,Vec3 b,double radius,int col,double alpha) {
        Vec3 axis=b.subtract(a);
        Vec3 normal=axis.cross(a.subtract(eye)).normalize();
        sheet(a.add(axis.scale(.5)),normal.scale(radius),axis.scale(.5),SHAFT,col,alpha);
    }
    public void disc(Vec3 p,double radius,double spin,int tex,int col,double alpha) {
        double x=radius*cos(spin),z=radius*sin(spin);
        sheet(p,vec(x,0,z),vec(z,0,-x),tex,col,alpha);
    }
    /** A plane set obliquely to the horizon. Its axis and node precess separately. */
    public void ring(Vec3 center,double radius,double tilt,double node,double spin,int tex,int col,double alpha) {
        Vec3 a=vec(cos(node),0,sin(node)),b=vec(-sin(node)*cos(tilt),sin(tilt),cos(node)*cos(tilt));
        double x=radius*cos(spin),z=radius*sin(spin);
        sheet(center,a.scale(x).add(b.scale(z)),b.scale(x).subtract(a.scale(z)),tex,col,alpha);
    }
    public void gem(Vec3 p,double rad,double h,double angle,int hue,double opacity) {
        // An actual hexagonal double pyramid, with three planes per cut and a silver girdle.
        int[] colors=switch(hue) {
            case VIOLET->new int[]{0x6a5cde,0xf6dffa,0xa091ff,0x5538bb,0xccaaff,0x8c66ff};
            case GOLD->new int[]{0xce7845,0xffffde,0xfcb65b,0xa04540,0xffe994,0xff963d};
            default->new int[]{0x298cdd,0xd8ffff,0x73dafe,0x2d68d1,0xa8f2ff,0x32bcff};
        };
        Vec3 cap=p.add(0,h,0),base=p.add(0,-h,0);
        for(int i=0;i<6;i++){
            double u=angle+i*TAU/6,v=angle+(i+1)*TAU/6;
            Vec3 a=p.add(rad*cos(u),.035*h,rad*sin(u)),b=p.add(rad*cos(v),.035*h,rad*sin(v));
            Vec3 l=p.add(.86*rad*cos(u),-.13*h,.86*rad*sin(u));
            Vec3 r=p.add(.86*rad*cos(v),-.13*h,.86*rad*sin(v));
            if (a.subtract(p).add(b.subtract(p)).dot(eye.subtract(p))>-.08*rad) {
                face(a,b,cap,cap,SOLID,colors[i],.95*opacity);
                face(l,r,b,a,SOLID,i%2==0?WHITE:hue,.89*opacity);
                face(r,l,base,base,SOLID,colors[(i+2)%6],.88*opacity);
                thread(a,cap,rad*.017,WHITE,.72*opacity);
                thread(l,base,rad*.016,WHITE,.59*opacity);
            }
        }
        light(p,.67*rad,STAR,WHITE,.78*opacity);
        light(cap,rad*.69,STAR,WHITE,.85*opacity);
    }
}

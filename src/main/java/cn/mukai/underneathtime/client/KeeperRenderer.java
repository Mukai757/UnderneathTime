package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.UnderneathTime;
import cn.mukai.underneathtime.magic.Chronarch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

public final class KeeperRenderer extends HumanoidMobRenderer<Chronarch,HumanoidModel<Chronarch>> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(UnderneathTime.id("chronarch"),"keeper");
    private final ItemRenderer items;
    public KeeperRenderer(EntityRendererProvider.Context ctx) {
        super(ctx,new HumanoidModel<Chronarch>(ctx.bakeLayer(LAYER)) {
            @Override public void setupAnim(Chronarch boss,float stride,float amount,float age,float yaw,float pitch) {
                super.setupAnim(boss,stride,amount,age,yaw,pitch);
                int k=boss.form();
                float pulse=(float)Math.sin(age*.09f);
                float phase=1F-boss.getHealth()/boss.getMaxHealth();
                head.getChild("minutes").zRot=age*.06F+phase*4;
                head.getChild("hours").zRot=age*.005f;
                body.getChild("clockwork").zRot=-age*.035F;
                body.getChild("cloak").xRot=.18f+.075f*pulse+amount*.29f;
                head.getChild("helm").visible=k==0;
                head.getChild("cap").visible=k==1;
                head.getChild("crown").visible=k==2;
                body.getChild("orrery").visible=k==2;
                body.getChild("orrery").zRot=age*.008f;
                body.getChild("orrery").y= -4f+.33f*pulse;
                leftArm.getChild("shield").visible=k==0;
                leftArm.getChild("lamp").visible=k==1;
                leftArm.getChild("lamp").zRot=.14f*pulse;
                for(int sign:new int[]{-1,1}) {
                    ModelPart feather=body.getChild("pennon"+sign);
                    feather.visible=k==2;
                    feather.zRot=-sign*(.43f+pulse*.065f+phase*.17f);
                }
                if (boss.isAggressive()) rightArm.xRot-=.65F;
                leftArm.xRot-=k==0?.88f:.38F;
            }
        },.65F);
        items=ctx.getItemRenderer();
        addLayer(new RenderLayer<Chronarch,HumanoidModel<Chronarch>>(this) {
            @Override public void render(PoseStack ps,MultiBufferSource buffer,int light,Chronarch boss,float stride,float amount,
                                        float dt,float age,float yaw,float pitch) {
                var type=RenderType.eyes(LUMINOUS[boss.form()]);
                float brightness=.70f+.18f*(float)Math.sin(age*.12F);
                getParentModel().renderToBuffer(ps,buffer.getBuffer(type),0xf000f0,OverlayTexture.NO_OVERLAY,
                        brightness,brightness,brightness,1);
            }
        });
    }
    private static final ResourceLocation[] LUMINOUS={
        UnderneathTime.id("textures/entity/keeper_0_glow.png"),
        UnderneathTime.id("textures/entity/keeper_1_glow.png"),
        UnderneathTime.id("textures/entity/keeper_2_glow.png")};
    private static CubeListBuilder stock(int v,float x,float y,float z,float w,float h,float d) {
        return CubeListBuilder.create().texOffs(64,v).addBox(x,y,z,w,h,d);
    }
    public static LayerDefinition mesh() {
        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        var root=mesh.getRoot();
        var head=root.getChild("head");
        var helm=head.addOrReplaceChild("helm",stock(16,-4.6F,-8.4F,-4.3F,9.2F,1.0F,8.6F)
                .texOffs(64,0).addBox(-1,-9,-5,2,2,1),PartPose.ZERO);
        var cap=head.addOrReplaceChild("cap",stock(48,-5.0F,-9.6F,-4.5F,10,2,9)
                .texOffs(64,0).addBox(-4.5F,-8,-4.8F,9,1,9.4F)
                .texOffs(64,48).addBox(-4.5F,-7,-6.4F,9,.6F,3.7F)
                .texOffs(64,64).addBox(-5.25F,-10.1F,-4.2F,10.5F,1,8.4F),PartPose.ZERO);
        cap.addOrReplaceChild("badge",stock(80,-.86F,-.86F,-.5F,1.72F,1.72F,1),
                PartPose.offsetAndRotation(0,-8.6F,-4.75F,0,0,.7854F));
        var crown=head.addOrReplaceChild("crown",stock(0,-4.7F,-8.6F,-4.55F,9.4F,.86F,9.1F)
                .texOffs(64,0).addBox(-.63F,-12.4F,-4,1.26F,4,1.5F),PartPose.ZERO);
        crown.addOrReplaceChild("jewel",stock(80,-1,-1,-.65f,2,2,1.3f),PartPose.offsetAndRotation(0,-10.2f,-4.25f,0,0,.7854f));
        head.addOrReplaceChild("minutes",stock(80,-.22f,-3.2f,-.18f,.44f,3.45f,.36f),PartPose.offset(0,-4,-4.32f));
        head.addOrReplaceChild("hours",stock(0,-.34f,-.34f,-.25f,.68f,2.86f,.5f),PartPose.offset(0,-4,-4.58f));
        var body=root.getChild("body");
        body.addOrReplaceChild("cloak",CubeListBuilder.create().texOffs(0,82).addBox(-5,1,0,10,19,1),PartPose.offsetAndRotation(0,0,2,.20F,0,0));
        body.addOrReplaceChild("clockwork",CubeListBuilder.create().texOffs(24,82).addBox(-3,-3,-1,6,6,1),PartPose.offset(0,5,-2.2F));
        body.addOrReplaceChild("gorget",stock(0,-4,-.28F,-2.65F,8,1.14F,5.2F),PartPose.ZERO);
        var orbit=body.addOrReplaceChild("orrery",CubeListBuilder.create(),PartPose.offset(0,-4,5.4F));
        for(int i=0;i<12;i++) {
            float angle=(float)(i*Math.PI/6);
            var arc=orbit.addOrReplaceChild("arc"+i,stock(0,-2.78F,-10.25F,-.22F,5.56F,.46F,.44F)
                .texOffs(64,16).addBox(-2.4F,-9.16F,-.13F,4.8F,.24F,.26F)
                .texOffs(64,0).addBox(-.17F,-10.65F,-.37F,.34F,2.1F,.74F),PartPose.rotation(0,0,angle));
            float size=i%3==0?.76F:.41F;
            arc.addOrReplaceChild("prism",stock(80,-size,-size,-.45F,2*size,2*size,.9F),
                    PartPose.offsetAndRotation(0,-9.9F,.5F,0,0,.7854f));
        }
        for(int sign:new int[]{-1,1}){
            helm.addOrReplaceChild("feather"+sign,stock(16,-1,-5,-1,2,6,2)
                    .texOffs(64,32).addBox(-.5f,-7,-.5f,1,3,1),
                    PartPose.offsetAndRotation(sign*4,-6.9F,0,.20F,0,sign*.55F));
            crown.addOrReplaceChild("tine"+sign,stock(0,-.7f,-4.5f,-.7f,1.4f,5,1.4f)
                    .texOffs(64,32).addBox(-.45f,-6.1f,-.45f,.9f,2,.9f),
                    PartPose.offsetAndRotation(sign*3.84F,-7.7F,-.72f,0,0,sign*.36F));
            var pennon=body.addOrReplaceChild("pennon"+sign,stock(96,-1.45f,0,0,2.9f,12,.6f)
                    .texOffs(64,0).addBox(-.27f,.4f,-.22f,.54f,12,.4f),PartPose.offset(sign*3.28F,3,3.63F));
            pennon.addOrReplaceChild("tail",stock(32,-1,-1,0,2,2,1),
                    PartPose.offsetAndRotation(0,13,0,0,0,.7854f));
        }
        for (String side:new String[]{"left_arm","right_arm"})
            root.getChild(side).addOrReplaceChild("plate",CubeListBuilder.create().texOffs(38,68).addBox(-3,-3,-3,6,4,6),PartPose.offset(side.startsWith("left")?1:-1,0,0));
        var arm=root.getChild("left_arm");
        arm.addOrReplaceChild("shield",CubeListBuilder.create().texOffs(0,105).addBox(-5,-6,-.5F,10,12,1),
                PartPose.offsetAndRotation(1,8,-3,.71F,-.28F,0));
        arm.addOrReplaceChild("lamp",stock(0,-2.16f,1,-2.16f,4.32f,.8f,4.32f)
                .texOffs(64,32).addBox(-1.6f,1.8f,-1.6f,3.2f,4,3.2f)
                .texOffs(64,0).addBox(-2.1f,5.8f,-2.1f,4.2f,1,4.2f)
                .texOffs(64,0).addBox(-.44f,-.5f,-.44f,.88f,2,.88f),
                PartPose.offsetAndRotation(1,9.3f,-1,.38F,0,0));
        return LayerDefinition.create(mesh,128,128);
    }
    @Override protected void scale(Chronarch e,PoseStack ps,float partial) {
        float m=1.18f+e.form()*.065f;
        ps.scale(m,m,m);
    }
    @Override public void render(Chronarch e,float yaw,float dt,PoseStack ps,MultiBufferSource buffer,int light) {
        super.render(e,yaw,dt,ps,buffer,light);
        int count=e.form()+2;
        for(int i=0;i<count;i++) {
            double a=(e.tickCount+dt)*.045 + i*Math.PI*2/count;
            ps.pushPose();
            ps.translate(Math.cos(a)*.95,1.7+Math.sin(a*2+i)*.23,Math.sin(a)*.95);
            ps.mulPose(Axis.YP.rotation((float)(-a+Math.PI/2)));
            ps.scale(.48f,.48f,.48f);
            ItemStack crystal=new ItemStack(UnderneathTime.item(new String[]{"time_crystal","void_pearl","star_core"}[e.form()]));
            items.renderStatic(crystal,ItemDisplayContext.FIXED,0xf000f0,OverlayTexture.NO_OVERLAY,ps,buffer,e.level(),i);
            ps.popPose();
        }
    }
    @Override public ResourceLocation getTextureLocation(Chronarch e) {
        return UnderneathTime.id("textures/entity/keeper_"+e.form()+".png");
    }
}

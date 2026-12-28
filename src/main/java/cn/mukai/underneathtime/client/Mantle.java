package cn.mukai.underneathtime.client;

import cn.mukai.underneathtime.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** A pair of articulated crystal fans. One layer per player renderer, never a replacement for
 * the vanilla elytra or the player's skin. The pieces fold together when not in flight. */
final class Mantle<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T,M> {
    static final ModelLayerLocation LAYER=new ModelLayerLocation(UnderneathTime.id("mantle"),"crystals");
    private static final ResourceLocation[] SURFACES={
        UnderneathTime.id("textures/entity/mantle_0.png"),UnderneathTime.id("textures/entity/mantle_1.png"),
        UnderneathTime.id("textures/entity/mantle_2.png")};
    private final ModelPart[] fans=new ModelPart[2];
    private final ModelPart[][] quills=new ModelPart[2][5];
    private Mantle(RenderLayerParent<T,M> parent,EntityModelSet models) {
        super(parent);
        var root=models.bakeLayer(LAYER);
        for (int j=0;j<2;j++) {
            fans[j]=root.getChild("fan"+j);
            for (int i=0;i<5;i++)quills[j][i]=fans[j].getChild("ray"+i);
        }
    }
    static void addLayers(EntityRenderersEvent.AddLayers e) {
        for (String skin:e.getSkins()) if (e.getPlayerSkin(skin) instanceof PlayerRenderer player)
            player.addLayer(new Mantle<>(player,e.getEntityModels()));
        if (e.getEntityRenderer(EntityType.ARMOR_STAND) instanceof ArmorStandRenderer stand)
            stand.addLayer(new Mantle<>(stand,e.getEntityModels()));
    }
    static LayerDefinition mesh() {
        MeshDefinition mesh=new MeshDefinition();
        var root=mesh.getRoot();
        for(int j=0;j<2;j++){
            int side=2*j-1,base=j*32;
            var wing=root.addOrReplaceChild("fan"+j,CubeListBuilder.create().texOffs(45,base)
                        .addBox(-2,-1,-1,4,5,2).texOffs(45,base+10).addBox(-1.5F,-.5F,.9F,3,3,1),
                        PartPose.offset(side*1.85F,.45F,3.5F));
            for(int i=0;i<5;i++){
                float length=12+2*i;
                CubeListBuilder parts=CubeListBuilder.create().texOffs(9*i,base)
                        .addBox(-1.5F,0,-.5F,3,length,1)
                        .texOffs(9*i,base+22).addBox(-.5F,length,-.5F,1,2,1);
                var feather=wing.addOrReplaceChild("ray"+i,parts,PartPose.offset(side*i*.47F,i*.17F,1.31F-.27F*i));
                feather.addOrReplaceChild("jewel",CubeListBuilder.create().texOffs(45,base+20)
                        .addBox(-1,-1,-1,2,2,2),PartPose.offsetAndRotation(0,1,0,0,0,.7854F));
            }
        }
        return LayerDefinition.create(mesh,64,64);
    }
    @Override public void render(PoseStack ps,MultiBufferSource buffers,int light,T user,float stride,float gait,
                                float dt,float age,float yaw,float pitch) {
        var chest=user.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof Relics.Wing wing) || user.isInvisible()) return;
        int k=switch(wing.name){case "time_wings"->0;case "space_wings"->1;default->2;};
        boolean flying=user.isFallFlying() || user instanceof Player player && player.getAbilities().flying;
        float unfold=flying?1f:user.isCrouching()?.28f:.02f;
        if (!ElytraItem.isFlyEnabled(chest))unfold=0;
        var texture=RenderType.entityCutoutNoCull(SURFACES[k]);
        var brush=ItemRenderer.getArmorFoilBuffer(buffers,texture,false,chest.hasFoil());
        ps.pushPose();
        if (user.isBaby()) {ps.scale(.5f,.5f,.5f);ps.translate(0,1.5,0);}
        getParentModel().body.translateAndRotate(ps);
        for(int j=0;j<2;j++){
            int side=2*j-1;
            fans[j].xRot=.17f+.26f*unfold+.036f*Mth.sin(age*.092f);
            fans[j].yRot=side*(-.075f-.21f*unfold+.05f*Mth.sin(age*.075f));
            for(int i=0;i<5;i++){
                float tilt=i*(.098f+unfold*.22f)+unfold*.53f;
                quills[j][i].zRot=-side*(tilt+.019f*Mth.sin(age*.098f-i*.26f));
                quills[j][i].xRot=.01f*i;
            }
            fans[j].render(ps,brush,LightTexture.pack(Math.max(9,LightTexture.block(light)),LightTexture.sky(light)),OverlayTexture.NO_OVERLAY);
        }
        ps.popPose();
    }
}

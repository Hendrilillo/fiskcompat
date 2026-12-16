package com.hendrilillo.fiskcompat.client.fab;

import com.hendrilillo.fiskcompat.content.CreetleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class CreetleRenderer extends MobRenderer<CreetleEntity, CreetleRenderer.Model> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("fiskcompat", "creetle"), "main");
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/entity/creetle.png");
   private static final RenderType EYES = RenderType.eyes(ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/entity/creetle_eyes.png"));

   public CreetleRenderer(Context ctx) {
      super(ctx, new CreetleRenderer.Model(ctx.bakeLayer(LAYER)), 0.35F);
      this.addLayer(new EyesLayer<CreetleEntity, CreetleRenderer.Model>(this) {
         public RenderType renderType() {
            return CreetleRenderer.EYES;
         }
      });
   }

   public ResourceLocation getTextureLocation(CreetleEntity entity) {
      return TEXTURE;
   }

   public static LayerDefinition createLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition body = root.addOrReplaceChild(
         "body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, -4.5F, 10.0F, 3.0F, 9.0F), PartPose.offset(0.0F, 22.0F, 0.0F)
      );
      body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(13, 12).addBox(-3.5F, -2.5F, -1.0F, 7.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -4.5F));

      for (int i = 0; i < 6; i++) {
         boolean left = i < 3;
         float z = (float)(-3 + i % 3 * 3);
         body.addOrReplaceChild(
            "leg" + i,
            CubeListBuilder.create().texOffs(7, 22).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
            PartPose.offsetAndRotation(left ? 4.5F : -4.5F, -1.0F, z, 0.0F, 0.0F, left ? -0.9F : 0.9F)
         );
      }

      return LayerDefinition.create(mesh, 32, 32);
   }

   public static class Model extends EntityModel<CreetleEntity> {
      private final ModelPart body;
      private final ModelPart[] legs = new ModelPart[6];

      public Model(ModelPart root) {
         this.body = root.getChild("body");

         for (int i = 0; i < 6; i++) {
            this.legs[i] = this.body.getChild("leg" + i);
         }
      }

      public void setupAnim(CreetleEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
         for (int i = 0; i < 6; i++) {
            boolean left = i < 3;
            float phase = i % 2 == 0 ? 0.0F : (float) Math.PI;
            this.legs[i].yRot = Mth.cos(limbSwing * 1.6F + phase) * 0.5F * limbSwingAmount;
            this.legs[i].zRot = (left ? -0.9F : 0.9F) + Mth.sin(limbSwing * 1.6F + phase) * 0.3F * limbSwingAmount * (float)(left ? 1 : -1);
         }
      }

      public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
         this.body.render(pose, buffer, light, overlay, color);
      }
   }
}

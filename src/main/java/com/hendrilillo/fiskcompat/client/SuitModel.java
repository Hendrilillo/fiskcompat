package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public class SuitModel<T extends LivingEntity> extends HumanoidModel<T> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("fiskcompat", "suit"), "main");
   public final ModelPart headOverlay = this.head.getChild("overlay");
   public final ModelPart bodyOverlay = this.body.getChild("overlay");
   public final ModelPart rightArmOverlay = this.rightArm.getChild("overlay");
   public final ModelPart leftArmOverlay = this.leftArm.getChild("overlay");
   public final ModelPart rightLegOverlay = this.rightLeg.getChild("overlay");
   public final ModelPart leftLegOverlay = this.leftLeg.getChild("overlay");

   public SuitModel(ModelPart root) {
      super(root);
   }

   public static LayerDefinition create() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      CubeDeformation base = new CubeDeformation(0.05F);
      CubeDeformation baseArm = new CubeDeformation(0.025F);
      CubeDeformation outer = new CubeDeformation(0.55F);
      CubeDeformation outerArm = new CubeDeformation(0.525F);
      PartDefinition head = root.addOrReplaceChild(
         "head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, base), PartPose.ZERO
      );
      head.addOrReplaceChild("overlay", CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, outer), PartPose.ZERO);
      root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
      PartDefinition body = root.addOrReplaceChild(
         "body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, base), PartPose.ZERO
      );
      body.addOrReplaceChild("overlay", CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
      PartDefinition rightArm = root.addOrReplaceChild(
         "right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, baseArm), PartPose.offset(-5.0F, 2.0F, 0.0F)
      );
      rightArm.addOrReplaceChild("overlay", CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, outerArm), PartPose.ZERO);
      PartDefinition leftArm = root.addOrReplaceChild(
         "left_arm", CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, baseArm), PartPose.offset(5.0F, 2.0F, 0.0F)
      );
      leftArm.addOrReplaceChild("overlay", CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, outerArm), PartPose.ZERO);
      PartDefinition rightLeg = root.addOrReplaceChild(
         "right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, base), PartPose.offset(-1.9F, 12.0F, 0.0F)
      );
      rightLeg.addOrReplaceChild("overlay", CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
      PartDefinition leftLeg = root.addOrReplaceChild(
         "left_leg", CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, base), PartPose.offset(1.9F, 12.0F, 0.0F)
      );
      leftLeg.addOrReplaceChild("overlay", CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer), PartPose.ZERO);
      return LayerDefinition.create(mesh, 64, 64);
   }

   public static List<String> defaultParts(HeroRendererScript.Slot slot) {
      return switch (slot) {
         case HELMET -> List.of("head", "headwear");
         case CHESTPLATE -> List.of("body", "rightArm", "leftArm");
         case LEGGINGS -> List.of("body", "rightLeg", "leftLeg");
         case BOOTS -> List.of("rightLeg", "leftLeg");
      };
   }

   public void showParts(List<String> parts) {
      boolean headBase = parts.contains("head");
      boolean headWear = parts.contains("headwear");
      this.head.visible = headBase || headWear;
      this.head.skipDraw = !headBase;
      this.headOverlay.visible = headWear;
      this.hat.visible = false;
      set(this.body, this.bodyOverlay, parts.contains("body"));
      set(this.rightArm, this.rightArmOverlay, parts.contains("rightArm"));
      set(this.leftArm, this.leftArmOverlay, parts.contains("leftArm"));
      set(this.rightLeg, this.rightLegOverlay, parts.contains("rightLeg"));
      set(this.leftLeg, this.leftLegOverlay, parts.contains("leftLeg"));
   }

   private static void set(ModelPart part, ModelPart overlay, boolean visible) {
      part.visible = visible;
      part.skipDraw = false;
      overlay.visible = visible;
   }
}

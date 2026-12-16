package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.SuitModel;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class RenderContext {
   public static RenderContext current;
   public final PoseStack poseStack;
   public final MultiBufferSource buffers;
   public final int light;
   public final SuitModel<?> model;
   public final LivingEntity entity;
   public final JSEntity jsEntity;
   public final HeroRendererScript.Slot slot;
   public final HeroRendererScript renderer;
   public final List<String> parts;
   public boolean firstPerson;
   public PartPose firstPersonArmPose;
   public float alpha = 1.0F;
   public Matrix4f cameraPose;
   public Matrix3f cameraNormal;

   public RenderContext withPose(PoseStack pose) {
      RenderContext c = new RenderContext(pose, this.buffers, this.light, this.model, this.entity, this.jsEntity, this.slot, this.renderer, this.parts);
      c.firstPerson = this.firstPerson;
      c.firstPersonArmPose = this.firstPersonArmPose;
      c.alpha = this.alpha;
      return c;
   }

   public RenderContext(
      PoseStack poseStack,
      MultiBufferSource buffers,
      int light,
      SuitModel<?> model,
      LivingEntity entity,
      JSEntity jsEntity,
      HeroRendererScript.Slot slot,
      HeroRendererScript renderer,
      List<String> parts
   ) {
      this.poseStack = poseStack;
      this.buffers = buffers;
      this.light = light;
      this.model = model;
      this.entity = entity;
      this.jsEntity = jsEntity;
      this.slot = slot;
      this.renderer = renderer;
      this.parts = parts;
   }
}

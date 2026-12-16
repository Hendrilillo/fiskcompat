package com.hendrilillo.fiskcompat.client.spell;

import com.hendrilillo.fiskcompat.client.power.SpellClient;
import com.hendrilillo.fiskcompat.entity.EarthCrackEntity;
import com.hendrilillo.fiskcompat.power.Spells;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class EarthCrackRenderer extends EntityRenderer<EarthCrackEntity> {
   public EarthCrackRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(EarthCrackEntity e) {
      return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
   }

   public boolean shouldRender(EarthCrackEntity e, Frustum f, double x, double y, double z) {
      return true;
   }

   private static float animate(float t, float max, float min, float in, float out) {
      if (t < in) {
         return Mth.lerp(t / in, min, max);
      } else {
         return t > 60.0F - out ? Mth.lerp(Math.min((t - (60.0F - out)) / out, 1.0F), max, min) : max;
      }
   }

   public void render(EarthCrackEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      LivingEntity target = e.target();
      if (target != null) {
         int hex = SpellClient.color(e.caster() == null ? null : Spells.realCaster(e.caster()), "colorEarthCrack", 11757311);
         float r = (float)(hex >> 16 & 0xFF) / 255.0F;
         float g = (float)(hex >> 8 & 0xFF) / 255.0F;
         float b = (float)(hex & 0xFF) / 255.0F;
         Vec3 base = e.getPosition(pt);
         Vec3 src = new Vec3(0.0, 0.05, 0.0);
         Vec3 dst = target.getPosition(pt).subtract(base);
         float t = (float)e.tickCount + pt;
         float alpha = animate(t, 1.0F, 0.0F, 10.0F, 3.0F) / 2.0F;
         VertexConsumer bolts = buffers.getBuffer(RenderType.entityTranslucentEmissive(this.getTextureLocation(e)));
         Matrix4f m = pose.last().pose();
         Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         Random rand = new Random();
         double d = src.distanceTo(dst);

         for (int i = 0; i < 3; i++) {
            dst = dst.add(0.0, (double)(target.getBbHeight() / 4.0F), 0.0);
            int segments = 1 + Math.min(Mth.ceil(d / 3.0), 8);
            rand.setSeed(-2743867098925L + 1047228L * (long)e.getId() + ((long)e.tickCount + (long)i * 1000L) * 31L);
            Vec3 prev = src;

            for (int s = 1; s <= segments; s++) {
               Vec3 p = src.lerp(dst, (double)s / (double)segments);
               if (s < segments) {
                  p = p.add((rand.nextDouble() - 0.5) * 0.6, (rand.nextDouble() - 0.5) * 0.3, (rand.nextDouble() - 0.5) * 0.6);
               }

               SpellWhipRenderer.line(bolts, m, prev, p, base, cam, r * alpha * 2.0F, g * alpha * 2.0F, b * alpha * 2.0F, 0.06F);
               prev = p;
            }
         }

         double h = target.getPosition(pt).y - base.y + (double)target.getBbHeight();
         VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
         int layers = 4;

         for (int layer = 0; layer < layers; layer++) {
            float size = (target.getBbWidth() * 2.0F + (float)layer * 16.0F / (float)layers) / 16.0F;
            float op = alpha / (float)layers;
            column(vc, m, size, (float)h, r, g, b, op);
         }
      }
   }

   private static void column(VertexConsumer vc, Matrix4f m, float s, float h, float r, float g, float b, float a) {
      float[][] corners = new float[][]{{s, s}, {-s, s}, {-s, -s}, {s, -s}};

      for (int i = 0; i < 4; i++) {
         float[] c0 = corners[i];
         float[] c1 = corners[(i + 1) % 4];
         vc.addVertex(m, c0[0], 0.0F, c0[1]).setColor(r, g, b, a);
         vc.addVertex(m, c1[0], 0.0F, c1[1]).setColor(r, g, b, a);
         vc.addVertex(m, c1[0], h, c1[1]).setColor(r, g, b, 0.0F);
         vc.addVertex(m, c0[0], h, c0[1]).setColor(r, g, b, 0.0F);
      }
   }
}

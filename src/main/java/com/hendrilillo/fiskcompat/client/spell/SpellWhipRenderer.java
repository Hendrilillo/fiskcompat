package com.hendrilillo.fiskcompat.client.spell;

import com.hendrilillo.fiskcompat.client.particle.CloudEffects;
import com.hendrilillo.fiskcompat.client.power.SpellClient;
import com.hendrilillo.fiskcompat.entity.SpellWhipEntity;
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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class SpellWhipRenderer extends EntityRenderer<SpellWhipEntity> {
   public SpellWhipRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(SpellWhipEntity e) {
      return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
   }

   public boolean shouldRender(SpellWhipEntity e, Frustum f, double x, double y, double z) {
      return true;
   }

   public void render(SpellWhipEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      LivingEntity caster = e.caster();
      if (caster != null) {
         Minecraft mc = Minecraft.getInstance();
         boolean fp = caster == mc.player && mc.options.getCameraType().isFirstPerson();
         int hex = SpellClient.color(Spells.realCaster(caster), "colorWhip", 16730112);
         float r = (float)(hex >> 16 & 0xFF) / 255.0F;
         float g = (float)(hex >> 8 & 0xFF) / 255.0F;
         float b = (float)(hex & 0xFF) / 255.0F;
         Vec3 src = CloudEffects.hand(caster, fp ? new float[]{-4.8F, 2.4F, -6.4F} : new float[]{-0.5F, 8.0F, -2.0F}, fp, 1.0F);
         if (fp) {
            Vec3 camOff = caster.getEyePosition(pt).subtract(caster.getEyePosition());
            src = src.add(camOff);
         } else {
            src = src.add(caster.getPosition(pt).subtract(caster.position()));
         }

         Entity target = e.hooked();
         Vec3 dst = target != null ? target.getPosition(pt).add(0.0, (double)(target.getBbHeight() / 2.0F), 0.0) : e.getPosition(pt);
         float pull = 1.0F - Mth.lerp(pt, e.prevWhipPull, e.whipPull);
         float stretch = Mth.lerp(pt, e.prevStretch, e.stretch);
         if (pull < 1.0F) {
            dst = src.lerp(dst, (double)pull);
         }

         Vec3 base = e.getPosition(pt);
         Vec3 d = src.subtract(dst);
         Vec3 o = dst.subtract(base);
         VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(this.getTextureLocation(e)));
         Matrix4f m = pose.last().pose();
         Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
         Random rand = new Random();
         Random randPrev = new Random();
         int segments = 16;

         for (int i = 0; i < 3; i++) {
            rand.setSeed(16430735L * (long)i + (long)e.tickCount * 20L);
            randPrev.setSeed(16430735L * (long)i + (long)(e.tickCount - 1) * 20L);
            Vec3 prev = null;

            for (int j = 0; j <= segments; j++) {
               float f1 = (float)j / (float)segments;
               double y1 = Mth.lerp((double)stretch, (double)(f1 * f1 * f1 + f1) * 0.5, (double)f1);
               double jx = 0.0;
               double jy = 0.0;
               double jz = 0.0;
               if (i != 0 && j != segments) {
                  jx = (Mth.lerp((double)pt, randPrev.nextDouble(), rand.nextDouble()) - 0.5) * 0.2 * (double)pull;
                  jy = (Mth.lerp((double)pt, randPrev.nextDouble(), rand.nextDouble()) - 0.5) * 0.2 * (double)pull;
                  jz = (Mth.lerp((double)pt, randPrev.nextDouble(), rand.nextDouble()) - 0.5) * 0.2 * (double)pull;
               }

               Vec3 p = new Vec3(o.x + (d.x + jx) * (double)f1, o.y + (d.y + jy) * y1, o.z + (d.z + jz) * (double)f1);
               if (prev != null) {
                  line(vc, m, prev, p, base, cam, r, g, b, 0.035F);
               }

               prev = p;
            }
         }
      }
   }

   static void line(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 base, Vec3 cam, float r, float g, float bl, float w) {
      Vec3 dir = b.subtract(a);
      Vec3 toCam = cam.subtract(base.add(a));
      Vec3 side = dir.cross(toCam).normalize().scale((double)w);
      if (Double.isFinite(side.x)) {
         vc.addVertex(m, (float)(a.x - side.x), (float)(a.y - side.y), (float)(a.z - side.z))
            .setColor(r, g, bl, 0.9F)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(m, (float)(a.x + side.x), (float)(a.y + side.y), (float)(a.z + side.z))
            .setColor(r, g, bl, 0.9F)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(m, (float)(b.x + side.x), (float)(b.y + side.y), (float)(b.z + side.z))
            .setColor(r, g, bl, 0.9F)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(m, (float)(b.x - side.x), (float)(b.y - side.y), (float)(b.z - side.z))
            .setColor(r, g, bl, 0.9F)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(m, (float)(b.x - side.x), (float)(b.y - side.y), (float)(b.z - side.z))
            .setColor(r, g, bl, 0.9F)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(m, (float)(b.x + side.x), (float)(b.y + side.y), (float)(b.z + side.z))
            .setColor(r, g, bl, 0.9F)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(m, (float)(a.x + side.x), (float)(a.y + side.y), (float)(a.z + side.z))
            .setColor(r, g, bl, 0.9F)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(m, (float)(a.x - side.x), (float)(a.y - side.y), (float)(a.z - side.z))
            .setColor(r, g, bl, 0.9F)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
      }
   }
}

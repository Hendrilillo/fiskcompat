package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class ForcefieldFx {
   private static final ResourceLocation GLINT_TEX = ResourceLocation.withDefaultNamespace("textures/misc/enchanted_glint_entity.png");

   private ForcefieldFx() {
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            Vec3 cp = event.getCamera().getPosition();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = null;
            JSEntity.partialTicks = pt;

            for (Entity en : mc.level.entitiesForRendering()) {
               if (en instanceof LivingEntity e) {
                  ActiveHero hero = ActiveHero.of(e);
                  HeroRendererScript r = hero != null ? ClientHeroes.renderer(hero.suitId) : null;
                  if (r != null) {
                     JSEntity js = null;

                     for (Object o : r.properties()) {
                        if (o instanceof PropertyBinding) {
                           PropertyBinding pb = (PropertyBinding)o;
                           if (pb.type.equals("fiskheroes:forcefield")) {
                              if (js == null) {
                                 js = JSEntity.of(e);
                              }

                              if (pb.test(js)) {
                                 float opacity = (float)pb.num("opacity", 1.0);
                                 if (!(opacity <= 0.002F)) {
                                    if (vc == null) {
                                       vc = buffers.getBuffer(ForcefieldFx.Types.FIELD);
                                    }

                                    draw(vc, e, pb, opacity, cp, pt);
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (vc != null) {
               buffers.endBatch(ForcefieldFx.Types.FIELD);
            }
         }
      }
   }

   private static void draw(VertexConsumer vc, LivingEntity e, PropertyBinding pb, float opacity, Vec3 cp, float pt) {
      float scale = e.getBbHeight() / 1.8F;
      PoseStack pose = new PoseStack();
      pose.translate(
         Mth.lerp((double)pt, e.xo, e.getX()) - cp.x,
         Mth.lerp((double)pt, e.yo, e.getY()) - cp.y + 1.41 * (double)scale,
         Mth.lerp((double)pt, e.zo, e.getZ()) - cp.z
      );
      pose.scale(scale, -scale, -scale);
      pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
      float px = 0.0625F;
      pose.translate(pb.offset[0] * px, pb.offset[1] * px, pb.offset[2] * px);
      pose.mulPose(Axis.ZP.rotationDegrees(pb.rotation[2]));
      pose.mulPose(Axis.YP.rotationDegrees(pb.rotation[1]));
      pose.mulPose(Axis.XP.rotationDegrees(pb.rotation[0]));
      pose.scale(pb.scale[0], pb.scale[1], pb.scale[2]);
      pose.mulPose(Axis.XP.rotationDegrees(180.0F));
      int c = pb.color.rgb;
      int r = (int)((float)(c >> 16 & 0xFF) * opacity);
      int g = (int)((float)(c >> 8 & 0xFF) * opacity);
      int b = (int)((float)(c & 0xFF) * opacity);
      float ticks = (float)e.tickCount + pt;
      Matrix4f m = pose.last().pose();
      int segs = pb.shape[0];
      int dome = pb.shape[1];

      for (int pass = 0; pass < 2; pass++) {
         float slide = ticks * (0.001F + (float)pass * 0.003F) * 20.0F;
         float rot = (float)(30 - pass * 60) * (float) (Math.PI / 180.0);
         float cos = Mth.cos(rot);
         float sin = Mth.sin(rot);

         for (int i = 0; i < segs; i++) {
            float f0 = (float)i / (float)segs;
            float f1 = (float)(i + 1) / (float)segs;

            for (int j = 0; j < dome; j++) {
               float g0 = (float)j / (float)dome;
               float g1 = (float)(j + 1) / (float)dome;
               Vector3f[] q = new Vector3f[]{point(f1, g1), point(f1, g0), point(f0, g0), point(f0, g1)};
               float[][] uv = new float[][]{{f1, g1}, {f1, g0}, {f0, g0}, {f0, g1}};

               for (int k = 0; k < 4; k++) {
                  float u = uv[k][0] * 64.0F / 3.0F;
                  float v = uv[k][1] * 32.0F / 3.0F;
                  float ru = u * cos - v * sin;
                  float rv = u * sin + v * cos + slide;
                  Vector3f p = q[k];
                  vc.addVertex(m, p.x, p.y, p.z)
                     .setColor(r, g, b, 255)
                     .setUv(ru, rv)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(p.x, p.y, p.z);
               }
            }
         }
      }
   }

   private static Vector3f point(float f, float g) {
      float polar = g * (float) Math.PI;
      float az = f * (float) (Math.PI * 2);
      float y = Mth.cos(polar);
      float rr = Mth.sin(polar);
      return new Vector3f(rr * Mth.sin(az), y, rr * Mth.cos(az));
   }

   static final class Types extends RenderType {
      static final RenderType FIELD = create(
         "fiskcompat_forcefield",
         DefaultVertexFormat.NEW_ENTITY,
         Mode.QUADS,
         8192,
         false,
         true,
         CompositeState.builder()
            .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
            .setTextureState(new TextureStateShard(ForcefieldFx.GLINT_TEX, false, false))
            .setTransparencyState(ADDITIVE_TRANSPARENCY)
            .setWriteMaskState(COLOR_WRITE)
            .setCullState(NO_CULL)
            .setLightmapState(LIGHTMAP)
            .setOverlayState(OVERLAY)
            .createCompositeState(false)
      );

      private Types() {
         super("fiskcompat_dummy_ff", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 256, false, false, () -> {
         }, () -> {
         });
      }
   }
}

package com.hendrilillo.fiskcompat.client.particle;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.HeroPackResources;
import com.hendrilillo.fiskcompat.item.ModParticles;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStream;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ParticleType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(
   modid = "fiskcompat",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class FiskParticles {
   private static boolean generated;

   private FiskParticles() {
   }

   @SubscribeEvent
   public static void providers(RegisterParticleProvidersEvent event) {
      event.registerSpriteSet(
         (ParticleType)ModParticles.FLIGHT_SMOKE.get(), s -> (t, l, x, y, z, mx, my, mz) -> new FiskParticles.FlightSmoke(l, x, y, z, mx, my, mz, s, 1.0F)
      );
      event.registerSpriteSet(
         (ParticleType)ModParticles.FLIGHT_SMOKE_SMALL.get(),
         s -> (t, l, x, y, z, mx, my, mz) -> new FiskParticles.FlightSmoke(l, x, y, z, mx, my, mz, s, 0.6666667F)
      );
      event.registerSpriteSet(
         (ParticleType)ModParticles.BIG_SMOKE.get(), s -> (t, l, x, y, z, mx, my, mz) -> new FiskParticles.BigSmoke(l, x, y, z, mx, my, mz, s)
      );
      event.registerSpriteSet(
         (ParticleType)ModParticles.FLAME.get(), s -> (t, l, x, y, z, mx, my, mz) -> new FiskParticles.Flame(l, x, y, z, mx, my, mz, s, 8.0, 4)
      );
      event.registerSpriteSet(
         (ParticleType)ModParticles.SHORT_FLAME.get(), s -> (t, l, x, y, z, mx, my, mz) -> new FiskParticles.Flame(l, x, y, z, mx, my, mz, s, 2.0, 2)
      );
      event.registerSpriteSet(
         (ParticleType)ModParticles.BLUE_FLAME.get(), s -> (t, l, x, y, z, mx, my, mz) -> new FiskParticles.BlueFlame(l, x, y, z, mx, my, mz, s)
      );
      event.registerSpriteSet(
         (ParticleType)ModParticles.FLAME_BALL.get(), s -> (t, l, x, y, z, mx, my, mz) -> new FiskParticles.FlameBall(l, x, y, z, mx, my, mz, s)
      );
   }

   public static synchronized void generateTextures() {
      if (!generated) {
         generated = true;

         try {
            NativeImage big = read("textures/particle/big_smoke.png");
            if (big != null) {
               int t = big.getWidth() / 4;

               for (int i = 0; i < 12; i++) {
                  put("big_smoke_" + i, crop(big, i % 4 * t, i / 4 * t, t));
               }

               big.close();
            }

            NativeImage sheet = read("textures/particle/particles.png");
            if (sheet != null) {
               int t = sheet.getWidth() / 16;
               put("flame_ball_0", crop(sheet, 2 * t, t, t));
               put("flame_ball_1", crop(sheet, 3 * t, t, t));
               put("blue_flame", crop(sheet, 0, 0, t));
               sheet.close();
            }
         } catch (Exception var3) {
            FiskCompat.LOGGER.warn("No se pudieron preparar las texturas de part\u00edculas de Fisk: {}", var3.toString());
         }
      }
   }

   public static synchronized void reset() {
      generated = false;
   }

   private static NativeImage read(String path) {
      if (HeroPackManager.findAsset("fiskheroes", path).isEmpty()) {
         return null;
      } else {
         try {
            NativeImage var2;
            try (InputStream in = HeroPackManager.openAsset("fiskheroes", path)) {
               var2 = NativeImage.read(in);
            }

            return var2;
         } catch (Exception var6) {
            return null;
         }
      }
   }

   private static NativeImage crop(NativeImage src, int x0, int y0, int size) {
      NativeImage out = new NativeImage(size, size, true);

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            out.setPixelRGBA(x, y, src.getPixelRGBA(x0 + x, y0 + y));
         }
      }

      return out;
   }

   private static void put(String name, NativeImage img) throws Exception {
      HeroPackResources.putGeneratedBytes("fiskcompat", "textures/particle/fisk/" + name + ".png", img.asByteArray());
      img.close();
   }

   static final class BigSmoke extends TextureSheetParticle {
      private final SpriteSet sprites;
      private final float baseSize;

      BigSmoke(ClientLevel l, double x, double y, double z, double mx, double my, double mz, SpriteSet sprites) {
         super(l, x, y, z);
         this.sprites = sprites;
         this.xd = mx + (double)(this.random.nextFloat() * 2.0F - 1.0F) * 0.004;
         this.yd = my + (double)(this.random.nextFloat() * 2.0F - 1.0F) * 0.004;
         this.zd = mz + (double)(this.random.nextFloat() * 2.0F - 1.0F) * 0.004;
         this.baseSize = 0.1F * (2.3F + this.random.nextFloat());
         this.quadSize = this.baseSize;
         this.lifetime = (int)(5.0F / (this.random.nextFloat() * 0.8F + 0.2F)) + 4;
         this.hasPhysics = true;
         this.setSprite(sprites.get(0, 11));
      }

      public Particle scale(float s) {
         super.scale(s);
         return this;
      }

      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         if (this.age++ >= this.lifetime) {
            this.remove();
         } else {
            this.yd += 0.004;
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.96;
            this.yd *= 0.96;
            this.zd *= 0.96;
            float f = (float)this.age / (float)this.lifetime;
            this.setSprite(this.sprites.get(Math.min(11, (int)(f * 12.0F)), 11));
         }
      }

      public void render(VertexConsumer buffer, Camera cam, float pt) {
         float f = ((float)this.age + pt) / (float)this.lifetime;
         this.alpha = Math.max(0.0F, 1.0F - f);
         this.quadSize = this.baseSize * (1.0F - f * f * 0.5F);
         float c = Math.max(0.0F, (1.0F - f * f * 1.2F) * 0.8F);
         this.setColor(c, c, c);
         super.render(buffer, cam, pt);
      }

      public ParticleRenderType getRenderType() {
         return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
      }
   }

   static final class BlueFlame extends TextureSheetParticle {
      private float baseSize;

      BlueFlame(ClientLevel l, double x, double y, double z, double mx, double my, double mz, SpriteSet sprites) {
         super(l, x, y, z);
         this.xd = mx;
         this.yd = my;
         this.zd = mz;
         this.baseSize = this.quadSize;
         this.lifetime = (int)(5.0 / (Math.random() * 0.75 + 0.25));
         this.hasPhysics = false;
         this.pickSprite(sprites);
      }

      public Particle scale(float s) {
         this.baseSize *= s;
         return this;
      }

      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         if (this.age++ >= this.lifetime) {
            this.remove();
         } else {
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.96;
            this.yd *= 0.96;
            this.zd *= 0.96;
            if (this.onGround) {
               this.xd *= 0.7;
               this.zd *= 0.7;
            }
         }
      }

      public void render(VertexConsumer buffer, Camera cam, float pt) {
         float f = ((float)this.age + pt) / (float)this.lifetime;
         this.quadSize = this.baseSize * (1.0F - f * f * 0.5F);
         super.render(buffer, cam, pt);
      }

      protected int getLightColor(float pt) {
         return 15728880;
      }

      public ParticleRenderType getRenderType() {
         return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
      }
   }

   static final class Flame extends TextureSheetParticle {
      private float baseSize;

      Flame(ClientLevel l, double x, double y, double z, double mx, double my, double mz, SpriteSet sprites, double life, int extra) {
         super(l, x, y, z, mx, my, mz);
         this.xd = this.xd * 0.01 + mx;
         this.yd = this.yd * 0.01 + my;
         this.zd = this.zd * 0.01 + mz;
         this.x = this.x + (double)((this.random.nextFloat() - this.random.nextFloat()) * 0.05F);
         this.y = this.y + (double)((this.random.nextFloat() - this.random.nextFloat()) * 0.05F);
         this.z = this.z + (double)((this.random.nextFloat() - this.random.nextFloat()) * 0.05F);
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         this.setPos(this.x, this.y, this.z);
         this.baseSize = this.quadSize;
         this.setColor(1.0F, 1.0F, 1.0F);
         this.lifetime = (int)(life / (Math.random() * 0.8 + 0.2)) + extra;
         this.hasPhysics = false;
         this.pickSprite(sprites);
      }

      public Particle scale(float s) {
         this.baseSize *= s;
         return this;
      }

      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         if (this.age++ >= this.lifetime) {
            this.remove();
         } else {
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.96;
            this.yd *= 0.96;
            this.zd *= 0.96;
            if (this.onGround) {
               this.xd *= 0.7;
               this.zd *= 0.7;
            }
         }
      }

      public void render(VertexConsumer buffer, Camera cam, float pt) {
         float f = ((float)this.age + pt) / (float)this.lifetime;
         this.quadSize = this.baseSize * (1.0F - f * f * 0.5F);
         super.render(buffer, cam, pt);
      }

      protected int getLightColor(float pt) {
         return 15728880;
      }

      public ParticleRenderType getRenderType() {
         return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
      }
   }

   static final class FlameBall extends TextureSheetParticle {
      private float baseSize;

      FlameBall(ClientLevel l, double x, double y, double z, double mx, double my, double mz, SpriteSet sprites) {
         super(l, x, y, z);
         this.xd = mx + (double)(this.random.nextFloat() * 2.0F - 1.0F) * 0.004;
         this.yd = my + (double)(this.random.nextFloat() * 2.0F - 1.0F) * 0.004;
         this.zd = mz + (double)(this.random.nextFloat() * 2.0F - 1.0F) * 0.004;
         this.baseSize = 0.1F * (1.3F + this.random.nextFloat() * 0.5F);
         this.quadSize = this.baseSize;
         this.lifetime = (int)(3.0F / (this.random.nextFloat() * 0.8F + 0.2F)) + 4;
         this.hasPhysics = true;
         this.setSprite(sprites.get(this.random.nextInt(2), 1));
      }

      public Particle scale(float s) {
         this.baseSize *= s;
         return this;
      }

      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         if (this.age++ >= this.lifetime) {
            this.remove();
         } else {
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.96;
            this.yd *= 0.96;
            this.zd *= 0.96;
            if (this.onGround) {
               this.xd *= 0.7;
               this.zd *= 0.7;
            }
         }
      }

      public void render(VertexConsumer buffer, Camera cam, float pt) {
         float f = Math.min(1.0F, ((float)this.age + pt) / (float)this.lifetime);
         this.alpha = 1.0F - f;
         this.quadSize = this.baseSize * (1.0F + f * f * 2.0F);
         this.setColor(1.0F, 1.0F - f * f * 0.6F, 1.0F - f * f);
         super.render(buffer, cam, pt);
      }

      protected int getLightColor(float pt) {
         return 15728880;
      }

      public ParticleRenderType getRenderType() {
         return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
      }
   }

   static final class FlightSmoke extends TextureSheetParticle {
      private final SpriteSet sprites;

      FlightSmoke(ClientLevel l, double x, double y, double z, double mx, double my, double mz, SpriteSet sprites, float size) {
         super(l, x, y, z);
         this.sprites = sprites;
         this.xd = mx;
         this.yd = my;
         this.zd = mz;
         this.lifetime = (int)(3.0 / ((double)this.random.nextFloat() * 0.6 + 0.4));
         float c = this.random.nextFloat() * 0.2F + 0.2F;
         this.setColor(c, c, c);
         this.quadSize = 0.1F * (1.75F + this.random.nextFloat() * this.random.nextFloat() * 0.1F) * size;
         this.hasPhysics = true;
         this.setSpriteFromAge(sprites);
      }

      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         if (this.age++ >= this.lifetime) {
            this.remove();
         } else {
            this.yd += 0.004;
            this.move(this.xd, this.yd, this.zd);
            this.setSpriteFromAge(this.sprites);
            this.xd *= 0.9;
            this.yd *= 0.9;
            this.zd *= 0.9;
            if (this.onGround) {
               this.xd *= 0.7;
               this.zd *= 0.7;
            }

            this.rCol = this.rCol + (0.4F - this.rCol) / (float)this.lifetime;
            this.gCol = this.bCol = this.rCol;
         }
      }

      public ParticleRenderType getRenderType() {
         return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
      }
   }
}

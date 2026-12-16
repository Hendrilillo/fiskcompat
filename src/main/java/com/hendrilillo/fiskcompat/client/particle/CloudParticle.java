package com.hendrilillo.fiskcompat.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class CloudParticle extends TextureSheetParticle {
   private static final TextureAtlasSprite[] SPRITES = new TextureAtlasSprite[8];
   protected final float[][] colors;
   protected final boolean glow;

   public CloudParticle(ClientLevel level, CloudDef cloud, double x, double y, double z, double mx, double my, double mz, boolean glow) {
      super(level, x, y, z, 0.0, 0.0, 0.0);
      this.xd = mx + (Math.random() * 2.0 - 1.0) * 0.02;
      this.yd = my + (Math.random() * 2.0 - 1.0) * 0.02;
      this.zd = mz + (Math.random() * 2.0 - 1.0) * 0.02;
      this.colors = cloud.roll(this.random);
      this.glow = glow;
      this.quadSize = 0.1F * (this.random.nextFloat() * 4.0F + 2.0F) * 0.5F;
      this.lifetime = (int)(14.0 / ((double)this.random.nextFloat() * 0.5 + 0.5)) + 2;
      this.hasPhysics = true;
      this.update(0.0F);
   }

   static TextureAtlasSprite sprite(int i) {
      i = Mth.clamp(i, 0, 7);
      if (SPRITES[i] == null) {
         if (!(Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas)) {
            return null;
         }

         SPRITES[i] = atlas.getSprite(ResourceLocation.withDefaultNamespace("generic_" + i));
      }

      return SPRITES[i];
   }

   protected void update(float pt) {
      float f = ((float)this.age + pt) / (float)this.lifetime;
      f = CloudDef.curveCrests(Math.min(f * 2.0F, 1.0F));
      this.rCol = Mth.lerp(f, this.colors[0][0], this.colors[1][0]);
      this.gCol = Mth.lerp(f, this.colors[0][1], this.colors[1][1]);
      this.bCol = Mth.lerp(f, this.colors[0][2], this.colors[1][2]);
      TextureAtlasSprite sp = sprite(7 - this.age * 8 / Math.max(this.lifetime, 1));
      if (sp != null) {
         this.setSprite(sp);
      }
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (this.age++ >= this.lifetime) {
         this.remove();
      } else {
         this.update(0.0F);
         this.move(this.xd, this.yd, this.zd);
         this.xd *= 0.9;
         this.yd *= 0.9;
         this.zd *= 0.9;
         if (this.onGround) {
            this.xd *= 0.7;
            this.zd *= 0.7;
         }
      }
   }

   public int getLightColor(float pt) {
      return this.glow ? 15728880 : super.getLightColor(pt);
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }
}

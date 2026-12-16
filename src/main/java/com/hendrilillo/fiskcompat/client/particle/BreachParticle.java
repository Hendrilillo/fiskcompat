package com.hendrilillo.fiskcompat.client.particle;

import java.util.function.Supplier;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class BreachParticle extends CloudParticle {
   private final Supplier<Vec3> origin;
   private final double dx;
   private final double dy;
   private final double dz;
   private final float originScale;

   public BreachParticle(ClientLevel level, CloudDef cloud, Supplier<Vec3> origin, double dx, double dy, double dz, float scale) {
      super(level, cloud, origin.get().x, origin.get().y, origin.get().z, 0.0, 0.0, 0.0, true);
      this.origin = origin;
      this.lifetime = 12;
      this.hasPhysics = false;
      this.dx = dx + (double)(this.random.nextFloat() * this.random.nextFloat()) * 0.3;
      this.dy = dy + (double)(this.random.nextFloat() * this.random.nextFloat()) * 0.3;
      this.dz = dz + (double)(this.random.nextFloat() * this.random.nextFloat()) * 0.3;
      this.originScale = scale;
      this.place();
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
   }

   private void place() {
      float f = Math.max(0.0F, CloudDef.curveCrests((float)Math.min(this.age, this.lifetime) / (float)this.lifetime * 2.0F));
      Vec3 o = this.origin.get();
      this.setPos(o.x + this.dx * (double)f, o.y + this.dy * (double)f, o.z + this.dz * (double)f);
      this.quadSize = this.originScale * f * 3.0F * 0.1F;
      this.rCol = Mth.lerp(f, this.colors[0][0], this.colors[1][0]);
      this.gCol = Mth.lerp(f, this.colors[0][1], this.colors[1][1]);
      this.bCol = Mth.lerp(f, this.colors[0][2], this.colors[1][2]);
      TextureAtlasSprite sp = sprite(Math.round(4.0F + 3.0F * f));
      if (sp != null) {
         this.setSprite(sp);
      }
   }

   @Override
   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (this.age++ > this.lifetime + 1) {
         this.remove();
      } else {
         this.place();
      }
   }
}

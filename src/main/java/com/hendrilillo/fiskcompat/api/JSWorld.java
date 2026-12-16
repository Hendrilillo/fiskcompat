package com.hendrilillo.fiskcompat.api;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class JSWorld {
   private final Level level;

   private JSWorld(Level level) {
      this.level = level;
   }

   public static JSWorld wrap(Level level) {
      return new JSWorld(level);
   }

   private static BlockPos pos(double x, double y, double z) {
      return new BlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
   }

   public int getDimension() {
      ResourceKey<Level> key = this.level.dimension();
      if (key == Level.OVERWORLD) {
         return 0;
      } else if (key == Level.NETHER) {
         return -1;
      } else {
         return key == Level.END ? 1 : Math.abs(key.location().toString().hashCode() % 10000) + 2;
      }
   }

   public String name() {
      return this.level.dimension().location().toString();
   }

   public boolean isDaytime() {
      return this.level.isDay();
   }

   public boolean isRaining() {
      return this.level.isRaining();
   }

   public boolean isThundering() {
      return this.level.isThundering();
   }

   public JSWorld.JSBlock blockAt(double x, double y, double z) {
      return new JSWorld.JSBlock(this.level, pos(x, y, z));
   }

   public JSWorld.JSBlock blockAt(JSVector.Vec3 v) {
      return this.blockAt(v.x(), v.y(), v.z());
   }

   public String getBlock(double x, double y, double z) {
      return LegacyBlocks.name(this.level.getBlockState(pos(x, y, z)));
   }

   public String getBlock(JSVector.Vec3 v) {
      return this.getBlock(v.x(), v.y(), v.z());
   }

   public int getBlockMetadata(double x, double y, double z) {
      return LegacyBlocks.meta(this.level.getBlockState(pos(x, y, z)));
   }

   public int getBlockMetadata(JSVector.Vec3 v) {
      return this.getBlockMetadata(v.x(), v.y(), v.z());
   }

   public JSEntity getEntityById(int id) {
      Entity e = this.level.getEntity(id);
      return e == null ? null : JSEntity.of(e);
   }

   public JSWorld.JSLocation getLocation(double x, double y, double z) {
      return new JSWorld.JSLocation(this.level, pos(x, y, z));
   }

   public JSWorld.JSLocation getLocation(JSVector.Vec3 v) {
      return this.getLocation(v.x(), v.y(), v.z());
   }

   public List<JSEntity> getEntitiesInRangeOf(JSVector.Vec3 v, double range) {
      Vec3 c = new Vec3(v.x(), v.y(), v.z());
      List<JSEntity> out = new ArrayList<>();

      for (Entity e : this.level.getEntities((Entity)null, new AABB(c, c).inflate(range), ex -> ex.position().distanceToSqr(c) <= range * range)) {
         out.add(JSEntity.of(e));
      }

      return out;
   }

   public boolean isUnobstructed(JSVector.Vec3 a, JSVector.Vec3 b) {
      Vec3 from = new Vec3(a.x(), a.y(), a.z());
      Vec3 to = new Vec3(b.x(), b.y(), b.z());
      return this.level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, CollisionContext.empty())).getType() == Type.MISS;
   }

   public static final class JSBlock {
      private final Level level;
      private final BlockPos pos;
      private final BlockState state;

      public JSBlock(Level level, BlockPos pos) {
         this.level = level;
         this.pos = pos;
         this.state = level.getBlockState(pos);
      }

      public boolean matches(JSWorld.JSBlock o) {
         return o != null && o.state.getBlock() == this.state.getBlock();
      }

      public boolean isEmpty() {
         return this.state.isAir();
      }

      public String name() {
         return LegacyBlocks.name(this.state);
      }

      public int metadata() {
         return LegacyBlocks.meta(this.state);
      }

      public float hardness() {
         return this.state.getDestroySpeed(this.level, this.pos);
      }

      public boolean isSolid() {
         return this.state.isSolidRender(this.level, this.pos) || this.state.blocksMotion();
      }

      public JSItem item() {
         return new JSItem(new ItemStack(this.state.getBlock().asItem()));
      }

      public JSItem itemDropped() {
         return this.item();
      }

      @Override
      public String toString() {
         return this.name();
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof JSWorld.JSBlock b && this.matches(b)) {
            return true;
         }

         return false;
      }

      @Override
      public int hashCode() {
         return this.state.getBlock().hashCode();
      }
   }

   public static final class JSLocation {
      private final Level level;
      private final BlockPos pos;

      public JSLocation(Level level, BlockPos pos) {
         this.level = level;
         this.pos = pos;
      }

      public String biome() {
         return this.level.getBiome(this.pos).unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains");
      }

      public boolean canSnow() {
         return ((Biome)this.level.getBiome(this.pos).value()).coldEnoughToSnow(this.pos);
      }

      public boolean canRain() {
         return ((Biome)this.level.getBiome(this.pos).value()).hasPrecipitation();
      }

      public boolean isHighHumidity() {
         return ((Biome)this.level.getBiome(this.pos).value()).getModifiedClimateSettings().downfall() > 0.85F;
      }

      public float getTemperature() {
         return ((Biome)this.level.getBiome(this.pos).value()).getBaseTemperature();
      }

      public float getRainfall() {
         return ((Biome)this.level.getBiome(this.pos).value()).getModifiedClimateSettings().downfall();
      }

      public String getStructure() {
         return null;
      }
   }
}

package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class Weaknesses {
   public static final String ETERNIUM = "fiskcompat:eternium_weakness";
   private static final EntityMap<LivingEntity, Integer> SINCE_DAMAGED = new EntityMap<>();
   public static final String HEAT = "fiskheroes:metal_heat";
   public static final String COOLDOWN = "fiskheroes:metal_heat_cooldown";

   private Weaknesses() {
   }

   public static void fireWeakness(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled && !e.level().isClientSide) {
         boolean near = e.isOnFire();
         float radius = (float)m.num("radius", 2.5);
         if (!near && radius > 0.0F) {
            AABB box = e.getBoundingBox().inflate((double)radius);
            near = e.level()
               .getBlockStates(box)
               .anyMatch(s -> s.is(BlockTags.FIRE) || s.is(Blocks.LAVA) || s.is(Blocks.CAMPFIRE) && (Boolean)s.getValue(CampfireBlock.LIT));
            if (!near) {
               for (Entity t : e.level().getEntities(e, box)) {
                  if (t.isOnFire() && !(t instanceof HangingEntity)) {
                     near = true;
                     break;
                  }
               }
            }
         }

         int duration = (int)m.num("duration", 100.0);
         if (near && duration > 0) {
            if (!e.hasEffect(MobEffects.CONFUSION)) {
               Net.soundTrigger(e, m.type, "INFLICT");
            }

            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, duration, 0));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 3));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 2));
         }
      }
   }

   private static boolean isEternium(Block b) {
      return b == FiskContent.ETERNIUM_ORE.get() || b == FiskContent.ETERNIUM_BLOCK.get() || b == FiskContent.SUPERCHARGED_ETERNIUM.get();
   }

   private static boolean isEternium(ItemStack s) {
      if (s.is((Item)FiskContent.ETERNIUM_SHARD.get())) {
         return true;
      } else {
         if (s.getItem() instanceof BlockItem bi && isEternium(bi.getBlock())) {
            return true;
         }

         return false;
      }
   }

   public static void eterniumWeakness(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (!e.level().isClientSide) {
         int left = DataStore.get(e, "fiskcompat:eternium_weakness") instanceof Number n ? n.intValue() : 0;
         if (left > 0) {
            DataStore.set(e, "fiskcompat:eternium_weakness", left - 1);
         }

         if (enabled && e.tickCount % 10 == 0) {
            boolean near = false;
            if (e instanceof Player p) {
               for (ItemStack s : p.getInventory().items) {
                  if (isEternium(s)) {
                     near = true;
                  }
               }
            }

            float radius = (float)m.num("radius", 3.0);
            if (!near && radius > 0.0F) {
               AABB box = e.getBoundingBox().inflate((double)radius);

               for (BlockPos pos : BlockPos.betweenClosed(
                  Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ), Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ)
               )) {
                  if (isEternium(e.level().getBlockState(pos).getBlock())) {
                     near = true;
                     break;
                  }
               }
            }

            int duration = (int)m.num("duration", 120.0);
            if (near && duration > 0) {
               if (left <= 0) {
                  Net.soundTrigger(e, m.type, "INFLICT");
               }

               DataStore.set(e, "fiskcompat:eternium_weakness", duration);
               e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 1));
               e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 1));
            }
         }
      }
   }

   public static void onDamaged(LivingEntity e) {
      SINCE_DAMAGED.put(e, 0);
   }

   public static void metalSkin(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (!e.level().isClientSide) {
         float prev = heat(e);
         if (enabled) {
            if (e.isInWater()) {
               if (heat(e) > 0.0F) {
                  if (e.tickCount % 2 == 0) {
                     e.playSound(
                        SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.8F + 0.6F * (1.0F - heat(e)) + (e.getRandom().nextFloat() - e.getRandom().nextFloat()) * 0.4F
                     );
                  }

                  DataStore.set(e, "fiskheroes:metal_heat", heat(e) - 0.033333335F);
                  if (e.level() instanceof ServerLevel sl) {
                     sl.sendParticles(
                        ParticleTypes.LARGE_SMOKE,
                        e.getX(),
                        e.getY() + (double)(e.getBbHeight() / 2.0F),
                        e.getZ(),
                        3,
                        (double)(e.getBbWidth() / 2.0F),
                        (double)(e.getBbHeight() / 2.0F),
                        (double)(e.getBbWidth() / 2.0F),
                        0.0
                     );
                  }
               }
            } else if (e.isInLava()) {
               applyHeat(e, 120);
            }
         }

         short cd = cooldown(e);
         if (heat(e) >= 1.0F && cd <= 0) {
            DataStore.set(e, "fiskheroes:metal_heat_cooldown", (short)200);
         }

         if (cooldown(e) > 0) {
            DataStore.set(e, "fiskheroes:metal_heat_cooldown", (short)(cooldown(e) - 1));
         }

         if (prev == heat(e) && heat(e) > 0.0F && cooldown(e) <= 0) {
            DataStore.set(e, "fiskheroes:metal_heat", heat(e) - 0.0033333334F);
         }

         DataStore.set(e, "fiskheroes:metal_heat", Mth.clamp(heat(e), 0.0F, 1.0F));
      }
   }

   static float heat(LivingEntity e) {
      return DataStore.get(e, "fiskheroes:metal_heat") instanceof Number n ? n.floatValue() : 0.0F;
   }

   static short cooldown(LivingEntity e) {
      return DataStore.get(e, "fiskheroes:metal_heat_cooldown") instanceof Number n ? n.shortValue() : 0;
   }

   public static void applyHeat(LivingEntity e, int ticks) {
      if (heat(e) < 1.0F) {
         DataStore.set(e, "fiskheroes:metal_heat", heat(e) + 1.0F / (float)ticks);
      }
   }

   public static boolean overheated(LivingEntity e) {
      return cooldown(e) > 0;
   }

   public static void healingFactor(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      int since = SINCE_DAMAGED.getOrDefault(e, 10000);
      if (since < 10000) {
         SINCE_DAMAGED.put(e, since + 1);
      }

      if (enabled && !e.level().isClientSide && !(e.getHealth() >= e.getMaxHealth())) {
         int delay = (int)m.num("delay", 80.0);
         if (since >= delay) {
            e.heal(1.0F);
            if (since == delay) {
               Net.soundTrigger(e, m.type, "HEAL");
            }
         }
      }
   }

   public static void frostWalking(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled && !e.level().isClientSide && e.onGround() && !e.isInWater()) {
         int x = Mth.floor(e.getX());
         int y = Mth.floor(e.getY() + 0.5) - 1;
         int z = Mth.floor(e.getZ());
         int r = Mth.floor((float)m.num("radius", 2.0));

         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               if (!(e.distanceToSqr((double)(x + dx) + 0.5, e.getY(), (double)(z + dz) + 0.5) > (double)(r * r))) {
                  BlockPos pos = new BlockPos(x + dx, y, z + dz);
                  BlockState state = e.level().getBlockState(pos);
                  if (state.is(Blocks.WATER) && state.getFluidState().isSource() || state.is(Blocks.FROSTED_ICE)) {
                     e.level().setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
                     e.level().scheduleTick(pos, Blocks.FROSTED_ICE, Mth.nextInt(e.getRandom(), 60, 120));
                  }
               }
            }
         }
      }
   }
}

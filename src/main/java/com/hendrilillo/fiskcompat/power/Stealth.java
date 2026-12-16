package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Stealth {
   public static final String INVISIBLE = "fiskheroes:invisible";
   public static final String TP_DELAY = "fiskheroes:teleport_delay";
   public static final String TP_DEST = "fiskheroes:teleport_dest";
   private static final EntityMap<LivingEntity, Boolean> MADE_INVISIBLE = new EntityMap<>();
   private static final EntityMap<LivingEntity, BlockPos> DEST = new EntityMap<>();
   /** Dimensión de destino cuando la pide un script (manager.newCoords); sin entrada = la misma. */
   private static final EntityMap<LivingEntity, Integer> DEST_DIM = new EntityMap<>();

   public static void setDest(LivingEntity e, com.hendrilillo.fiskcompat.api.JSCoords c) {
      if (c == null) {
         DEST.remove(e);
         DEST_DIM.remove(e);
      } else {
         DEST.put(e, new BlockPos(c.xCoord(), c.yCoord(), c.zCoord()));
         DEST_DIM.put(e, c.dimension());
      }
   }

   public static com.hendrilillo.fiskcompat.api.JSCoords dest(LivingEntity e) {
      BlockPos p = DEST.get(e);
      if (p == null) {
         return com.hendrilillo.fiskcompat.api.JSCoords.EMPTY;
      } else {
         Integer d = DEST_DIM.get(e);
         return new com.hendrilillo.fiskcompat.api.JSCoords(p.getX(), p.getY(), p.getZ(), d != null ? d : com.hendrilillo.fiskcompat.api.JSWorld.wrap(e.level()).getDimension());
      }
   }

   private static ServerLevel levelFor(LivingEntity e, Integer dim) {
      if (dim != null && e.level() instanceof ServerLevel here && com.hendrilillo.fiskcompat.api.JSWorld.wrap(here).getDimension() != dim) {
         net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> key = switch (dim) {
            case 0 -> net.minecraft.world.level.Level.OVERWORLD;
            case -1 -> net.minecraft.world.level.Level.NETHER;
            case 1 -> net.minecraft.world.level.Level.END;
            default -> null;
         };
         if (key != null) {
            return here.getServer().getLevel(key);
         }

         for (ServerLevel l : here.getServer().getAllLevels()) {
            if (com.hendrilillo.fiskcompat.api.JSWorld.wrap(l).getDimension() == dim) {
               return l;
            }
         }
      }

      return null;
   }

   private Stealth() {
   }

   public static void invisibility(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      boolean on = c.bool("fiskheroes:invisible");
      if (enabled) {
         if (c.local && !m.isToggle()) {
            boolean key = c.keyPressed("INVISIBILITY");
            if (key != on) {
               c.set("fiskheroes:invisible", key);
               c.setLocal("fiskheroes:invisible", key);
               on = key;
            }
         }
      } else if (on) {
         c.set("fiskheroes:invisible", false);
         c.setLocal("fiskheroes:invisible", false);
         on = false;
      }

      if (!e.level().isClientSide) {
         if (on) {
            e.setInvisible(true);
            MADE_INVISIBLE.put(e, true);
         } else if (MADE_INVISIBLE.remove(e) != null) {
            e.setInvisible(e.hasEffect(MobEffects.INVISIBILITY));
         }
      }

      DataManagerApi.incr(e, "fiskheroes:invisibility_timer", 10.0, 10.0, on, !on);
   }

   public static void reset(LivingEntity e) {
      if (MADE_INVISIBLE.remove(e) != null) {
         e.setInvisible(e.hasEffect(MobEffects.INVISIBILITY));
      }
   }

   public static void teleportation(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         int delay = (int)c.num("fiskheroes:teleport_delay") & 0xFF;
         DataManagerApi.incr(e, "fiskheroes:teleport_timer", 5.0, 5.0, delay > 0, delay <= 0);
         if (delay > 0 && !e.level().isClientSide) {
            c.set("fiskheroes:teleport_delay", (byte)(--delay));
            if (delay == 0) {
               BlockPos dest = DEST.remove(e);
               Integer dim = DEST_DIM.remove(e);
               ServerLevel other = dest == null ? null : levelFor(e, dim);
               if (dest != null && dim != null) {
                  // Destino puesto por un script: coordenadas tal cual (y otra dimensión si la pide)
                  if (e.isPassenger()) {
                     e.stopRiding();
                  }

                  if (other != null) {
                     e.teleportTo(other, (double)dest.getX() + 0.5, (double)dest.getY(), (double)dest.getZ() + 0.5, java.util.Set.of(), e.getYRot(), e.getXRot());
                  } else {
                     e.teleportTo((double)dest.getX() + 0.5, (double)dest.getY(), (double)dest.getZ() + 0.5);
                  }

                  e.fallDistance = 0.0F;
               } else if (dest != null) {
                  if (e.isPassenger()) {
                     e.stopRiding();
                  }

                  BlockState below = e.level().getBlockState(dest.below());
                  VoxelShape shape = below.getCollisionShape(e.level(), dest.below());
                  double y = shape.isEmpty() ? (double)(dest.getY() - 1) : (double)(dest.getY() - 1) + shape.max(Axis.Y);
                  e.teleportTo((double)dest.getX() + 0.5, y, (double)dest.getZ() + 0.5);
                  e.fallDistance = 0.0F;
                  e.level().playSound(null, e.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.2F);
               }
            }
         }
      }
   }

   public static void teleportKey(ServerPlayer p, ModifierEntry m) {
      if ((DataStore.get(p, "fiskheroes:teleport_delay") instanceof Number n ? n.intValue() & 0xFF : 0) <= 0) {
         float range = (float)m.num("range", 128.0);
         Vec3 eye = p.getEyePosition();
         Vec3 end = eye.add(p.getViewVector(1.0F).scale((double)range));
         BlockHitResult hit = p.level().clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, p));
         if (hit.getType() == Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            int x = pos.getX();
            int y = pos.getY() + 1;
            int z = pos.getZ();
            float w = p.getBbWidth() / 2.0F;
            AABB box = new AABB((double)(-w), 0.0, (double)(-w), (double)w, (double)p.getBbHeight(), (double)w).move(0.5, 0.0, 0.5);
            boolean blocked = false;
            if (!p.level().noCollision(p, box.move((double)x, (double)y, (double)z))) {
               blocked = true;
               if (hit.getDirection() == Direction.DOWN) {
                  y = (int)((float)y - (p.getBbHeight() + 1.0F));
                  blocked = !p.level().noCollision(p, box.move((double)x, (double)y, (double)z));
               } else {
                  while (y < p.level().getMaxBuildHeight() && !p.level().noCollision(p, box.move((double)x, (double)y, (double)z))) {
                     y++;
                  }

                  blocked = false;
               }
            }

            if (Sable.inPlot(p.level(), pos)) {
               BlockPos wp = BlockPos.containing(Sable.toWorld(p.level(), new Vec3((double)x + 0.5, (double)y + 0.5, (double)z + 0.5)));
               x = wp.getX();
               y = wp.getY();
               z = wp.getZ();
            }

            if (!blocked) {
               DEST.put(p, new BlockPos(x, y, z));
               DEST_DIM.remove(p);
            }

            PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Net.Teleport(p.getId(), !blocked, x, y, z), new CustomPacketPayload[0]);
            Net.soundTrigger(p, m.type, "TELEPORT");
            DataStore.set(p, "fiskheroes:teleport_delay", (byte)6);
            if (p.level() instanceof ServerLevel sl) {
               sl.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.3, 0.6, 0.3, 0.2);
            }
         }
      }
   }
}

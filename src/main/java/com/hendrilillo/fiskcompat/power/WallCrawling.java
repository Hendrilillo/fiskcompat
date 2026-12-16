package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.anim.AnimState;
import com.hendrilillo.fiskcompat.anim.PlayerAnim;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class WallCrawling {
   public static final String TYPE = "fiskheroes:wall_crawling";
   public static final String SIDE = "fiskcompat:crawl_side";
   private static final EntityMap<Entity, WallCrawling.State> STATES = new EntityMap<>();
   public static WallCrawling.TriConsumer sound = (e, m, t) -> {
   };

   private WallCrawling() {
   }

   public static WallCrawling.State state(Entity e) {
      return STATES.computeIfAbsent(e, k -> new WallCrawling.State());
   }

   public static int side(Entity e) {
      WallCrawling.State s = STATES.get(e);
      return s != null && s.enabled ? s.side : 1;
   }

   public static boolean isInverted(Entity e) {
      WallCrawling.State s = STATES.get(e);
      return s != null && s.enabled && s.inverted;
   }

   public static float invertTimer(Entity e, float pt) {
      WallCrawling.State s = STATES.get(e);
      return s == null ? 0.0F : s.prevInvertTimer + (s.invertTimer - s.prevInvertTimer) * pt;
   }

   private static void setSide(Entity entity, WallCrawling.State st, int s) {
      if (s != st.side) {
         st.timer = 0.0F;
         if (s == 0) {
            if (entity.level().isClientSide) {
               AnimState.add(entity, PlayerAnim.CEILING_CRAWL, 6);
            }

            st.inverted = true;
         } else if (s > 1 && st.side <= 1 && entity.level().isClientSide) {
            AnimState.add(entity, PlayerAnim.WALL_CRAWL, 6);
         }

         if (entity.level().isClientSide && s != 1 != st.enabled) {
            sound.accept(entity, "fiskheroes:wall_crawling", st.enabled ? "DISMOUNT" : "MOUNT");
         }

         st.enabled = s != 1;
         st.side = s;
         if (s == 1) {
            st.inverted = false;
         }

         entity.refreshDimensions();
      }
   }

   public static void tick(Entity e) {
      WallCrawling.State st = STATES.get(e);
      int side = DataStore.get(e, "fiskcompat:crawl_side") instanceof Number n ? n.intValue() : 1;
      if (st != null || side != 1) {
         if (st == null) {
            st = state(e);
         }

         setSide(e, st, side);
         st.prevTimer = st.timer;
         st.prevCeilTimer = st.ceilTimer;
         st.prevInvertTimer = st.invertTimer;
         if (st.timer < 1.0F) {
            st.timer += 0.1F;
         }

         boolean ceil = st.enabled && st.side == 0;
         if (st.ceilTimer < 1.0F && ceil) {
            st.ceilTimer += 0.05F;
         } else if (st.ceilTimer > 0.0F && !ceil) {
            st.ceilTimer -= 0.05F;
         }

         if (st.invertTimer < 1.0F && st.inverted) {
            st.invertTimer += 0.16666667F;
         } else if (st.invertTimer > 0.0F && !st.inverted) {
            st.invertTimer -= 0.16666667F;
         }

         st.invertTimer = Mth.clamp(st.invertTimer, 0.0F, 1.0F);
         st.ceilTimer = Mth.clamp(st.ceilTimer, 0.0F, 1.0F);
      }
   }

   private static void set(LivingEntity e, boolean local, int side) {
      DataStore.set(e, "fiskcompat:crawl_side", side);
      if (local) {
         Sync.setLocal(e, "fiskcompat:crawl_side", side);
      }

      tick0(e);
   }

   private static void tick0(LivingEntity e) {
      WallCrawling.State st = state(e);
      setSide(e, st, DataStore.get(e, "fiskcompat:crawl_side") instanceof Number n ? n.intValue() : 1);
   }

   public static void modifierTick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      boolean controls = c.local || !(e instanceof Player) && !e.level().isClientSide;
      if (controls) {
         WallCrawling.State st = state(e);
         int side = DataStore.get(e, "fiskcompat:crawl_side") instanceof Number n ? n.intValue() : 1;
         if (!enabled) {
            if (side != 1) {
               set(e, c.local, 1);
            }
         } else {
            boolean jumping = (c.keys & 128) != 0;
            if (side == 1) {
               if (e.isShiftKeyDown() && c.num("fiskheroes:web_rappel_timer") == 0.0 && e.verticalCollision && !e.onGround()) {
                  Vec3 eye = e.getEyePosition();
                  Vec3 end = eye.add(e.getViewVector(1.0F).scale(3.0));
                  BlockHitResult hit = e.level().clip(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, e));
                  if (hit.getType() == Type.BLOCK && hit.getDirection() == Direction.DOWN) {
                     e.setDeltaMovement(Vec3.ZERO);
                     set(e, c.local, 0);
                  }
               }
            } else if (st.timer >= 1.0F && !e.onGround() || jumping && !st.prevJumping) {
               set(e, c.local, 1);
            }

            st.prevJumping = jumping;
         }
      }
   }

   public static EntityDimensions size(Entity e, EntityDimensions d) {
      return side(e) != 0 ? null : EntityDimensions.scalable(d.width() * 1.5F, d.height()).withEyeHeight(d.height() * 0.65F);
   }

   public static boolean travel(LivingEntity e, Vec3 input) {
      int side = side(e);
      if (side == 1) {
         return false;
      } else if (!e.isControlledByLocalInstance()) {
         e.calculateEntityAnimation(false);
         return true;
      } else {
         Direction dir = Direction.from3DDataValue(side);
         if (side == 0 && !e.level().noCollision(e, e.getBoundingBox())) {
            for (int i = 1; i <= 10; i++) {
               if (e.level().noCollision(e, e.getBoundingBox().move(0.0, -0.05 * (double)i, 0.0))) {
                  e.setPos(e.getX(), e.getY() - 0.05 * (double)i, e.getZ());
                  e.setOnGround(true);
                  break;
               }
            }
         }

         float strafe = (float)input.x;
         float forward = (float)input.z;
         BlockPos below = blockOn(e, side);
         float bf = e.level().getBlockState(below).getFriction(e.level(), below, e);
         float friction = e.onGround() ? 0.91F * bf : 0.91F;
         float speed = e.onGround() ? e.getSpeed() * (0.21600002F / (bf * bf * bf)) : (e.isSprinting() ? 0.026F : 0.02F);
         if (side == 0) {
            e.moveRelative(speed / 1.5F, new Vec3((double)(-strafe), 0.0, (double)forward));
         } else {
            float f = strafe * strafe + forward * forward;
            if (f >= 1.0E-4F) {
               f = Math.max(Mth.sqrt(f), 1.0F);
               f = speed / f;
               strafe *= f;
               forward *= f;
               float pitch = Mth.clamp(e.getXRot() * 1.5F, -90.0F, 90.0F) * (float) (Math.PI / 180.0);
               float sinYaw = Mth.sin(e.getYRot() * (float) (Math.PI / 180.0));
               float cosYaw = Mth.cos(e.getYRot() * (float) (Math.PI / 180.0));
               float sinPitch = Mth.sin(pitch);
               float cosPitch = Mth.cos(pitch);
               e.setDeltaMovement(
                  e.getDeltaMovement()
                     .add(
                        (double)(strafe * cosYaw - cosPitch * forward * sinYaw),
                        (double)(-sinPitch * forward * 1.5F),
                        (double)(cosPitch * forward * cosYaw + strafe * sinYaw)
                     )
               );
            }
         }

         move(e, side, e.getDeltaMovement());
         Vec3 v = e.getDeltaMovement();
         double d = 0.08;
         v = v.subtract((double)dir.getStepX() * d, (double)dir.getStepY() * d, (double)dir.getStepZ() * d);
         e.setDeltaMovement(v.x * (double)friction, v.y * (side == 0 ? 0.98 : (double)friction), v.z * (double)friction);
         e.calculateEntityAnimation(false);
         return true;
      }
   }

   private static BlockPos blockOn(Entity e, int side) {
      AABB bb = e.getBoundingBox();

      return switch (side) {
         case 0 -> BlockPos.containing(e.getX(), bb.maxY + 0.01, e.getZ());
         default -> BlockPos.containing(e.getX(), bb.minY - 0.01, e.getZ());
         case 2 -> BlockPos.containing(e.getX(), bb.minY, bb.maxZ + 0.01);
         case 3 -> BlockPos.containing(e.getX(), bb.minY, bb.minZ - 0.01);
         case 4 -> BlockPos.containing(bb.maxX + 0.01, bb.minY, e.getZ());
         case 5 -> BlockPos.containing(bb.minX - 0.01, bb.minY, e.getZ());
      };
   }

   private static void move(LivingEntity e, int side, Vec3 m) {
      double x = m.x;
      double y = m.y;
      double z = m.z;
      if (side == 0 && y < 0.0) {
         y = 0.0;
      } else if ((side != 2 || !(z < 0.0)) && (side != 3 || !(z > 0.0))) {
         if (side == 4 && x < 0.0 || side == 5 && x > 0.0) {
            x = 0.0;
         }
      } else {
         z = 0.0;
      }

      Vec3 before = e.position();
      e.move(MoverType.SELF, new Vec3(x, y, z));
      Vec3 moved = e.position().subtract(before);
      boolean cx = Math.abs(moved.x - x) > 1.0E-7;
      boolean cy = Math.abs(moved.y - y) > 1.0E-7;
      boolean cz = Math.abs(moved.z - z) > 1.0E-7;

      boolean ground = switch (side) {
         case 0 -> cy && y > 0.0;
         default -> e.onGround();
         case 2 -> cz && z > 0.0;
         case 3 -> cz && z < 0.0;
         case 4 -> cx && x > 0.0;
         case 5 -> cx && x < 0.0;
      };
      e.setOnGround(ground);
      e.fallDistance = 0.0F;
      Vec3 v = e.getDeltaMovement();
      e.setDeltaMovement(cx ? 0.0 : v.x, cy ? 0.0 : v.y, cz ? 0.0 : v.z);
   }

   public static final class State {
      public boolean enabled;
      public boolean inverted;
      public int side = 1;
      public float timer;
      public float prevTimer;
      public float ceilTimer;
      public float prevCeilTimer;
      public float invertTimer;
      public float prevInvertTimer;
      boolean prevJumping;

      public State() {
      }
   }

   public interface TriConsumer {
      void accept(Entity var1, String var2, String var3);
   }
}

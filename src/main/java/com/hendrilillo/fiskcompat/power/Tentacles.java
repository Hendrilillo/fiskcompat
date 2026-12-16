package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.entity.TentacleEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Tentacles {
   public static final String TYPE = "fiskheroes:tentacles";
   public static final String LIST = "fiskheroes:tentacles";
   public static final String RETRACTING = "fiskheroes:tentacles_retracting";
   public static final String EXTEND = "fiskheroes:tentacle_extend_timer";
   public static final String LIFT = "fiskheroes:tentacle_lift";
   public static final String ANCHORED = "fiskcompat:tentacles_anchored";
   public static final String GRAB_ID = "fiskheroes:grab_id";
   public static final String GRAB_DISTANCE = "fiskheroes:grab_distance";
   private static final EntityMap<Entity, int[]> JUMP = new EntityMap<>();
   private static final EntityMap<Entity, boolean[]> STRIKE_KEY = new EntityMap<>();
   private static final Random RANDOM = new Random();

   private Tentacles() {
   }

   public static JsonObject defaultJab() {
      return JsonParser.parseString("{\"damage\":8.0,\"types\":{\"SHARP\":0.5,\"BLUNT\":0.5},\"properties\":{\"DAMAGE_DROPOFF\":0.6,\"HIT_COOLDOWN\":0}}")
         .getAsJsonObject();
   }

   public static JsonObject defaultStrike() {
      return JsonParser.parseString("{\"damage\":17.0,\"types\":{\"SHARP\":1.0},\"properties\":{\"HIT_COOLDOWN\":0}}").getAsJsonObject();
   }

   private static double num(Entity e, String var) {
      return DataStore.get(e, var) instanceof Number n ? n.doubleValue() : 0.0;
   }

   private static boolean bool(Entity e, String var) {
      if (DataStore.get(e, var) instanceof Boolean b && b) {
         return true;
      }

      return false;
   }

   public static List<TentacleEntity> tentacles(Entity e) {
      List<TentacleEntity> out = new ArrayList<>();
      Object var3 = DataStore.get(e, "fiskheroes:tentacles");
      if (var3 instanceof List) {
         for (Object o : (List)var3) {
            if (o instanceof Number) {
               Number n = (Number)o;
               if (e.level().getEntity(n.intValue()) instanceof TentacleEntity t) {
                  out.add(t);
               }
            }
         }

         return out;
      } else {
         return out;
      }
   }

   public static void forEach(Entity e, Predicate<TentacleEntity> p, Consumer<TentacleEntity> c) {
      for (TentacleEntity t : tentacles(e)) {
         if (p.test(t)) {
            c.accept(t);
         }
      }
   }

   public static int count(Entity e, Predicate<TentacleEntity> p) {
      int n = 0;

      for (TentacleEntity t : tentacles(e)) {
         if (p.test(t)) {
            n++;
         }
      }

      return n;
   }

   private static ModifierEntry modifier(LivingEntity e) {
      ActiveHero hero = ActiveHero.of(e);
      return hero == null ? null : hero.enabledModifier(JSEntity.of(e), "fiskheroes:tentacles");
   }

   private static float climb(ModifierEntry m, String key, float def) {
      JsonObject c = m.obj("climbing");
      if (c == null) {
         return key.equals("range") ? 0.0F : def;
      } else {
         return c.has(key) ? c.get(key).getAsFloat() : def;
      }
   }

   private static int minAnchors(ModifierEntry m) {
      JsonObject c = m.obj("climbing");
      return c != null && c.has("minAnchorPoints") ? c.get("minAnchorPoints").getAsInt() : -1;
   }

   public static void keyPressed(ServerPlayer p) {
      ModifierEntry m = modifier(p);
      if (m != null) {
         Object list = DataStore.get(p, "fiskheroes:tentacles");
         if (num(p, "fiskheroes:tentacle_extend_timer") == (double)(list == null ? 0 : 1)) {
            if (list == null) {
               JsonElement pos = m.json.get("tentacles");
               List<Integer> ids = new ArrayList<>();
               if (pos != null && pos.isJsonArray()) {
                  int i = 0;

                  for (JsonElement el : (JsonArray)pos) {
                     Vec3 offset = Vec3.ZERO;
                     if (el.isJsonArray() && el.getAsJsonArray().size() >= 3) {
                        JsonArray a = el.getAsJsonArray();
                        offset = new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
                     }

                     TentacleEntity t = TentacleEntity.create(p, m, offset, i++);
                     p.level().addFreshEntity(t);
                     ids.add(t.getId());
                  }
               }

               DataStore.set(p, "fiskheroes:tentacles", ids);
               DataStore.set(p, "fiskheroes:tentacles_retracting", false);
               Net.soundTrigger(p, "fiskheroes:tentacles", "ENABLE");
            } else {
               DataStore.set(p, "fiskheroes:tentacles_retracting", true);
               Net.soundTrigger(p, "fiskheroes:tentacles", "DISABLE");
            }
         }
      }
   }

   public static void jab(ServerPlayer p, int type) {
      if (modifier(p) != null) {
         List<TentacleEntity> free = new ArrayList<>();
         forEach(p, TentacleEntity::isAvailable, free::add);
         if (!free.isEmpty()) {
            free.get(RANDOM.nextInt(free.size())).startJab(type);
         }
      }
   }

   public static void grab(ServerPlayer p) {
      if (modifier(p) != null && DataStore.get(p, "fiskheroes:tentacles") != null) {
         if (num(p, "fiskheroes:grab_id") > -1.0) {
            forEach(p, t -> t.hooked() != null, t -> t.hook(null));
         } else {
            jab(p, 4);
         }
      }
   }

   public static void remove(LivingEntity e) {
      if (!e.level().isClientSide) {
         forEach(e, t -> true, Entity::discard);
         Entity grabbed = e.level().getEntity((int)num(e, "fiskheroes:grab_id"));
         if (grabbed != null) {
            DataStore.set(grabbed, "fiskheroes:grabbed_by", -1);
         }

         DataStore.set(e, "fiskheroes:tentacles", null);
         DataStore.set(e, "fiskheroes:tentacles_retracting", false);
         DataStore.set(e, "fiskheroes:tentacle_lift", false);
         DataStore.set(e, "fiskcompat:tentacles_anchored", 0);
         DataStore.set(e, "fiskheroes:grab_id", -1);
         DataStore.setNoInterp(e, "fiskheroes:tentacle_extend_timer", 0.0F);
      }
   }

   public static boolean scroll(Player p, int dir) {
      if (!(num(p, "fiskheroes:grab_id") <= -1.0) && DataStore.get(p, "fiskheroes:tentacles") != null) {
         ModifierEntry m = modifier(p);
         if (m == null) {
            return false;
         } else {
            float range = (float)m.num("range", 8.0);
            float d = Mth.clamp((float)num(p, "fiskheroes:grab_distance") + (float)dir / range * 2.0F, 0.0F, 1.0F);
            Sync.setLocal(p, "fiskheroes:grab_distance", d);
            return true;
         }
      } else {
         return false;
      }
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      boolean server = !e.level().isClientSide;
      Object list = DataStore.get(e, "fiskheroes:tentacles");
      if (!enabled) {
         if (server && list != null) {
            remove(e);
         }
      } else if (list != null) {
         float range = climb(m, "range", 3.0F);
         boolean lift = bool(e, "fiskheroes:tentacle_lift");
         int anchored = count(e, TentacleEntity::isAnchored);
         if (server) {
            DataStore.set(e, "fiskcompat:tentacles_anchored", anchored);
         } else {
            anchored = Math.max(anchored, (int)num(e, "fiskcompat:tentacles_anchored"));
         }

         boolean climbing = range > 0.0F && num(e, "fiskheroes:tentacle_extend_timer") >= 1.0 && anchored >= minAnchors(m);
         if (e instanceof Player p) {
            climbing = climbing && !p.getAbilities().flying;
         }

         boolean controls = c.local || server && !(e instanceof Player);
         if (lift && climbing && controls) {
            Vec3 v = e.getDeltaMovement();
            double y = v.y + (e.isInWater() ? 0.02 : 0.078);
            e.setDeltaMovement(v.x * 0.9, y * 0.9, v.z * 0.9);
            e.fallDistance = 0.0F;
         }

         if (c.local && range > 0.0F && e instanceof Player p) {
            float speed = climb(m, "speed", 0.1F);
            if (p.isInWater()) {
               speed *= 0.7F;
            }

            int[] t = JUMP.computeIfAbsent(p, k -> new int[2]);
            if (t[0] > 0) {
               t[0]--;
            }

            boolean jump = (c.keys & 128) != 0;
            if (jump && t[1] == 0) {
               if (t[0] > 0) {
                  c.setLocal("fiskheroes:tentacle_lift", !lift);
               }

               if (t[0] == 0) {
                  t[0] = 7;
               }
            }

            t[1] = jump ? 1 : 0;
            if (lift && climbing) {
               Vec3 v = p.getDeltaMovement();
               if (jump) {
                  v = v.add(0.0, (double)speed, 0.0);
               }

               if (p.isShiftKeyDown()) {
                  v = v.add(0.0, (double)(-speed), 0.0);
               }

               p.setDeltaMovement(v);
               if (p.isSprinting()) {
                  speed *= 1.2F;
               }

               p.moveRelative(speed, new Vec3((double)p.xxa, 0.0, (double)p.zza));
            }
         }

         Entity grabbed = e.level().getEntity((int)num(e, "fiskheroes:grab_id"));
         if (grabbed != null && grabbed.isAlive()) {
            if (server) {
               float var10000;
               label154: {
                  if (DataStore.get(e, "fiskheroes:scale") instanceof Number n && n.floatValue() > 0.0F) {
                     var10000 = n.floatValue();
                     break label154;
                  }

                  var10000 = 1.0F;
               }

               float scale = var10000;
               float r = (float)m.num("range", 8.0);
               double d = (double)((grabbed instanceof ItemEntity ? 1.0F : Mth.lerp((float)num(e, "fiskheroes:grab_distance"), 2.0F, r)) * scale);
               Vec3 o = new Vec3(0.0, 0.0, d).xRot(-e.getXRot() * (float) (Math.PI / 180.0)).yRot(-e.getYRot() * (float) (Math.PI / 180.0));
               Vec3 target = e.getEyePosition().add(o);
               Vec3 vx = target.subtract(grabbed.getBoundingBox().getCenter());
               grabbed.setDeltaMovement(grabbed.getDeltaMovement().scale(0.2).add(vx.scale(0.2)));
               grabbed.fallDistance = 0.0F;
               grabbed.hurtMarked = true;
            }
         } else if (server && num(e, "fiskheroes:grab_id") > -1.0) {
            forEach(e, tx -> true, tx -> tx.hook(null));
            DataStore.set(e, "fiskheroes:grab_id", -1);
         }

         if (server) {
            boolean[] k = STRIKE_KEY.computeIfAbsent(e, x -> new boolean[1]);
            boolean held = c.keyPressed("TENTACLE_STRIKE");
            if (k[0] && !held) {
               forEach(e, TentacleEntity::isStriking, TentacleEntity::finishStrike);
            }

            k[0] = held;
         }

         boolean retracting = bool(e, "fiskheroes:tentacles_retracting");
         double before = num(e, "fiskheroes:tentacle_extend_timer");
         DataManagerApi.incr(e, "fiskheroes:tentacle_extend_timer", 10.0, 10.0, !retracting, retracting);
         if (server && before > 0.0 && num(e, "fiskheroes:tentacle_extend_timer") <= 0.0) {
            remove(e);
         }
      }
   }
}

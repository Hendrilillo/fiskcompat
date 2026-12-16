package com.hendrilillo.fiskcompat.client.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.Movement;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.SuperSpeed;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class HeroSounds {
   private static final Map<String, String> TOGGLE_VARS = Map.ofEntries(
      Map.entry("fiskheroes:controlled_flight", "fiskheroes:flying"),
      Map.entry("fiskheroes:shield", "fiskheroes:shield"),
      Map.entry("fiskheroes:blade", "fiskheroes:blade"),
      Map.entry("fiskheroes:super_speed", "fiskheroes:speeding"),
      Map.entry("fiskheroes:slow_motion", "fiskheroes:slow_motion"),
      Map.entry("fiskheroes:hover", "fiskheroes:hovering"),
      Map.entry("fiskheroes:charged_punch", "fiskheroes:punchmode"),
      Map.entry("fiskheroes:gliding", "fiskheroes:gliding"),
      Map.entry("fiskheroes:web_swinging", "fiskheroes:web_swinging"),
      Map.entry("fiskheroes:archery", "fiskheroes:horizontal_bow"),
      Map.entry("fiskheroes:gravity_manipulation", "fiskheroes:gravity_manip"),
      Map.entry("fiskheroes:intangibility", "fiskheroes:intangible"),
      Map.entry("fiskheroes:invisibility", "fiskheroes:invisible"),
      Map.entry("fiskheroes:shadowform", "fiskheroes:shadowform")
   );
   private static final Map<ActiveHero, List<HeroSounds.Rule>> RULES = new WeakHashMap<>();
   private static final EntityMap<Entity, HeroSounds.State> STATES = new EntityMap<>();
   private static boolean suitOpen;

   private HeroSounds() {
   }

   public static void fireModifier(Entity entity, String type, String trigger) {
      if (entity instanceof LivingEntity le) {
         ActiveHero hero = ActiveHero.of(le);
         if (hero != null) {
            JSEntity js = JSEntity.of(le);

            for (ModifierEntry m : hero.modifiers) {
               if (m.type.equals(type) && hero.isModifierEnabled(js, m)) {
                  fireModifier(le, m, trigger);
               }
            }
         }
      }
   }

   public static void fireGadget(Entity entity, String type, String gadget, String trigger) {
      if (entity instanceof LivingEntity le) {
         ActiveHero hero = ActiveHero.of(le);
         if (hero != null) {
            JSEntity js = JSEntity.of(le);

            for (ModifierEntry m : hero.modifiers) {
               if (m.type.equals(type) && hero.isModifierEnabled(js, m)) {
                  JsonObject eq = m.obj("equipment");
                  if (eq != null && eq.has(gadget) && eq.get(gadget).isJsonObject()) {
                     JsonObject g = eq.getAsJsonObject(gadget);
                     JsonObject events = g.has("soundEvents") && g.get("soundEvents").isJsonObject() ? g.getAsJsonObject("soundEvents") : null;
                     if (events != null && events.has(trigger)) {
                        play(le, ids(events.get(trigger)), false);
                     }

                     return;
                  }
               }
            }
         }
      }
   }

   public static void fireForSuit(Entity entity, String suitId, String type, String trigger) {
      if (entity instanceof LivingEntity le) {
         ActiveHero hero = ActiveHero.forSuit(suitId);
         if (hero != null) {
            for (ModifierEntry m : hero.modifiers) {
               if (m.type.equals(type)) {
                  fireModifier(le, m, trigger);
                  return;
               }
            }
         }
      }
   }

   public static void fireModifier(LivingEntity entity, ModifierEntry m, String trigger) {
      JsonObject events = m.obj("soundEvents");
      if (events != null && events.has(trigger)) {
         play(entity, ids(events.get(trigger)), trigger.equals("BEAM_AMBIENT"));
      }
   }

   public static void fireHero(Entity entity, String trigger) {
      if (entity instanceof LivingEntity le) {
         ActiveHero hero = ActiveHero.of(le);
         if (hero != null) {
            List<String> ids = hero.def.soundEvents(trigger);
            if (ids != null && !ids.isEmpty()) {
               play(le, ids, false);
            }
         }
      }
   }

   private static List<String> ids(JsonElement e) {
      List<String> out = new ArrayList<>();
      if (e == null) {
         return out;
      } else {
         if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> {
               if (x.isJsonPrimitive()) {
                  out.add(x.getAsString());
               }
            });
         } else if (e.isJsonPrimitive()) {
            out.add(e.getAsString());
         }

         return out;
      }
   }

   private static void play(LivingEntity entity, List<String> ids, boolean beam) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         boolean self = entity == mc.player;

         for (String id : ids) {
            SoundEventDef def = SoundEventDef.get(id);
            if (def != null) {
               SoundPacks.Range range = SoundPacks.range(id);
               if (!(range.distance() <= 0.0F)
                  && (self ? range.self() : range.others())
                  && (self || Float.isInfinite(range.distance()) || !(entity.distanceTo(mc.player) > range.distance() * 1.5F))) {
                  try {
                     if (def.shouldStart(entity, JSEntity.of(entity))) {
                        HeroSoundInstance s = new HeroSoundInstance(entity, def, JSEntity.of(entity), range.distance(), beam);
                        if (def.delay() > 0) {
                           mc.getSoundManager().playDelayed(s, def.delay());
                        } else {
                           mc.getSoundManager().play(s);
                        }

                        if (AutoTest.ENABLED) {
                           FiskCompat.LOGGER.info("[autotest] sonido {} ({}) en {}", new Object[]{id, def.sound(), entity.getName().getString()});
                        }
                     }
                  } catch (Throwable var10) {
                     FiskCompat.LOGGER.warn("No se pudo reproducir {}: {}", id, var10.toString());
                  }
               }
            }
         }
      }
   }

   private static List<HeroSounds.Rule> rules(ActiveHero hero) {
      return RULES.computeIfAbsent(hero, h -> {
         Map<String, HeroSounds.Rule> map = new LinkedHashMap<>();
         map.put("fiskheroes:mask_open", new HeroSounds.Rule("fiskheroes:mask_open", HeroSounds.Kind.HERO_MASK, new ArrayList<>()));
         map.put("fiskheroes:aiming", new HeroSounds.Rule("fiskheroes:aiming", HeroSounds.Kind.HERO_AIM, new ArrayList<>()));

         for (ModifierEntry m : h.modifiers) {
            if (m.obj("soundEvents") != null) {
               String tv = TOGGLE_VARS.get(m.type);
               if (tv != null) {
                  add(map, tv, HeroSounds.Kind.TOGGLE, m);
               }

               String var5 = m.type;
               switch (var5) {
                  case "fiskheroes:controlled_flight":
                     add(map, "fiskheroes:flight_boost_timer", HeroSounds.Kind.FLOAT_TOGGLE, m);
                     add(map, "fiskheroes:barrel_roll_timer", HeroSounds.Kind.ROLL, m);
                     add(map, "fiskheroes:flight_diving", HeroSounds.Kind.DIVE, m);
                     break;
                  case "fiskheroes:shield":
                     add(map, "fiskheroes:shield_blocking", HeroSounds.Kind.TOGGLE, m);
                     break;
                  case "fiskheroes:charged_beam":
                     add(map, "fiskheroes:beam_charging", HeroSounds.Kind.CHARGE, m);
                     add(map, "fiskheroes:beam_shooting", HeroSounds.Kind.BEAM_FLOAT, m);
                     break;
                  case "fiskheroes:heat_vision":
                     add(map, "fiskheroes:heat_vision", HeroSounds.Kind.BEAM_BOOL, m);
                     break;
                  case "fiskheroes:energy_projection":
                     add(map, "fiskheroes:energy_projection", HeroSounds.Kind.BEAM_BOOL, m);
                     break;
                  case "fiskheroes:propelled_flight":
                     add(map, "fiskheroes:jetpacking_timer", HeroSounds.Kind.FLOAT_TOGGLE, m);
                     break;
                  case "fiskheroes:super_speed":
                     add(map, "#speed_sprint", HeroSounds.Kind.SPEED_SPRINT, m);
                     add(map, "#speed_move", HeroSounds.Kind.SPEED_MOVE, m);
                     break;
                  case "fiskheroes:size_manipulation":
                     add(map, "fiskheroes:size_state", HeroSounds.Kind.SIZE, m);
                     break;
                  case "fiskheroes:telekinesis":
                     add(map, "fiskheroes:grab_id", HeroSounds.Kind.GRAB, m);
                     break;
                  case "fiskheroes:shadowdome":
                     add(map, "fiskheroes:lightsout", HeroSounds.Kind.CAST, m);
                     break;
                  case "fiskheroes:sentry_mode":
                     add(map, "fiskheroes:suit_open_timer", HeroSounds.Kind.SUIT_OPEN, m);
                     break;
                  case "fiskheroes:transformation":
                     JsonObject t = m.obj("transformation");
                     if (t != null && t.has("toggleData")) {
                        add(map, t.get("toggleData").getAsString(), HeroSounds.Kind.TOGGLE, m);
                     }
                     break;
                  case "fiskheroes:cooldown":
                     JsonObject c = m.obj("cooldown");
                     if (c != null && c.has("cooldownData")) {
                        add(map, c.get("cooldownData").getAsString(), HeroSounds.Kind.COOLDOWN, m);
                     }
               }
            }
         }

         return new ArrayList<>(map.values());
      });
   }

   private static void add(Map<String, HeroSounds.Rule> map, String var, HeroSounds.Kind kind, ModifierEntry m) {
      String key = var + "#" + kind;
      map.computeIfAbsent(key, k -> new HeroSounds.Rule(var, kind, new ArrayList<>())).targets().add(m);
   }

   @SubscribeEvent
   public static void tick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !mc.isPaused()) {
         long now = mc.level.getGameTime();

         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof LivingEntity) {
               LivingEntity le = (LivingEntity)e;
               if (e.isAlive()) {
                  ActiveHero hero = ActiveHero.of(le);
                  HeroSounds.State st = STATES.get(e);
                  if (hero != null) {
                     boolean fresh = st == null;
                     if (fresh) {
                        st = new HeroSounds.State();
                        STATES.put(e, st);
                     }

                     boolean equipped = !fresh && st.hero == null;
                     if (st.hero != hero) {
                        if (st.hero != null) {
                           st.values.clear();
                        }

                        st.hero = hero;
                     }

                     try {
                        if (e != mc.player) {
                           Movement.tick(e);
                        }

                        if (equipped) {
                           fireHero(le, "EQUIP");
                        }

                        check(le, hero, st, fresh, now);
                     } catch (Throwable var12) {
                        if (AutoTest.ENABLED) {
                           FiskCompat.LOGGER.error("[autotest] sonidos", var12);
                        }
                     }
                  } else if (st != null) {
                     st.hero = null;

                     for (Entry<String, Object> en : st.values.entrySet()) {
                        en.setValue(e instanceof LivingEntity l ? value(l, en.getKey().substring(0, en.getKey().lastIndexOf(35))) : null);
                     }
                  } else if (e instanceof Player) {
                     STATES.put(e, new HeroSounds.State());
                  }
               }
            }
         }
      }
   }

   private static void check(LivingEntity e, ActiveHero hero, HeroSounds.State st, boolean fresh, long now) {
      for (HeroSounds.Rule r : rules(hero)) {
         Object cur = value(e, r.var());
         String key = r.var() + "#" + r.kind();
         Object prev = st.values.put(key, cur);
         if (!fresh && prev != null && !prev.equals(cur)) {
            boolean var10000;
            label46: {
               if (DataStore.get(e, "fiskheroes:suit_open") instanceof Boolean b && b) {
                  var10000 = true;
                  break label46;
               }

               var10000 = false;
            }

            suitOpen = var10000;

            for (String trigger : triggers(r.kind(), prev, cur)) {
               Long last = st.lastFired.get(key + trigger);
               if (last == null || now - last >= 3L) {
                  st.lastFired.put(key + trigger, now);
                  if (r.targets().isEmpty()) {
                     fireHero(e, trigger);
                  } else {
                     JSEntity js = JSEntity.of(e);

                     for (ModifierEntry m : r.targets()) {
                        if (hero.isModifierEnabled(js, m)) {
                           fireModifier(e, m, trigger);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static Object value(LivingEntity e, String var) {
      return switch (var) {
         case "#speed_sprint" -> SuperSpeed.speeding(e) && DataStore.get(e, "fiskheroes:speed_sprinting") instanceof Boolean b && b;
         case "#speed_move" -> SuperSpeed.speeding(e) && DataStore.get(e, "fiskheroes:moving") instanceof Boolean b && b;
         default -> DataStore.get(e, var);
      };
   }

   private static double num(Object o) {
      if (o instanceof Number n) {
         return n.doubleValue();
      } else if (o instanceof Boolean b) {
         return b ? 1.0 : 0.0;
      } else {
         return 0.0;
      }
   }

   private static boolean bool(Object o) {
      return num(o) != 0.0;
   }

   private static List<String> triggers(HeroSounds.Kind kind, Object prevO, Object curO) {
      double prev = num(prevO);
      double cur = num(curO);
      List<String> out = new ArrayList<>(2);
      switch (kind) {
         case SPEED_SPRINT:
            if (bool(curO)) {
               out.add("SPRINT");
            }
            break;
         case SPEED_MOVE:
            out.add(bool(curO) ? "MOVE" : "STOP");
            break;
         case SIZE:
            if (cur > 0.0) {
               out.add("GROW");
            } else if (cur < 0.0) {
               out.add("SHRINK");
            }
            break;
         case TOGGLE:
            out.add(bool(curO) ? "ENABLE" : "DISABLE");
            break;
         case FLOAT_TOGGLE:
            if (prev == 0.0 && cur > 0.0) {
               out.add("BOOST");
            } else if (prev == 1.0 && cur < 1.0) {
               out.add("BOOST_STOP");
            }
            break;
         case BEAM_BOOL:
            if (bool(curO)) {
               out.add("SHOOT");
               out.add("BEAM_AMBIENT");
            } else {
               out.add("SHOOT_STOP");
            }
            break;
         case BEAM_FLOAT:
            if (prev <= 0.0 && cur > 0.0) {
               out.add("SHOOT");
               out.add("BEAM_AMBIENT");
            }
            break;
         case CHARGE:
            out.add(bool(curO) ? "CHARGE" : "SHOOT_STOP");
            break;
         case COOLDOWN:
            if (prev <= 0.0 && cur > 0.0) {
               out.add("START");
            }

            if (prev < 1.0 && cur >= 1.0) {
               out.add("TIMEOUT");
            } else if (prev > 0.0 && cur <= 0.0) {
               out.add("RECOVER");
            }
            break;
         case SUIT_OPEN:
            if (prev == 0.0 && cur > 0.0 && cur <= 5.0) {
               out.add(suitOpen ? "OPEN" : "CLOSE");
            } else if (prev >= 5.0 && cur < 5.0) {
               out.add("CLOSE");
            }
            break;
         case ROLL:
            if (prev == 0.0 && cur != 0.0) {
               out.add("ROLL");
            }
            break;
         case DIVE:
            if (bool(curO)) {
               out.add("DIVE");
            }
            break;
         case HERO_MASK:
            out.add(bool(curO) ? "MASK_OPEN" : "MASK_CLOSE");
            break;
         case HERO_AIM:
            out.add(bool(curO) ? "AIM_START" : "AIM_STOP");
            break;
         case GRAB:
            if (prev < 0.0 && cur >= 0.0) {
               out.add("GRAB");
            } else if (prev >= 0.0 && cur < 0.0) {
               out.add("RELEASE");
            }
            break;
         case CAST:
            if (bool(curO)) {
               out.add("CAST");
            }
      }

      return out;
   }

   public static void clearCaches() {
      SoundEventDef.clearCache();
      synchronized (RULES) {
         RULES.clear();
      }
   }

   private static enum Kind {
      SPEED_SPRINT,
      SPEED_MOVE,
      SIZE,
      TOGGLE,
      FLOAT_TOGGLE,
      BEAM_BOOL,
      BEAM_FLOAT,
      CHARGE,
      COOLDOWN,
      SUIT_OPEN,
      ROLL,
      DIVE,
      HERO_MASK,
      HERO_AIM,
      GRAB,
      CAST;

      private Kind() {
      }
   }

   private static record Rule(String var, HeroSounds.Kind kind, List<ModifierEntry> targets) {
   }

   private static final class State {
      ActiveHero hero;
      final Map<String, Object> values = new HashMap<>();
      final Map<String, Long> lastFired = new HashMap<>();

      private State() {
      }
   }
}

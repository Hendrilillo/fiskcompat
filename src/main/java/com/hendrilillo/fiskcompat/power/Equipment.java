package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.anim.AnimState;
import com.hendrilillo.fiskcompat.anim.PlayerAnim;
import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.content.weapon.gadget.BladeEntity;
import com.hendrilillo.fiskcompat.content.weapon.gadget.ThrownGadgetEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.entity.WebShotEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.js.Unimplemented;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class Equipment {
   public static final String TYPE = "fiskheroes:equipment";
   public static final String BELT = "fiskheroes:utility_belt_type";
   public static final String PREV = "fiskheroes:prev_utility_belt_type";
   private static final Map<String, int[]> DEFAULTS = Map.of(
      "fiskheroes:batarang",
      new int[]{3, 40},
      "fiskheroes:freeze_grenade",
      new int[]{1, 400},
      "fiskheroes:smoke_pellet",
      new int[]{2, 400},
      "fiskheroes:throwing_star",
      new int[]{2, 60},
      "fiskheroes:grenade",
      new int[]{1, 400},
      "fiskheroes:sticky_web",
      new int[]{6, 100},
      "fiskheroes:impact_web",
      new int[]{6, 100},
      "fiskheroes:rapid_webs",
      new int[]{6, 100},
      "fiskheroes:ricochet_web",
      new int[]{6, 100}
   );
   private static final Map<ModifierEntry, List<Equipment.Gadget>> SETS = new WeakHashMap<>();
   private static final EntityMap<Entity, Map<String, Equipment.Charge>> CHARGES = new EntityMap<>();
   private static final EntityMap<Entity, boolean[]> KEY = new EntityMap<>();
   private static final EntityMap<Entity, int[]> RAPID = new EntityMap<>();
   private static final EntityMap<Entity, int[]> WEBSHOOT = new EntityMap<>();

   private Equipment() {
   }

   public static synchronized List<Equipment.Gadget> gadgets(ModifierEntry m) {
      return SETS.computeIfAbsent(m, k -> {
         List<Equipment.Gadget> out = new ArrayList<>();
         JsonObject eq = k.obj("equipment");
         if (eq == null) {
            return out;
         } else {
            for (String name : eq.keySet()) {
               JsonElement e = eq.get(name);
               JsonObject o = e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
               int[] def = DEFAULTS.getOrDefault(name, new int[]{1, 0});
               int uses = o.has("uses") ? o.get("uses").getAsInt() : def[0];
               int cd = o.has("cooldown") ? o.get("cooldown").getAsInt() : def[1];
               out.add(new Equipment.Gadget(name, Math.max(uses, 1), Math.max(cd, 0), o));
            }

            return out;
         }
      });
   }

   private static ModifierEntry modifier(LivingEntity e) {
      ActiveHero hero = ActiveHero.of(e);
      return hero == null ? null : hero.enabledModifier(JSEntity.of(e), "fiskheroes:equipment");
   }

   private static int belt(Entity e) {
      return DataStore.get(e, "fiskheroes:utility_belt_type") instanceof Number n ? n.intValue() : -1;
   }

   public static Equipment.Gadget active(LivingEntity e) {
      ModifierEntry m = modifier(e);
      if (m == null) {
         return null;
      } else {
         int i = belt(e);
         List<Equipment.Gadget> set = gadgets(m);
         return i >= 0 && !set.isEmpty() ? set.get(Math.min(i, set.size() - 1)) : null;
      }
   }

   public static Equipment.Charge charge(Entity e, Equipment.Gadget g) {
      return CHARGES.computeIfAbsent(e, k -> new HashMap<>()).computeIfAbsent(g.type(), k -> {
         Equipment.Charge c = new Equipment.Charge();
         c.uses = g.maxUses();
         return c;
      });
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      List<Equipment.Gadget> set = gadgets(m);
      if (c.local) {
         for (Equipment.Gadget g : set) {
            Equipment.Charge ch = charge(e, g);
            ch.prevCooldown = ch.cooldown;
            if (ch.cooldown > 0 && ch.uses < g.maxUses() && --ch.cooldown == 0 && ++ch.uses < g.maxUses()) {
               ch.cooldown = g.maxCooldown();
            }
         }

         boolean[] k = KEY.computeIfAbsent(e, x -> new boolean[2]);
         boolean held = enabled && c.keyPressed("UTILITY_BELT");
         if (k[0] && !held && !k[1]) {
            toggle(c, m, set);
         }

         if (!held) {
            k[1] = false;
         }

         k[0] = held;
      }

      if (!e.level().isClientSide) {
         int[] w = WEBSHOOT.computeIfAbsent(e, x -> new int[]{255, 255});
         if (w[0] < 255) {
            w[0]++;
         }

         if (w[1] < 255) {
            w[1]++;
         }

         DataManagerApi.incr(e, "fiskheroes:web_aim_right_timer", 3.0, 6.0, w[1] < 14, w[1] >= 14);
         DataManagerApi.incr(e, "fiskheroes:web_aim_left_timer", 3.0, 6.0, w[0] < 14, w[0] >= 14);
         int[] rapid = RAPID.get(e);
         if (rapid != null && rapid[0] > 0) {
            Equipment.Gadget gx = active(e);
            if (gx == null || !gx.type().equals("fiskheroes:rapid_webs")) {
               rapid[0] = 0;
            } else if (e.tickCount % 2 == 0) {
               rapid[0]--;
               shootWeb(e, gx, 0);
               gadgetSound(e, gx, "SHOOT");
            }
         }
      }
   }

   private static void toggle(ModifierContext c, ModifierEntry m, List<Equipment.Gadget> set) {
      int b = belt(c.entity);
      int prev = DataStore.get(c.entity, "fiskheroes:prev_utility_belt_type") instanceof Number n ? n.intValue() : -1;
      prev = Math.max(0, Math.min(prev, Math.max(set.size() - 1, 0)));
      if (b < 0) {
         c.set("fiskheroes:utility_belt_type", (byte)prev);
         c.setLocal("fiskheroes:utility_belt_type", (byte)prev);
      } else {
         c.set("fiskheroes:prev_utility_belt_type", (byte)b);
         c.setLocal("fiskheroes:prev_utility_belt_type", (byte)b);
         c.set("fiskheroes:utility_belt_type", (byte)-1);
         c.setLocal("fiskheroes:utility_belt_type", (byte)-1);
      }

      Net.clientSound(c.entity, "fiskheroes:equipment", "SWITCH");
   }

   public static boolean scroll(Player p, int dir) {
      ActiveHero hero = ActiveHero.of(p);
      ModifierEntry m = modifier(p);
      if (hero != null && m != null && hero.isKeyPressed(JSEntity.of(p), p, "UTILITY_BELT", HeroTicker.localKeys.getAsInt())) {
         List<Equipment.Gadget> set = gadgets(m);
         if (set.isEmpty()) {
            return true;
         } else {
            int b = belt(p) + dir;

            while (b < 0) {
               b += set.size();
            }

            while (b >= set.size()) {
               b -= set.size();
            }

            DataStore.set(p, "fiskheroes:utility_belt_type", (byte)b);
            Sync.setLocal(p, "fiskheroes:utility_belt_type", (byte)b);
            boolean[] k = KEY.computeIfAbsent(p, x -> new boolean[2]);
            k[1] = true;
            Net.clientSound(p, "fiskheroes:equipment", "SWITCH");
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean tryUseClient(Player p) {
      if (!p.getMainHandItem().isEmpty()) {
         return false;
      } else {
         Equipment.Gadget g = active(p);
         if (g == null) {
            return false;
         } else {
            Equipment.Charge ch = charge(p, g);
            if (ch.uses <= 0) {
               return false;
            } else {
               ch.uses--;
               if (ch.cooldown == 0) {
                  ch.cooldown = g.maxCooldown();
               }

               return true;
            }
         }
      }
   }

   public static void use(ServerPlayer p) {
      if (AutoTest.ENABLED) {
         FiskCompat.LOGGER.info("[autotest] usar aparato: mano={} activo={} belt={}", new Object[]{p.getMainHandItem(), active(p), belt(p)});
      }

      if (p.getMainHandItem().isEmpty()) {
         Equipment.Gadget g = active(p);
         if (g != null) {
            if (!g.isWeb()) {
               String var6 = g.type();

               Entity thrown = (Entity)(switch (var6) {
                  case "fiskheroes:batarang" -> BladeEntity.shoot(p, false, profile(g));
                  case "fiskheroes:throwing_star" -> BladeEntity.shoot(p, true, profile(g));
                  case "fiskheroes:smoke_pellet" -> ThrownGadgetEntity.shoot(p, ThrownGadgetEntity.Kind.SMOKE_PELLET, g.json());
                  case "fiskheroes:freeze_grenade" -> ThrownGadgetEntity.shoot(p, ThrownGadgetEntity.Kind.FREEZE_GRENADE, g.json());
                  case "fiskheroes:grenade" -> ThrownGadgetEntity.shoot(p, ThrownGadgetEntity.Kind.GRENADE, g.json());
                  default -> null;
               });
               if (thrown == null) {
                  Unimplemented.report("equipment " + g.type());
               } else {
                  p.swing(InteractionHand.MAIN_HAND, true);
                  p.level().addFreshEntity(thrown);
                  gadgetSound(p, g, "USE");
                  Net.soundTrigger(p, "fiskheroes:equipment", "USE");
               }
            } else {
               int[] w = WEBSHOOT.computeIfAbsent(p, x -> new int[]{255, 255});
               if (g.type().equals("fiskheroes:rapid_webs")) {
                  RAPID.put(p, new int[]{g.json().has("quantity") ? g.json().get("quantity").getAsInt() : 5});
                  w[1] = 0;
                  AnimState.add(p, PlayerAnim.WEB_SHOOT_RIGHT, 4);
               } else {
                  int side = w[1] < 8 && w[1] < w[0] ? 1 : 0;
                  if (side == 1) {
                     w[0] = 0;
                  } else {
                     w[1] = 0;
                  }

                  AnimState.add(p, side == 1 ? PlayerAnim.WEB_SHOOT_LEFT : PlayerAnim.WEB_SHOOT_RIGHT, 4);
                  shootWeb(p, g, side);
               }

               gadgetSound(p, g, "USE");
               Net.soundTrigger(p, "fiskheroes:equipment", "USE");
            }
         }
      }
   }

   private static JsonObject profile(Equipment.Gadget g) {
      return g.json().has("damageProfile") && g.json().get("damageProfile").isJsonObject() ? g.json().getAsJsonObject("damageProfile") : null;
   }

   private static void shootWeb(LivingEntity e, Equipment.Gadget g, int side) {
      WebShotEntity.Kind kind = switch (g.type()) {
         case "fiskheroes:sticky_web" -> WebShotEntity.Kind.STICKY;
         case "fiskheroes:rapid_webs" -> WebShotEntity.Kind.RAPID;
         case "fiskheroes:ricochet_web" -> WebShotEntity.Kind.RICOCHET;
         default -> WebShotEntity.Kind.IMPACT;
      };
      int life = kind == WebShotEntity.Kind.STICKY ? (g.json().has("dissolveTime") ? g.json().get("dissolveTime").getAsInt() : 120) : 120;
      JsonObject profile = g.json().has("damageProfile") && g.json().get("damageProfile").isJsonObject() ? g.json().getAsJsonObject("damageProfile") : null;
      e.level().addFreshEntity(WebShotEntity.shoot(e, kind, profile, side, life));
   }

   private static void gadgetSound(LivingEntity e, Equipment.Gadget g, String trigger) {
      Net.soundTrigger(e, "fiskheroes:equipment#" + g.type(), trigger);
   }

   public static Equipment.Wheel wheel(LivingEntity e, float pt) {
      ModifierEntry m = modifier(e);
      if (m == null) {
         return null;
      } else {
         List<Equipment.Gadget> set = gadgets(m);
         if (set.isEmpty()) {
            return null;
         } else {
            List<Equipment.HudInfo> out = new ArrayList<>();

            for (Equipment.Gadget g : set) {
               Equipment.Charge ch = charge(e, g);
               float cd = g.maxCooldown() > 0 ? ((float)ch.prevCooldown + (float)(ch.cooldown - ch.prevCooldown) * pt) / (float)g.maxCooldown() : 0.0F;
               out.add(new Equipment.HudInfo(g.type(), ch.uses, g.maxUses(), cd));
            }

            int b = belt(e);
            return new Equipment.Wheel(out, b < 0 ? -1 : Math.min(b, set.size() - 1));
         }
      }
   }

   public static boolean beltKeyHeld(Player p) {
      ActiveHero hero = ActiveHero.of(p);
      return hero != null && modifier(p) != null && hero.isKeyPressed(JSEntity.of(p), p, "UTILITY_BELT", HeroTicker.localKeys.getAsInt());
   }

   public static Equipment.HudInfo hud(LivingEntity e, float pt) {
      Equipment.Gadget g = active(e);
      if (g == null) {
         return null;
      } else {
         Equipment.Charge ch = charge(e, g);
         float cd = g.maxCooldown() > 0 ? ((float)ch.prevCooldown + (float)(ch.cooldown - ch.prevCooldown) * pt) / (float)g.maxCooldown() : 0.0F;
         return new Equipment.HudInfo(g.type(), ch.uses, g.maxUses(), cd);
      }
   }

   public static final class Charge {
      public int uses;
      public int cooldown;
      public int prevCooldown;

      public Charge() {
      }
   }

   public static record Gadget(String type, int maxUses, int maxCooldown, JsonObject json) {
      public boolean isWeb() {
         return this.type.equals("fiskheroes:sticky_web")
            || this.type.equals("fiskheroes:impact_web")
            || this.type.equals("fiskheroes:rapid_webs")
            || this.type.equals("fiskheroes:ricochet_web");
      }

      public JsonObject sounds() {
         return this.json.has("soundEvents") && this.json.get("soundEvents").isJsonObject() ? this.json.getAsJsonObject("soundEvents") : null;
      }
   }

   public static record HudInfo(String type, int uses, int maxUses, float cooldown) {
   }

   public static record Wheel(List<Equipment.HudInfo> gadgets, int selected) {
   }
}

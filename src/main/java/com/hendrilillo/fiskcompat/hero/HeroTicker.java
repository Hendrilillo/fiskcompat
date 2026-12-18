package com.hendrilillo.fiskcompat.hero;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.content.weapon.gun.GunTicker;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.mixin.ServerGamePacketListenerAccessor;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.PowerHooks;
import com.hendrilillo.fiskcompat.power.ServerMotion;
import com.hendrilillo.fiskcompat.power.Shadows;
import com.hendrilillo.fiskcompat.power.ShapeShift;
import com.hendrilillo.fiskcompat.power.Size;
import com.hendrilillo.fiskcompat.power.Stealth;
import com.hendrilillo.fiskcompat.power.SuperSpeed;
import com.hendrilillo.fiskcompat.power.Tentacles;
import com.hendrilillo.fiskcompat.power.WallCrawling;
import com.hendrilillo.fiskcompat.power.WebSwinging;
import com.hendrilillo.fiskcompat.power.modifier.ControlledFlight;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.power.modifier.Modifiers;
import com.hendrilillo.fiskcompat.power.modifier.SentryMode;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.StartTracking;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class HeroTicker {
   private static final EntityMap<LivingEntity, ActiveHero> LAST = new EntityMap<>();
   public static Predicate<Player> isLocalPlayer = p -> false;
   public static IntSupplier localKeys = () -> 0;
   private static final String[][] RESET_BY_MODIFIER = new String[][]{
      {"fiskheroes:heat_vision", "fiskheroes:heat_vision"},
      {"fiskheroes:energy_projection", "fiskheroes:energy_projection"},
      {"fiskheroes:beam_charging", "fiskheroes:charged_beam"},
      {"fiskheroes:sonic_waves", "fiskheroes:sonic_waves"},
      {"fiskheroes:gravity_manip", "fiskheroes:gravity_manipulation"},
      {"fiskheroes:telekinesis", "fiskheroes:telekinesis"},
      {"fiskheroes:cryo_charging", "fiskheroes:cryo_charge"},
      {"fiskheroes:energy_charging", "fiskheroes:energy_manipulation"},
      {"fiskheroes:slow_motion", "fiskheroes:slow_motion"},
      {"fiskheroes:intangible", "fiskheroes:intangibility"},
      {"fiskheroes:invisible", "fiskheroes:invisibility"},
      {"fiskheroes:shadowform", "fiskheroes:shadowform"}
   };
   private static final Map<String, Integer> MASK_TICKS = new ConcurrentHashMap<>();
   private static final Map<String, String[]> KEY_TOGGLES = Map.ofEntries(
      Map.entry("fiskheroes:shield", new String[]{"SHIELD", "fiskheroes:shield"}),
      Map.entry("fiskheroes:blade", new String[]{"BLADE", "fiskheroes:blade"}),
      Map.entry("fiskheroes:invisibility", new String[]{"INVISIBILITY", "fiskheroes:invisible"}),
      Map.entry("fiskheroes:charged_punch", new String[]{"CHARGED_PUNCH", "fiskheroes:punchmode"}),
      Map.entry("fiskheroes:slow_motion", new String[]{"SLOW_MOTION", "fiskheroes:slow_motion"}),
      Map.entry("fiskheroes:web_swinging", new String[]{"WEB_SWINGING", "fiskheroes:web_swinging"}),
      Map.entry("fiskheroes:energy_projection", new String[]{"ENERGY_PROJECTION", "fiskheroes:energy_projection"}),
      Map.entry("fiskheroes:heat_vision", new String[]{"HEAT_VISION", "fiskheroes:heat_vision"}),
      Map.entry("fiskheroes:hover", new String[]{"HOVER", "fiskheroes:hovering"}),
      Map.entry("fiskheroes:intangibility", new String[]{"INTANGIBILITY", "fiskheroes:intangible"}),
      Map.entry("fiskheroes:gravity_manipulation", new String[]{"GRAVITY_MANIPULATION", "fiskheroes:gravity_manip"}),
      Map.entry("fiskheroes:shadowform", new String[]{"SHADOWFORM", "fiskheroes:shadowform"}),
      Map.entry("fiskheroes:sonic_waves", new String[]{"SONIC_WAVES", "fiskheroes:sonic_waves"}),
      Map.entry("fiskheroes:cryo_charge", new String[]{"CHARGE_ICE", "fiskheroes:cryo_charging"}),
      Map.entry("fiskheroes:energy_manipulation", new String[]{"CHARGE_ENERGY", "fiskheroes:energy_charging"})
   );

   private HeroTicker() {
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      Player p = event.getEntity();
      boolean client = p.level().isClientSide;
      boolean local = client && isLocalPlayer.test(p);
      if (!client) {
         ServerMotion.tick(p);
         WallCrawling.tick(p);
      }

      if (!client || local) {
         WebSwinging.playerTick(p);
         tick(p, client, local);
         if (!client) {
            Net.broadcastChanges(p);
         }
      }
   }

   public static void tickEntity(LivingEntity e) {
      if (!e.level().isClientSide) {
         tick(e, false, false);
         Net.broadcastChanges(e);
      }
   }

   private static void tick(LivingEntity p, boolean client, boolean local) {
      ActiveHero hero = ActiveHero.of(p);
      ActiveHero prev = LAST.get(p);
      if (hero != null) {
         LAST.put(p, hero);
         Movement.tick(p);
         JSEntity js = JSEntity.of(p);
         int keys = local ? localKeys.getAsInt() : KeyState.get(p);
         ModifierContext ctx = new ModifierContext(p, js, hero, local, keys);
         ControlledFlight.beginTick(p);
         hero.tick(js, DataManagerApi.INSTANCE);
         tickAiming(ctx);
         Set<String> enabledTypes = new HashSet<>();

         for (ModifierEntry m : hero.modifiers) {
            boolean enabled = hero.isModifierEnabled(js, m);
            if (enabled) {
               enabledTypes.add(m.type);
            }

            Modifiers.tick(ctx, m, enabled);
         }

         resetWithoutModifier(p, local, client, enabledTypes);
         ControlledFlight.endTick(ctx);
         Size.heroTick(ctx);
         tickMask(ctx);
         if (!client) {
            HeroAttributes.apply(p, hero, js);
            if (p instanceof ServerPlayer sp && DataStore.get(p, "fiskheroes:flying") instanceof Boolean b && b && sp.connection != null) {
               ((ServerGamePacketListenerAccessor)sp.connection).fiskcompat$setAboveGroundTickCount(0);
            }
         }
      } else {
         if (prev != null) {
            LAST.remove(p);
            DataStore.resetWithoutSuit(p);
            DataStore.set(p, "fiskheroes:flying", false);
            if (local) {
               Sync.setLocal(p, "fiskheroes:flying", false);
            }

            for (String v : new String[]{
               "fiskheroes:suit_open", "fiskheroes:mask_open", "fiskheroes:gliding", "fiskheroes:slow_motion", "fiskheroes:web_swinging"
            }) {
               DataStore.set(p, v, false);
               if (local) {
                  Sync.setLocal(p, v, false);
               }
            }

            DataStore.setNoInterp(p, "fiskheroes:suit_open_timer", (byte)0);

            for (String vx : new String[]{
               "fiskheroes:web_swinging_timer", "fiskheroes:web_rappel_timer", "fiskheroes:gliding_timer", "fiskheroes:wing_animation_timer"
            }) {
               DataStore.setNoInterp(p, vx, 0.0F);
            }

            DataStore.set(p, "fiskcompat:crawl_side", 1);
            if (local) {
               Sync.setLocal(p, "fiskcompat:crawl_side", 1);
            }

            Tentacles.remove(p);
            p.setNoGravity(false);
            SuperSpeed.applyAttributes(p, false);
            Size.remove(p);

            for (String vx : new String[]{
               "fiskheroes:speeding", "fiskheroes:intangible", "fiskheroes:invisible", "fiskheroes:hovering", "fiskheroes:jetpacking", "fiskheroes:shadowform"
            }) {
               DataStore.set(p, vx, false);
               if (local) {
                  Sync.setLocal(p, vx, false);
               }
            }

            if (!client) {
               DataStore.set(p, "fiskheroes:scale", 1.0F);
               DataStore.set(p, "fiskheroes:size_state", (byte)0);
               Stealth.reset(p);
               Shadows.reset(p);
               HeroAttributes.remove(p);
            }
         }
      }
   }

   private static void resetWithoutModifier(LivingEntity p, boolean local, boolean client, Set<String> enabledTypes) {
      for (String[] r : RESET_BY_MODIFIER) {
         if (!enabledTypes.contains(r[1])) {
            Object var9 = DataStore.get(p, r[0]);
            if (var9 instanceof Boolean) {
               Boolean b = (Boolean)var9;
               if (b) {
                  if (local) {
                     Sync.setLocal(p, r[0], false);
                  } else if (!client) {
                     DataStore.set(p, r[0], false);
                  }
               }
            }
         }
      }
   }

   private static void tickAiming(ModifierContext c) {
      if (c.local) {
         boolean aim = c.hero.funcBoolean(c.js, "canAim", false) && c.keyPressed("AIM");
         Sync.setLocal(c.entity, "fiskheroes:aiming", aim);
      }

      boolean aiming = c.bool("fiskheroes:aiming");
      DataManagerApi.incr(c.entity, "fiskheroes:aiming_timer", 4.0, 4.0, aiming, !aiming);
      boolean aimed = c.num("fiskheroes:aiming_timer") >= 1.0;
      DataManagerApi.incr(c.entity, "fiskheroes:aimed_timer", 10.0, 10.0, aimed, !aimed);
   }

   private static void tickMask(ModifierContext c) {
      boolean open = c.bool("fiskheroes:mask_open");
      int ticks = maskToggleTicks(c.hero.suitId);
      DataManagerApi.incr(c.entity, "fiskheroes:mask_open_timer2", (double)ticks, (double)ticks, open, !open);
      double t = c.num("fiskheroes:mask_open_timer");
      if (open && t < (double)ticks) {
         c.set("fiskheroes:mask_open_timer", t + 1.0);
      } else if (!open && t > 0.0) {
         c.set("fiskheroes:mask_open_timer", t - 1.0);
      }
   }

   public static int maskToggleTicks(String suitId) {
      return MASK_TICKS.computeIfAbsent(suitId, id -> {
         String base = id.contains("/") ? id.substring(0, id.indexOf(47)) : id;
         String alt = id.contains("/") ? id.substring(id.indexOf(47) + 1) : null;

         for (HeroPack pack : HeroPackManager.packs()) {
            if (pack.info().has("alts")) {
               JsonObject alts = pack.info().getAsJsonObject("alts");
               if (alts.has(base)) {
                  JsonObject h = alts.getAsJsonObject(base);

                  for (String k : alt != null ? new String[]{alt, "$DEFAULT"} : new String[]{"$DEFAULT"}) {
                     JsonElement e = h.get(k);
                     if (e != null && e.isJsonObject() && e.getAsJsonObject().has("maskToggleTicks")) {
                        return e.getAsJsonObject().get("maskToggleTicks").getAsInt();
                     }
                  }
               }
            }
         }

         return 10;
      });
   }

   public static void onLocalKeysPressed(Player p, int pressed) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero != null) {
         JSEntity js = JSEntity.of(p);
         if ((pressed & 256) != 0 && hero.hasProperty(js, "MASK_TOGGLE")) {
            boolean var10002;
            label111: {
               if (DataStore.get(p, "fiskheroes:mask_open") instanceof Boolean b && b) {
                  var10002 = true;
                  break label111;
               }

               var10002 = false;
            }

            Sync.setLocal(p, "fiskheroes:mask_open", !var10002);
         }

         boolean sentryDone = false;

         for (int slot = -1; slot <= 5; slot++) {
            int bit = KeyState.slotBit(slot);
            if (bit != 0 && (pressed & bit) != 0) {
               for (String key : hero.keysInSlot(js, slot)) {
                  PowerHooks.localKey.accept(p, key);

                  for (ModifierEntry m : hero.modifiers) {
                     if (hero.isModifierEnabled(js, m)) {
                        if (m.type.equals("fiskheroes:sentry_mode") && key.equals("SENTRY_MODE")) {
                           if (!sentryDone) {
                              SentryMode.keyPressed(p);
                           }

                           sentryDone = true;
                        } else if (m.type.equals("fiskheroes:charged_beam") && key.equals("CHARGED_BEAM")) {
                           boolean var10000;
                           label87: {
                              if (DataStore.get(p, "fiskheroes:beam_charging") instanceof Boolean b && b) {
                                 var10000 = true;
                                 break label87;
                              }

                              var10000 = false;
                           }

                           boolean charging = var10000;
                           double charge = DataStore.get(p, "fiskheroes:beam_charge") instanceof Number n ? n.doubleValue() : 0.0;
                           if (!charging && charge <= 0.0) {
                              Sync.setLocal(p, "fiskheroes:beam_charging", true);
                           } else if (charging && m.isToggle()) {
                              Sync.setLocal(p, "fiskheroes:beam_charging", false);
                           }
                        } else {
                           String var = toggledBy(m, key);
                           if (var != null) {
                              boolean var23;
                              label93: {
                                 if (DataStore.get(p, var) instanceof Boolean b && b) {
                                    var23 = false;
                                    break label93;
                                 }

                                 var23 = true;
                              }

                              Sync.setLocal(p, var, var23);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static String toggledBy(ModifierEntry m, String key) {
      if (!m.isToggle()) {
         return null;
      } else if (m.type.equals("fiskheroes:transformation")) {
         return key.equals(m.key()) ? m.toggleVar() : null;
      } else {
         String[] t = KEY_TOGGLES.get(m.type);
         return t != null && t[0].equals(key) ? t[1] : null;
      }
   }

   /** Teclas pulsadas por un NPC (o cualquier ser que no es jugador): solo las funciones de tecla del traje. */
   public static void onKeysPressed(LivingEntity e, int pressed) {
      if (e instanceof ServerPlayer sp) {
         onKeysPressed(sp, pressed);
         return;
      }

      ActiveHero hero = ActiveHero.of(e);
      if (hero != null) {
         JSEntity js = JSEntity.of(e);

         for (int slot = 1; slot <= 5; slot++) {
            if ((pressed & KeyState.abilityBit(slot)) != 0) {
               for (String key : hero.keysInSlot(js, slot)) {
                  HeroDefinition.KeyBind kb = hero.def.keyBinds().get(key);
                  if (kb != null && kb.func() != null) {
                     try {
                        kb.func().apply(js, DataManagerApi.INSTANCE);
                     } catch (Throwable var9) {
                        FiskCompat.LOGGER.debug("Error en la tecla {} de {} (NPC): {}", key, hero.def.id(), var9.getMessage());
                     }
                  }
               }
            }
         }
      }
   }

   public static void onKeysPressed(ServerPlayer p, int pressed) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero != null) {
         JSEntity js = JSEntity.of(p);

         for (int slot = -1; slot <= 5; slot++) {
            if (KeyState.slotBit(slot) != 0 && (pressed & KeyState.slotBit(slot)) != 0) {
               for (String key : hero.keysInSlot(js, slot)) {
                  if (key.equals("WEB_ZIP")) {
                     WebSwinging.zip(p);
                  }

                  if (key.equals("SHAPE_SHIFT_RESET")) {
                     ShapeShift.reset(p);
                  }

                  if (key.equals("TELEPORT")) {
                     ModifierEntry tp = hero.enabledModifier(js, "fiskheroes:teleportation");
                     if (tp != null) {
                        Stealth.teleportKey(p, tp);
                     }
                  }

                  if (key.equals("GUN_RELOAD")) {
                     GunTicker.reloadKey(p);
                  }

                  if (key.equals("TENTACLES")) {
                     Tentacles.keyPressed(p);
                  }

                  if (key.equals("TENTACLE_JAB")) {
                     Tentacles.jab(p, 0);
                  }

                  if (key.equals("TENTACLE_STRIKE")) {
                     Tentacles.jab(p, 8);
                  }

                  if (key.equals("TENTACLE_GRAB")) {
                     Tentacles.grab(p);
                  }

                  HeroDefinition.KeyBind kb = hero.def.keyBinds().get(key);
                  if (kb != null && kb.func() != null) {
                     try {
                        kb.func().apply(js, DataManagerApi.INSTANCE);
                     } catch (Throwable var9) {
                        FiskCompat.LOGGER.error("Error en la tecla {} de {}: {}", new Object[]{key, hero.def.id(), var9.getMessage()});
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void startTracking(StartTracking event) {
      if (event.getEntity() instanceof ServerPlayer sp) {
         Net.sendAll(event.getTarget(), sp);
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer sp) {
         Net.sendAll(sp, sp);
      }
   }
}

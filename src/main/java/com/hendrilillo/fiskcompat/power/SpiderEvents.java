package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.hendrilillo.fiskcompat.anim.AnimState;
import com.hendrilillo.fiskcompat.anim.PlayerAnim;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.WebShotEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickRateManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class SpiderEvents {
   private static final Map<String, String> POTION_ALIAS = Map.ofEntries(
      Map.entry("confusion", "nausea"),
      Map.entry("moveSpeed", "speed"),
      Map.entry("moveSlowdown", "slowness"),
      Map.entry("digSpeed", "haste"),
      Map.entry("digSlowDown", "mining_fatigue"),
      Map.entry("damageBoost", "strength"),
      Map.entry("heal", "instant_health"),
      Map.entry("harm", "instant_damage"),
      Map.entry("jump", "jump_boost"),
      Map.entry("resistance", "resistance"),
      Map.entry("fireResistance", "fire_resistance"),
      Map.entry("waterBreathing", "water_breathing"),
      Map.entry("nightVision", "night_vision"),
      Map.entry("healthBoost", "health_boost")
   );
   private static final String[] LEGACY_IDS = new String[]{
      null,
      "speed",
      "slowness",
      "haste",
      "mining_fatigue",
      "strength",
      "instant_health",
      "instant_damage",
      "jump_boost",
      "nausea",
      "regeneration",
      "resistance",
      "fire_resistance",
      "water_breathing",
      "invisibility",
      "blindness",
      "night_vision",
      "hunger",
      "weakness",
      "poison",
      "wither",
      "health_boost",
      "absorption",
      "saturation"
   };
   private static boolean slowed;

   private SpiderEvents() {
   }

   private static List<ModifierEntry> enabled(LivingEntity e, String type) {
      ActiveHero hero = ActiveHero.of(e);
      List<ModifierEntry> out = new ArrayList<>();
      if (hero == null) {
         return out;
      } else {
         JSEntity js = JSEntity.of(e);

         for (ModifierEntry m : hero.modifiers) {
            if (m.type.equals(type) && hero.isModifierEnabled(js, m)) {
               out.add(m);
            }
         }

         return out;
      }
   }

   public static int healRate(Player p, int rate) {
      if (p == null) {
         return rate;
      } else {
         double best = -1.0;
         boolean any = false;

         for (ModifierEntry m : enabled(p, "fiskheroes:regeneration")) {
            any = true;
            best = Math.max(best, m.num("factor", 1.0));
         }

         if (!any) {
            return rate;
         } else {
            return best <= 0.0 ? Integer.MAX_VALUE : Math.max(1, Mth.ceil((double)rate / best));
         }
      }
   }

   private static Holder<MobEffect> effect(JsonElement e) {
      String name = null;
      if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
         int id = e.getAsInt();
         if (id > 0 && id < LEGACY_IDS.length) {
            name = LEGACY_IDS[id];
         }
      } else if (e.isJsonPrimitive()) {
         name = e.getAsString();
         String path = name.contains(":") ? name.substring(name.indexOf(58) + 1) : name;
         name = POTION_ALIAS.getOrDefault(path, path);
      }

      if (name == null) {
         return null;
      } else {
         ResourceLocation rl = ResourceLocation.tryParse(name.contains(":") ? name : "minecraft:" + name);
         return rl == null ? null : BuiltInRegistries.MOB_EFFECT.getHolder(rl).map(h -> (Holder<MobEffect>)h).orElse(null);
      }
   }

   private static boolean immune(LivingEntity e, Holder<MobEffect> effect) {
      for (ModifierEntry m : enabled(e, "fiskheroes:potion_immunity")) {
         JsonElement list = m.json.get("potionEffects");
         if (list != null && list.isJsonArray()) {
            for (JsonElement el : list.getAsJsonArray()) {
               Holder<MobEffect> h = effect(el);
               if (h != null && h.equals(effect)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static void potionImmunity(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (enabled && !c.entity.level().isClientSide) {
         JsonElement list = m.json.get("potionEffects");
         if (list != null && list.isJsonArray()) {
            for (JsonElement el : (JsonArray)list) {
               Holder<MobEffect> h = effect(el);
               if (h != null && c.entity.hasEffect(h)) {
                  c.entity.removeEffect(h);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void effectApplicable(Applicable event) {
      if (event.getEntity() instanceof Player && immune(event.getEntity(), event.getEffectInstance().getEffect())) {
         event.setResult(Result.DO_NOT_APPLY);
      }
   }

   @SubscribeEvent
   public static void arrowImpact(ProjectileImpactEvent event) {
      if (!(event.getProjectile() instanceof AbstractArrow arrow) || arrow.level().isClientSide) {
         return;
      }

      if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity e)) {
         return;
      }

      if (e.getMainHandItem().isEmpty() && !enabled(e, "fiskheroes:arrow_catching").isEmpty()) {
         if (isLookingAt(e, arrow)) {
            ItemStack stack = arrow instanceof SpectralArrow
               ? new ItemStack(Items.SPECTRAL_ARROW)
               : (arrow instanceof Arrow a ? arrow.getPickupItemStackOrigin().copyWithCount(1) : new ItemStack(Items.ARROW));
            if (stack.isEmpty()) {
               stack = new ItemStack(Items.ARROW);
            }

            e.setItemInHand(InteractionHand.MAIN_HAND, stack);
            arrow.discard();
            Net.soundTrigger(e, "fiskheroes:arrow_catching", "CATCH");
            event.setCanceled(true);
         }
      }
   }

   private static boolean isLookingAt(LivingEntity observer, Entity target) {
      Vec3 look = observer.getViewVector(1.0F).normalize();
      Vec3 diff = new Vec3(
         target.getX() - observer.getX(), target.getY() + (double)(target.getBbHeight() / 2.0F) - observer.getEyeY(), target.getZ() - observer.getZ()
      );
      double d0 = diff.length();
      if (d0 < 1.0E-4) {
         return true;
      } else {
         double d1 = look.dot(diff.normalize());
         return d1 > 1.0 - 0.5 / d0 && observer.hasLineOfSight(target);
      }
   }

   @SubscribeEvent
   public static void jump(LivingJumpEvent event) {
      LivingEntity e = event.getEntity();
      ActiveHero hero = ActiveHero.of(e);
      if (hero != null) {
         if (e.isSprinting()) {
            Iterator since = enabled(e, "fiskheroes:leaping").iterator();
            if (since.hasNext()) {
               ModifierEntry m = (ModifierEntry)since.next();
               float forward = 1.0F;
               float up = 0.0F;
               JsonElement amt = m.json.get("leapAmount");
               if (amt != null && amt.isJsonArray() && amt.getAsJsonArray().size() >= 2) {
                  forward = amt.getAsJsonArray().get(0).getAsFloat();
                  up = amt.getAsJsonArray().get(1).getAsFloat();
               } else if (amt != null && amt.isJsonPrimitive()) {
                  forward = amt.getAsFloat();
               }

               e.moveRelative(forward, new Vec3((double)e.xxa, 0.0, (double)e.zza));
               e.setDeltaMovement(e.getDeltaMovement().add(0.0, (double)up, 0.0));
               Net.clientSound(e, "fiskheroes:leaping", "LEAP");
            }
         }

         int since = DataStore.get(e, "fiskheroes:ticks_since_swinging") instanceof Number n ? n.intValue() : 32767;
         if (since < 5 && hero.hasModifier("fiskheroes:web_swinging")) {
            if (!WebSwinging.isSwinging(e)) {
               AnimState.add(e, PlayerAnim.SWING_LEAP, 17, PlayerAnim.SWING_DIVE, 5, true);
            }

            DataStore.set(e, "fiskheroes:ticks_since_swinging", (short)5);
         }
      }
   }

   @SubscribeEvent
   public static void size(net.neoforged.neoforge.event.entity.EntityEvent.Size event) {
      EntityDimensions d = WallCrawling.size(event.getEntity(), event.getNewSize());
      if (d != null) {
         event.setNewSize(d);
      }
   }

   public static void slowMotion(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (!enabled) {
         if (c.bool("fiskheroes:slow_motion")) {
            c.set("fiskheroes:slow_motion", false);
            c.setLocal("fiskheroes:slow_motion", false);
         }
      } else {
         if (c.local && !m.isToggle()) {
            c.setLocal("fiskheroes:slow_motion", c.keyPressed("SLOW_MOTION"));
         }
      }
   }

   @SubscribeEvent
   public static void serverTick(Post event) {
      MinecraftServer server = event.getServer();

      for (ServerLevel level : server.getAllLevels()) {
         WebShotEntity.applySlowness(level);
      }

      boolean all = !server.getPlayerList().getPlayers().isEmpty();

      for (Player p : server.getPlayerList().getPlayers()) {
         if (!p.isAlive() || !(DataStore.get(p, "fiskheroes:slow_motion") instanceof Boolean b) || !b) {
            all = false;
            break;
         }
      }

      ServerTickRateManager manager = server.tickRateManager();
      if (all && !slowed) {
         slowed = true;
         manager.setTickRate(4.0F);
      } else if (!all && slowed) {
         slowed = false;
         manager.setTickRate(20.0F);
      }
   }
}

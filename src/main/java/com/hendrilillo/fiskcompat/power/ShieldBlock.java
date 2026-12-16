package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class ShieldBlock {
   private static final String DAMAGE = "fiskheroes:shield_damage";
   private static final String COOLDOWN = "fiskheroes:shield_cooldown";
   private static final String SINCE = "fiskheroes:ticks_since_shield_damaged";
   private static final String TYPE = "fiskheroes:shield";

   private ShieldBlock() {
   }

   private static double prop(ModifierEntry m, String obj, String key, double def) {
      JsonObject o = m.obj(obj);
      return o != null && o.has(key) ? o.get(key).getAsDouble() : def;
   }

   private static int num(Entity e, String var) {
      return DataStore.get(e, var) instanceof Number n ? n.intValue() : 0;
   }

   public static void tick(LivingEntity e, ModifierEntry m) {
      int cooldown = num(e, "fiskheroes:shield_cooldown");
      if (cooldown > 0) {
         DataStore.set(e, "fiskheroes:shield_cooldown", (short)(cooldown - 1));
      } else {
         int since = num(e, "fiskheroes:ticks_since_shield_damaged");
         if (since < 10000) {
            DataStore.set(e, "fiskheroes:ticks_since_shield_damaged", since + 1);
         }

         float dmg = DataStore.get(e, "fiskheroes:shield_damage") instanceof Number n ? n.floatValue() : 0.0F;
         if (dmg > 0.0F && (double)since > prop(m, "shield", "recoveryDelay", 20.0)) {
            DataStore.set(e, "fiskheroes:shield_damage", (float)Math.max((double)dmg - prop(m, "shield", "regeneration", 10.0) / 20.0, 0.0));
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onDamage(LivingIncomingDamageEvent event) {
      LivingEntity e = event.getEntity();
      if (!e.level().isClientSide && DataStore.get(e, "fiskheroes:shield_blocking") instanceof Boolean b && b) {
         ActiveHero hero = ActiveHero.of(e);
         if (hero != null && num(e, "fiskheroes:shield_cooldown") <= 0) {
            ModifierEntry m = hero.enabledModifier(JSEntity.of(e), "fiskheroes:shield");
            if (m != null) {
               DamageSource source = event.getSource();
               Entity src = source.getDirectEntity();
               if (src != null && !source.is(DamageTypeTags.BYPASSES_SHIELD) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                  if (covers(e, src, m)) {
                     if (e.invulnerableTime == 0) {
                        float amount = event.getAmount();
                        float total = (DataStore.get(e, "fiskheroes:shield_damage") instanceof Number n ? n.floatValue() : 0.0F) + amount;
                        DataStore.set(e, "fiskheroes:ticks_since_shield_damaged", 0);
                        DataStore.set(e, "fiskheroes:shield_damage", total);
                        boolean destroyed = (double)total >= prop(m, "shield", "health", 100.0);
                        if (destroyed) {
                           DataStore.set(e, "fiskheroes:shield_cooldown", (short)((int)prop(m, "shield", "cooldown", 100.0)));
                        }

                        Entity attacker = source.getEntity();
                        if (attacker instanceof LivingEntity la && (source.is(DamageTypeTags.IS_EXPLOSION) || source.getDirectEntity() == attacker)) {
                           double kb = m.num("knockback", 0.0);
                           if (destroyed) {
                              kb = Math.max(kb * 1.5, 0.3);
                           }

                           if (kb != 0.0) {
                              la.knockback((double)Math.min(amount, 20.0F) * kb, e.getX() - la.getX(), e.getZ() - la.getZ());
                           }
                        }

                        if (destroyed) {
                           Net.soundTrigger(e, "fiskheroes:shield", "DISARM");
                           return;
                        }

                        e.invulnerableTime = 7;
                        if (!source.is(DamageTypeTags.IS_EXPLOSION)) {
                           Net.soundTrigger(e, "fiskheroes:shield", "DEFLECT");
                        }
                     }

                     event.setCanceled(true);
                  }
               }
            }
         }
      }
   }

   private static boolean covers(LivingEntity e, Entity src, ModifierEntry m) {
      double yawR = prop(m, "coverage", "yawRadius", 90.0);
      double pitchR = prop(m, "coverage", "pitchRadius", 90.0);
      double yawO = prop(m, "coverage", "yawOffset", 0.0);
      double pitchO = prop(m, "coverage", "pitchOffset", 0.0);
      Vec3 d = new Vec3(src.getX() - e.getX(), src.getY() + (double)(src.getBbHeight() / 2.0F) - e.getEyeY(), src.getZ() - e.getZ());
      double h = Math.sqrt(d.x * d.x + d.z * d.z);
      float yaw = (float)(Math.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0F;
      float pitch = (float)(-(Math.atan2(d.y, h) * 180.0 / Math.PI));
      float dy = Math.abs(Mth.wrapDegrees(yaw - e.getYRot() + (float)yawO));
      float dp = Math.abs(Mth.wrapDegrees(pitch - e.getXRot() + (float)pitchO));
      return (double)dy < yawR && (double)dp < pitchR;
   }
}

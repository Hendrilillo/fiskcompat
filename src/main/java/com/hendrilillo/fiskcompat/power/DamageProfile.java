package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class DamageProfile {
   public final float damage;
   private final JsonObject types;
   private final JsonObject props;
   public static final String FIREBALL = "{\"damage\":6,\"types\":{\"FIRE\":1},\"properties\":{\"COOK_ENTITY\":true,\"IGNITE\":3}}";
   public static final String ICICLE = "{\"damage\":4,\"types\":{\"SHARP\":1,\"COLD\":0.5},\"properties\":{\"REDUCE_KNOCKBACK\":0.8}}";
   public static final String SPIKE = "{\"damage\":1.5,\"types\":{\"CACTUS\":1,\"SHARP\":1},\"properties\":{\"REDUCE_KNOCKBACK\":0.75}}";
   public static final String LASER_BOLT_SUIT = "{\"damage\":10.5,\"types\":{\"ENERGY\":1}}";
   public static final String ENERGY_BLAST = "{\"damage\":12,\"types\":{\"ENERGY\":1}}";
   public static final String ENERGY_DISCHARGE = "{\"damage\":12,\"types\":{\"ENERGY\":1,\"ELECTRICITY\":0.5},\"properties\":{\"COOK_ENTITY\":true}}";
   public static final String SONIC_WAVES = "{\"damage\":7,\"types\":{\"SOUND\":1}}";
   public static final String GROUND_SMASH = "{\"damage\":15,\"types\":{\"EXPLOSION\":1}}";
   public static final String EARTHQUAKE = "{\"damage\":1,\"types\":{\"EXPLOSION\":1}}";
   public static final String FLAME_BLAST = "{\"damage\":5,\"types\":{\"FIRE\":1},\"properties\":{\"COOK_ENTITY\":true,\"IGNITE\":2}}";
   public static final String THORNS = "{\"damage\":1,\"types\":{\"THORNS\":1}}";

   private DamageProfile(float damage, JsonObject types, JsonObject props) {
      this.damage = damage;
      this.types = types;
      this.props = props;
   }

   public DamageProfile withDamage(float dmg) {
      return new DamageProfile(dmg, this.types, this.props);
   }

   public static DamageProfile of(ModifierEntry m) {
      return of(m.obj("damageProfile"));
   }

   public static DamageProfile of(ModifierEntry m, String defaultJson) {
      JsonObject o = m.obj("damageProfile");
      return of(o != null ? o : JsonParser.parseString(defaultJson).getAsJsonObject());
   }

   public static DamageSource sourceFor(DamageProfile p, Entity direct, LivingEntity attacker) {
      Registry<DamageType> reg = attacker.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
      String best = null;
      double bv = 0.0;

      for (String k : p.types.keySet()) {
         double v = p.type(k);
         if (v > bv) {
            bv = v;
            best = k;
         }
      }

      if (best == null) {
         return attacker instanceof Player pl ? attacker.damageSources().playerAttack(pl) : attacker.damageSources().mobAttack(attacker);
      } else {
         ResourceKey<DamageType> key = switch (best) {
            case "FIRE" -> DamageTypes.FIREBALL;
            case "COLD" -> DamageTypes.FREEZE;
            case "EXPLOSION" -> DamageTypes.PLAYER_EXPLOSION;
            case "MAGIC" -> DamageTypes.INDIRECT_MAGIC;
            case "ELECTRICITY" -> DamageTypes.LIGHTNING_BOLT;
            case "CACTUS" -> DamageTypes.CACTUS;
            case "THORNS" -> DamageTypes.THORNS;
            case "SHARP", "BULLET", "SHURIKEN" -> direct != attacker ? DamageTypes.MOB_PROJECTILE : DamageTypes.PLAYER_ATTACK;
            default -> direct != attacker ? DamageTypes.INDIRECT_MAGIC : DamageTypes.PLAYER_ATTACK;
         };
         return new DamageSource(reg.getHolderOrThrow(key), direct, attacker);
      }
   }

   public static DamageProfile of(JsonObject o) {
      if (o == null) {
         return new DamageProfile(0.0F, new JsonObject(), new JsonObject());
      } else {
         float dmg = o.has("damage") ? o.get("damage").getAsFloat() : 0.0F;
         JsonObject types = o.has("types") && o.get("types").isJsonObject() ? o.getAsJsonObject("types") : new JsonObject();
         JsonObject props = o.has("properties") && o.get("properties").isJsonObject() ? o.getAsJsonObject("properties") : new JsonObject();
         return new DamageProfile(dmg, types, props);
      }
   }

   public double prop(String name, double def) {
      JsonElement e = this.props.get(name);
      if (e == null || !e.isJsonPrimitive()) {
         return def;
      } else if (e.getAsJsonPrimitive().isBoolean()) {
         return e.getAsBoolean() ? 1.0 : 0.0;
      } else {
         return e.getAsDouble();
      }
   }

   public double type(String name) {
      JsonElement e = this.types.get(name);
      return e != null && e.isJsonPrimitive() ? e.getAsDouble() : 0.0;
   }

   public boolean apply(Entity target, LivingEntity attacker, float scale) {
      return this.apply(
         target, attacker, scale, attacker instanceof Player p ? attacker.damageSources().playerAttack(p) : attacker.damageSources().mobAttack(attacker)
      );
   }

   public boolean apply(Entity target, LivingEntity attacker, float scale, DamageSource src) {
      if (!(this.damage * scale <= 0.0F) && target != attacker) {
         Vec3 before = target.getDeltaMovement();
         int cooldown = (int)this.prop("HIT_COOLDOWN", -1.0);
         boolean hurt = target.hurt(src, this.damage * scale);
         if (!hurt) {
            return false;
         } else {
            if (cooldown >= 0 && target instanceof LivingEntity le) {
               le.invulnerableTime = cooldown;
            }

            double ignite = this.prop("IGNITE", 0.0);
            if (ignite > 0.0) {
               target.igniteForSeconds((float)ignite);
            } else if (this.type("FIRE") > 0.0 && this.prop("COOK_ENTITY", 0.0) > 0.0 && !target.fireImmune()) {
               target.igniteForSeconds(1.0F);
            }

            double reduce = this.prop("REDUCE_KNOCKBACK", 0.0);
            if (reduce > 0.0) {
               Vec3 now = target.getDeltaMovement();
               target.setDeltaMovement(before.add(now.subtract(before).scale(Math.max(0.0, 1.0 - reduce))));
            }

            double add = this.prop("ADD_KNOCKBACK", 0.0);
            if (add > 0.0 && target instanceof LivingEntity le) {
               Vec3 dir = target.position().subtract(attacker.position());
               le.knockback(add * 0.5, -dir.x, -dir.z);
            }

            return true;
         }
      } else {
         return false;
      }
   }
}

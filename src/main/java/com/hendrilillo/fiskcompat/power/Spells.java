package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.EarthCrackEntity;
import com.hendrilillo.fiskcompat.entity.IllusionDroneEntity;
import com.hendrilillo.fiskcompat.entity.SpellDuplicateEntity;
import com.hendrilillo.fiskcompat.entity.SpellWhipEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Spells {
   public static final String TYPE = "fiskheroes:spellcasting";
   private static final Map<ModifierEntry, List<Spells.Spell>> CACHE = new IdentityHashMap<>();
   private static final EntityMap<LivingEntity, int[][]> COOLDOWNS = new EntityMap<>();
   public static BiConsumer<LivingEntity, Spells.Spell> clientFx = (e, s) -> {
   };
   static final String WHIP = "{\"damage\":5,\"types\":{\"MAGIC\":1,\"FIRE\":1}}";
   static final String WHIP_BURN = "{\"damage\":0.5,\"types\":{\"MAGIC\":1,\"FIRE\":1},\"properties\":{\"REDUCE_KNOCKBACK\":1}}";
   static final String ATMOSPHERIC_SPELL = "{\"damage\":2,\"types\":{\"MAGIC\":1}}";
   static final String EARTH_CRACK = "{\"damage\":14,\"types\":{\"MAGIC\":1}}";
   static final String ILLUSION_DRONE = "{\"damage\":1.5,\"types\":{\"BULLET\":1},\"properties\":{\"REDUCE_KNOCKBACK\":1}}";

   private Spells() {
   }

   public static synchronized List<Spells.Spell> spells(ModifierEntry m) {
      return CACHE.computeIfAbsent(m, k -> {
         List<Spells.Spell> out = new ArrayList<>();
         JsonObject o = m.obj("spells");
         if (o == null) {
            for (Spells.Type t : Spells.Type.values()) {
               out.add(new Spells.Spell(t, t.sequence, t.cooldown, new JsonObject(), out.size()));
            }
         } else {
            for (Entry<String, JsonElement> en : o.entrySet()) {
               Spells.Type t = Spells.Type.of(en.getKey());
               if (t != null && en.getValue().isJsonObject()) {
                  JsonObject j = en.getValue().getAsJsonObject();
                  String seq = j.has("sequence") ? (j.get("sequence").isJsonNull() ? "" : j.get("sequence").getAsString()) : t.sequence;
                  int cd = j.has("cooldown") ? j.get("cooldown").getAsInt() : t.cooldown;
                  out.add(new Spells.Spell(t, seq.replaceAll("[^wasd]", ""), cd, j, out.size()));
               }
            }
         }

         return out;
      });
   }

   public static ModifierEntry modifier(LivingEntity e) {
      ActiveHero h = ActiveHero.of(e);
      return h == null ? null : h.enabledModifier(JSEntity.of(e), "fiskheroes:spellcasting");
   }

   public static List<Spells.Spell> spells(LivingEntity e) {
      ModifierEntry m = modifier(e);
      return m == null ? List.of() : spells(m);
   }

   private static int[][] cd(LivingEntity e) {
      return COOLDOWNS.computeIfAbsent(e, k -> new int[2][Spells.Type.values().length]);
   }

   public static int cooldown(LivingEntity e, Spells.Spell s) {
      return cd(e)[0][s.type.ordinal()];
   }

   public static float renderCooldown(LivingEntity e, Spells.Spell s, float pt) {
      int[][] c = cd(e);
      float v = Mth.lerp(pt, (float)c[1][s.type.ordinal()], (float)c[0][s.type.ordinal()]);
      return s.cooldown <= 0 ? 0.0F : v / (float)s.cooldown;
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         int[][] cd = cd(e);

         for (int i = 0; i < cd[0].length; i++) {
            cd[1][i] = cd[0][i];
            if (cd[0][i] > 0) {
               cd[0][i]--;
            }
         }
      }

      float f = (float)c.num("fiskheroes:spellcast_timer");
      f += ((float)c.num("fiskheroes:spell_fraction") - f) / 4.0F;
      DataStore.set(e, "fiskheroes:spellcast_timer", Mth.clamp(f, 0.0F, 1.0F));
   }

   public static void register(IEventBus modBus) {
      modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) -> {
         PayloadRegistrar r = e.registrar("1");
         r.playToServer(Spells.Cast.TYPE, Spells.Cast.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
               if (ctx.player() instanceof ServerPlayer p) {
                  cast(p, m.index);
               }
            }));
         r.playToClient(Spells.Cast2.TYPE, Spells.Cast2.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
               if (ctx.player().level().getEntity(m.entity) instanceof LivingEntity le) {
                  List list = spells(le);
                  if (m.index >= 0 && m.index < list.size()) {
                     Spells.Spell s = (Spells.Spell)list.get(m.index);
                     cd(le)[0][s.type.ordinal()] = s.cooldown;
                     cd(le)[1][s.type.ordinal()] = s.cooldown;
                     clientFx.accept(le, s);
                     if (s.type.duplicatesUse) {
                        for (SpellDuplicateEntity d : duplicates(le)) {
                           clientFx.accept(d, s);
                        }
                     }
                  }
               }
            }));
      });
   }

   public static void cast(ServerPlayer p, int index) {
      List<Spells.Spell> list = spells(p);
      if (index >= 0 && index < list.size()) {
         Spells.Spell s = list.get(index);
         if (cooldown(p, s) <= 0 && canTrigger(p, s)) {
            trigger(p, s);
            if (s.type.duplicatesUse) {
               for (SpellDuplicateEntity d : duplicates(p)) {
                  if (canTrigger(d, s)) {
                     trigger(d, s);
                  }
               }
            }

            cd(p)[0][s.type.ordinal()] = s.cooldown;
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Spells.Cast2(p.getId(), index), new CustomPacketPayload[0]);
         }
      }
   }

   public static List<SpellDuplicateEntity> duplicates(LivingEntity owner) {
      return owner.level().getEntitiesOfClass(SpellDuplicateEntity.class, owner.getBoundingBox().inflate(64.0), d -> d.owner() == owner);
   }

   public static LivingEntity realCaster(LivingEntity e) {
      if (e instanceof SpellDuplicateEntity d && d.owner() != null) {
         return d.owner();
      }

      return e;
   }

   private static boolean ownedBy(Entity e, LivingEntity caster) {
      if (e instanceof SpellDuplicateEntity d && (d.owner() == caster || d.owner() == realCaster(caster))) {
         return true;
      }

      return false;
   }

   private static boolean targeted(Spells.Type t) {
      return t == Spells.Type.DUPLICATION || t == Spells.Type.BLINDNESS || t == Spells.Type.DRONES;
   }

   private static float range(Spells.Spell s) {
      return switch (s.type) {
         case DUPLICATION -> 32.0F;
         default -> 0.0F;
         case BLINDNESS -> (float)s.num("range", 48.0);
         case DRONES -> (float)s.num("range", 24.0);
      };
   }

   static LivingEntity target(LivingEntity caster, float range) {
      for (float border = 0.0F; border <= 1.0F; border++) {
         Vec3 src = caster.getEyePosition();
         Vec3 dest = src.add(caster.getViewVector(1.0F).scale((double)range));
         HitResult block = Sable.clip(caster.level(), new ClipContext(src, dest, Block.COLLIDER, Fluid.NONE, caster));
         if (block.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
            dest = block.getLocation();
         }

         EntityHitResult hit = ProjectileUtil.getEntityHitResult(
            caster.level(),
            caster,
            src,
            dest,
            new AABB(src, dest).inflate((double)(1.0F + border)),
            tx -> tx != caster && tx.isPickable() && !tx.isSpectator() && !ownedBy(tx, caster),
            0.3F + border
         );
         if (hit != null) {
            Entity t = hit.getEntity();
            if (t instanceof EnderDragonPart part) {
               t = part.parentMob;
            }

            return t instanceof LivingEntity l ? l : null;
         }
      }

      return null;
   }

   public static boolean canTrigger(LivingEntity caster, Spells.Spell s) {
      if (targeted(s.type)) {
         return target(caster, range(s)) != null;
      } else {
         return s.type == Spells.Type.EARTH_SWALLOWING ? !earthTargets(caster, s).isEmpty() : true;
      }
   }

   private static List<LivingEntity> earthTargets(LivingEntity caster, Spells.Spell s) {
      List<LivingEntity> out = new ArrayList<>();
      HitResult hit = Attacks.raytrace(caster, s.num("range", 48.0));
      if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
         return out;
      } else {
         Vec3 at = hit.getLocation();
         float r = (float)s.num("radius", 6.0);

         for (LivingEntity e : caster.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate((double)r))) {
            if (e != caster
               && e.isAlive()
               && !e.isAlliedTo(caster)
               && !(e instanceof SpellDuplicateEntity)
               && !ownedBy(e, caster)
               && e != realCaster(caster)
               && !EarthCrackEntity.isTarget(e)) {
               out.add(e);
            }
         }

         return out;
      }
   }

   static void trigger(LivingEntity caster, Spells.Spell s) {
      Level level = caster.level();
      switch (s.type) {
         case EARTH_SWALLOWING:
            for (LivingEntity t : earthTargets(caster, s)) {
               level.addFreshEntity(EarthCrackEntity.create(caster, t, s.profile("{\"damage\":14,\"types\":{\"MAGIC\":1}}")));
            }
            break;
         case ATMOSPHERIC:
            atmospheric(caster, s);
            break;
         case DUPLICATION:
            LivingEntity targetx = target(caster, range(s));
            if (targetx == null) {
               return;
            }

            int j = Mth.ceil((float)(s.json.has("quantity") ? s.num("quantity", 5.0) + 1.0 : 6.0));

            for (SpellDuplicateEntity d : duplicates(caster)) {
               d.kill();
            }

            for (int i = 1; i < j; i++) {
               level.addFreshEntity(SpellDuplicateEntity.create(caster, targetx, 360.0F / (float)j * (float)i));
            }
            break;
         case WHIP:
            for (SpellWhipEntity w : level.getEntitiesOfClass(SpellWhipEntity.class, caster.getBoundingBox().inflate(64.0), wx -> wx.caster() == caster)) {
               w.discard();
            }

            JsonObject burn = s.json.has("whipBurn") && s.json.get("whipBurn").isJsonObject() ? s.json.getAsJsonObject("whipBurn") : new JsonObject();
            DamageProfile burnProfile = DamageProfile.of(
               burn.has("damageProfile")
                  ? burn.getAsJsonObject("damageProfile")
                  : JsonParser.parseString("{\"damage\":0.5,\"types\":{\"MAGIC\":1,\"FIRE\":1},\"properties\":{\"REDUCE_KNOCKBACK\":1}}").getAsJsonObject()
            );
            int freq = burn.has("frequency") ? burn.get("frequency").getAsInt() : 20;
            level.addFreshEntity(SpellWhipEntity.shoot(caster, s.profile("{\"damage\":5,\"types\":{\"MAGIC\":1,\"FIRE\":1}}"), burnProfile, freq));
            break;
         case BLINDNESS:
            LivingEntity target = target(caster, range(s));
            if (target != null) {
               target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Mth.ceil((float)s.num("duration", 400.0)), 0));
            }
            break;
         case DRONES:
            LivingEntity targetx_321 = target(caster, range(s));
            if (targetx_321 == null) {
               return;
            }

            int j_326 = Mth.ceil((float)(s.json.has("quantity") ? s.num("quantity", 2.0) + 1.0 : 3.0));
            float dist = (float)s.num("centerDist", 5.0);
            Vec3 v = targetx_321.position().subtract(caster.position()).normalize();

            for (int i = 1; i < j_326; i++) {
               IllusionDroneEntity drone = IllusionDroneEntity.create(
                  realCaster(caster), targetx_321, s.profile("{\"damage\":1.5,\"types\":{\"BULLET\":1},\"properties\":{\"REDUCE_KNOCKBACK\":1}}")
               );
               v = v.yRot((float)Math.toRadians((double)(360.0F / (float)j_326)));
               float f = dist;

               do {
                  drone.moveTo(targetx_321.getX() + v.x * (double)f, targetx_321.getY() + 1.0, targetx_321.getZ() + v.z * (double)f, 0.0F, 0.0F);
                  f -= 0.5F;
               } while (f > 0.5F && (!level.isEmptyBlock(drone.blockPosition()) || !drone.hasLineOfSight(targetx_321)));

               level.addFreshEntity(drone);
            }
      }
   }

   private static void atmospheric(LivingEntity caster, Spells.Spell s) {
      float push = (float)s.num("pushPower", 0.0);
      if (!(push <= 0.0F)) {
         double range = 34.0;
         Vec3 look = caster.getViewVector(1.0F);
         DamageProfile prof = s.profile("{\"damage\":2,\"types\":{\"MAGIC\":1}}");
         LivingEntity real = realCaster(caster);

         for (Entity e : caster.level().getEntities(caster, caster.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0))) {
            if (!(e instanceof SpellDuplicateEntity) && !ownedBy(e, caster) && e != real && e.isAlive()) {
               Vec3 to = new Vec3(e.getX() - caster.getX(), e.getBoundingBox().minY + (double)e.getEyeHeight() - caster.getEyeY(), e.getZ() - caster.getZ());
               double d0 = to.length();
               double d1 = look.normalize().dot(to.normalize());
               if (d1 > 1.0 - 0.9 / d0 && caster.hasLineOfSight(e)) {
                  double d = Math.pow((double)e.distanceTo(caster), 0.25) / 2.0;
                  if (d < 1.2 * (double)push) {
                     if (e instanceof LivingEntity) {
                        e.invulnerableTime = 0;
                        prof.apply(e, real, (float)(1.0 / d), real.damageSources().indirectMagic(caster, real));
                     }

                     d /= (double)push;
                     e.push(look.x / d, look.y / d, look.z / d);
                     e.hurtMarked = true;
                  }
               }
            }
         }
      }
   }

   public static void earthCrackHit(LivingEntity target, LivingEntity caster, DamageProfile prof) {
      if (target instanceof Creeper c) {
         c.ignite();
      } else {
         target.invulnerableTime = 0;
         LivingEntity real = realCaster(caster);
         prof.apply(target, real, 1.0F, real.damageSources().indirectMagic(caster, real));
         target.playSound(SoundEvents.FIRE_EXTINGUISH, 2.0F, 1.5F);
      }
   }

   public static record Cast(int index) implements CustomPacketPayload {
      public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<Spells.Cast> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(
         ResourceLocation.fromNamespaceAndPath("fiskcompat", "spell_cast")
      );
      public static final StreamCodec<RegistryFriendlyByteBuf, Spells.Cast> CODEC = StreamCodec.of(
         (b, m) -> b.writeVarInt(m.index), b -> new Spells.Cast(b.readVarInt())
      );

      public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Cast2(int entity, int index) implements CustomPacketPayload {
      public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<Spells.Cast2> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(
         ResourceLocation.fromNamespaceAndPath("fiskcompat", "spell_cast_fx")
      );
      public static final StreamCodec<RegistryFriendlyByteBuf, Spells.Cast2> CODEC = StreamCodec.of((b, m) -> {
         b.writeVarInt(m.entity);
         b.writeVarInt(m.index);
      }, b -> new Spells.Cast2(b.readVarInt(), b.readVarInt()));

      public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Spell(Spells.Type type, String sequence, int cooldown, JsonObject json, int index) {
      public double num(String k, double def) {
         return this.json.has(k) && this.json.get(k).isJsonPrimitive() ? this.json.get(k).getAsDouble() : def;
      }

      DamageProfile profile(String def) {
         return DamageProfile.of(
            this.json.has("damageProfile") && this.json.get("damageProfile").isJsonObject()
               ? this.json.getAsJsonObject("damageProfile")
               : JsonParser.parseString(def).getAsJsonObject()
         );
      }
   }

   public static enum Type {
      EARTH_SWALLOWING("fiskheroes:earth_swallowing", 800, "wwadsw", true),
      ATMOSPHERIC("fiskheroes:atmospheric", 20, "awds", true),
      DUPLICATION("fiskheroes:duplication", 1200, "adadaswad", false),
      WHIP("fiskheroes:whip", 50, "wssds", true),
      BLINDNESS("fiskheroes:blindness", 100, "ssda", true),
      DRONES("fiskheroes:drones", 600, "dwasdsa", false);

      public final String id;
      public final String sequence;
      public final int cooldown;
      public final boolean duplicatesUse;

      private Type(String id, int cooldown, String sequence, boolean duplicatesUse) {
         this.id = id;
         this.cooldown = cooldown;
         this.sequence = sequence;
         this.duplicatesUse = duplicatesUse;
      }

      static Spells.Type of(String id) {
         for (Spells.Type t : values()) {
            if (t.id.equals(id)) {
               return t;
            }
         }

         return null;
      }
   }
}

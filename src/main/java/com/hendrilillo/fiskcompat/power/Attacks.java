package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.entity.CactusEntity;
import com.hendrilillo.fiskcompat.entity.ModEntities;
import com.hendrilillo.fiskcompat.entity.PowerProjectile;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.hero.KeyState;
import com.hendrilillo.fiskcompat.item.ModParticles;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

public final class Attacks {
   private static final EntityMap<LivingEntity, Map<String, Long>> COOLDOWNS = new EntityMap<>();
   public static final Set<String> RIGHT_CLICK = Set.of(
      "fiskheroes:fireball",
      "fiskheroes:cryoball",
      "fiskheroes:icicles",
      "fiskheroes:spike_burst",
      "fiskheroes:energy_bolt",
      "fiskheroes:energy_blast",
      "fiskheroes:energy_manipulation",
      "fiskheroes:cactus_recruitment"
   );
   private static final EntityMap<LivingEntity, Object[]> WALKED = new EntityMap<>();

   private Attacks() {
   }

   public static void register(IEventBus modBus) {
      modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) -> e.registrar("1").playToServer(Attacks.Use.TYPE, Attacks.Use.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
               if (ctx.player() instanceof ServerPlayer p) {
                  use(p, m.block ? m.pos : null);
               }
            })));
      NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
         if (e.getLevel() instanceof ServerLevel sl) {
            Attacks.Earthquake.tick(sl);
         }
      });
   }

   private static boolean ready(LivingEntity e, ModifierEntry m, int def) {
      int cd = (int)m.num("cooldownTime", (double)def);
      long now = e.level().getGameTime();
      Map<String, Long> map = COOLDOWNS.computeIfAbsent(e, k -> new HashMap());
      Long last = map.get(m.type);
      if (last != null && now - last < (long)cd) {
         return false;
      } else {
         map.put(m.type, now);
         return true;
      }
   }

   private static boolean aiming(LivingEntity e) {
      if (DataStore.get(e, "fiskheroes:aiming") instanceof Boolean b && b) {
         return true;
      }

      return false;
   }

   public static boolean wantsRightClick(Player p, boolean onBlock) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero != null && p.getMainHandItem().isEmpty()) {
         JSEntity js = JSEntity.of(p);

         for (ModifierEntry m : hero.modifiers) {
            if (hero.isModifierEnabled(js, m)) {
               String var6 = m.type;
               switch (var6) {
                  case "fiskheroes:fireball":
                  case "fiskheroes:cryoball":
                  case "fiskheroes:spike_burst":
                     if (!p.isShiftKeyDown() && !aiming(p)) {
                        return true;
                     }
                     break;
                  case "fiskheroes:icicles":
                     if (!p.isShiftKeyDown()) {
                        return true;
                     }
                     break;
                  case "fiskheroes:energy_bolt":
                  case "fiskheroes:energy_blast":
                     if (aiming(p)) {
                        return true;
                     }
                     break;
                  case "fiskheroes:energy_manipulation":
                     if (num(p, "fiskheroes:energy_charge") >= 1.0) {
                        return true;
                     }
                     break;
                  case "fiskheroes:cactus_recruitment":
                     if (aiming(p) && !p.isShiftKeyDown()) {
                        return true;
                     }
                     break;
                  case "fiskheroes:ground_smash":
                  case "fiskheroes:earthquake":
                     if (onBlock
                        && hero.isKeyPressed(js, p, m.type.equals("fiskheroes:earthquake") ? "EARTHQUAKE" : "GROUND_SMASH", HeroTicker.localKeys.getAsInt())) {
                        return true;
                     }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static double num(LivingEntity e, String v) {
      return DataStore.get(e, v) instanceof Number n ? n.doubleValue() : 0.0;
   }

   public static void use(ServerPlayer p, BlockPos block) {
      if (AutoTest.ENABLED) {
         FiskCompat.LOGGER.info("[autotest] uso de poder (bloque {})", block);
      }

      ActiveHero hero = ActiveHero.of(p);
      if (hero != null) {
         JSEntity js = JSEntity.of(p);
         boolean empty = p.getMainHandItem().isEmpty();
         boolean swung = false;

         for (ModifierEntry m : hero.modifiers) {
            if (hero.isModifierEnabled(js, m)) {
               String var8 = m.type;
               switch (var8) {
                  case "fiskheroes:fireball":
                     if (empty && !p.isShiftKeyDown() && !aiming(p) && ready(p, m, 5)) {
                        DamageProfile prof = DamageProfile.of(m, "{\"damage\":6,\"types\":{\"FIRE\":1},\"properties\":{\"COOK_ENTITY\":true,\"IGNITE\":3}}");
                        p.level().addFreshEntity(PowerProjectile.shoot(p, PowerProjectile.Kind.FIREBALL, prof).radius((float)m.num("radius", 2.5)));
                        Net.soundTrigger(p, m.type, "SHOOT");
                        swung = true;
                     }
                     break;
                  case "fiskheroes:cryoball":
                     if (empty && !p.isShiftKeyDown() && !aiming(p) && ready(p, m, 20)) {
                        DamageProfile cold = DamageProfile.of(m, "{\"damage\":9,\"types\":{\"COLD\":0.6,\"EXPLOSION\":0.4}}");
                        p.level().addFreshEntity(PowerProjectile.shoot(p, PowerProjectile.Kind.COLD_BALL, cold).radius((float)m.num("radius", 1.0)));
                        Net.soundTrigger(p, m.type, "SHOOT");
                        swung = true;
                     }
                     break;
                  case "fiskheroes:icicles":
                     if (!empty || p.isShiftKeyDown() || DataStore.get(p, "fiskheroes:cryo_charging") instanceof Boolean b && b || !ready(p, m, 5)) {
                        break;
                     }

                     DamageProfile prof = DamageProfile.of(m, "{\"damage\":4,\"types\":{\"SHARP\":1,\"COLD\":0.5},\"properties\":{\"REDUCE_KNOCKBACK\":0.8}}");
                     float charge = (float)num(p, "fiskheroes:cryo_charge");
                     float spread = (float)m.num("spread", 0.5);
                     int n = (int)(charge * (float)((int)m.num("quantity", 5.0)));

                     for (int i = 0; i <= n; i++) {
                        PowerProjectile ice = PowerProjectile.shoot(p, PowerProjectile.Kind.ICICLE, prof);
                        if (i > 0) {
                           ice.setDeltaMovement(
                              ice.getDeltaMovement()
                                 .add((Math.random() - 0.5) * (double)spread, (Math.random() - 0.5) * (double)spread, (Math.random() - 0.5) * (double)spread)
                           );
                        }

                        p.level().addFreshEntity(ice);
                     }

                     DataStore.set(p, "fiskheroes:cryo_charge", 0.0F);
                     Net.soundTrigger(p, m.type, "SHOOT");
                     swung = true;
                     break;
                  case "fiskheroes:spike_burst":
                     if (!empty || p.isShiftKeyDown() || aiming(p) || !p.isCreative() && p.getFoodData().getFoodLevel() < 12 || !ready(p, m, 5)) {
                        break;
                     }

                     DamageProfile prof_228 = DamageProfile.of(
                        m, "{\"damage\":1.5,\"types\":{\"CACTUS\":1,\"SHARP\":1},\"properties\":{\"REDUCE_KNOCKBACK\":0.75}}"
                     );
                     if (!p.isCreative()) {
                        p.causeFoodExhaustion(1.0F);
                     }

                     for (int i = 0; i <= 10; i++) {
                        PowerProjectile s = PowerProjectile.shoot(p, PowerProjectile.Kind.SPIKE, prof_228);
                        if (i > 0) {
                           s.setDeltaMovement(s.getDeltaMovement().add((Math.random() - 0.5) * 0.9, (Math.random() - 0.5) * 0.9, (Math.random() - 0.5) * 0.9));
                        }

                        p.level().addFreshEntity(s);
                     }

                     Net.soundTrigger(p, m.type, "SHOOT");
                     swung = true;
                     break;
                  case "fiskheroes:energy_bolt":
                     if (aiming(p) && ready(p, m, 15)) {
                        DamageProfile prof_249 = DamageProfile.of(m, "{\"damage\":10.5,\"types\":{\"ENERGY\":1}}");
                        PowerProjectile bolt = PowerProjectile.shoot(p, PowerProjectile.Kind.ENERGY_BOLT, prof_249).explosive(m.bool("isExplosive", true));
                        Vec3 src = offset(p, -0.3, -0.3, 0.6);
                        bolt.setPos(src);
                        p.level().addFreshEntity(bolt);
                        Net.soundTrigger(p, m.type, "SHOOT");
                        DataStore.set(p, "fiskheroes:recoil", 1.0F);
                     }
                     break;
                  case "fiskheroes:energy_blast":
                     if (aiming(p) && ready(p, m, 30)) {
                        float range = (float)m.num("range", 32.0);
                        DamageProfile prof_261 = DamageProfile.of(m, "{\"damage\":12,\"types\":{\"ENERGY\":1}}");
                        HitResult hit = raytrace(p, (double)range);
                        if (hit instanceof EntityHitResult eh) {
                           prof_261.apply(eh.getEntity(), p, 1.0F, DamageProfile.sourceFor(prof_261, p, p));
                        }

                        beamParticles(p, offset(p, -0.3, -0.3, 0.6), hit.getLocation(), 0.4F, 0.8F, 1.0F);
                        Net.soundTrigger(p, m.type, "SHOOT");
                     }
                     break;
                  case "fiskheroes:energy_manipulation":
                     if (num(p, "fiskheroes:energy_charge") >= 1.0 && hero.funcBoolean(js, "canDischargeEnergy", true)) {
                        float range = (float)m.num("range", 48.0);
                        DamageProfile prof_274 = DamageProfile.of(
                           m, "{\"damage\":12,\"types\":{\"ENERGY\":1,\"ELECTRICITY\":0.5},\"properties\":{\"COOK_ENTITY\":true}}"
                        );
                        HitResult hit = raytrace(p, (double)range);
                        if (hit instanceof EntityHitResult eh) {
                           eh.getEntity().invulnerableTime = 0;
                           prof_274.apply(eh.getEntity(), p, 1.0F, DamageProfile.sourceFor(prof_274, p, p));
                        }

                        discharge(p.serverLevel(), offset(p, -0.3, -0.3, 0.6), hit.getLocation());
                        DataStore.set(p, "fiskheroes:energy_charge", 0.0F);
                        Net.soundTrigger(p, m.type, "SHOOT");
                        swung = true;
                     }
                     break;
                  case "fiskheroes:cactus_recruitment":
                     if (aiming(p) && !p.isShiftKeyDown() && ready(p, m, 5)) {
                        recruitCactus(p, m);
                        swung = true;
                     }
                     break;
                  case "fiskheroes:ground_smash":
                     if (block != null && hero.isKeyPressed(js, p, "GROUND_SMASH", KeyState.get(p)) && ready(p, m, 40)) {
                        groundSmash(p, m, block);
                        swung = true;
                     }
                     break;
                  case "fiskheroes:earthquake":
                     if (block != null && hero.isKeyPressed(js, p, "EARTHQUAKE", KeyState.get(p)) && ready(p, m, 160)) {
                        Attacks.Earthquake.start(p, m, Vec3.atCenterOf(block));
                        swung = true;
                     }
               }
            }
         }

         if (swung) {
            p.swing(InteractionHand.MAIN_HAND, true);
         }
      }
   }

   static Vec3 offset(LivingEntity e, double x, double y, double z) {
      Vec3 look = e.getViewVector(1.0F);
      Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
      Vec3 up = right.cross(look).normalize();
      return e.getEyePosition().add(right.scale(-x)).add(up.scale(y)).add(look.scale(z));
   }

   public static HitResult raytraceFrom(LivingEntity e, double range) {
      return raytrace(e, range);
   }

   static HitResult raytrace(LivingEntity e, double range) {
      Vec3 eye = e.getEyePosition();
      Vec3 end = eye.add(e.getViewVector(1.0F).scale(range));
      BlockHitResult block = Sable.clip(e.level(), new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, e));
      Vec3 to = block.getType() == Type.MISS ? end : block.getLocation();
      EntityHitResult ent = ProjectileUtil.getEntityHitResult(
         e.level(), e, eye, to, new AABB(eye, to).inflate(1.0), t -> t != e && t.isPickable() && !t.isSpectator(), 0.3F
      );
      return (HitResult)(ent != null ? ent : (block.getType() == Type.MISS ? BlockHitResult.miss(end, Direction.UP, BlockPos.containing(end)) : block));
   }

   private static void beamParticles(ServerPlayer p, Vec3 from, Vec3 to, float r, float g, float b) {
      ServerLevel l = p.serverLevel();
      double len = from.distanceTo(to);
      DustParticleOptions dust = new DustParticleOptions(new Vector3f(r, g, b), 1.2F);

      for (double d = 0.0; d <= len; d += 0.3) {
         Vec3 v = from.add(to.subtract(from).scale(d / Math.max(len, 0.01)));
         l.sendParticles(dust, v.x, v.y, v.z, 1, 0.02, 0.02, 0.02, 0.0);
         if (d % 1.2 < 0.3) {
            l.sendParticles(ParticleTypes.END_ROD, v.x, v.y, v.z, 1, 0.02, 0.02, 0.02, 0.01);
         }
      }

      l.sendParticles(ParticleTypes.EXPLOSION, to.x, to.y, to.z, 1, 0.0, 0.0, 0.0, 0.0);
   }

   private static void discharge(ServerLevel l, Vec3 from, Vec3 to) {
      double len = from.distanceTo(to);
      Vec3 dir = to.subtract(from).normalize();

      for (double d = 0.0; d <= len; d += 0.4) {
         Vec3 v = from.add(dir.scale(d)).add((Math.random() - 0.5) * 0.3, (Math.random() - 0.5) * 0.3, (Math.random() - 0.5) * 0.3);
         l.sendParticles(ParticleTypes.ELECTRIC_SPARK, v.x, v.y, v.z, 2, 0.05, 0.05, 0.05, 0.02);
      }

      l.playSound(null, to.x, to.y, to.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.6F, 1.6F);
   }

   private static void recruitCactus(ServerPlayer p, ModifierEntry m) {
      double range = m.num("range", 16.0);
      Vec3 src = offset(p, -0.3, -0.4, 0.6);
      Vec3 dst = p.getEyePosition().add(p.getViewVector(1.0F).scale(range));
      BlockHitResult hit = p.level().clip(new ClipContext(src, dst, Block.OUTLINE, Fluid.NONE, p));
      if (hit.getType() == Type.BLOCK) {
         BlockPos pos = hit.getBlockPos();
         ServerLevel l = p.serverLevel();
         if (l.getBlockState(pos).is(Blocks.CACTUS)) {
            int start = pos.getY();
            int end = pos.getY();

            while (l.getBlockState(pos.atY(start - 1)).is(Blocks.CACTUS)) {
               start--;
            }

            while (l.getBlockState(pos.atY(end + 1)).is(Blocks.CACTUS)) {
               end++;
            }

            for (int y = end; y >= start; y--) {
               l.removeBlock(pos.atY(y), false);
            }

            CactusEntity c = new CactusEntity((EntityType<? extends CactusEntity>)ModEntities.CACTUS.get(), l);
            Vec3 cpos = Sable.toWorld(l, new Vec3((double)pos.getX() + 0.5, (double)start, (double)pos.getZ() + 0.5));
            c.moveTo(cpos.x, cpos.y, cpos.z, p.getRandom().nextFloat() * 360.0F, 0.0F);
            c.setCactusSize(end - start + 1);
            l.addFreshEntity(c);
            Net.soundTrigger(p, m.type, "RECRUIT");
            Vec3 to = Sable.toWorld(l, hit.getLocation());
            double dist = src.distanceTo(to);

            for (double pt = 0.0; pt <= dist; pt += 0.25) {
               Vec3 v = src.add(to.subtract(src).scale(pt / dist));
               double d0 = 1.0 - Math.sin(Math.abs(pt / dist * 2.0 - 1.0)) / (Math.PI / 2) * 2.0;
               l.sendParticles(
                  ParticleTypes.HAPPY_VILLAGER, v.x, v.y, v.z, (int)(1.0 + d0 * 3.0), Math.abs(d0) * 0.5, Math.abs(d0) * 0.5, Math.abs(d0) * 0.5, 0.0
               );
            }
         }
      }
   }

   private static void groundSmash(ServerPlayer p, ModifierEntry m, BlockPos at) {
      ServerLevel l = p.serverLevel();
      float radius = (float)m.num("radius", 3.0);
      DamageProfile prof = DamageProfile.of(m, "{\"damage\":15,\"types\":{\"EXPLOSION\":1}}");
      if (m.bool("canDoGriefing", true) && l.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         int r = Mth.floor(radius);

         for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
               for (int y = -r / 2; y <= r; y++) {
                  BlockPos pos = at.offset(x, y, z);
                  BlockState state = l.getBlockState(pos);
                  boolean inner = x <= r - 2 && y <= r - 2 && z <= r - 2 || x >= -r + 2 && y >= -r + 2 && z >= -r + 2;
                  if (!state.isAir()
                     && (inner || p.getRandom().nextInt(3) != 0)
                     && !state.hasBlockEntity()
                     && !(state.getDestroySpeed(l, pos) < 0.0F)
                     && l.getFluidState(pos).isEmpty()) {
                     FallingBlockEntity fb = FallingBlockEntity.fall(l, pos, state);
                     fb.setDeltaMovement(fb.getDeltaMovement().add(0.0, 0.5, 0.0));
                     fb.dropItem = false;
                     fb.setHurtsEntities(100.0F, 100);
                  }
               }
            }
         }
      }

      Vec3 c = Vec3.atCenterOf(at);
      float knock = (float)m.num("knockback", 3.0);

      for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate((double)radius), ex -> ex != p)) {
         double dist = e.getBoundingBox().getCenter().distanceTo(c);
         if (!(dist > (double)radius)) {
            float mult = (float)(1.0 - dist / (double)radius);
            prof.apply(e, p, mult, l.damageSources().explosion(p, p));
            Vec3 push = e.position().subtract(c).normalize().scale((double)(knock * mult) * 0.5);
            e.push(push.x, 0.3 * (double)mult * (double)knock * 0.3, push.z);
            e.hurtMarked = true;
         }
      }

      l.explode(p, c.x, c.y, c.z, radius, false, ExplosionInteraction.NONE);
   }

   public static void cryoCharge(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (enabled) {
         boolean charging = c.bool("fiskheroes:cryo_charging");
         DataManagerApi.incr(c.entity, "fiskheroes:cryo_charge", 20.0, 20.0, charging, false);
         if (m.isToggle()) {
            if (charging && c.num("fiskheroes:cryo_charge") >= 1.0) {
               c.set("fiskheroes:cryo_charging", false);
               c.setLocal("fiskheroes:cryo_charging", false);
            }
         } else if (c.local) {
            boolean now = c.keyPressed("CHARGE_ICE") && c.num("fiskheroes:cryo_charge") < 1.0;
            if (now != charging) {
               c.set("fiskheroes:cryo_charging", now);
               c.setLocal("fiskheroes:cryo_charging", now);
               if (now) {
                  Net.clientSound(c.entity, m.type, "CHARGE");
               }
            }
         }
      }
   }

   public static void chargedPunch(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      boolean mode = c.bool("fiskheroes:punchmode");
      boolean sneak = enabled && e.isShiftKeyDown();
      DataManagerApi.incr(e, "fiskheroes:punchmode_timer", 5.0, 5.0, mode, !mode);
      DataManagerApi.incr(
         e,
         "fiskheroes:punch_charge",
         m.num("chargeTime", 40.0),
         m.num("chargeTime", 40.0),
         mode && (sneak || c.bool("fiskheroes:punch_charged")),
         !mode || !sneak && !c.bool("fiskheroes:punch_charged")
      );
      if (sneak && c.num("fiskheroes:punch_charge") >= 1.0) {
         c.set("fiskheroes:punch_charged", true);
      }

      if (enabled && c.local && !m.isToggle()) {
         boolean key = c.keyPressed("CHARGED_PUNCH");
         if (key != mode) {
            c.set("fiskheroes:punchmode", key);
            c.setLocal("fiskheroes:punchmode", key);
         }
      }
   }

   public static void flameBlast(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled && aiming(e)) {
         float range = (float)m.num("range", 10.0);
         HitResult hit = raytrace(e, (double)range);
         if (!e.level().isClientSide) {
            if (hit instanceof EntityHitResult eh) {
               DamageProfile prof = DamageProfile.of(m, "{\"damage\":5,\"types\":{\"FIRE\":1},\"properties\":{\"COOK_ENTITY\":true,\"IGNITE\":2}}");
               Vec3 before = eh.getEntity().getDeltaMovement();
               if (prof.apply(eh.getEntity(), e, 1.0F, DamageProfile.sourceFor(prof, e, e))) {
                  eh.getEntity().setDeltaMovement(before);
               }
            } else if (hit instanceof BlockHitResult bh && bh.getType() == Type.BLOCK && m.bool("canDoGriefing", true)) {
               Griefing.melt(e.level(), bh.getBlockPos(), 7);
               BlockPos above = bh.getBlockPos().relative(bh.getDirection());
               if (e.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && e.level().isEmptyBlock(above) && e.getRandom().nextInt(20) == 0) {
                  e.level().setBlockAndUpdate(above, BaseFireBlock.getState(e.level(), above));
               }
            }
         } else {
            float aim = (float)c.num("fiskheroes:aiming_timer");
            float spread = 0.4F * aim;
            float motion = 0.05F * aim;
            Vec3 src = offset(e, -0.375, -0.2, 0.6);
            Vec3 dst = hit.getLocation();
            double len = src.distanceTo(dst);

            for (double d = 0.0; d <= len; d += 0.15) {
               Vec3 v = dst.add(src.subtract(dst).scale(d / Math.max(len, 0.01)));
               e.level()
                  .addParticle(
                     (ParticleOptions)ModParticles.SHORT_FLAME.get(),
                     v.x + (Math.random() - 0.5) * (double)spread,
                     v.y + (Math.random() - 0.5) * (double)spread,
                     v.z + (Math.random() - 0.5) * (double)spread,
                     (Math.random() - 0.5) * (double)motion,
                     (Math.random() - 0.5) * (double)motion,
                     (Math.random() - 0.5) * (double)motion
                  );
            }
         }
      }
   }

   public static void sonicWaves(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         if (c.bool("fiskheroes:sonic_waves")) {
            if (!e.level().isClientSide) {
               e.level()
                  .addFreshEntity(
                     PowerProjectile.shoot(e, PowerProjectile.Kind.SONIC_WAVE, DamageProfile.of(m, "{\"damage\":7,\"types\":{\"SOUND\":1}}"))
                        .knockback((float)m.num("knockback", 0.025), m.bool("canBreakGlass", true))
                  );
            }

            if (!(e instanceof Player p) || !p.getAbilities().flying) {
               float f = Math.max(e.getXRot() - 45.0F, 0.0F) / 45.0F;
               e.fallDistance = Math.max(e.fallDistance - 0.4F * f, 0.0F);
               e.setDeltaMovement(e.getDeltaMovement().add(0.0, 0.05 * (double)f, 0.0));
            }
         }

         if (c.local && !m.isToggle()) {
            boolean key = c.keyPressed("SONIC_WAVES");
            if (key != c.bool("fiskheroes:sonic_waves")) {
               c.set("fiskheroes:sonic_waves", key);
               c.setLocal("fiskheroes:sonic_waves", key);
            }
         }
      }
   }

   public static void energyManipulation(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (enabled) {
         int ticks = (int)m.num("chargeTime", 15.0);
         DataManagerApi.incr(
            c.entity,
            "fiskheroes:energy_charge",
            (double)ticks,
            (double)(ticks * 4),
            c.bool("fiskheroes:energy_charging"),
            !c.bool("fiskheroes:energy_charging")
         );
         if (c.local && !m.isToggle()) {
            boolean now = c.entity.swingTime == 0 && c.keyPressed("CHARGE_ENERGY");
            if (now != c.bool("fiskheroes:energy_charging")) {
               c.set("fiskheroes:energy_charging", now);
               c.setLocal("fiskheroes:energy_charging", now);
            }
         }
      }
   }

   public static void speedDisintegration(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (!e.level().isClientSide) {
         Object[] st = WALKED.computeIfAbsent(e, k -> new Object[]{0.0F, null});
         Vec3 now = e.position();
         Vec3 prev = (Vec3)st[1];
         float f = (Float)st[0];
         if (enabled && prev != null && (f += (float)now.distanceTo(prev)) > 0.0F) {
            float step = (float)m.num("factor", 0.25);

            while (step > 0.0F && f >= step) {
               f -= step;
               e.invulnerableTime = 0;
               Vec3 v = e.getDeltaMovement();
               e.hurt(e.damageSources().magic(), 1.0F);
               e.setDeltaMovement(v);
            }
         }

         st[0] = Math.max(f - 1.0F, 0.0F);
         st[1] = now;
      }
   }

   public static float meleeDealt(LivingEntity attacker, Entity target, float amount) {
      ActiveHero hero = ActiveHero.of(attacker);
      if (hero != null && !attacker.level().isClientSide) {
         JSEntity js = JSEntity.of(attacker);

         for (ModifierEntry m : hero.modifiers) {
            if (hero.isModifierEnabled(js, m)) {
               String var7 = m.type;
               switch (var7) {
                  case "fiskheroes:damage_bonus":
                     JsonObject bonus = m.obj("damageBonus");
                     if (bonus != null && bonus.has("data")) {
                        String data = bonus.get("data").getAsString();
                        int uses = bonus.has("uses") ? bonus.get("uses").getAsInt() : -1;
                        float fx = (float)num(attacker, data);
                        if (fx > 0.0F) {
                           if (uses >= 0) {
                              DataStore.set(attacker, data, (float)((int)(fx * (float)uses - 1.0F)) / (float)uses);
                           }

                           amount += (float)m.num("amount", 0.0) * fx;
                        }
                     }
                     break;
                  case "fiskheroes:energy_manipulation":
                     float f = (float)num(attacker, "fiskheroes:energy_charge");
                     if (f > 0.0F && attacker.level() instanceof ServerLevel sl) {
                        discharge(sl, attacker.getEyePosition(), target.getBoundingBox().getCenter());
                        DataStore.set(attacker, "fiskheroes:energy_charge", 0.0F);
                        amount += 10.0F * f;
                     }
                     break;
                  case "fiskheroes:charged_punch":
                     if (DataStore.get(attacker, "fiskheroes:punch_charged") instanceof Boolean b && b) {
                        DataStore.set(attacker, "fiskheroes:punch_charged", false);
                        Net.soundTrigger(attacker, m.type, "PUNCH");
                     }
               }
            }
         }

         return amount;
      } else {
         return amount;
      }
   }

   public static void thorns(LivingEntity victim, DamageSource s, float amount) {
      if (s.getEntity() instanceof LivingEntity attacker && s.getDirectEntity() == attacker) {
         ActiveHero hero = ActiveHero.of(victim);
         if (hero == null) {
            return;
         }

         ModifierEntry m = hero.enabledModifier(JSEntity.of(victim), "fiskheroes:thorns");
         if (m == null) {
            return;
         }

         DamageProfile prof = DamageProfile.of(m, "{\"damage\":1,\"types\":{\"THORNS\":1}}");
         float dmg = Math.max(amount * (float)m.num("factor", 0.25), 1.0F);
         prof.withDamage(dmg).apply(attacker, victim, 1.0F, victim.damageSources().thorns(victim));
         Net.soundTrigger(attacker, m.type, "APPLY");
         return;
      }
   }

   static final class Earthquake {
      final ServerPlayer caster;
      final Vec3 at;
      final DamageProfile profile;
      final float radius;
      final float knockback;
      final int duration;
      int ticks;
      static final Map<ServerLevel, List<Attacks.Earthquake>> ACTIVE = new HashMap<>();

      Earthquake(ServerPlayer caster, Vec3 at, DamageProfile profile, float radius, float knockback, int duration) {
         this.caster = caster;
         this.at = at;
         this.profile = profile;
         this.radius = radius;
         this.knockback = knockback;
         this.duration = duration;
      }

      static void start(ServerPlayer p, ModifierEntry m, Vec3 at) {
         ACTIVE.computeIfAbsent(p.serverLevel(), k -> new ArrayList<>())
            .add(
               new Attacks.Earthquake(
                  p,
                  at,
                  DamageProfile.of(m, "{\"damage\":1,\"types\":{\"EXPLOSION\":1}}"),
                  (float)m.num("radius", 20.0),
                  (float)m.num("knockback", 1.0),
                  (int)m.num("duration", 100.0)
               )
            );
         Net.soundTrigger(p, m.type, "CAST");
         if (AutoTest.ENABLED) {
            FiskCompat.LOGGER.info("[autotest] terremoto en {}", at);
         }
      }

      static void tick(ServerLevel l) {
         List<Attacks.Earthquake> list = ACTIVE.get(l);
         if (list != null) {
            list.removeIf(q -> q.tickOne(l));
         }
      }

      boolean tickOne(ServerLevel l) {
         if (++this.ticks > this.duration) {
            return true;
         } else {
            RandomSource rand = l.random;
            if (this.ticks % (rand.nextInt(5) + 1) != 0) {
               return false;
            } else {
               for (int i = 0; i < 4; i++) {
                  double x = this.at.x + (rand.nextDouble() - 0.5) * (double)this.radius * 2.0;
                  double z = this.at.z + (rand.nextDouble() - 0.5) * (double)this.radius * 2.0;
                  int y = l.getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
                  if (!(Math.abs((double)y - this.at.y) > (double)(this.radius / 2.0F)) && rand.nextInt(4) == 0) {
                     l.sendParticles(ParticleTypes.EXPLOSION, x, (double)y + 0.5, z, 1, 0.0, 0.0, 0.0, 0.0);
                     l.playSound(
                        null, x, (double)y, z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.5F, 1.0F - rand.nextFloat() * 0.5F
                     );
                  }
               }

               AABB box = new AABB(
                  this.at.x - (double)this.radius,
                  this.at.y - (double)(this.radius / 2.0F),
                  this.at.z - (double)this.radius,
                  this.at.x + (double)this.radius,
                  this.at.y + (double)(this.radius / 2.0F),
                  this.at.z + (double)this.radius
               );

               for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box)) {
                  if (e.onGround() && e != this.caster && !hasEarthquake(e)) {
                     e.push(
                        (rand.nextDouble() - 0.5) * (double)this.knockback,
                        rand.nextDouble() * (double)this.knockback * 0.5,
                        (rand.nextDouble() - 0.5) * (double)this.knockback
                     );
                     e.hurtMarked = true;
                     e.invulnerableTime = 0;
                     this.profile.apply(e, this.caster, 1.0F, l.damageSources().explosion(this.caster, this.caster));
                  }
               }

               return false;
            }
         }
      }

      private static boolean hasEarthquake(LivingEntity e) {
         ActiveHero h = ActiveHero.of(e);
         return h != null && h.enabledModifier(JSEntity.of(e), "fiskheroes:earthquake") != null;
      }
   }

   public static record Use(boolean block, BlockPos pos) implements CustomPacketPayload {
      public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<Attacks.Use> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(
         ResourceLocation.fromNamespaceAndPath("fiskcompat", "power_use")
      );
      public static final StreamCodec<RegistryFriendlyByteBuf, Attacks.Use> CODEC = StreamCodec.of((buf, m) -> {
         buf.writeBoolean(m.block);
         buf.writeBlockPos(m.pos);
      }, buf -> new Attacks.Use(buf.readBoolean(), buf.readBlockPos()));

      public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}

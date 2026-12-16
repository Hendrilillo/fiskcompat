package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.data.StatusEffects;
import com.hendrilillo.fiskcompat.net.Net;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class GunShots {
   private static final Map<Level, List<GunShots.Shot>> SHOTS = new WeakHashMap<>();

   private GunShots() {
   }

   public static void fire(ServerLevel level, LivingEntity shooter, int bullet, float gunRange, float spread, float damageMult, int side) {
      double range = (double)(gunRange * Bullets.range(bullet));
      float acc = spread / Bullets.accuracy(bullet);
      double speed = (double)(25.0F * Bullets.speed(bullet));
      float yaw = shooter.getYRot() + (float)((Math.random() * 2.0 - 1.0) * (double)acc);
      float pitch = shooter.getXRot() + (float)((Math.random() * 2.0 - 1.0) * (double)acc);
      Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
      Vec3 origin = shooter.getEyePosition();
      Vec3 end = origin.add(dir.scale(range));
      BlockHitResult bh = Sable.clip(level, new ClipContext(origin, end, Block.COLLIDER, Fluid.NONE, shooter));
      if (bh.getType() == Type.BLOCK) {
         end = bh.getLocation();
      }

      GunShots.Shot s = new GunShots.Shot(shooter, bullet, origin, end, speed, damageMult, bh);
      SHOTS.computeIfAbsent(level, k -> new ArrayList<>()).add(s);
      PacketDistributor.sendToPlayersTrackingEntityAndSelf(
         shooter, new Net.GunShot(shooter.getId(), side, origin.x, origin.y, origin.z, end.x, end.y, end.z, (float)speed, bullet), new CustomPacketPayload[0]
      );
      step(level, s);
   }

   @SubscribeEvent
   public static void tick(Post event) {
      if (event.getLevel() instanceof ServerLevel level) {
         List<GunShots.Shot> list = SHOTS.get(level);
         if (list != null && !list.isEmpty()) {
            Iterator<GunShots.Shot> it = list.iterator();

            while (it.hasNext()) {
               GunShots.Shot s = it.next();
               if (!(s.progress >= s.length) && s.shooter.isAlive()) {
                  step(level, s);
               } else {
                  it.remove();
               }
            }
         }
      }
   }

   private static void step(ServerLevel level, GunShots.Shot s) {
      double from = s.progress;
      double to = Math.min(s.length, s.progress + s.speed);
      s.progress = to;
      Vec3 dir = s.end.subtract(s.origin).normalize();
      Vec3 a = s.origin.add(dir.scale(from));
      Vec3 b = s.origin.add(dir.scale(to));
      List<Entity> hits = new ArrayList<>();

      for (Entity e : level.getEntities(s.shooter, new AABB(a, b).inflate(1.0), en -> en.isPickable() && en.isAlive() && !s.hit.contains(en))) {
         if (e.getBoundingBox().inflate(0.1).clip(a, b).isPresent()) {
            hits.add(e);
         }
      }

      hits.sort((x, y) -> Double.compare(x.distanceToSqr(a), y.distanceToSqr(a)));

      for (Entity ex : hits) {
         s.hit.add(ex);
         Vec3 at = ex.getBoundingBox().inflate(0.1).clip(a, b).orElse(ex.position());
         hitEntity(level, s, ex, at);
         if (!s.piercing) {
            s.progress = s.length + 1.0;
            return;
         }
      }

      if (to >= s.length && s.blockHit) {
         hitBlock(level, s);
      }
   }

   private static void hitEntity(ServerLevel level, GunShots.Shot s, Entity e, Vec3 at) {
      Bullets.Tip tip = Bullets.tip(s.bullet);
      float dmg = Bullets.damage(s.bullet) * s.damageMult;
      DamageSource src = new DamageSource(
         level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_PROJECTILE), s.shooter, s.shooter
      );
      Vec3 before = e.getDeltaMovement();
      boolean hurt = e.hurt(src, dmg);
      if (hurt) {
         e.invulnerableTime = 0;
         Vec3 now = e.getDeltaMovement();
         e.setDeltaMovement(before.add(now.subtract(before).scale(0.5)));
      }

      for (Bullets.Mod m : tip.mods()) {
         switch (m) {
            case TUTRIDIUM:
               if (e instanceof LivingEntity le) {
                  StatusEffects.add(le, "tutridium", 80);
               }
               break;
            case ETERNIUM:
               if (e instanceof LivingEntity le) {
                  le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80));
               }
               break;
            case EXPLODE:
               level.explode(s.shooter, at.x, at.y, at.z, 1.5F, ExplosionInteraction.NONE);
         }
      }

      level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), at.x, at.y, at.z, 4, 0.05, 0.05, 0.05, 0.1);
   }

   private static void hitBlock(ServerLevel level, GunShots.Shot s) {
      BlockState st = level.getBlockState(s.block);
      if (st.is(net.neoforged.neoforge.common.Tags.Blocks.GLASS_BLOCKS) || st.is(net.neoforged.neoforge.common.Tags.Blocks.GLASS_PANES) || st.is(BlockTags.ICE)
         )
       {
         float hardness = st.getDestroySpeed(level, s.block);
         if (hardness >= 0.0F && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            level.destroyBlock(s.block, true, s.shooter);
         }
      }

      Sable.impulseAt(level, s.block, s.end, s.end.subtract(s.origin).normalize().scale(3.0));
      if (Bullets.tip(s.bullet).has(Bullets.Mod.EXPLODE)) {
         level.explode(s.shooter, s.end.x, s.end.y, s.end.z, 1.5F, ExplosionInteraction.NONE);
      }

      level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), s.end.x, s.end.y, s.end.z, 6, 0.05, 0.05, 0.05, 0.15);
      level.sendParticles(ParticleTypes.SMOKE, s.end.x, s.end.y, s.end.z, 2, 0.02, 0.02, 0.02, 0.01);
   }

   static float wrap(float f) {
      return Mth.wrapDegrees(f);
   }

   private static final class Shot {
      final LivingEntity shooter;
      final int bullet;
      final Vec3 origin;
      final Vec3 end;
      final double length;
      final double speed;
      final float damageMult;
      final boolean piercing;
      final boolean blockHit;
      final BlockPos block;
      double progress;
      final Set<Entity> hit = new HashSet<>();

      Shot(LivingEntity shooter, int bullet, Vec3 origin, Vec3 end, double speed, float damageMult, BlockHitResult bh) {
         this.shooter = shooter;
         this.bullet = bullet;
         this.origin = origin;
         this.end = end;
         this.length = origin.distanceTo(end);
         this.speed = speed;
         this.damageMult = damageMult;
         this.piercing = Bullets.tip(bullet).has(Bullets.Mod.PIERCING);
         this.blockHit = bh != null && bh.getType() == Type.BLOCK;
         this.block = this.blockHit ? bh.getBlockPos() : null;
      }
   }
}

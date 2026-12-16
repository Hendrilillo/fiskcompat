package com.hendrilillo.fiskcompat.content.weapon.archery;

import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.StatusEffects;
import com.hendrilillo.fiskcompat.entity.PowerProjectile;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.item.ModParticles;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class TrickArrowEntity extends AbstractArrow {
   private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(TrickArrowEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> CABLE_CUT = SynchedEntityData.defineId(TrickArrowEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(TrickArrowEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<String> HERO = SynchedEntityData.defineId(TrickArrowEntity.class, EntityDataSerializers.STRING);
   public float spinTime;
   public float prevSpinTime;
   public int fireworkAge;
   public int fireworkLife;
   private boolean horizontal;
   private int inGroundTicks;
   private int longLife;
   private BlockPos lastHitPos;

   public TrickArrowEntity(EntityType<? extends TrickArrowEntity> type, Level level) {
      super(type, level);
   }

   public static TrickArrowEntity shoot(ServerLevel level, LivingEntity shooter, ItemStack bow, ItemStack arrowItem, float power) {
      ArrowType t = TrickArrowItem.type(arrowItem);
      int n = t != ArrowType.TRIPLE && t != ArrowType.TRIPLE_EXPLOSIVE ? 1 : 3;
      double spread = t == ArrowType.TRIPLE ? 0.6 : 0.9;
      ItemStack item = arrowItem.copyWithCount(1);
      if (n == 3) {
         item = TrickArrowItem.setType(item, t.fired());
      }

      boolean var10000;
      label44: {
         if (DataStore.get(shooter, "fiskheroes:horizontal_bow") instanceof Boolean b && b) {
            var10000 = true;
            break label44;
         }

         var10000 = false;
      }

      boolean horizontal = var10000;
      TrickArrowEntity first = null;

      for (int i = 0; i < n; i++) {
         TrickArrowEntity a = new TrickArrowEntity((EntityType<? extends TrickArrowEntity>)FiskContent.TRICK_ARROW.get(), level);
         a.setup(shooter, bow, item.copy(), power, horizontal);
         if (i > 0) {
            Vec3 m = a.getDeltaMovement();
            a.setDeltaMovement(
               m.x + (level.random.nextDouble() - 0.5) * spread,
               m.y + (horizontal ? 0.0 : (level.random.nextDouble() - 0.5) * spread),
               m.z + (level.random.nextDouble() - 0.5) * spread
            );
         }

         level.addFreshEntity(a);
         if (first == null) {
            first = a;
         }
      }

      return first;
   }

   private void setup(LivingEntity shooter, ItemStack bow, ItemStack item, float power, boolean horizontal) {
      ArrowType t;
      label48: {
         t = TrickArrowItem.type(item);
         this.setOwner(shooter);
         this.entityData.set(TYPE, t.id);
         this.entityData.set(ITEM, item);
         ActiveHero h = ActiveHero.of(shooter);
         this.entityData.set(HERO, h == null ? "" : h.suitId);
         this.horizontal = horizontal;
         float yaw = shooter.getYRot();
         float pitch = shooter.getXRot();
         double x = shooter.getX() - (double)Mth.cos(yaw * (float) (Math.PI / 180.0)) * 0.16;
         double y = shooter.getEyeY() - 0.1;
         double z = shooter.getZ() - (double)Mth.sin(yaw * (float) (Math.PI / 180.0)) * 0.16;
         this.moveTo(x, y, z, yaw, pitch);
         float vel = power * 2.5F * t.velocity;
         this.shootFromRotation(shooter, pitch, yaw, 0.0F, vel, horizontal ? 0.5F : 1.0F);
         this.setBaseDamage(2.5);
         if (shooter instanceof Player p && p.getAbilities().instabuild) {
            this.pickup = Pickup.CREATIVE_ONLY;
            break label48;
         }

         this.pickup = Pickup.ALLOWED;
      }

      if (power >= 1.0F) {
         this.setCritArrow(true);
      }

      if (t == ArrowType.FIREWORK) {
         Fireworks fw = (Fireworks)TrickArrowItem.attached(item, shooter.registryAccess()).get(DataComponents.FIREWORKS);
         int flight = fw == null ? 1 : fw.flightDuration();
         this.fireworkLife = 10 * flight + this.random.nextInt(6) + this.random.nextInt(7);
      }

      if (bow != null && !bow.isEmpty() && this.level() instanceof ServerLevel sl) {
         int pow = enchant(sl, bow, Enchantments.POWER);
         if (pow > 0) {
            this.setBaseDamage(this.getBaseDamage() + (double)pow * 0.5 + 0.5);
         }

         if (enchant(sl, bow, Enchantments.FLAME) > 0) {
            this.igniteForSeconds(100.0F);
         }
      }
   }

   private static int enchant(ServerLevel sl, ItemStack s, ResourceKey<Enchantment> key) {
      return sl.registryAccess().lookup(Registries.ENCHANTMENT).flatMap(r -> r.get(key)).map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, s)).orElse(0);
   }

   protected void defineSynchedData(Builder b) {
      super.defineSynchedData(b);
      b.define(TYPE, 0);
      b.define(CABLE_CUT, false);
      b.define(ITEM, ItemStack.EMPTY);
      b.define(HERO, "");
   }

   public ArrowType type() {
      return ArrowType.byId((Integer)this.entityData.get(TYPE));
   }

   public void spend() {
      this.entityData.set(TYPE, ArrowType.NORMAL.id);
   }

   public ItemStack arrowItem() {
      return (ItemStack)this.entityData.get(ITEM);
   }

   public String hero() {
      return (String)this.entityData.get(HERO);
   }

   public boolean cableCut() {
      return (Boolean)this.entityData.get(CABLE_CUT);
   }

   public void setCableCut(boolean b) {
      this.entityData.set(CABLE_CUT, b);
   }

   public boolean inGround() {
      return this.inGround;
   }

   protected ItemStack getDefaultPickupItem() {
      return TrickArrowItem.make((Item)FiskContent.TRICK_ARROW_ITEM.get(), ArrowType.NORMAL, 1);
   }

   protected ItemStack getPickupItem() {
      ItemStack s = this.arrowItem().isEmpty() ? this.getDefaultPickupItem() : this.arrowItem().copyWithCount(1);
      return TrickArrowItem.setType(s, this.type());
   }

   protected double getDefaultGravity() {
      return this.type() == ArrowType.GLITCH ? 0.05 : (double)this.type().gravity;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putInt("ArrowId", this.type().id);
      tag.putBoolean("IsCableCut", this.cableCut());
      tag.putString("Hero", this.hero());
      if (!this.arrowItem().isEmpty()) {
         tag.put("ArrowItem", this.arrowItem().save(this.registryAccess()));
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.entityData.set(TYPE, tag.getInt("ArrowId"));
      this.setCableCut(tag.getBoolean("IsCableCut"));
      this.entityData.set(HERO, tag.getString("Hero"));
      if (tag.contains("ArrowItem")) {
         this.entityData.set(ITEM, ItemStack.parseOptional(this.registryAccess(), tag.getCompound("ArrowItem")));
      }
   }

   public void tick() {
      ArrowType t = this.type();
      if (t == ArrowType.GLITCH) {
         this.noPhysics = !this.inGround;
      }

      super.tick();
      this.prevSpinTime = this.spinTime;
      if (!this.inGround) {
         this.spinTime = this.spinTime + (float)this.getDeltaMovement().length();
      }

      Entity owner = this.getOwner();
      if (this.level().isClientSide) {
         if (!this.inGround && this.tickCount > 2) {
            this.trail(t);
         }
      } else {
         if (t == ArrowType.DETONATOR && this.inGround) {
            BlockPos at = this.blockPosition();
            if (this.level().hasNeighborSignal(at)
               || this.level().getBestNeighborSignal(at) > 0
               || this.lastHitPos != null && this.level().hasNeighborSignal(this.lastHitPos)) {
               this.level().explode(this, this.getX(), this.getY(), this.getZ(), 4.0F, ExplosionInteraction.TNT);
               this.discard();
               return;
            }
         }

         if (t == ArrowType.EXPL_PUFFERFISH && this.inGround) {
            this.inGroundTicks++;
            if (this.inGroundTicks == 1) {
               this.playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.0F, 1.0F);
            } else if (this.inGroundTicks > 30) {
               this.level().explode(this, this.getX(), this.getY(), this.getZ(), 1.5F, ExplosionInteraction.TNT);
               this.discard();
               return;
            }
         }

         if (t == ArrowType.FIREWORK && !this.inGround && this.fireworkLife > 0 && ++this.fireworkAge > this.fireworkLife) {
            this.fireworkTrigger(null);
            return;
         }
      }

      if (t.isGrapple() && !this.cableCut()) {
         if (owner != null && owner.isAlive()) {
            if (owner instanceof Player p) {
               this.grapple(p);
            }
         } else if (!this.level().isClientSide) {
            this.setCableCut(true);
         }

         if (t == ArrowType.VINE
            && this.inGround
            && !this.level().isClientSide
            && !this.cableCut()
            && this.random.nextInt(Math.max(100, 10)) == 0
            && this.random.nextInt(20) == 0) {
            this.setCableCut(true);
            this.level().playSound(null, p(owner), SoundEvents.VINE_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
         }
      }
   }

   private static BlockPos p(Entity e) {
      return e == null ? BlockPos.ZERO : e.blockPosition();
   }

   private void grapple(Player p) {
      ItemStack held = p.getMainHandItem();
      if (held.getItem() instanceof CompoundBowItem && !(p.getAttackAnim(1.0F) > 0.0F)) {
         if (this.inGround) {
            Vec3 dir = this.position().subtract(p.position()).normalize();
            dir = dir.scale((double)Math.min(this.distanceTo(p) / 4.0F, 1.0F) * 0.35);
            Vec3 m = p.getDeltaMovement();
            p.setDeltaMovement(m.x * 0.9 + dir.x, m.y * 0.9 + dir.y, m.z * 0.9 + dir.z);
            if (p.getDeltaMovement().y >= 0.0 || dir.y >= 0.0) {
               p.fallDistance = 0.0F;
            }

            p.hurtMarked = true;
         }
      } else {
         if (!this.level().isClientSide) {
            this.setCableCut(true);
            this.level().playSound(null, p.blockPosition(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
         }
      }
   }

   protected void tickDespawn() {
      ArrowType t = this.type();
      if (!t.isGrapple() && t != ArrowType.DETONATOR) {
         super.tickDespawn();
      } else {
         if (++this.longLife >= 6000) {
            this.discard();
         }
      }
   }

   private void trail(ArrowType t) {
      double x = this.getX();
      double y = this.getY();
      double z = this.getZ();
      switch (t) {
         case FIRE_CHARGE:
         case FIREBALL:
         case BLAZE:
            for (int i = 0; i < 2; i++) {
               this.level()
                  .addParticle(
                     ParticleTypes.FLAME,
                     x,
                     y,
                     z,
                     (this.random.nextDouble() * 2.0 - 1.0) * 0.1,
                     (this.random.nextDouble() * 2.0 - 1.0) * 0.1,
                     (this.random.nextDouble() * 2.0 - 1.0) * 0.1
                  );
            }
            break;
         case TORCH:
            this.level().addParticle(this.random.nextFloat() < 0.5F ? ParticleTypes.SMOKE : ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
            break;
         case PULSE:
            this.level().addParticle(new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 1.0F), x, y, z, 0.0, 0.0, 0.0);
            break;
         case ENDER_PEARL:
            this.level().addParticle(ParticleTypes.PORTAL, x, y, z, 0.0, 0.0, 0.0);
            break;
         case SLIME:
            this.level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SLIME_BALL)), x, y, z, 0.0, 0.0, 0.0);
      }
   }

   protected void onHitEntity(EntityHitResult hit) {
      ArrowType t = this.type();
      Entity target = hit.getEntity();
      switch (t) {
         case BOXING_GLOVE:
            this.boxingGlove(target);
            return;
         case DETONATOR:
            this.setDeltaMovement(this.getDeltaMovement().scale(-0.1));
            return;
         case GLITCH:
         default:
            double base = this.getBaseDamage();
            this.setBaseDamage(base * (double)t.damage);
            Vec3 at = hit.getLocation();
            super.onHitEntity(hit);
            this.setBaseDamage(base);
            this.afterImpact(t, at, null, target);
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      ArrowType t = this.type();
      if (t != ArrowType.GLITCH) {
         this.lastHitPos = hit.getBlockPos();
         float speed = (float)this.getDeltaMovement().length();
         if ((t == ArrowType.PUFFERFISH || t == ArrowType.EXPL_PUFFERFISH || t == ArrowType.SLIME) && speed > 0.25F) {
            BlockState st = this.level().getBlockState(hit.getBlockPos());
            Direction d = hit.getDirection();
            if (!st.getCollisionShape(this.level(), hit.getBlockPos()).isEmpty() && this.level().isEmptyBlock(hit.getBlockPos().relative(d))) {
               float k = t == ArrowType.SLIME ? 0.75F : 0.5F;
               Vec3 m = this.getDeltaMovement();
               this.setDeltaMovement(
                  m.x * (double)(1 - Math.abs(d.getStepX()) * 2) * (double)k,
                  m.y * (double)(1 - Math.abs(d.getStepY()) * 2) * (double)k,
                  m.z * (double)(1 - Math.abs(d.getStepZ()) * 2) * (double)k
               );
               this.shakeTime = 7;
               if (this.level().isClientSide) {
                  ItemStack ball = new ItemStack(t == ArrowType.SLIME ? Items.SLIME_BALL : Items.PUFFERFISH);

                  for (int i = 0; i < 20; i++) {
                     this.level()
                        .addParticle(
                           new ItemParticleOption(ParticleTypes.ITEM, ball),
                           hit.getLocation().x,
                           hit.getLocation().y,
                           hit.getLocation().z,
                           (this.random.nextDouble() * 2.0 - 1.0) * 0.1,
                           (this.random.nextDouble() * 2.0 - 1.0) * 0.1,
                           (this.random.nextDouble() * 2.0 - 1.0) * 0.1
                        );
                  }
               }

               this.playSound(t == ArrowType.SLIME ? SoundEvents.SLIME_SQUISH_SMALL : SoundEvents.PUFFER_FISH_FLOP, 1.0F, 1.0F);
               return;
            }
         }

         super.onHitBlock(hit);
         if (TrickArrowItem.noEntity(this.arrowItem()) && !this.level().isClientSide) {
            this.discard();
         } else {
            this.afterImpact(t, hit.getLocation(), hit, null);
         }
      }
   }

   protected void doPostHurtEffects(LivingEntity e) {
      super.doPostHurtEffects(e);
      if (!this.level().isClientSide) {
         switch (this.type()) {
            case FIRE_CHARGE:
               e.igniteForSeconds(5.0F);
               break;
            case FIREBALL:
               e.igniteForSeconds(3.0F);
               break;
            case BLAZE:
               e.igniteForSeconds(4.0F);
            case TORCH:
            case PULSE:
            case ENDER_PEARL:
            case BOXING_GLOVE:
            case DETONATOR:
            case GLITCH:
            default:
               break;
            case SLIME:
               if (this.random.nextDouble() < 0.75) {
                  e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
               }
               break;
            case CARROT:
               e.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0));
               break;
            case GROSS:
               e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 180, 0));
               break;
            case PHANTOM:
               StatusEffects.add(e, "disable_phasing", 1800);
               break;
            case TUTRIDIUM:
               StatusEffects.add(e, "tutridium", 300);
               break;
            case PUFFERFISH:
            case EXPL_PUFFERFISH:
               if (this.random.nextDouble() < 0.33) {
                  e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
               }
         }
      }
   }

   private void afterImpact(ArrowType t, Vec3 at, BlockHitResult block, Entity target) {
      boolean server = !this.level().isClientSide;
      Entity owner = this.getOwner();
      switch (t) {
         case FIRE_CHARGE:
            if (server && block != null) {
               BlockPos p = block.getBlockPos().relative(block.getDirection());
               if (this.griefing() && this.level().isEmptyBlock(p)) {
                  this.level().playSound(null, p, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, this.random.nextFloat() * 0.4F + 0.8F);
                  this.level().setBlockAndUpdate(p, BaseFireBlock.getState(this.level(), p));
               }

               this.spend();
            }
            break;
         case FIREBALL:
            if (server) {
               for (Entity e : this.level().getEntities(this, new AABB(at, at).inflate(2.5))) {
                  if (e != owner && e != target && e instanceof LivingEntity) {
                     double d = Math.sqrt(e.getBoundingBox().getCenter().distanceToSqr(at)) / 2.5;
                     if (!(d > 1.0) && e.hurt(this.damageSources().onFire(), Math.max(6.0F * (float)(1.0 - d), 1.0F))) {
                        e.igniteForSeconds(3.0F);
                     }
                  }
               }

               ((ServerLevel)this.level()).sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 100, 0.75, 0.75, 0.75, 0.05);
               ((ServerLevel)this.level()).sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
               this.level().playSound(null, at.x, at.y, at.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 0.9F);
               this.spend();
            }
         case BLAZE:
         case SLIME:
         case BOXING_GLOVE:
         case DETONATOR:
         case GLITCH:
         case CARROT:
         case GROSS:
         case PHANTOM:
         case TUTRIDIUM:
         case PUFFERFISH:
         case EXPL_PUFFERFISH:
         default:
            break;
         case TORCH:
            if (server && block != null) {
               BlockPos p = block.getBlockPos().relative(block.getDirection());
               Direction d = block.getDirection();
               if (this.griefing() && d != Direction.DOWN && this.level().getBlockState(p).canBeReplaced()) {
                  BlockState torch = d == Direction.UP
                     ? Blocks.TORCH.defaultBlockState()
                     : (BlockState)Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, d);
                  if (torch.canSurvive(this.level(), p)) {
                     this.level().setBlockAndUpdate(p, torch);
                     this.level().playSound(null, p, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
                     this.spend();
                  }
               }
            }
            break;
         case PULSE:
            if (server && block != null) {
               this.pulse(block.getBlockPos());
            }
            break;
         case ENDER_PEARL:
            if (server && owner instanceof ServerPlayer sp && sp.connection.isAcceptingMessages() && sp.level() == this.level()) {
               double x = at.x;
               double y = at.y;
               double z = at.z;
               if (block != null) {
                  Direction d = block.getDirection();
                  x += (double)d.getStepX() * 0.5;
                  z += (double)d.getStepZ() * 0.5;
                  if (d.getStepY() < 0) {
                     y -= (double)sp.getBbHeight();
                  }
               }

               if (sp.isPassenger()) {
                  sp.stopRiding();
               }

               sp.teleportTo(x, y, z);
               sp.fallDistance = 0.0F;
               sp.hurt(this.damageSources().fall(), 5.0F);
               ((ServerLevel)this.level()).sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY(), this.getZ(), 32, 0.5, 1.0, 0.5, 0.1);
               this.spend();
            }
            break;
         case EXPLOSIVE:
            if (server) {
               this.level().explode(owner, this.getX(), this.getY(), this.getZ(), 1.999F, ExplosionInteraction.TNT);
               this.discard();
            }
            break;
         case CACTUS:
            if (server) {
               int n = 20 + this.random.nextInt(2);
               DamageProfile prof = DamageProfile.of(
                  JsonParser.parseString("{\"damage\":1.5,\"types\":{\"CACTUS\":1,\"SHARP\":1},\"properties\":{\"REDUCE_KNOCKBACK\":0.75}}").getAsJsonObject()
               );
               Vec3 m = this.getDeltaMovement().scale(20.0);

               for (int i = 0; i < n && owner instanceof LivingEntity; i++) {
                  LivingEntity le = (LivingEntity)owner;
                  PowerProjectile s = PowerProjectile.shoot(le, PowerProjectile.Kind.SPIKE, prof);
                  s.setPos(this.getX(), this.getY(), this.getZ());
                  s.setDeltaMovement(
                     (this.random.nextDouble() * 2.0 - 1.0) * 0.2 + m.x * 0.0,
                     (this.random.nextDouble() * 2.0 - 1.0) * 0.2,
                     (this.random.nextDouble() * 2.0 - 1.0) * 0.2
                  );
                  this.level().addFreshEntity(s);
               }

               this.level().explode(owner, this.getX(), this.getY(), this.getZ(), 1.999F, ExplosionInteraction.TNT);
               this.discard();
            }
            break;
         case SMOKE_BOMB:
            if (server) {
               smokeExplosion((ServerLevel)this.level(), at);
               this.discard();
            }
            break;
         case VIAL:
            if (server) {
               this.vial(at);
               this.spend();
            }
            break;
         case FIREWORK:
            if (server) {
               this.setPos(at.x, at.y, at.z);
               this.fireworkTrigger(target);
            }
      }
   }

   private boolean griefing() {
      if (this.level() instanceof ServerLevel sl && sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         return true;
      }

      return false;
   }

   private void boxingGlove(Entity target) {
      Entity owner = this.getOwner();
      float speed = (float)this.getDeltaMovement().length();
      float dmg = (float)((double)speed * this.getBaseDamage() * (double)ArrowType.BOXING_GLOVE.damage);
      if (this.isCritArrow()) {
         dmg += (float)this.random.nextInt(Mth.ceil(dmg) / 2 + 2);
      }

      if (!this.level().isClientSide && dmg > 0.0F) {
         DamageSource src = this.damageSources().arrow(this, (Entity)(owner == null ? this : owner));
         if (this.isOnFire()) {
            target.igniteForSeconds(5.0F);
         }

         if (target.hurt(src, dmg) && target instanceof LivingEntity le) {
            this.doPostHurtEffects(le);
            if (speed > 0.0F) {
               double k = 1.2 / (double)speed;
               Vec3 m = this.getDeltaMovement();
               le.push(m.x * k, m.y * k, m.z * k);
            }
         }
      }

      this.playSound(SoundEvents.ARROW_HIT, 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
      this.setDeltaMovement(this.getDeltaMovement().scale(-0.1));
      this.setYRot(this.getYRot() + 180.0F);
      this.yRotO += 180.0F;
      this.spend();
      this.setBaseDamage(0.0);
      this.setCritArrow(false);
   }

   public static void smokeExplosion(ServerLevel level, Vec3 at) {
      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(2.5))) {
         if (ActiveHero.of(e) != null) {
            double d = Math.sqrt(e.distanceToSqr(at));
            StatusEffects.add(e, "stealth", Mth.ceil(100.0 + 60.0 * Math.max(0.0, 1.0 - d / 2.5)));
         }
      }

      level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 0.9F + level.random.nextFloat() * 0.2F);
      level.sendParticles((SimpleParticleType)ModParticles.BIG_SMOKE.get(), at.x, at.y, at.z, 120, 1.2, 0.8, 1.2, 0.02);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 200, 1.5, 1.0, 1.5, 0.05);
   }

   private void vial(Vec3 at) {
      ItemStack potion = TrickArrowItem.attached(this.arrowItem(), this.registryAccess());
      PotionContents pc = (PotionContents)potion.get(DataComponents.POTION_CONTENTS);
      if (pc != null) {
         for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.0, 2.0, 4.0))) {
            double d2 = this.distanceToSqr(e);
            if (!(d2 >= 16.0)) {
               double f = 1.0 - Math.sqrt(d2) / 4.0;

               for (MobEffectInstance mei : pc.getAllEffects()) {
                  Holder<MobEffect> eff = mei.getEffect();
                  if (((MobEffect)eff.value()).isInstantenous()) {
                     ((MobEffect)eff.value()).applyInstantenousEffect(this, this.getOwner(), e, mei.getAmplifier(), f);
                  } else {
                     int dur = (int)(f * (double)mei.getDuration() + 0.5);
                     if (dur > 20) {
                        e.addEffect(new MobEffectInstance(eff, dur, mei.getAmplifier(), mei.isAmbient(), mei.isVisible()), this);
                     }
                  }
               }
            }
         }

         this.level().levelEvent(2002, BlockPos.containing(at), pc.getColor());
         ItemStack copy = this.arrowItem().copy();
         TrickArrowItem.setAttached(copy, ItemStack.EMPTY, this.registryAccess());
         this.entityData.set(ITEM, copy);
      }
   }

   private void fireworkTrigger(Entity hit) {
      if (!this.level().isClientSide) {
         ItemStack rocket = TrickArrowItem.attached(this.arrowItem(), this.registryAccess());
         Fireworks fw = (Fireworks)rocket.get(DataComponents.FIREWORKS);
         int strength = 0;
         if (fw != null) {
            this.level().broadcastEntityEvent(this, (byte)17);
            strength = fw.explosions().isEmpty() ? 0 : 5 + fw.explosions().size() * 2;
         }

         float radius = 4.0F;

         for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate((double)radius))) {
            if (e instanceof Creeper c) {
               c.ignite();
            } else if (e != this.getOwner()) {
               double d = Math.sqrt(this.distanceToSqr(e)) / (double)radius;
               if (!(d > 1.0)) {
                  StatusEffects.add(e, "flashbang", (int)(60.0 * (1.0 - d)));
                  e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int)(60.0 * (1.0 - d)) + 20, 0));
                  if (strength > 0) {
                     e.hurt(this.damageSources().explosion(this, this.getOwner()), 2.0F + (float)strength * (float)(1.0 - d) / 2.0F);
                  }
               }
            }
         }

         this.discard();
      }
   }

   public void handleEntityEvent(byte id) {
      if (id == 17 && this.level().isClientSide) {
         ItemStack rocket = TrickArrowItem.attached(this.arrowItem(), this.registryAccess());
         Fireworks fw = (Fireworks)rocket.get(DataComponents.FIREWORKS);
         if (fw != null) {
            Vec3 m = this.getDeltaMovement();
            this.level().createFireworks(this.getX(), this.getY(), this.getZ(), m.x, m.y, m.z, fw.explosions());
         }
      } else {
         super.handleEntityEvent(id);
      }
   }

   private void pulse(BlockPos pos) {
      BlockState s = this.level().getBlockState(pos);
      Block b = s.getBlock();
      if (b instanceof TntBlock && this.griefing()) {
         TntBlock.explode(this.level(), pos);
         this.level().removeBlock(pos, false);
      } else if (b instanceof ButtonBlock btn) {
         btn.press(s, this.level(), pos, null);
      } else if (b instanceof LeverBlock lever) {
         lever.pull(s, this.level(), pos, null);
      } else if (b instanceof DoorBlock door) {
         door.setOpen(null, this.level(), s, pos, !(Boolean)s.getValue(DoorBlock.OPEN));
      } else if (!(b instanceof TrapDoorBlock) && !(b instanceof FenceGateBlock)) {
         this.level().updateNeighborsAt(pos, b);
      } else {
         BooleanProperty prop = BlockStateProperties.OPEN;
         this.level().setBlock(pos, (BlockState)s.setValue(prop, !(Boolean)s.getValue(prop)), 10);
      }
   }

   public void playerTouch(Player p) {
      ArrowType t = this.type();
      if (t != ArrowType.DETONATOR && t != ArrowType.EXPL_PUFFERFISH || p == this.getOwner()) {
         if (!t.isGrapple() || this.cableCut()) {
            super.playerTouch(p);
         }
      }
   }
}

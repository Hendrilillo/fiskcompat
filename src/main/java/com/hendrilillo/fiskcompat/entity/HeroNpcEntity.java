package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.hero.KeyState;
import com.hendrilillo.fiskcompat.item.MiniSuitItem;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.modifier.Repulsor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Un NPC que lleva un traje de los heropacks y usa sus poderes: pulsa las teclas del traje como haría un jugador,
 * apuntando a su objetivo. Puede ser enemigo (ataca a jugadores) o amigo (protege la zona donde lo pusiste).
 */
public class HeroNpcEntity extends PathfinderMob {
   private static final EntityDataAccessor<Boolean> HOSTILE = SynchedEntityData.defineId(HeroNpcEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   /** Teclas que parecen de ataque (por su nombre interno o el que se ve en pantalla). */
   private static final Pattern ATTACK = Pattern.compile(
      "(?i).*(beam|blast|shoot|shot|fire|laser|missile|rocket|gun|heat|repulsor|energy|projection|lightning|icicle|cryo|freez|spell|bolt|throw|punch|smash|slam|strike|attack|web|charge|unibeam|uni_beam|zap|bomb|grenade|arrow|claw|slash|kick|wave|burst|breath|scream|sonic|electr|plasma|nuke|explo|cannon|rifle|pistol|launch).*"
   );
   /** ...y teclas que nunca debe tocar (quitarse el traje, cambiar de tamaño, teletransportarse...). */
   private static final Pattern NEVER = Pattern.compile(
      "(?i).*(suit|mask|helmet|sentry|swap|mode|toggle|teleport|shape|size|shrink|grow|invis|cloak|stealth|open|close|summon|equip|deploy|reload|scan|night|hud|menu|tree|detransform|transform|untransform|portal|time|phase|intangib|sit|emote|dance|taunt|select|cycle|switch|drop).*"
   );
   private int keyTimer;
   private int keyCooldown = 40;
   private int heldMask;
   private int aggroTimer;
   /** Los villanos que salen solos desaparecen como los monstruos; los que pones tú se quedan. */
   private boolean natural;
   /** ¿El traje tiene algún ataque a distancia? (se mira cada poco) */
   private boolean hasRanged;

   public HeroNpcEntity(EntityType<? extends HeroNpcEntity> type, Level level) {
      super(type, level);
      this.setCanPickUpLoot(false);
      this.xpReward = 10;
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 30.0)
         .add(Attributes.MOVEMENT_SPEED, 0.3)
         .add(Attributes.ATTACK_DAMAGE, 3.0)
         .add(Attributes.FOLLOW_RANGE, 32.0);
   }

   protected void defineSynchedData(SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(HOSTILE, false);
   }

   public boolean isHostile() {
      return (Boolean)this.entityData.get(HOSTILE);
   }

   public void setHostile(boolean hostile) {
      this.entityData.set(HOSTILE, hostile);
      this.setTarget(null);
   }

   /** Viste al NPC con un traje entero. Devuelve false si el traje no existe. */
   public boolean dress(String suitId, float dropChance) {
      HeroDefinition def = HeroRegistry.get(SuitItem.baseHeroId(suitId));
      if (def == null) {
         return false;
      } else {
         SuitItem[] items = ModItems.suitItems();

         for (int i = 0; i < 4; i++) {
            ItemStack piece = items[i].create(suitId);
            this.setItemSlot(ARMOR[i], piece);
            this.setDropChance(ARMOR[i], piece.isEmpty() ? 0.0F : dropChance);
         }

         return true;
      }
   }

   public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(
      net.minecraft.world.level.ServerLevelAccessor level,
      net.minecraft.world.DifficultyInstance difficulty,
      net.minecraft.world.entity.MobSpawnType type,
      @Nullable net.minecraft.world.entity.SpawnGroupData data
   ) {
      if (type == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG) {
         // Del huevo sale un amigo sin traje que se queda por aquí: vístelo con clic derecho
         this.restrictTo(this.blockPosition(), 12);
         this.setPersistenceRequired();
      }

      return super.finalizeSpawn(level, difficulty, type, data);
   }

   public void markNatural() {
      this.natural = true;
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(1, new FloatGoal(this));
      this.goalSelector.addGoal(2, new HeroNpcEntity.KeepDistanceGoal());
      this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true) {
         public boolean canUse() {
            LivingEntity t = HeroNpcEntity.this.getTarget();
            return super.canUse() && (!HeroNpcEntity.this.hasRanged || t != null && HeroNpcEntity.this.distanceTo(t) < 4.0F);
         }

         public boolean canContinueToUse() {
            LivingEntity t = HeroNpcEntity.this.getTarget();
            return super.canContinueToUse() && (!HeroNpcEntity.this.hasRanged || t != null && HeroNpcEntity.this.distanceTo(t) < 5.0F);
         }
      });
      this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
      this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8) {
         public boolean canUse() {
            // Los amigos se quedan cerca de donde los pusiste
            return (HeroNpcEntity.this.isHostile() || HeroNpcEntity.this.natural) && super.canUse();
         }
      });
      this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
      this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true, e -> this.isHostile()));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal(this, HeroNpcEntity.class, 10, true, false, e -> e instanceof HeroNpcEntity o && o.isHostile() != this.isHostile()));
      this.targetSelector.addGoal(4, new NearestAttackableTargetGoal(this, IronGolem.class, 10, true, false, e -> this.isHostile()));
      this.targetSelector.addGoal(4, new NearestAttackableTargetGoal(this, AbstractVillager.class, 10, true, false, e -> this.isHostile()));
      this.targetSelector.addGoal(5, new NearestAttackableTargetGoal(this, Mob.class, 10, true, false, e -> !this.isHostile() && e instanceof Enemy && !(e instanceof HeroNpcEntity)));
   }

   public boolean isAlliedTo(Entity other) {
      return other instanceof HeroNpcEntity o && o.isHostile() == this.isHostile() || super.isAlliedTo(other);
   }

   public boolean canAttack(LivingEntity target) {
      if (target instanceof Player p && (p.isCreative() || p.isSpectator())) {
         return false;
      } else {
         return !this.isAlliedTo(target) && super.canAttack(target);
      }
   }

   public Component getName() {
      if (this.hasCustomName()) {
         return super.getName();
      } else {
         ActiveHero hero = ActiveHero.of(this);
         return (Component)(hero != null ? Component.literal(hero.def.plainName()) : super.getName());
      }
   }

   public boolean isFlying() {
      return DataStore.get(this, "fiskheroes:flying") instanceof Boolean b && b;
   }

   private boolean canFly(ActiveHero hero) {
      return hero.hasModifier("fiskheroes:controlled_flight") || hero.hasModifier("fiskheroes:propelled_flight") || hero.hasModifier("fiskheroes:levitation");
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.isAlive()) {
         ActiveHero hero = ActiveHero.of(this);
         LivingEntity target = this.getTarget();
         if (target != null && !target.isAlive()) {
            this.setTarget(null);
            target = null;
         }

         this.aggroTimer = target != null ? 40 : Math.max(0, this.aggroTimer - 1);
         if (hero != null && this.tickCount % 20 == 0) {
            this.hasRanged = this.rangedSlots(hero, JSEntity.of(this)).size() > 0 || hero.enabledModifier(JSEntity.of(this), "fiskheroes:repulsor_blast") != null;
         }

         if (hero != null) {
            this.useAbilities(hero, target);
            this.flight(hero, target);
         }

         HeroTicker.tickEntity(this);
      }
   }

   /** Mira al objetivo y "pulsa" de vez en cuando una tecla de ataque del traje, manteniéndola un rato. */
   private void useAbilities(ActiveHero hero, @Nullable LivingEntity target) {
      boolean fighting = target != null && this.distanceTo(target) < 28.0F && this.hasLineOfSight(target);
      if (this.keyTimer > 0) {
         this.keyTimer--;
         if (fighting) {
            this.aimAt(target);
            // Mientras "apunta", también hace clic: muchos trajes disparan con la tecla + clic
            int mask = this.heldMask | (this.keyTimer % 10 < 5 ? KeyState.ATTACK : 0);
            KeyState.set(this, mask);
            if (this.keyTimer % 10 == 0) {
               JSEntity js = JSEntity.of(this);
               ModifierEntry rep = hero.enabledModifier(js, "fiskheroes:repulsor_blast");
               if (rep != null) {
                  Repulsor.fire(this, rep);
               }
            }
         }

         if (this.keyTimer == 0 || !fighting) {
            this.release();
         }
      } else if (this.keyCooldown > 0) {
         this.keyCooldown--;
      } else if (fighting) {
         JSEntity js = JSEntity.of(this);
         List<Integer> slots = this.rangedSlots(hero, js);

         ModifierEntry repulsor = hero.enabledModifier(js, "fiskheroes:repulsor_blast");
         this.hasRanged = !slots.isEmpty() || repulsor != null;
         if (slots.isEmpty() && repulsor == null) {
            this.keyCooldown = 40;
            return;
         }

         this.aimAt(target);
         if (repulsor != null && (slots.isEmpty() || this.random.nextInt(3) == 0)) {
            Repulsor.fire(this, repulsor);
            this.keyCooldown = 15 + this.random.nextInt(25);
         } else {
            int slot = slots.get(this.random.nextInt(slots.size()));
            this.heldMask = KeyState.abilityBit(slot);
            KeyState.set(this, this.heldMask);
            HeroTicker.onKeysPressed(this, this.heldMask);
            this.keyTimer = 15 + this.random.nextInt(35);
         }
      } else {
         this.keyCooldown = 10;
      }

      DataStore.set(this, "fiskheroes:aiming", this.aggroTimer > 0 && fighting);
   }

   private List<Integer> rangedSlots(ActiveHero hero, JSEntity js) {
      List<Integer> slots = new ArrayList<>();

      for (int slot = 1; slot <= 5; slot++) {
         for (String key : hero.keysInSlot(js, slot)) {
            HeroDefinition.KeyBind kb = hero.def.keyBinds().get(key);
            String text = key + " " + (kb != null && kb.name() != null ? kb.name() : "");
            if (ATTACK.matcher(text).matches() && !NEVER.matcher(text).matches()) {
               slots.add(slot);
               break;
            }
         }
      }

      return slots;
   }

   private void release() {
      if (this.heldMask != 0) {
         KeyState.set(this, 0);
         this.heldMask = 0;
         this.keyCooldown = 30 + this.random.nextInt(60);
      }
   }

   private void aimAt(LivingEntity target) {
      double dx = target.getX() - this.getX();
      double dy = target.getEyeY() - 0.2 - this.getEyeY();
      double dz = target.getZ() - this.getZ();
      double h = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
      float pitch = (float)(-(Mth.atan2(dy, h) * (180.0 / Math.PI)));
      this.setYRot(yaw);
      this.yBodyRot = yaw;
      this.yHeadRot = yaw;
      this.setXRot(pitch);
      this.getLookControl().setLookAt(target, 30.0F, 30.0F);
   }

   /** Si el traje vuela, despega cuando el objetivo está lejos o en alto, y se queda a unos bloques por encima. */
   private void flight(ActiveHero hero, @Nullable LivingEntity target) {
      boolean flying = this.isFlying();
      if (!flying && target != null && canFly(hero) && (target.getY() - this.getY() > 3.0 || this.distanceTo(target) > 14.0 || this.getNavigation().isStuck())) {
         DataStore.set(this, "fiskheroes:flying", true);
         this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.6, 0.0));
         flying = true;
      } else if (flying && (target == null || !canFly(hero)) && this.aggroTimer == 0) {
         DataStore.set(this, "fiskheroes:flying", false);
         flying = false;
      }

      if (flying) {
         Vec3 v = this.getDeltaMovement();
         if (target != null) {
            Vec3 t = target.position().add(0.0, (double)target.getBbHeight() + 2.0, 0.0);
            Vec3 d = this.position().subtract(t);
            double dist = d.length();
            Vec3 want = dist > 0.001 ? t.add(d.scale(Math.min(dist, 6.0) / dist)) : t;
            Vec3 go = want.subtract(this.position());
            double len = go.length();
            if (len > 0.5) {
               v = v.add(go.scale(Math.min(0.07, len * 0.02) / len));
            }
         } else {
            v = v.add(0.0, -0.04, 0.0);
         }

         this.setDeltaMovement(v.scale(0.9));
         this.fallDistance = 0.0F;
      }
   }

   /** Con ataques a distancia: acercarse hasta unos 10 bloques, pararse y disparar (como un esqueleto). */
   private final class KeepDistanceGoal extends net.minecraft.world.entity.ai.goal.Goal {
      private int repath;

      KeepDistanceGoal() {
         this.setFlags(java.util.EnumSet.of(net.minecraft.world.entity.ai.goal.Goal.Flag.MOVE, net.minecraft.world.entity.ai.goal.Goal.Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity t = HeroNpcEntity.this.getTarget();
         return HeroNpcEntity.this.hasRanged && t != null && t.isAlive() && HeroNpcEntity.this.distanceTo(t) >= 4.0F;
      }

      public void tick() {
         LivingEntity t = HeroNpcEntity.this.getTarget();
         if (t != null) {
            HeroNpcEntity.this.getLookControl().setLookAt(t, 30.0F, 30.0F);
            double d = (double)HeroNpcEntity.this.distanceTo(t);
            boolean see = HeroNpcEntity.this.hasLineOfSight(t);
            if (HeroNpcEntity.this.isFlying()) {
               return;
            }

            if (d > 11.0 || !see) {
               if (--this.repath <= 0) {
                  this.repath = 10;
                  HeroNpcEntity.this.getNavigation().moveTo(t, 1.0);
               }
            } else {
               HeroNpcEntity.this.getNavigation().stop();
               if (d < 6.0) {
                  // Muy cerca: un paso atrás
                  Vec3 away = HeroNpcEntity.this.position().subtract(t.position()).normalize();
                  HeroNpcEntity.this.getMoveControl().setWantedPosition(HeroNpcEntity.this.getX() + away.x * 3.0, HeroNpcEntity.this.getY(), HeroNpcEntity.this.getZ() + away.z * 3.0, 0.9);
               }
            }
         }
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }
   }

   public void travel(Vec3 input) {
      if (this.isFlying() && this.isControlledByLocalInstance()) {
         this.moveRelative(this.getSpeed() * 0.4F, input);
         this.move(MoverType.SELF, this.getDeltaMovement());
         this.calculateEntityAnimation(false);
      } else {
         super.travel(input);
      }
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      ActiveHero hero = ActiveHero.of(this);
      return hero == null && super.causeFallDamage(distance, multiplier, source);
   }

   /**
    * Clic derecho con una pieza de traje o un traje en miniatura: se la pones. Agachado con la mano vacía: cambia
    * entre amigo y enemigo. Con la mano vacía: le quitas el traje (solo a los que pusiste tú, en creativo o si es amigo).
    */
   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else {
         ItemStack held = player.getMainHandItem();
         if (this.level().isClientSide) {
            return held.getItem() instanceof SuitItem || held.getItem() instanceof MiniSuitItem || held.isEmpty() ? InteractionResult.SUCCESS : InteractionResult.PASS;
         } else if (this.isHostile() && !player.isCreative()) {
            return InteractionResult.PASS;
         } else if (held.getItem() instanceof SuitItem si) {
            EquipmentSlot slot = ARMOR[si.pieceIndex()];
            ItemStack old = this.getItemBySlot(slot);
            this.setItemSlot(slot, held.copyWithCount(1));
            this.setDropChance(slot, 2.0F);
            if (!player.isCreative()) {
               held.shrink(1);
            }

            if (!old.isEmpty() && !player.getInventory().add(old)) {
               player.drop(old, false);
            }

            return InteractionResult.SUCCESS;
         } else if (held.getItem() instanceof MiniSuitItem) {
            String id = MiniSuitItem.suitId(held);
            if (id != null) {
               this.giveBackArmor(player);
               this.dress(id, 2.0F);
               if (!player.isCreative()) {
                  held.shrink(1);
               }
            }

            return InteractionResult.SUCCESS;
         } else if (held.isEmpty() && player.isShiftKeyDown()) {
            this.setHostile(!this.isHostile());
            player.displayClientMessage(
               Component.translatable(this.isHostile() ? "msg.fiskcompat.npc.enemy" : "msg.fiskcompat.npc.friend", new Object[]{this.getName()}), true
            );
            return InteractionResult.SUCCESS;
         } else if (held.isEmpty()) {
            this.giveBackArmor(player);
            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.PASS;
         }
      }
   }

   private void giveBackArmor(Player player) {
      for (EquipmentSlot s : ARMOR) {
         ItemStack mine = this.getItemBySlot(s);
         if (!mine.isEmpty()) {
            this.setItemSlot(s, ItemStack.EMPTY);
            if (this.getDropChance(s) >= 1.0F || player.isCreative()) {
               if (!player.isCreative() && !player.getInventory().add(mine)) {
                  player.drop(mine, false);
               }
            }
         }
      }
   }

   private float getDropChance(EquipmentSlot s) {
      return this.armorDropChances[s.getIndex()];
   }

   public boolean removeWhenFarAway(double dist) {
      return this.natural;
   }

   public boolean requiresCustomPersistence() {
      return !this.natural || super.requiresCustomPersistence();
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("Hostile", this.isHostile());
      tag.putBoolean("Natural", this.natural);
      tag.putBoolean("Flying", this.isFlying());
      if (this.hasRestriction()) {
         BlockPos p = this.getRestrictCenter();
         tag.putIntArray("Home", new int[]{p.getX(), p.getY(), p.getZ(), (int)this.getRestrictRadius()});
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.setHostile(tag.getBoolean("Hostile"));
      this.natural = tag.getBoolean("Natural");
      DataStore.set(this, "fiskheroes:flying", tag.getBoolean("Flying"));
      int[] home = tag.getIntArray("Home");
      if (home.length == 4) {
         this.restrictTo(new BlockPos(home[0], home[1], home[2]), home[3]);
      }
   }

   /** Para el comando y el huevo: un NPC listo en esa posición. */
   public static HeroNpcEntity spawn(net.minecraft.server.level.ServerLevel level, Vec3 pos, @Nullable String suitId, boolean hostile, float dropChance) {
      HeroNpcEntity npc = ((EntityType<HeroNpcEntity>)ModEntities.HERO_NPC.get()).create(level);
      if (npc == null) {
         return null;
      } else {
         npc.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360.0F, 0.0F);
         npc.setHostile(hostile);
         if (suitId != null) {
            npc.dress(suitId, dropChance);
         }

         if (!hostile) {
            npc.restrictTo(BlockPos.containing(pos), 12);
         }

         npc.setPersistenceRequired();
         level.addFreshEntity(npc);
         return npc;
      }
   }

   public static String describe(String suitId) {
      HeroDefinition def = HeroRegistry.get(SuitItem.baseHeroId(suitId.toLowerCase(Locale.ROOT)));
      return def == null ? suitId : def.plainName();
   }
}

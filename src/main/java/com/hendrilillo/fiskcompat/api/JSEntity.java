package com.hendrilillo.fiskcompat.api;

import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.StatusEffects;
import com.hendrilillo.fiskcompat.entity.SentryEntity;
import com.hendrilillo.fiskcompat.entity.TentacleEntity;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.js.Dummy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class JSEntity {
   public static float partialTicks = 1.0F;
   protected final Entity entity;

   public JSEntity(Entity entity) {
      this.entity = entity;
   }

   public static JSEntity of(Entity e) {
      return new JSEntity(e);
   }

   public Entity mc() {
      return this.entity;
   }

   private LivingEntity living() {
      return this.entity instanceof LivingEntity l ? l : null;
   }

   public boolean exists() {
      return this.entity != null;
   }

   public String type() {
      if (this.entity instanceof Player) {
         return "PLAYER";
      } else if (this.entity instanceof ArmorStand) {
         return "DISPLAY";
      } else {
         return this.entity instanceof LivingEntity ? "LIVING" : "ENTITY";
      }
   }

   public boolean is(String t) {
      return switch (t) {
         case "PLAYER" -> this.entity instanceof Player;
         case "DISPLAY" -> this.entity instanceof ArmorStand;
         case "LIVING" -> this.entity instanceof LivingEntity;
         case "TENTACLE" -> this.entity instanceof TentacleEntity;
         default -> false;
      };
   }

   public JSEntity getCaster() {
      if (this.entity instanceof TentacleEntity t && t.getCaster() != null) {
         return of(t.getCaster());
      }

      return null;
   }

   public int getIndex() {
      return this.entity instanceof TentacleEntity t ? t.getIndex() : 0;
   }

   public double getGrabTimer() {
      return this.entity instanceof TentacleEntity t ? (double)t.grabTimer(partialTicks) : 0.0;
   }

   public double getStrikeTimer() {
      return this.entity instanceof TentacleEntity t ? (double)t.strikeTimer(partialTicks) : 0.0;
   }

   public JSEntity as(String t) {
      return this;
   }

   public JSWorld world() {
      return JSWorld.wrap(this.entity.level());
   }

   public JSItem getEquipmentInSlot(int slot) {
      LivingEntity l = this.living();
      if (l == null) {
         return new JSItem(ItemStack.EMPTY);
      } else {
         return new JSItem(switch (slot) {
            case 0 -> l.getMainHandItem();
            case 1 -> l.getItemBySlot(EquipmentSlot.FEET);
            case 2 -> l.getItemBySlot(EquipmentSlot.LEGS);
            case 3 -> l.getItemBySlot(EquipmentSlot.CHEST);
            case 4 -> l.getItemBySlot(EquipmentSlot.HEAD);
            default -> ItemStack.EMPTY;
         });
      }
   }

   public final JSItem getWornHelmet() {
      return this.getEquipmentInSlot(4);
   }

   public final JSItem getWornChestplate() {
      return this.getEquipmentInSlot(3);
   }

   public final JSItem getWornLeggings() {
      return this.getEquipmentInSlot(2);
   }

   public final JSItem getWornBoots() {
      return this.getEquipmentInSlot(1);
   }

   public JSItem getHeldItem() {
      return this.getEquipmentInSlot(0);
   }

   public boolean hasPotionEffect(int id) {
      return false;
   }

   public boolean hasStatusEffect(String id) {
      if (!id.equals("fiskheroes:eternium") && !id.equals("eternium")) {
         return StatusEffects.has(this.entity, id);
      } else {
         if (DataStore.get(this.entity, "fiskcompat:eternium_weakness") instanceof Number n && n.intValue() > 0) {
            return true;
         }

         return false;
      }
   }

   public double getHealth() {
      return this.living() != null ? (double)this.living().getHealth() : 0.0;
   }

   public double getMaxHealth() {
      return this.living() != null ? (double)this.living().getMaxHealth() : 0.0;
   }

   public double getAbsorptionAmount() {
      return this.living() != null ? (double)this.living().getAbsorptionAmount() : 0.0;
   }

   public int getAir() {
      return this.entity.getAirSupply();
   }

   public boolean isChild() {
      return this.living() != null && this.living().isBaby();
   }

   public boolean isSneaking() {
      return this.entity.isShiftKeyDown();
   }

   public boolean isSprinting() {
      return this.entity.isSprinting();
   }

   public boolean isBurning() {
      return this.entity.isOnFire();
   }

   public boolean isOnGround() {
      return this.entity.onGround();
   }

   public boolean isAlive() {
      return this.entity.isAlive();
   }

   public boolean isInvulnerable() {
      return this.entity.isInvulnerable();
   }

   public boolean isInWater() {
      return this.entity.isInWater();
   }

   public boolean isWet() {
      return this.entity.isInWaterRainOrBubble();
   }

   public boolean isPunching() {
      return this.living() != null && this.living().swinging;
   }

   public boolean isWearingFullSuit() {
      LivingEntity l = this.living();
      if (l == null) {
         return false;
      } else {
         String hero = SuitItem.heroId(l.getItemBySlot(EquipmentSlot.CHEST));
         return hero != null;
      }
   }

   public boolean isLivingEntity() {
      return this.entity instanceof LivingEntity;
   }

   public boolean isDisplayStand() {
      return this.entity instanceof ArmorStand;
   }

   public boolean isBookPlayer() {
      return false;
   }

   public boolean isCreativeMode() {
      if (this.entity instanceof Player p && p.isCreative()) {
         return true;
      }

      return false;
   }

   public int getFoodLevel() {
      return this.entity instanceof Player p ? p.getFoodData().getFoodLevel() : 20;
   }

   public float getFoodSaturation() {
      return this.entity instanceof Player p ? p.getFoodData().getSaturationLevel() : 0.0F;
   }

   public int getExperience() {
      return this.entity instanceof Player p ? p.totalExperience : 0;
   }

   public int getExperienceLevel() {
      return this.entity instanceof Player p ? p.experienceLevel : 0;
   }

   public boolean isUsingItem() {
      return this.living() != null && this.living().isUsingItem();
   }

   public boolean isBlocking() {
      return this.living() != null && this.living().isBlocking();
   }

   public boolean isInControlPoint() {
      return false;
   }

   public void addChatMessage(Object msg) {
      if (this.entity instanceof Player p && !p.level().isClientSide) {
         p.sendSystemMessage(Component.literal(String.valueOf(msg)));
      }
   }

   public boolean isStatic() {
      return this.entity instanceof ArmorStand;
   }

   public String getDisplayType() {
      return this.entity instanceof ArmorStand ? "DISPLAY_STAND" : "";
   }

   public boolean isInGui() {
      return false;
   }

   public boolean isSkinShown() {
      return false;
   }

   public boolean isPlayer() {
      return this.entity instanceof Player;
   }

   public JSEntity asPlayer() {
      return this;
   }

   public boolean isArthropod() {
      return false;
   }

   public boolean isUndead() {
      return this.living() != null && this.living().isInvertedHealAndHarm();
   }

   public boolean canSee(JSEntity other) {
      return this.living() != null && other != null && this.living().hasLineOfSight(other.entity);
   }

   public String getName() {
      return this.entity.getName().getString();
   }

   public String getUUID() {
      return this.entity.getStringUUID();
   }

   public String getEntityName() {
      return this.entity instanceof SentryEntity ? "fiskheroes.IronMan" : BuiltInRegistries.ENTITY_TYPE.getKey(this.entity.getType()).toString();
   }

   public int ticksExisted() {
      return this.entity.tickCount;
   }

   public double posX() {
      return this.entity.getX();
   }

   public double posY() {
      return this.entity.getY();
   }

   public double posZ() {
      return this.entity.getZ();
   }

   public double eyeHeight() {
      return (double)this.entity.getEyeHeight();
   }

   public JSVector.Vec3 pos() {
      return vec(this.entity.position());
   }

   public JSVector.Vec3 eyePos() {
      return vec(this.entity.getEyePosition());
   }

   public double motionX() {
      return this.entity.getDeltaMovement().x;
   }

   public double motionY() {
      return this.entity.getDeltaMovement().y;
   }

   public double motionZ() {
      return this.entity.getDeltaMovement().z;
   }

   public JSVector.Vec3 motion() {
      return vec(this.entity.getDeltaMovement());
   }

   public JSVector.Vec3 motionInterpolated() {
      return vec(new Vec3(this.entity.getX() - this.entity.xo, this.entity.getY() - this.entity.yo, this.entity.getZ() - this.entity.zo));
   }

   public double rotPitch() {
      return (double)this.entity.getXRot();
   }

   public double rotYaw() {
      return (double)this.entity.getYRot();
   }

   public double rotBodyYaw() {
      return this.living() != null ? (double)this.living().yBodyRot : (double)this.entity.getYRot();
   }

   public double rotBodyYawInterpolated() {
      return this.living() != null ? (double)Mth.rotLerp(partialTicks, this.living().yBodyRotO, this.living().yBodyRot) : this.rotYaw();
   }

   public JSVector.Vec2 rotation() {
      return new JSVector.Vec2((double)this.entity.getYRot(), (double)this.entity.getXRot());
   }

   public JSVector.Vec2 rotationInterpolated() {
      return new JSVector.Vec2((double)this.entity.getViewYRot(partialTicks), (double)this.entity.getViewXRot(partialTicks));
   }

   public JSVector.Vec3 getLookVector() {
      return vec(this.entity.getLookAngle());
   }

   public double getPunchTimer() {
      return this.living() != null ? (double)this.living().attackAnim : 0.0;
   }

   public double getPunchTimerInterpolated() {
      return this.living() != null ? (double)this.living().getAttackAnim(partialTicks) : 0.0;
   }

   public Object getData(String name) {
      if (name.equals("fiskheroes:teleport_dest")) {
         return this.entity instanceof LivingEntity le ? com.hendrilillo.fiskcompat.power.Stealth.dest(le) : JSCoords.EMPTY;
      } else if (!name.equals("fiskheroes:equipped_quiver")) {
         return DataStore.get(this.entity, name);
      } else {
         if (DataStore.get(this.entity, "fiskcompat:quiver_slot") instanceof Number n && n.intValue() >= 0) {
            return n;
         }

         return null;
      }
   }

   public Object getInterpolatedData(String name) {
      return DataStore.getInterpolated(this.entity, name, partialTicks);
   }

   public Object getDataOrDefault(String name, Object def) {
      Object v = DataStore.get(this.entity, name);
      return v == null ? def : v;
   }

   public Object getInterpolatedDataOrDefault(String name, Object def) {
      Object v = DataStore.getInterpolated(this.entity, name, partialTicks);
      return v == null ? def : v;
   }

   public double loop(double ticks) {
      double t = (double)((float)this.entity.tickCount + partialTicks);
      return t % ticks / ticks;
   }

   public void playSound(String sound, double volume, double pitch) {
      if (!this.entity.level().isClientSide && !this.entity.isSilent()) {
         ResourceLocation rl = LegacySounds.map(sound);
         if (rl != null) {
            this.entity
               .level()
               .playSound(
                  null,
                  this.entity.getX(),
                  this.entity.getY(),
                  this.entity.getZ(),
                  SoundEvent.createVariableRangeEvent(rl),
                  this.entity.getSoundSource(),
                  (float)volume,
                  (float)pitch
               );
         }
      }
   }

   public Object team() {
      return new Dummy("team");
   }

   public void hurt(Object hero, String type, String deathMessage, float amount) {
      if (!this.entity.level().isClientSide) {
         this.entity.hurt(this.entity.damageSources().generic(), amount);
      }
   }

   public void hurtByAttacker(Object hero, String type, String deathMessage, float amount, JSEntity attacker) {
      if (!this.entity.level().isClientSide) {
         Entity a = attacker == null ? null : attacker.entity;
         DamageSource src = a instanceof Player p
            ? this.entity.damageSources().playerAttack(p)
            : (a instanceof LivingEntity l ? this.entity.damageSources().mobAttack(l) : this.entity.damageSources().generic());
         if (a != this.entity) {
            this.entity.hurt(src, amount);
         }
      }
   }

   private static JSVector.Vec3 vec(Vec3 v) {
      return new JSVector.Vec3(v.x, v.y, v.z);
   }

   @Override
   public boolean equals(Object o) {
      if (o instanceof JSEntity e && e.entity == this.entity) {
         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      return System.identityHashCode(this.entity);
   }
}

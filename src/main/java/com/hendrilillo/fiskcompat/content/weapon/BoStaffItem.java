package com.hendrilillo.fiskcompat.content.weapon;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

public class BoStaffItem extends FiskSwordItem {
   private static boolean sweeping;

   public BoStaffItem() {
      super(5.0F, 800, false, -2.6F);
   }

   public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
      return ability != ItemAbilities.SWORD_SWEEP && super.canPerformAction(stack, ability);
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      boolean r = super.hurtEnemy(stack, target, attacker);
      if (!sweeping && !attacker.level().isClientSide) {
         sweeping = true;

         try {
            float w = attacker.getBbWidth() * 2.0F;
            Vec3 back = Vec3.directionFromRotation(0.0F, attacker.getYRot()).scale(-0.2);
            AABB box = new AABB((double)(-w), 0.0, (double)(-w), (double)w, (double)attacker.getBbHeight(), (double)w)
               .move(attacker.getX() + back.x, attacker.getY(), attacker.getZ() + back.z);
            float damage = (float)attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
            boolean crit = attacker.fallDistance > 0.0F
               && !attacker.onGround()
               && !attacker.onClimbable()
               && !attacker.isInWater()
               && attacker.getVehicle() == null;
            if (crit) {
               damage *= 1.5F;
            }

            DamageSource src = attacker instanceof Player p ? attacker.damageSources().playerAttack(p) : attacker.damageSources().mobAttack(attacker);
            int knockback = attacker.isSprinting() ? 1 : 0;

            for (LivingEntity e : attacker.level().getEntitiesOfClass(LivingEntity.class, box)) {
               if (e != attacker && e != target && e.isPickable() && !e.isAlliedTo(attacker) && e.hurt(src, damage) && knockback > 0) {
                  e.knockback((double)knockback * 0.5, attacker.getX() - e.getX(), attacker.getZ() - e.getZ());
               }
            }
         } finally {
            sweeping = false;
         }

         return r;
      } else {
         return r;
      }
   }
}

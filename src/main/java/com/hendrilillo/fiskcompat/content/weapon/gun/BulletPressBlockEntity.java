package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.content.FiskContent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class BulletPressBlockEntity extends BlockEntity {
   public float pressAmount;
   public float prevPressAmount;
   private boolean pressing;

   public BulletPressBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)FiskContent.BULLET_PRESS_BE.get(), pos, state);
   }

   public void press() {
      this.pressing = true;
      if (this.level != null && !this.level.isClientSide) {
         this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, 0);
      }
   }

   public boolean triggerEvent(int id, int param) {
      if (id == 1) {
         this.pressing = true;
         return true;
      } else {
         return super.triggerEvent(id, param);
      }
   }

   void tick() {
      this.prevPressAmount = this.pressAmount;
      if (this.pressing) {
         this.pressing = false;
         this.pressAmount = 1.0F;
         if (this.level == null) {
            return;
         }

         this.level
            .playSound(
               null,
               this.worldPosition,
               SoundEvent.createVariableRangeEvent(ResourceLocation.parse("fiskheroes:block.bulletpress.press")),
               SoundSource.BLOCKS,
               0.5F,
               1.0F / (this.level.random.nextFloat() * 0.1F + 0.9F)
            );
         if (!this.level.isClientSide) {
            AABB box = new AABB(
                  (double)this.worldPosition.getX(),
                  (double)this.worldPosition.getY() + 0.28125,
                  (double)this.worldPosition.getZ(),
                  (double)(this.worldPosition.getX() + 1),
                  (double)(this.worldPosition.getY() + 1),
                  (double)(this.worldPosition.getZ() + 1)
               )
               .deflate(0.1875, 0.0, 0.1875);

            for (LivingEntity e : this.level.getEntitiesOfClass(LivingEntity.class, box)) {
               e.hurt(this.level.damageSources().cramming(), 3.0F);
            }
         }
      } else if (this.pressAmount > 0.0F) {
         this.pressAmount = Math.max(0.0F, this.pressAmount - 0.1F);
      }
   }
}

package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class GrapplingGunItem extends Item implements GunLike {
   public GrapplingGunItem() {
      super(new Properties().durability(256));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
      ItemStack stack = p.getItemInHand(hand);
      if (!ActiveHero.hasPermission(p, "USE_GRAPPLING_GUN")) {
         return InteractionResultHolder.pass(stack);
      } else {
         if (DataStore.get(p, "fiskheroes:gliding") instanceof Boolean g && g) {
            return InteractionResultHolder.pass(stack);
         }

         if (!level.isClientSide) {
            for (GrapplingHookEntity h : level.getEntitiesOfClass(GrapplingHookEntity.class, p.getBoundingBox().inflate(80.0), x -> x.getOwner() == p)) {
               h.discard();
            }

            level.addFreshEntity(GrapplingHookEntity.shoot(p));
            stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.3F);
         }

         return InteractionResultHolder.consume(stack);
      }
   }
}

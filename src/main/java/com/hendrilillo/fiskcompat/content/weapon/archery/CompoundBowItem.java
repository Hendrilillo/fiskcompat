package com.hendrilillo.fiskcompat.content.weapon.archery;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroAttributes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

public class CompoundBowItem extends BowItem {
   public CompoundBowItem() {
      super(new Properties().durability(1500));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (Quivers.arrowToFire(player).isEmpty()) {
         return InteractionResultHolder.fail(stack);
      } else {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      }
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.BOW;
   }

   public int getUseDuration(ItemStack stack, LivingEntity e) {
      return 72000;
   }

   public static float drawback(LivingEntity e) {
      ActiveHero h = e instanceof LivingEntity ? ActiveHero.of(e) : null;
      return h == null ? 30.0F : (float)Math.max(1.0, HeroAttributes.value(e, h, JSEntity.of(e), "BOW_DRAWBACK", 30.0));
   }

   public static float power(LivingEntity e, int ticks) {
      float f = (float)ticks / drawback(e);
      return Math.min((f * f + f * 2.0F) / 3.0F, 1.0F);
   }

   public void releaseUsing(ItemStack bow, Level level, LivingEntity e, int timeLeft) {
      if (e instanceof Player p) {
         ItemStack arrow = Quivers.arrowToFire(p);
         if (!arrow.isEmpty()) {
            float f = power(p, this.getUseDuration(bow, e) - timeLeft);
            if (!(f < 0.1F)) {
               float pitch = 1.0F / (level.random.nextFloat() * 0.4F + 1.2F) + f * 0.5F;
               level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, pitch);
               if (!level.isClientSide) {
                  TrickArrowEntity shot = TrickArrowEntity.shoot((ServerLevel)level, p, bow, arrow.copyWithCount(1), f);
                  if (shot != null) {
                     bow.hurtAndBreak(1, p, LivingEntity.getSlotForHand(p.getUsedItemHand()));
                     if (!p.getAbilities().instabuild) {
                        ItemStack quiver = Quivers.equipped(p);
                        int inf = level.registryAccess()
                           .lookup(Registries.ENCHANTMENT)
                           .flatMap(r -> r.get(Enchantments.INFINITY))
                           .map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, quiver))
                           .orElse(0);
                        if (inf > 0 && level.random.nextFloat() < 0.1F * (float)inf) {
                           shot.pickup = Pickup.CREATIVE_ONLY;
                        } else {
                           Quivers.consume(p, arrow);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public int getEnchantmentValue() {
      return 1;
   }

   public static float pull(LivingEntity e, float pt) {
      return e.isUsingItem() && e.getUseItem().getItem() instanceof CompoundBowItem ? power(e, (int)((float)e.getTicksUsingItem() + pt)) : 0.0F;
   }
}

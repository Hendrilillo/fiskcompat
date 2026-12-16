package com.hendrilillo.fiskcompat.content.weapon;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.ThrownShieldEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.KeyState;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

public class CapsShieldItem extends Item {
   public static final String THROW_COOLDOWN = "SHIELD_THROW";

   public CapsShieldItem() {
      super(
         new Properties()
            .durability(1561)
            .attributes(
               ItemAttributeModifiers.builder()
                  .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 6.0, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                  .build()
            )
      );
   }

   public int getEnchantmentValue() {
      return 10;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.BLOCK;
   }

   public int getUseDuration(ItemStack stack, LivingEntity entity) {
      return 72000;
   }

   public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
      return ability == ItemAbilities.SHIELD_BLOCK || super.canPerformAction(stack, ability);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      int cooldown = DataStore.get(player, "fiskheroes:shield_cooldown") instanceof Number n ? n.intValue() : 0;
      if (cooldown == 0 && ActiveHero.hasPermission(player, "USE_SHIELD")) {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      } else {
         return InteractionResultHolder.pass(stack);
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
      if (Weapons.isElectromagnetic(stack)) {
         tooltip.add(Component.translatable("tooltip.fiskheroes.shield.electromagnetic").withStyle(ChatFormatting.GRAY));
      }
   }

   public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
      if (!entity.level().isClientSide && entity instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND) {
         ActiveHero hero = ActiveHero.of(p);
         if (hero != null && Weapons.cooldownAvailable(p, "SHIELD_THROW")) {
            JSEntity js = JSEntity.of(p);
            ModifierEntry m = hero.enabledModifier(js, "fiskheroes:shield_throwing");
            if (m != null && hero.isKeyPressed(js, p, "SHIELD_THROW", KeyState.get(p))) {
               boolean griefing = m.bool("canDoGriefing", true);
               ThrownShieldEntity shield = new ThrownShieldEntity(p.level(), p, stack.copy(), griefing);
               p.level().addFreshEntity(shield);
               p.setItemInHand(hand, ItemStack.EMPTY);
               Net.soundTrigger(p, "fiskheroes:shield_throwing", "THROW");
               Weapons.setCooldown(p, "SHIELD_THROW", (int)m.num("cooldownTime", 0.0));
               return false;
            }

            return false;
         }

         return false;
      }

      return false;
   }
}

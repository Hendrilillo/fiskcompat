package com.hendrilillo.fiskcompat.item;

import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** El "traje en miniatura" de Fisk: guarda un traje entero y te lo pone al usarlo. Los heropacks lo meten en el equipo de otros trajes. */
public class MiniSuitItem extends Item {
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   public MiniSuitItem(Properties properties) {
      super(properties);
   }

   public static String suitId(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data == null) {
         return null;
      } else {
         String s = data.copyTag().getString("Suit");
         return s.isEmpty() ? null : s;
      }
   }

   public static ItemStack create(String suitId) {
      ItemStack stack = new ItemStack((Item)ModItems.MINI_SUIT.get());
      net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
      tag.putString("Suit", suitId);
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return stack;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      String id = suitId(stack);
      HeroDefinition hero = id == null ? null : HeroRegistry.get(SuitItem.baseHeroId(id));
      if (hero == null) {
         return InteractionResultHolder.pass(stack);
      } else {
         if (!level.isClientSide) {
            SuitItem[] items = ModItems.suitItems();
            stack.shrink(1);

            for (int i = 0; i < 4; i++) {
               ItemStack piece = items[i].create(id);
               if (!piece.isEmpty()) {
                  ItemStack old = player.getItemBySlot(SLOTS[i]);
                  player.setItemSlot(SLOTS[i], piece);
                  if (!old.isEmpty() && !player.getInventory().add(old)) {
                     player.drop(old, false);
                  }
               }
            }

            level.playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   public Component getName(ItemStack stack) {
      String id = suitId(stack);
      HeroDefinition hero = id == null ? null : HeroRegistry.get(SuitItem.baseHeroId(id));
      return (Component)(hero == null ? super.getName(stack) : Component.translatable("item.fiskcompat.mini_suit.of", new Object[]{hero.name() + "§r"}));
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      String id = suitId(stack);
      if (id != null) {
         tooltip.add(Component.literal("§8" + id));
      }
   }
}

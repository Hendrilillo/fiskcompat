package com.hendrilillo.fiskcompat.content;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class SuitDriveDyeRecipe extends CustomRecipe {
   public SuitDriveDyeRecipe(CraftingBookCategory category) {
      super(category);
   }

   private static int[] find(CraftingInput input) {
      int drive = -1;
      int dye = -1;

      for (int i = 0; i < input.size(); i++) {
         ItemStack s = input.getItem(i);
         if (!s.isEmpty()) {
            if (s.is((Item)FiskContent.SUIT_DATA_DRIVE.get()) && drive < 0) {
               drive = i;
            } else {
               if (!(s.getItem() instanceof DyeItem) || dye >= 0) {
                  return null;
               }

               dye = i;
            }
         }
      }

      return drive >= 0 && dye >= 0 ? new int[]{drive, dye} : null;
   }

   static int legacyColor(DyeColor c) {
      return 15 - c.getId();
   }

   public boolean matches(CraftingInput input, Level level) {
      return find(input) != null;
   }

   public ItemStack assemble(CraftingInput input, Provider registries) {
      int[] f = find(input);
      if (f == null) {
         return ItemStack.EMPTY;
      } else {
         ItemStack out = input.getItem(f[0]).copyWithCount(1);
         DyeColor color = ((DyeItem)input.getItem(f[1]).getItem()).getDyeColor();
         return SuitDriveItem.withColor(out, legacyColor(color));
      }
   }

   public boolean canCraftInDimensions(int w, int h) {
      return w * h >= 2;
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer<?>)FiskContent.DRIVE_DYE.get();
   }
}

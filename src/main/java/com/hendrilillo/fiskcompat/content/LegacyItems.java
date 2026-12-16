package com.hendrilillo.fiskcompat.content;

import com.hendrilillo.fiskcompat.api.LegacyBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

public final class LegacyItems {
   private static final String[] COLORS = new String[]{
      "black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray", "gray", "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"
   };
   private static final Map<String, String> RENAMED = new HashMap<>();

   private LegacyItems() {
   }

   public static LegacyItems.Ref parse(String s) {
      if (s != null && !s.isEmpty()) {
         int brace = s.indexOf(123);
         if (brace >= 0) {
            s = s.substring(0, brace);
         }

         int meta = 0;
         int at = s.indexOf(64);
         if (at >= 0) {
            try {
               meta = Integer.parseInt(s.substring(at + 1));
            } catch (NumberFormatException var11) {
            }

            s = s.substring(0, at);
         }

         ResourceLocation id = ResourceLocation.tryParse(s.contains(":") ? s : "minecraft:" + s);
         if (id == null) {
            return null;
         } else {
            List<Item> items = new ArrayList<>();
            if (id.getNamespace().equals("minecraft")) {
               String p = id.getPath();
               switch (p) {
                  case "dye":
                     int m = Math.floorMod(meta, 16);
                     if (m == 0) {
                        items.add(Items.INK_SAC);
                     }

                     if (m == 3) {
                        items.add(Items.COCOA_BEANS);
                     }

                     if (m == 4) {
                        items.add(Items.LAPIS_LAZULI);
                     }

                     if (m == 15) {
                        items.add(Items.BONE_MEAL);
                     }

                     items.add(item("minecraft:" + COLORS[m] + "_dye"));
                     if (m == 0 || m == 3 || m == 4 || m == 15) {
                        Item modern = items.remove(items.size() - 1);
                        items.add(0, modern);
                     }
                     break;
                  case "fish":
                     items.add(new Item[]{Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH}[Math.floorMod(meta, 4)]);
                     break;
                  case "cooked_fished":
                  case "cooked_fish":
                     items.add(meta == 1 ? Items.COOKED_SALMON : Items.COOKED_COD);
                     break;
                  case "coal":
                     items.add(meta == 1 ? Items.CHARCOAL : Items.COAL);
                     break;
                  case "golden_apple":
                     items.add(meta == 1 ? Items.ENCHANTED_GOLDEN_APPLE : Items.GOLDEN_APPLE);
                     break;
                  default:
                     String modern = LegacyBlocks.modern(p, meta);
                     if (modern == null) {
                        modern = RENAMED.getOrDefault(p, p);
                     }

                     items.add(item("minecraft:" + modern));
               }
            } else {
               String p = id.getPath();
               if (id.getNamespace().equals("fiskheroes") && p.equals("sword_blade") && meta == 1) {
                  p = "scimitar_blade";
               }

               items.add(item(id.getNamespace() + ":" + p));
            }

            items.removeIf(i -> i == null || i == Items.AIR);
            if (items.isEmpty()) {
               return null;
            } else {
               boolean anyDamage = items.get(0).getDefaultInstance().isDamageableItem();
               return new LegacyItems.Ref(List.copyOf(items), anyDamage);
            }
         }
      } else {
         return null;
      }
   }

   private static Item item(String id) {
      ResourceLocation rl = ResourceLocation.tryParse(id);
      return rl != null && BuiltInRegistries.ITEM.containsKey(rl) ? (Item)BuiltInRegistries.ITEM.get(rl) : null;
   }

   static {
      RENAMED.put("reeds", "sugar_cane");
      RENAMED.put("sign", "oak_sign");
      RENAMED.put("boat", "oak_boat");
      RENAMED.put("wooden_door", "oak_door");
      RENAMED.put("fence", "oak_fence");
      RENAMED.put("fence_gate", "oak_fence_gate");
      RENAMED.put("trapdoor", "oak_trapdoor");
      RENAMED.put("wooden_pressure_plate", "oak_pressure_plate");
      RENAMED.put("wooden_button", "oak_button");
      RENAMED.put("speckled_melon", "glistering_melon_slice");
      RENAMED.put("melon", "melon_slice");
      RENAMED.put("netherbrick", "nether_brick");
      RENAMED.put("record_13", "music_disc_13");
      RENAMED.put("lit_pumpkin", "jack_o_lantern");
      RENAMED.put("web", "cobweb");
      RENAMED.put("golden_rail", "powered_rail");
      RENAMED.put("brick_block", "bricks");
      RENAMED.put("stonebrick", "stone_bricks");
      RENAMED.put("fireworks", "firework_rocket");
      RENAMED.put("firework_charge", "firework_star");
   }

   public static record Ref(List<Item> items, boolean anyDamage) {
      public boolean matches(ItemStack stack) {
         return !stack.isEmpty() && this.items.contains(stack.getItem()) && (this.anyDamage || !stack.isDamaged());
      }

      public ItemStack display(int count) {
         return new ItemStack((ItemLike)this.items.get(0), Math.max(1, count));
      }
   }
}

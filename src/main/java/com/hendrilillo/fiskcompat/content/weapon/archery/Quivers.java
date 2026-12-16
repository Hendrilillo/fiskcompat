package com.hendrilillo.fiskcompat.content.weapon.archery;

import com.hendrilillo.fiskcompat.data.DataStore;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class Quivers {
   public static final String SLOT = "fiskcompat:quiver_slot";
   public static final String SELECTED = "fiskheroes:selected_arrow";

   private Quivers() {
   }

   public static int locate(Player p) {
      Inventory inv = p.getInventory();

      for (int i = 0; i < inv.items.size(); i++) {
         if (((ItemStack)inv.items.get(i)).getItem() instanceof QuiverItem) {
            return i;
         }
      }

      return -1;
   }

   public static int slot(Player p) {
      return DataStore.get(p, "fiskcompat:quiver_slot") instanceof Number n ? n.intValue() : -1;
   }

   public static ItemStack equipped(Player p) {
      int s = slot(p);
      if (s < 0 || s >= p.getInventory().items.size()) {
         s = locate(p);
      }

      ItemStack q = s < 0 ? ItemStack.EMPTY : (ItemStack)p.getInventory().items.get(s);
      return q.getItem() instanceof QuiverItem ? q : ItemStack.EMPTY;
   }

   public static int selected(Player p) {
      int v = DataStore.get(p, "fiskheroes:selected_arrow") instanceof Number n ? n.intValue() : 0;
      return Math.floorMod(v, 5);
   }

   public static ItemStack arrowToFire(Player p) {
      ItemStack q = equipped(p);
      if (q.isEmpty()) {
         return ItemStack.EMPTY;
      } else {
         NonNullList<ItemStack> list = QuiverItem.contents(q);
         ItemStack s = (ItemStack)list.get(selected(p));
         if (!s.isEmpty()) {
            return s;
         } else {
            for (ItemStack o : list) {
               if (!o.isEmpty()) {
                  return o;
               }
            }

            return ItemStack.EMPTY;
         }
      }
   }

   public static void consume(Player p, ItemStack fired) {
      ItemStack q = equipped(p);
      if (!q.isEmpty()) {
         NonNullList<ItemStack> list = QuiverItem.contents(q);
         int sel = selected(p);
         int idx = !((ItemStack)list.get(sel)).isEmpty() ? sel : -1;
         if (idx < 0) {
            for (int i = 0; i < list.size(); i++) {
               if (!((ItemStack)list.get(i)).isEmpty()) {
                  idx = i;
                  break;
               }
            }
         }

         if (idx >= 0) {
            ((ItemStack)list.get(idx)).shrink(1);
            QuiverItem.setContents(q, list);
         }
      }
   }

   public static void cycle(Player p, int dir) {
      int v = Math.floorMod(selected(p) - dir, 5);
      DataStore.set(p, "fiskheroes:selected_arrow", (byte)v);
   }

   @SubscribeEvent
   public static void tick(Post event) {
      Player p = event.getEntity();
      if (!p.level().isClientSide) {
         int s = locate(p);
         if (slot(p) != s) {
            DataStore.set(p, "fiskcompat:quiver_slot", s);
         }
      }
   }
}

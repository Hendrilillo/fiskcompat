package com.hendrilillo.fiskcompat.fab;

import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class FabData {
   private final Map<String, FabData.Entry> entries = new HashMap<>();
   public int maxTier;

   public FabData() {
   }

   public FabData.Entry entry(String node) {
      return this.entries.computeIfAbsent(node, k -> new FabData.Entry());
   }

   public FabData.Entry peek(String node) {
      return this.entries.get(node);
   }

   public boolean isUnlocked(String node) {
      FabNode n = FabRegistry.node(node);
      if (n != null && n.autoUnlock) {
         return true;
      } else {
         FabData.Entry e = this.entries.get(node);
         return e != null && e.unlocked;
      }
   }

   public boolean isSuitUnlocked(String hero) {
      FabNode n = FabRegistry.nodeForSuit(hero);
      return n != null && this.isUnlocked(n.id);
   }

   public boolean isOpen(FabNode node) {
      for (String req : node.requirements) {
         if (FabRegistry.node(req) == null || !this.isUnlocked(req)) {
            return false;
         }
      }

      return true;
   }

   public int computeMaxTier() {
      int max = 0;

      for (FabNode n : FabRegistry.nodes()) {
         HeroDefinition h = n.hero();
         if (h != null && this.isUnlocked(n.id)) {
            max = Math.max(max, h.tier());
         }
      }

      return max;
   }

   public static int available(Player p, FabNode.Price price) {
      return switch (price) {
         case XP_LEVELS -> p.getAbilities().instabuild ? Integer.MAX_VALUE : p.experienceLevel;
         case TUTRIDIUM -> count(p, (Item)FiskContent.TUTRIDIUM_GEM.get());
         case IRID_GOLD -> count(p, (Item)FiskContent.IRIDESCENT_GOLD.get());
      };
   }

   private static int count(Player p, Item item) {
      int n = 0;

      for (ItemStack s : p.getInventory().items) {
         if (s.is(item)) {
            n += s.getCount();
         }
      }

      return n;
   }

   private static void consume(Player p, FabNode.Price price, int amount) {
      switch (price) {
         case XP_LEVELS:
            if (!p.getAbilities().instabuild) {
               p.giveExperienceLevels(-amount);
            }
            break;
         case TUTRIDIUM:
         case IRID_GOLD:
            Item item = price == FabNode.Price.TUTRIDIUM ? (Item)FiskContent.TUTRIDIUM_GEM.get() : (Item)FiskContent.IRIDESCENT_GOLD.get();

            for (ItemStack s : p.getInventory().items) {
               if (amount <= 0) {
                  break;
               }

               if (s.is(item)) {
                  int j = Math.min(amount, s.getCount());
                  s.shrink(j);
                  amount -= j;
               }
            }

            p.getInventory().setChanged();
      }
   }

   public boolean canUnlock(Player p, FabNode node) {
      if (!this.isUnlocked(node.id) && this.isOpen(node)) {
         for (FabNode.Price price : FabNode.Price.values()) {
            int need = node.price(price);
            if (need > 0 && available(p, price) < need) {
               return false;
            }
         }

         FabData.Entry e = this.peek(node.id);

         for (FabCondition c : node.conditions) {
            if ((e == null ? 0 : e.count(c.key)) < c.minSuccessCount) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean unlock(Player p, FabNode node) {
      if (!this.canUnlock(p, node)) {
         return false;
      } else {
         for (FabNode.Price price : FabNode.Price.values()) {
            int need = node.price(price);
            if (need > 0) {
               consume(p, price, need);
            }
         }

         this.entry(node.id).unlocked = true;
         return true;
      }
   }

   public CompoundTag save() {
      CompoundTag nodes = new CompoundTag();
      this.entries.forEach((k, e) -> {
         CompoundTag t = new CompoundTag();
         t.putBoolean("Unlocked", e.unlocked);
         CompoundTag c = new CompoundTag();
         e.criteria.forEach(c::putInt);
         t.put("Criteria", c);
         nodes.put(k, t);
      });
      CompoundTag out = new CompoundTag();
      out.put("Nodes", nodes);
      out.putInt("MaxTier", this.maxTier);
      return out;
   }

   public void load(CompoundTag tag) {
      this.entries.clear();
      CompoundTag nodes = tag.getCompound("Nodes");

      for (String k : nodes.getAllKeys()) {
         CompoundTag t = nodes.getCompound(k);
         FabData.Entry e = new FabData.Entry();
         e.unlocked = t.getBoolean("Unlocked");
         if (t.contains("Criteria", 10)) {
            CompoundTag c = t.getCompound("Criteria");

            for (String ck : c.getAllKeys()) {
               e.criteria.put(ck, c.getInt(ck));
            }
         }

         this.entries.put(k, e);
      }

      this.maxTier = tag.getInt("MaxTier");
   }

   public Set<String> unlockedSuits() {
      Set<String> out = new HashSet<>();

      for (FabNode n : FabRegistry.nodes()) {
         if (n.suit != null && this.isUnlocked(n.id)) {
            out.add(n.suit);
         }
      }

      return out;
   }

   public void clear() {
      this.entries.clear();
      this.maxTier = 0;
   }

   public static final class Entry {
      public boolean unlocked;
      public final Map<String, Integer> criteria = new HashMap<>();

      public Entry() {
      }

      public int count(String key) {
         return this.criteria.getOrDefault(key, 0);
      }
   }
}

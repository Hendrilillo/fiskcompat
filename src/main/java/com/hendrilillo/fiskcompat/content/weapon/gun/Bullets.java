package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.content.FiskContent;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ItemLike;

public final class Bullets {
   public static final String TAG = "Bullet";
   private static final Supplier<Predicate<ItemStack>> NONE = () -> s -> false;
   private static final Supplier<Predicate<ItemStack>> PLANKS = () -> s -> s.is(ItemTags.PLANKS);
   public static final Bullets.Tip[] TIPS = new Bullets.Tip[]{
      new Bullets.Tip(0, "iron", 6.0F, 13421772, is(Items.IRON_INGOT)),
      new Bullets.Tip(1, "gold", 5.0F, 16773292, is(Items.GOLD_INGOT), Bullets.Mod.DENSE),
      new Bullets.Tip(2, "diamond", 8.0F, 10088676, is(Items.DIAMOND), Bullets.Mod.PIERCING),
      new Bullets.Tip(3, "emerald", 6.0F, 12643023, is(Items.EMERALD), Bullets.Mod.STABILIZING),
      new Bullets.Tip(4, "wood", 4.0F, 12364685, PLANKS),
      new Bullets.Tip(5, "flint", 4.5F, 14474482, is(Items.FLINT)),
      new Bullets.Tip(6, "bone", 4.0F, 15263186, is(Items.BONE), Bullets.Mod.CRUDE),
      new Bullets.Tip(7, "quartz", 5.0F, 14537926, is(Items.QUARTZ), Bullets.Mod.PIERCING),
      new Bullets.Tip(8, "tutridium", 5.0F, 12966641, is(FiskContent.TUTRIDIUM_GEM), Bullets.Mod.TUTRIDIUM, Bullets.Mod.PENETRATING),
      new Bullets.Tip(9, "titanium", 6.5F, 15325165, is(FiskContent.TITANIUM_INGOT)),
      new Bullets.Tip(10, "gold_titanium", 7.0F, 16777132, is(FiskContent.GOLD_TITANIUM_INGOT)),
      new Bullets.Tip(11, "vibranium", 8.0F, 14474482, is(FiskContent.VIBRANIUM_INGOT), Bullets.Mod.PENETRATING),
      new Bullets.Tip(12, "eternium", 7.0F, 15967227, is(FiskContent.ETERNIUM_SHARD), Bullets.Mod.ETERNIUM),
      new Bullets.Tip(13, "dwarf_star", 6.5F, 8752869, NONE, Bullets.Mod.EXPLODE, Bullets.Mod.PENETRATING),
      new Bullets.Tip(14, "tutrite", 6.0F, 11718634, NONE, Bullets.Mod.COUNTER_INTUITIVE)
   };
   public static final Bullets.Casing[] CASINGS = new Bullets.Casing[]{
      new Bullets.Casing(0, "iron", 2, 1.0F, 1.0F, 1.0F, is(Items.IRON_INGOT)),
      new Bullets.Casing(1, "gold", 2, 1.2F, 0.8F, 1.1F, is(Items.GOLD_INGOT)),
      new Bullets.Casing(2, "wood", 1, 0.7F, 0.8F, 1.0F, PLANKS),
      new Bullets.Casing(3, "titanium", 3, 0.85F, 1.1F, 1.0F, is(FiskContent.TITANIUM_INGOT)),
      new Bullets.Casing(4, "gold_titanium", 4, 1.15F, 1.05F, 1.0F, is(FiskContent.GOLD_TITANIUM_INGOT)),
      new Bullets.Casing(5, "vibranium", 5, 1.2F, 1.1F, 0.8F, is(FiskContent.VIBRANIUM_INGOT)),
      new Bullets.Casing(6, "dwarf_star", 5, 0.95F, 1.15F, 1.1F, NONE)
   };
   public static final Bullets.Propellant[] PROPELLANTS = new Bullets.Propellant[]{
      new Bullets.Propellant(0, "gunpowder", 2, 1.0F, 1.0F, 1.0F, 1.0F, null, is(Items.GUNPOWDER)),
      new Bullets.Propellant(1, "glowstone", 1, 0.9F, 1.1F, 0.95F, 1.0F, "yellow_flash", is(Items.GLOWSTONE_DUST)),
      new Bullets.Propellant(2, "redstone", 1, 0.8F, 0.9F, 0.85F, 1.0F, "red_flash", is(Items.REDSTONE)),
      new Bullets.Propellant(3, "blaze_powder", 3, 1.1F, 1.1F, 1.05F, 1.5F, null, is(Items.BLAZE_POWDER)),
      new Bullets.Propellant(4, "radiant_olivine", 1, 0.8F, 1.2F, 0.95F, 1.0F, "green_flash", NONE),
      new Bullets.Propellant(5, "nexus_soil", 4, 1.2F, 1.3F, 1.2F, 2.0F, "purple_flash", NONE),
      new Bullets.Propellant(6, "dwarf_star", 5, 1.3F, 1.2F, 1.15F, 1.5F, "blue_flash", NONE)
   };

   private Bullets() {
   }

   private static Supplier<Predicate<ItemStack>> is(Item i) {
      return () -> s -> s.is(i);
   }

   private static Supplier<Predicate<ItemStack>> is(Supplier<? extends Item> i) {
      return () -> s -> s.is(i.get());
   }

   public static int hash(int tip, int casing, int propellant) {
      return (tip & 31) << 10 | (casing & 31) << 5 | propellant & 31;
   }

   public static Bullets.Tip tip(int hash) {
      int i = hash >> 10 & 31;
      return i < TIPS.length ? TIPS[i] : TIPS[0];
   }

   public static Bullets.Casing casing(int hash) {
      int i = hash >> 5 & 31;
      return i < CASINGS.length ? CASINGS[i] : CASINGS[0];
   }

   public static Bullets.Propellant propellant(int hash) {
      int i = hash & 31;
      return i < PROPELLANTS.length ? PROPELLANTS[i] : PROPELLANTS[0];
   }

   public static float speed(int hash) {
      return propellant(hash).speed();
   }

   public static float damage(int hash) {
      Bullets.Tip t = tip(hash);
      float d = t.damage() * casing(hash).damage() * propellant(hash).damage();
      float sp = speed(hash);
      if (t.has(Bullets.Mod.DENSE)) {
         d *= 1.0F + (sp - 1.0F);
      }

      if (t.has(Bullets.Mod.COUNTER_INTUITIVE)) {
         d *= 1.0F - (sp - 1.0F);
      }

      if (t.has(Bullets.Mod.CRUDE)) {
         d *= 1.0F + 0.8F * (casing(hash).accuracy() - 1.0F);
      }

      return d;
   }

   public static float range(int hash) {
      return propellant(hash).range() * casing(hash).range();
   }

   public static float accuracy(int hash) {
      Bullets.Tip t = tip(hash);
      float a = casing(hash).accuracy();
      if (t.has(Bullets.Mod.STABILIZING)) {
         a *= 1.0F + (speed(hash) - 1.0F);
      }

      if (t.has(Bullets.Mod.CRUDE)) {
         a = 1.0F;
      }

      return a;
   }

   public static boolean isBullet(ItemStack s) {
      return !s.isEmpty() && s.getItem() instanceof BulletItem;
   }

   public static int get(ItemStack s) {
      CustomData d = (CustomData)s.get(DataComponents.CUSTOM_DATA);
      return d == null ? 0 : d.copyTag().getInt("Bullet");
   }

   public static ItemStack create(int hash, int count) {
      ItemStack s = new ItemStack((ItemLike)FiskContent.BULLET.get(), count);
      CompoundTag t = new CompoundTag();
      t.putInt("Bullet", hash);
      s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
      return s;
   }

   public static Bullets.Tip tipFor(ItemStack s) {
      for (Bullets.Tip t : TIPS) {
         if (t.item().get().test(s)) {
            return t;
         }
      }

      return null;
   }

   public static Bullets.Casing casingFor(ItemStack s) {
      for (Bullets.Casing c : CASINGS) {
         if (c.item().get().test(s)) {
            return c;
         }
      }

      return null;
   }

   public static Bullets.Propellant propellantFor(ItemStack s) {
      for (Bullets.Propellant p : PROPELLANTS) {
         if (p.item().get().test(s)) {
            return p;
         }
      }

      return null;
   }

   public static record Casing(int id, String name, int tolerance, float accuracy, float damage, float range, Supplier<Predicate<ItemStack>> item) {
   }

   public static enum Mod {
      DENSE,
      CRUDE,
      STABILIZING,
      PIERCING,
      PENETRATING,
      COUNTER_INTUITIVE,
      EXPLODE,
      TUTRIDIUM,
      ETERNIUM;

      private Mod() {
      }

      public String key() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      public int color() {
         return switch (this) {
            case DENSE -> 16755200;
            case CRUDE -> 16777215;
            case STABILIZING -> 5635925;
            case PIERCING, COUNTER_INTUITIVE -> 5636095;
            case PENETRATING -> 11141290;
            case EXPLODE -> 170;
            case TUTRIDIUM -> 43690;
            case ETERNIUM -> 16733695;
         };
      }
   }

   public static record Propellant(
      int id, String name, int power, float range, float speed, float damage, float recoil, String flash, Supplier<Predicate<ItemStack>> item
   ) {
   }

   public static record Tip(int id, String name, float damage, int color, Supplier<Predicate<ItemStack>> item, Bullets.Mod... mods) {
      public boolean has(Bullets.Mod m) {
         for (Bullets.Mod x : this.mods) {
            if (x == m) {
               return true;
            }
         }

         return false;
      }
   }
}

package com.hendrilillo.fiskcompat.hero;

import com.hendrilillo.fiskcompat.api.JSItem;
import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.openjdk.nashorn.api.scripting.JSObject;

public final class SuitEquipment {
   private static final Map<String, Integer> LEGACY = Map.ofEntries(
      Map.entry("minecraft:tnt", 46),
      Map.entry("minecraft:gunpowder", 289),
      Map.entry("minecraft:fire_charge", 385),
      Map.entry("minecraft:arrow", 262),
      Map.entry("minecraft:redstone", 331),
      Map.entry("minecraft:iron_ingot", 265),
      Map.entry("minecraft:gold_ingot", 266),
      Map.entry("minecraft:diamond", 264),
      Map.entry("minecraft:coal", 263),
      Map.entry("minecraft:snowball", 332),
      Map.entry("minecraft:ender_pearl", 368),
      Map.entry("minecraft:blaze_rod", 369),
      Map.entry("minecraft:sugar", 353),
      Map.entry("minecraft:feather", 288),
      Map.entry("minecraft:glowstone_dust", 348)
   );

   private SuitEquipment() {
   }

   private static String clean(String item) {
      String s = item;
      int i = item.indexOf(123);
      if (i >= 0) {
         s = item.substring(0, i);
      }

      i = s.indexOf(64);
      if (i >= 0) {
         s = s.substring(0, i);
      }

      return s.contains(":") ? s : "minecraft:" + s;
   }

   private static final Map<Integer, String> BY_ID = new java.util.concurrent.ConcurrentHashMap<>();
   private static final String[] PIECES = new String[]{"helmet", "chestplate", "leggings", "boots"};
   public static final String MINI_SUIT = "fiskheroes:mini_suit";

   static {
      LEGACY.forEach((k, v) -> BY_ID.put(v, k));

      for (String p : PIECES) {
         legacyId("fiskheroes:superhero_" + p);
      }

      legacyId(MINI_SUIT);
   }

   public static int legacyId(String item) {
      String name = clean(item);
      Integer id = LEGACY.get(name);
      int out = id != null ? id : 4096 + Math.floorMod(name.hashCode(), 28000);
      BY_ID.putIfAbsent(out, name);
      return out;
   }

   /** El nombre que tenía el objeto en Fisk (las piezas de traje y el mini traje se llaman distinto aquí). */
   public static String fiskName(ItemStack stack) {
      if (stack.getItem() instanceof com.hendrilillo.fiskcompat.item.SuitItem si) {
         return "fiskheroes:superhero_" + PIECES[si.pieceIndex()];
      } else {
         return stack.getItem() instanceof com.hendrilillo.fiskcompat.item.MiniSuitItem ? MINI_SUIT : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
      }
   }

   private static int pieceOf(String name) {
      if (name.startsWith("fiskheroes:superhero_")) {
         for (int i = 0; i < PIECES.length; i++) {
            if (name.endsWith("_" + PIECES[i])) {
               return i;
            }
         }
      }

      return -1;
   }

   /** Pieza de traje o mini traje a partir del nombre de Fisk y su etiqueta (HeroType / Suit). */
   private static ItemStack special(String name, CompoundTag nbt) {
      int piece = pieceOf(name);
      if (piece >= 0) {
         ItemStack stack = new ItemStack(com.hendrilillo.fiskcompat.item.ModItems.suitItems()[piece]);
         CompoundTag t = nbt == null ? new CompoundTag() : nbt.copy();
         String hero = t.getString("HeroType");
         t.remove("HeroType");
         if (!hero.isEmpty()) {
            stack.set((net.minecraft.core.component.DataComponentType)com.hendrilillo.fiskcompat.item.ModItems.HERO.get(), hero);
         }

         if (!t.isEmpty()) {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
         }

         return stack;
      } else if (name.equals(MINI_SUIT)) {
         ItemStack stack = new ItemStack((Item)com.hendrilillo.fiskcompat.item.ModItems.MINI_SUIT.get());
         if (nbt != null && !nbt.isEmpty()) {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(nbt.copy()));
         }

         return stack;
      } else {
         return null;
      }
   }

   private static CompoundTag nbtOf(String item) {
      int i = item.indexOf(123);
      if (i < 0) {
         return null;
      } else {
         try {
            return TagParser.parseTag(item.substring(i));
         } catch (Exception var3) {
            return null;
         }
      }
   }

   public static ItemStack stackOf(String item, int count) {
      ItemStack sp = special(clean(item).toLowerCase(Locale.ROOT), nbtOf(item));
      if (sp != null) {
         return sp;
      }

      ResourceLocation rl = ResourceLocation.tryParse(clean(item).toLowerCase(Locale.ROOT));
      Item it = rl == null ? null : (Item)BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
      if (it != null && it != Items.AIR) {
         ItemStack stack = new ItemStack(it, Math.max(1, count));
         CompoundTag nbt = nbtOf(item);
         if (nbt != null && !nbt.isEmpty()) {
            if (nbt.contains("Dual") && nbt.getBoolean("Dual") && it instanceof Weapons.DualOptional) {
               Weapons.makeDual(stack);
               nbt.remove("Dual");
            }

            if (!nbt.isEmpty()) {
               CompoundTag t = Weapons.tag(stack);
               t.merge(nbt);
               stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            }
         }

         return stack;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public static int weaponIndex(HeroDefinition def, ItemStack stack) {
      String name = fiskName(stack);
      int i = 0;

      while (true) {
         if (i >= def.weapons.size()) {
            return -1;
         }

         Object[] e = def.weapons.get(i);
         if (e.length != 0 && e[0] instanceof String s && clean(s).equals(name)) {
            if (e.length > 2 && e[2] instanceof JSObject f && f.isFunction()) {
               try {
                  if (f.call(null, new Object[]{new JSItem(stack)}) instanceof Boolean b && b) {
                     break;
                  }
               } catch (Throwable var9) {
               }
            } else {
               CompoundTag want = nbtOf(s);
               boolean dualWanted = want != null && want.getBoolean("Dual");
               if (!(stack.getItem() instanceof Weapons.DualOptional) || dualWanted == Weapons.isDual(stack)) {
                  break;
               }
            }
         }

         i++;
      }

      return i;
   }

   private static CompoundTag entryFor(int index, ItemStack stack, Provider reg) {
      CompoundTag item = new CompoundTag();
      String name = fiskName(stack);
      item.putShort("id", (short)legacyId(name));
      item.putByte("Count", (byte)stack.getCount());
      item.putShort("Damage", (short)stack.getDamageValue());
      item.putString("fiskcompat:name", name);
      CustomData cd = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      CompoundTag tag = cd != null ? cd.copyTag() : new CompoundTag();
      String hero = com.hendrilillo.fiskcompat.item.SuitItem.heroId(stack);
      if (hero != null) {
         // Los scripts de los heropacks miran aquí qué traje es cada pieza guardada
         tag.putString("HeroType", hero);
      }

      if (!tag.isEmpty()) {
         item.put("tag", tag);
      }

      if (reg != null && pieceOf(name) < 0 && !name.equals(MINI_SUIT)) {
         item.put("fiskcompat:stack", stack.save(reg));
      }

      CompoundTag entry = new CompoundTag();
      entry.putByte("Index", (byte)index);
      entry.put("Item", item);
      return entry;
   }

   public static ItemStack readItem(CompoundTag item, Provider reg) {
      // Piezas de traje y mini trajes: los scripts los crean y los cambian a mano (solo con id y etiqueta)
      String legacy = item.contains("fiskcompat:name") ? item.getString("fiskcompat:name") : BY_ID.getOrDefault((int)item.getShort("id"), "");
      if (pieceOf(legacy) >= 0 || legacy.equals(MINI_SUIT)) {
         ItemStack s = special(legacy, item.contains("tag") ? item.getCompound("tag") : null);
         if (item.getShort("Damage") > 0 && s.isDamageableItem()) {
            s.setDamageValue(item.getShort("Damage"));
         }

         return s;
      }

      if (reg != null && item.contains("fiskcompat:stack")) {
         ItemStack s = ItemStack.parseOptional(reg, item.getCompound("fiskcompat:stack"));
         if (!s.isEmpty()) {
            return s;
         }
      }

      String name = legacy;
      if (name.isEmpty()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack s = stackOf(name, Math.max(1, item.getByte("Count")));
         if (s.isEmpty()) {
            return s;
         } else {
            if (item.contains("tag")) {
               CompoundTag t = item.getCompound("tag");
               if (t.getBoolean("Dual")) {
                  Weapons.makeDual(s);
               }

               s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            }

            if (item.getShort("Damage") > 0) {
               s.setDamageValue(item.getShort("Damage"));
            }

            return s;
         }
      }
   }

   public static ItemStack[] weapons(ItemStack chest, HeroDefinition def, Provider reg) {
      if (def != null && !def.weapons.isEmpty() && !chest.isEmpty()) {
         ItemStack[] out = new ItemStack[def.weapons.size()];
         CustomData data = (CustomData)chest.get(DataComponents.CUSTOM_DATA);
         if (data == null) {
            return out;
         } else {
            ListTag list = data.copyTag().getList("Equipment", 10);

            for (int i = 0; i < list.size(); i++) {
               CompoundTag e = list.getCompound(i);
               int idx = e.getByte("Index");
               if (idx >= 0 && idx < out.length && out[idx] == null) {
                  ItemStack s = readItem(e.getCompound("Item"), reg);
                  if (!s.isEmpty()) {
                     out[idx] = s;
                  }
               }
            }

            return out;
         }
      } else {
         return new ItemStack[0];
      }
   }

   public static void preload(ItemStack chest, HeroDefinition def) {
      if (def != null && !def.weapons.isEmpty()) {
         ListTag list = new ListTag();

         for (int i = 0; i < def.weapons.size(); i++) {
            Object[] e = def.weapons.get(i);
            if (e.length >= 2) {
               if (e[1] instanceof Boolean b) {
                  if (b) {
                     if (e[0] instanceof String name) {
                        ItemStack s = stackOf(name, 1);
                        if (!s.isEmpty()) {
                           list.add(entryFor(i, s, null));
                        }
                     }
                  }
               }
            }
         }

         if (!list.isEmpty()) {
            CustomData data = (CustomData)chest.get(DataComponents.CUSTOM_DATA);
            CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
            tag.put("Equipment", list);
            chest.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
         }
      }
   }

   private static void say(ServerPlayer p, String key, Object... args) {
      net.minecraft.network.chat.Component msg = net.minecraft.network.chat.Component.translatable("msg.fiskcompat.equip." + key, args);
      com.hendrilillo.fiskcompat.FiskCompat.LOGGER.debug("Equipo de {}: {}", p.getScoreboardName(), msg.getString());
      p.displayClientMessage(msg, true);
   }

   /** Lo que acepta el traje, en palabras (para explicar por qué no se guarda algo). */
   private static String accepted(HeroDefinition def) {
      java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();

      for (Object[] e : def.weapons) {
         if (e.length > 0 && e[0] instanceof String str) {
            ItemStack s = stackOf(str, 1);
            names.add(s.isEmpty() ? clean(str) : s.getHoverName().getString());
         }

         if (names.size() >= 6) {
            names.add("...");
            break;
         }
      }

      return String.join(", ", names);
   }

   public static void toggle(ServerPlayer p) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero == null) {
         say(p, "no_suit");
      } else if (hero.def.weapons.isEmpty()) {
         say(p, "no_slots", hero.def.name());
      } else {
         ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
         CustomData data = (CustomData)chest.get(DataComponents.CUSTOM_DATA);
         CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
         ListTag list = tag.getList("Equipment", 10);
         RegistryAccess reg = p.registryAccess();
         ItemStack held = p.getMainHandItem();
         if (!held.isEmpty()) {
            int idx = weaponIndex(hero.def, held);
            if (idx < 0) {
               say(p, "not_accepted", held.getHoverName(), hero.def.name(), accepted(hero.def));
               return;
            }

            for (int i = 0; i < list.size(); i++) {
               if (list.getCompound(i).getByte("Index") == idx) {
                  say(p, "occupied", held.getHoverName());
                  return;
               }
            }

            list.add(entryFor(idx, held, reg));
            say(p, "stored", held.getHoverName(), list.size(), hero.def.weapons.size());
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         } else {
            if (list.isEmpty()) {
               say(p, "empty", hero.def.name());
               return;
            }

            CompoundTag entry = list.getCompound(list.size() - 1);
            list.remove(list.size() - 1);
            ItemStack s = readItem(entry.getCompound("Item"), reg);
            if (!s.isEmpty()) {
               p.setItemInHand(InteractionHand.MAIN_HAND, s);
               say(p, "taken", s.getHoverName());
            }
         }

         tag.put("Equipment", list);
         chest.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
         p.level().playSound(null, p.blockPosition(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
      }
   }
}

package com.hendrilillo.fiskcompat.item;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial.Layer;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.DataComponents;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class ModItems {
   public static final DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, "fiskcompat");
   public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, "fiskcompat");
   public static final Items ITEMS = DeferredRegister.createItems("fiskcompat");
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "fiskcompat");
   public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> HERO = COMPONENTS.registerComponentType(
      "hero", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8)
   );
   public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SURVIVAL = COMPONENTS.registerComponentType(
      "survival", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL)
   );
   public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> DRIVE_SUITS = COMPONENTS.registerComponentType(
      "drive_suits", b -> b.persistent(Codec.STRING.listOf()).networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()))
   );
   public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DRIVE_INDEX = COMPONENTS.registerComponentType(
      "drive_index", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT)
   );
   public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DRIVE_COLOR = COMPONENTS.registerComponentType(
      "drive_color", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT)
   );
   public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SUIT_MATERIAL = MATERIALS.register(
      "suit",
      () -> {
         Map<Type, Integer> defense = new EnumMap<>(Type.class);
         defense.put(Type.HELMET, 3);
         defense.put(Type.CHESTPLATE, 8);
         defense.put(Type.LEGGINGS, 6);
         defense.put(Type.BOOTS, 3);
         defense.put(Type.BODY, 11);
         return new ArmorMaterial(
            defense,
            15,
            SoundEvents.ARMOR_EQUIP_IRON,
            () -> Ingredient.EMPTY,
            List.of(new Layer(ResourceLocation.fromNamespaceAndPath("fiskcompat", "suit"))),
            2.0F,
            0.0F
         );
      }
   );
   public static final DeferredItem<SuitItem> SUIT_HELMET = suit("suit_helmet", Type.HELMET);
   public static final DeferredItem<SuitItem> SUIT_CHESTPLATE = suit("suit_chestplate", Type.CHESTPLATE);
   public static final DeferredItem<SuitItem> SUIT_LEGGINGS = suit("suit_leggings", Type.LEGGINGS);
   public static final DeferredItem<SuitItem> SUIT_BOOTS = suit("suit_boots", Type.BOOTS);
   public static final DeferredItem<MiniSuitItem> MINI_SUIT = ITEMS.register("mini_suit", () -> new MiniSuitItem(new Properties().stacksTo(1)));
   public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> HERO_NPC_EGG = ITEMS.register(
      "hero_npc_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(com.hendrilillo.fiskcompat.entity.ModEntities.HERO_NPC, 2829099, 13382451, new Properties())
   );
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register(
      "heroes",
      () -> CreativeModeTab.builder()
            .title(Component.literal("FiskCompat - Heropacks"))
            .icon(() -> new ItemStack((ItemLike)SUIT_CHESTPLATE.get()))
            .displayItems((params, output) -> {
               output.accept((ItemLike)HERO_NPC_EGG.get());
               for (String heroId : allSuitIds()) {
                  for (SuitItem item : suitItems()) {
                     ItemStack s = item.create(heroId);
                     if (!s.isEmpty()) {
                        output.accept(s);
                     }
                  }
               }
            })
            .build()
   );

   private ModItems() {
   }

   private static DeferredItem<SuitItem> suit(String name, Type type) {
      return ITEMS.register(name, () -> new SuitItem(SUIT_MATERIAL, type, new Properties().stacksTo(1)));
   }

   public static SuitItem[] suitItems() {
      return new SuitItem[]{(SuitItem)SUIT_HELMET.get(), (SuitItem)SUIT_CHESTPLATE.get(), (SuitItem)SUIT_LEGGINGS.get(), (SuitItem)SUIT_BOOTS.get()};
   }

   public static List<String> allSuitIds() {
      List<String> out = new ArrayList<>();

      for (HeroDefinition hero : HeroRegistry.all()) {
         if (!hero.hidden()) {
            out.add(hero.id());

            for (String alt : alts(hero.id()).keySet()) {
               out.add(hero.id() + "/" + alt);
            }
         }
      }

      return out;
   }

   public static Map<String, String> alts(String heroId) {
      Map<String, String> out = new LinkedHashMap<>();

      for (HeroPack pack : HeroPackManager.packs()) {
         if (pack.info().has("alts")) {
            JsonObject alts = pack.info().getAsJsonObject("alts");
            if (alts.has(heroId)) {
               JsonObject o = alts.getAsJsonObject(heroId);

               for (String key : o.keySet()) {
                  if (!key.startsWith("$")) {
                     JsonElement e = o.get(key);
                     String name = e.isJsonPrimitive()
                        ? e.getAsString()
                        : (e.getAsJsonObject().has("name") ? e.getAsJsonObject().get("name").getAsString() : key);
                     out.put(key, name);
                  }
               }
            }
         }
      }

      return out;
   }

   public static void register(IEventBus bus) {
      COMPONENTS.register(bus);
      MATERIALS.register(bus);
      ITEMS.register(bus);
      TABS.register(bus);
   }

   static Holder<ArmorMaterial> material() {
      return SUIT_MATERIAL;
   }
}

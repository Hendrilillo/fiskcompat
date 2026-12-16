package com.hendrilillo.fiskcompat.content;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class AutoFiskItems {
   public static final Map<String, Boolean> CREATED = new LinkedHashMap<>();
   public static final Map<String, String> NAMES_EN = new LinkedHashMap<>();
   public static final Map<String, String> NAMES_ES = new LinkedHashMap<>();
   private static final Pattern REF = Pattern.compile("fiskheroes:([a-z0-9_]+)");

   private AutoFiskItems() {
   }

   public static void register() {
      HeroPack fisk = HeroPackManager.packs().stream().filter(p -> p.domain().equals("fiskheroes")).findFirst().orElse(null);
      if (fisk != null) {
         Map<String, String> en = lang(fisk, "en_US");
         Map<String, String> es = lang(fisk, "es_ES");
         Set<String> existing = new HashSet<>();
         FiskContent.ITEMS.getEntries().forEach(h -> existing.add(h.getId().getPath()));
         FiskContent.BLOCKS.getEntries().forEach(h -> existing.add(h.getId().getPath()));
         Set<String> wanted = new TreeSet<>();

         for (HeroPack pack : HeroPackManager.packs()) {
            if (pack != fisk) {
               for (String ns : pack.namespaces()) {
                  for (String file : pack.listFiles("assets/" + ns + "/data/")) {
                     if (file.endsWith(".json") || file.endsWith(".js")) {
                        try {
                           Matcher m = REF.matcher(pack.readString(file));

                           while (m.find()) {
                              wanted.add(m.group(1));
                           }
                        } catch (Exception var12) {
                        }
                     }
                  }
               }
            }
         }

         for (String name : wanted) {
            if (!existing.contains(name)) {
               boolean block = en.containsKey("tile." + name + ".name");
               boolean item = en.containsKey("item." + name + ".name");
               if (block || item) {
                  String tex = block ? "assets/fiskheroes/textures/blocks/" + name : "assets/fiskheroes/textures/items/" + name;
                  if (fisk.has(tex + ".png") || block && (fisk.has(tex + "_side.png") || fisk.has(tex + "_top.png"))) {
                     String key = (block ? "tile." : "item.") + name + ".name";
                     NAMES_EN.put(name, en.get(key));
                     NAMES_ES.put(name, es.getOrDefault(key, en.get(key)));
                     if (block) {
                        DeferredBlock<AutoFiskItems.Simple> b = FiskContent.BLOCKS
                           .register(name, () -> new AutoFiskItems.Simple(Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE)));
                        FiskContent.addToTab(
                           FiskContent.ITEMS.register(name, () -> new BlockItem((Block)b.get(), new net.minecraft.world.item.Item.Properties()))
                        );
                     } else {
                        FiskContent.addToTab(FiskContent.ITEMS.register(name, () -> new Item(new net.minecraft.world.item.Item.Properties())));
                     }

                     CREATED.put(name, block);
                  }
               }
            }
         }

         if (!CREATED.isEmpty()) {
            FiskCompat.LOGGER.info("FiskCompat: creados {} objetos de Fisk que usan los heropacks: {}", CREATED.size(), CREATED.keySet());
         }
      }
   }

   private static Map<String, String> lang(HeroPack pack, String locale) {
      Map<String, String> out = new HashMap<>();
      String rel = "assets/fiskheroes/lang/" + locale + ".lang";
      if (!pack.has(rel)) {
         return out;
      } else {
         try {
            for (String line : pack.readString(rel).split("\\r?\\n")) {
               int eq = line.indexOf(61);
               if (eq > 0 && !line.startsWith("#")) {
                  out.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
               }
            }
         } catch (Exception var9) {
         }

         return out;
      }
   }

   public static final class Simple extends Block {
      public Simple(Properties p) {
         super(p);
      }

      protected List<ItemStack> getDrops(BlockState state, Builder params) {
         return List.of(new ItemStack(this.asItem()));
      }
   }
}

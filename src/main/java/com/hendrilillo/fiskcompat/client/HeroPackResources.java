package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.client.particle.FiskParticles;
import com.hendrilillo.fiskcompat.client.sound.SoundPacks;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PackResources.ResourceOutput;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.Pack.Metadata;
import net.minecraft.server.packs.repository.Pack.ResourcesSupplier;
import net.minecraft.server.packs.resources.IoSupplier;

public final class HeroPackResources extends AbstractPackResources {
   public static final String ID = "fiskcompat_heropacks";
   private static final Map<String, byte[]> GENERATED = new ConcurrentHashMap<>();
   public static final String ICON_PREFIX = "item/icon/";

   public HeroPackResources(PackLocationInfo location) {
      super(location);
   }

   public static PackLocationInfo locationInfo() {
      return new PackLocationInfo("fiskcompat_heropacks", Component.literal("FiskCompat: Heropacks"), PackSource.BUILT_IN, Optional.empty());
   }

   public static ResourcesSupplier supplier() {
      return new ResourcesSupplier() {
         public PackResources openPrimary(PackLocationInfo location) {
            return new HeroPackResources(location);
         }

         public PackResources openFull(PackLocationInfo location, Metadata metadata) {
            return new HeroPackResources(location);
         }
      };
   }

   public static void putGenerated(String namespace, String path, String content) {
      GENERATED.put("assets/" + namespace + "/" + path, content.getBytes(StandardCharsets.UTF_8));
   }

   public static void putGeneratedBytes(String namespace, String path, byte[] content) {
      GENERATED.put("assets/" + namespace + "/" + path, content);
   }

   public static void clearGenerated() {
      GENERATED.clear();
   }

   private static byte[] iconModel(ResourceLocation location) {
      if (!location.getNamespace().equals("fiskcompat")) {
         return null;
      } else {
         String prefix = "models/item/icon/";
         String path = location.getPath();
         if (path.startsWith(prefix) && path.endsWith(".json")) {
            String rest = path.substring(prefix.length(), path.length() - 5);
            int slash = rest.indexOf(47);
            if (slash < 0) {
               return null;
            } else {
               String tex = rest.substring(0, slash) + ":items/heroes/" + rest.substring(slash + 1);
               return ("{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + tex + "\"}}").getBytes(StandardCharsets.UTF_8);
            }
         } else {
            return null;
         }
      }
   }

   private static boolean allowedNamespace(String ns) {
      return !ns.equals("minecraft") && !ns.equals("fiskcompat") && !ns.equals("realms");
   }

   public IoSupplier<InputStream> getRootResource(String... elements) {
      if (elements.length == 1 && elements[0].equals("pack.mcmeta")) {
         int format = SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES);
         String json = "{\"pack\":{\"pack_format\":" + format + ",\"description\":\"Assets de los heropacks\"}}";
         return () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
      } else {
         return null;
      }
   }

   public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
      if (type != PackType.CLIENT_RESOURCES) {
         return null;
      } else {
         FiskParticles.generateTextures();
         String key = "assets/" + location.getNamespace() + "/" + location.getPath();
         byte[] gen = GENERATED.get(key);
         if (gen != null) {
            return () -> new ByteArrayInputStream(gen);
         } else {
            byte[] icon = iconModel(location);
            if (icon != null) {
               return () -> new ByteArrayInputStream(icon);
            } else if (!allowedNamespace(location.getNamespace())) {
               return null;
            } else if (SoundPacks.isSoundPath(location.getPath()) && SoundPacks.has(location.getNamespace(), location.getPath())) {
               return () -> SoundPacks.open(location.getNamespace(), location.getPath());
            } else {
               Optional<HeroPack> pack = HeroPackManager.findAsset(location.getNamespace(), location.getPath());
               if (pack.isEmpty()) {
                  return null;
               } else {
                  HeroPack p = pack.get();
                  return () -> p.open(key);
               }
            }
         }
      }
   }

   public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
      if (type == PackType.CLIENT_RESOURCES) {
         FiskParticles.generateTextures();
         String genPrefix = "assets/" + namespace + "/" + path;
         GENERATED.forEach((k, v) -> {
            if (k.startsWith(genPrefix)) {
               ResourceLocation rlx = ResourceLocation.tryBuild(namespace, k.substring(("assets/" + namespace + "/").length()));
               if (rlx != null) {
                  output.accept(rlx, (IoSupplier)() -> new ByteArrayInputStream(v));
               }
            }
         });
         if (namespace.equals("fiskcompat") && "models/item/icon/".startsWith(path.endsWith("/") ? path : path + "/")
            || namespace.equals("fiskcompat") && path.startsWith("models/item/icon/")) {
            for (String icon : HeroPackManager.listAssets("textures/items/heroes/")) {
               if (icon.endsWith(".png")) {
                  int c = icon.indexOf(58);
                  String modelPath = "models/item/icon/" + icon.substring(0, c) + "/" + icon.substring(c + 1, icon.length() - 4) + ".json";
                  ResourceLocation rl = ResourceLocation.tryBuild(namespace, modelPath);
                  if (rl != null && modelPath.startsWith(path)) {
                     byte[] data = iconModel(rl);
                     if (data != null) {
                        output.accept(rl, (IoSupplier)() -> new ByteArrayInputStream(data));
                     }
                  }
               }
            }
         }

         if (allowedNamespace(namespace)) {
            if (path.equals("sounds") || path.startsWith("sounds/")) {
               for (String f : SoundPacks.list(namespace, path)) {
                  ResourceLocation rl = ResourceLocation.tryBuild(namespace, f);
                  if (rl != null) {
                     output.accept(rl, (IoSupplier)() -> SoundPacks.open(namespace, f));
                  }
               }
            }

            for (HeroPack pack : HeroPackManager.packs()) {
               if (pack.namespaces().contains(namespace)) {
                  String base = "assets/" + namespace + "/";

                  for (String file : pack.listFiles(base + path)) {
                     String rel = file.substring(base.length());
                     if (!rel.startsWith("models/") || rel.startsWith("models/block/") || rel.startsWith("models/item/")) {
                        ResourceLocation rl = ResourceLocation.tryBuild(namespace, file.substring(base.length()));
                        if (rl != null) {
                           output.accept(rl, (IoSupplier)() -> pack.open(file));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public Set<String> getNamespaces(PackType type) {
      Set<String> out = new LinkedHashSet<>();
      if (type != PackType.CLIENT_RESOURCES) {
         return out;
      } else {
         for (HeroPack pack : HeroPackManager.packs()) {
            for (String ns : pack.namespaces()) {
               if (allowedNamespace(ns) && ResourceLocation.isValidNamespace(ns)) {
                  out.add(ns);
               }
            }
         }

         for (String k : GENERATED.keySet()) {
            out.add(k.split("/")[1]);
         }

         SoundPacks.ensureStarted();

         for (String nsx : SoundPacks.namespaces()) {
            if (allowedNamespace(nsx)) {
               out.add(nsx);
            }
         }

         out.add("fiskcompat");
         return out;
      }
   }

   public void close() {
   }

   static {
      putGenerated(
         "minecraft",
         "atlases/blocks.json",
         "{\"sources\":[{\"type\":\"directory\",\"source\":\"items\",\"prefix\":\"items/\"},{\"type\":\"directory\",\"source\":\"blocks\",\"prefix\":\"blocks/\"},{\"type\":\"single\",\"resource\":\"fiskheroes:models/tiles/suit_fabricator\"},{\"type\":\"single\",\"resource\":\"fiskheroes:models/tiles/cosmic_suit_fabricator\"}]}"
      );
   }
}

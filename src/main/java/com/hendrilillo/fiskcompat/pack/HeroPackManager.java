package com.hendrilillo.fiskcompat.pack;

import com.hendrilillo.fiskcompat.FiskCompat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class HeroPackManager {
   public static final String[] FOLDERS = new String[]{"heropacks", "fiskheroes"};
   private static final List<HeroPack> PACKS = new ArrayList<>();

   private HeroPackManager() {
   }

   public static synchronized void load(Path gameDir) {
      closeAll();

      try {
         Files.createDirectories(gameDir.resolve(FOLDERS[0]));
      } catch (IOException var12) {
      }

      for (String folder : FOLDERS) {
         Path dir = gameDir.resolve(folder);
         if (Files.isDirectory(dir)) {
            try (Stream<Path> s = Files.list(dir)) {
               for (Path p : s.sorted().toList()) {
                  if (!p.getFileName().toString().startsWith(".")) {
                     try {
                        HeroPack pack = HeroPack.open(p);
                        if (pack != null) {
                           PACKS.add(pack);
                           FiskCompat.LOGGER.info("Heropack encontrado: {} [{}]", pack.displayName(), pack);
                        }
                     } catch (Exception var10) {
                        FiskCompat.LOGGER.error("No se pudo abrir el heropack {}", p, var10);
                     }
                  }
               }
            } catch (IOException var14) {
               FiskCompat.LOGGER.error("No se pudo leer la carpeta {}", dir, var14);
            }
         }
      }

      PACKS.sort(Comparator.comparing(px -> !px.domain().equals("fiskheroes")));
      if (PACKS.stream().noneMatch(px -> px.domain().equals("fiskheroes"))) {
         FiskCompat.LOGGER
            .warn(
               "No se ha encontrado el jar de Fisk's Superheroes en /heropacks. Muchos heropacks usan sus scripts base (fiskheroes:external/utils...) y fallar\u00e1n sin \u00e9l."
            );
      }
   }

   public static synchronized void closeAll() {
      for (HeroPack p : PACKS) {
         try {
            p.close();
         } catch (IOException var3) {
         }
      }

      PACKS.clear();
   }

   public static List<HeroPack> packs() {
      return Collections.unmodifiableList(PACKS);
   }

   public static boolean isLoaded(String domain) {
      return PACKS.stream().anyMatch(p -> p.domain().equals(domain));
   }

   public static Optional<HeroPack> findAsset(String namespace, String path) {
      String rel = "assets/" + namespace + "/" + path;

      for (int i = PACKS.size() - 1; i >= 0; i--) {
         if (PACKS.get(i).has(rel)) {
            return Optional.of(PACKS.get(i));
         }
      }

      return Optional.empty();
   }

   public static Optional<String> readAsset(String namespace, String path) {
      Optional<HeroPack> pack = findAsset(namespace, path);
      if (pack.isEmpty()) {
         return Optional.empty();
      } else {
         try {
            return Optional.of(pack.get().readString("assets/" + namespace + "/" + path));
         } catch (IOException var4) {
            return Optional.empty();
         }
      }
   }

   public static InputStream openAsset(String namespace, String path) throws IOException {
      Optional<HeroPack> pack = findAsset(namespace, path);
      if (pack.isEmpty()) {
         throw new IOException("No existe " + namespace + ":" + path);
      } else {
         return pack.get().open("assets/" + namespace + "/" + path);
      }
   }

   public static Set<String> listAssets(String dir) {
      Set<String> out = new LinkedHashSet<>();

      for (HeroPack pack : PACKS) {
         for (String ns : pack.namespaces()) {
            String prefix = "assets/" + ns + "/" + dir;

            for (String f : pack.listFiles(prefix)) {
               out.add(ns + ":" + f.substring(prefix.length()));
            }
         }
      }

      return out;
   }
}

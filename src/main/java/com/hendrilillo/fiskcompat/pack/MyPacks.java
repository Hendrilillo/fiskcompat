package com.hendrilillo.fiskcompat.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.packs.PackInstaller;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Heropacks que se instalan solos al arrancar: los que el usuario usa con este mod, ya probados. Se bajan de su página
 * oficial de CurseForge con la clave del propio usuario (config/fiskcompat-curseforge.txt), así que se respeta lo que
 * permita cada autor; el mod no lleva ningún heropack dentro.
 * <p>
 * Cada heropack se instala una sola vez: si luego lo borras o lo desactivas, no vuelve (queda apuntado en
 * config/fiskcompat-mispacks.txt; borra su línea para que se vuelva a instalar).
 */
public final class MyPacks {
   private MyPacks() {
   }

   /** Lo que se busca en CurseForge y el "domain" que tiene que tener el heropack para saber que es el bueno. */
   public record Wanted(String search, String domain, String name) {
   }

   public static final List<Wanted> LIST = List.of(
      new Wanted("Soul Industries", "sind", "Soul Industries (Iron Man)"),
      new Wanted("Secret Heroes", "secretheroes", "Secret Heroes"),
      new Wanted("Knights", "knights", "Knights"),
      new Wanted("JMCT", "jmctheroes", "JMCT Heropack"),
      new Wanted("Advanced Heroes", "ahhp", "Advanced Heroes"),
      new Wanted("Burden", "burden", "Burden"),
      new Wanted("CW Heropack", "cwheropack", "CW Heropack"),
      new Wanted("DFisk", "dfiskpack", "DFisk Heropack"),
      new Wanted("Spider Addon", "spideraddon", "Spider Addon"),
      new Wanted("Spider Freaks", "spiderfreak", "Spider Freaks"),
      new Wanted("Spiders Heropack", "symbiote", "Spiders Heropack"),
      new Wanted("Superior", "ironspider", "Superior (Iron Spider)"),
      new Wanted("The Pack With Things", "pack", "The Pack With Things"),
      new Wanted("The Melon Farm", "tmf", "The Melon Farm")
   );
   private static final String AGENT = "Hendrilillo/fiskcompat (github.com/Hendrilillo/fiskcompat)";
   private static final long MAX_SIZE = 100L * 1024 * 1024;
   /** Resultado de la última vez, para enseñarlo en el juego. */
   public static final List<String> lastReport = new ArrayList<>();

   private static Path doneFile() {
      return FMLPaths.CONFIGDIR.get().resolve("fiskcompat-mispacks.txt");
   }

   private static Set<String> done() {
      Set<String> out = new HashSet<>();

      try {
         if (Files.exists(doneFile())) {
            for (String l : Files.readAllLines(doneFile(), StandardCharsets.UTF_8)) {
               l = l.trim();
               if (!l.isEmpty() && !l.startsWith("#")) {
                  out.add(l.split("\\s")[0]);
               }
            }
         }
      } catch (Exception var3) {
      }

      return out;
   }

   private static void markDone(String domain, String what) {
      try {
         if (!Files.exists(doneFile())) {
            Files.writeString(
               doneFile(),
               "# Heropacks que FiskCompat ya instaló solo. Borra una línea para que se vuelva a instalar.\n",
               StandardCharsets.UTF_8
            );
         }

         Files.writeString(doneFile(), domain + "   " + what + "\n", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
      } catch (Exception var3) {
      }
   }

   /** La clave de CurseForge del usuario, o null. */
   public static String key() {
      Path f = FMLPaths.CONFIGDIR.get().resolve("fiskcompat-curseforge.txt");

      try {
         if (Files.exists(f)) {
            for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
               line = line.trim();
               if (!line.isEmpty() && !line.startsWith("#")) {
                  return line;
               }
            }
         }
      } catch (Exception var3) {
      }

      return null;
   }

   private static JsonObject api(HttpClient http, String key, String url) throws Exception {
      HttpResponse<String> r = http.send(
         HttpRequest.newBuilder(URI.create(url)).header("x-api-key", key).header("Accept", "application/json").header("User-Agent", AGENT).timeout(Duration.ofSeconds(30)).build(),
         HttpResponse.BodyHandlers.ofString()
      );
      if (r.statusCode() == 403) {
         throw new java.io.IOException("CurseForge rechazó la conexión (403): revisa que la clave esté bien copiada");
      } else if (r.statusCode() != 200) {
         throw new java.io.IOException("CurseForge respondió " + r.statusCode());
      } else {
         return JsonParser.parseString(r.body()).getAsJsonObject();
      }
   }

   /**
    * Instala los heropacks de la lista que falten. Devuelve true si se ha añadido alguno (hay que volver a leer la
    * carpeta de heropacks).
    */
   public static boolean ensure() {
      lastReport.clear();
      if ("false".equals(System.getProperty("fiskcompat.myPacks"))) {
         return false;
      }

      Set<String> have = new HashSet<>(done());

      for (PackInstaller.Entry e : PackInstaller.scan()) {
         have.add(e.domain());
      }

      List<Wanted> missing = LIST.stream().filter(w -> !have.contains(w.domain())).toList();
      if (missing.isEmpty()) {
         return false;
      }

      String key = key();
      if (key == null) {
         FiskCompat.LOGGER.info("FiskCompat: faltan {} heropacks de tu lista, pero no hay clave de CurseForge en config/fiskcompat-curseforge.txt", missing.size());
         lastReport.add("Faltan " + missing.size() + " heropacks: pon tu clave de CurseForge en config/fiskcompat-curseforge.txt");
         return false;
      }

      HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();
      boolean added = false;
      FiskCompat.LOGGER.info("FiskCompat: instalando {} heropacks de tu lista desde CurseForge...", missing.size());

      for (Wanted w : missing) {
         try {
            String res = install(http, key, w);
            lastReport.add(w.name() + ": " + res);
            FiskCompat.LOGGER.info("FiskCompat: {}: {}", w.name(), res);
            added |= res.startsWith("instalado");
         } catch (Exception var8) {
            String msg = var8.getMessage() == null ? var8.toString() : var8.getMessage();
            lastReport.add(w.name() + ": no se pudo (" + msg + ")");
            FiskCompat.LOGGER.warn("FiskCompat: no se pudo instalar {}: {}", w.name(), msg);
            if (msg.contains("403")) {
               // Con la clave mal no merece la pena seguir probando
               break;
            }
         }
      }

      return added;
   }

   private static String install(HttpClient http, String key, Wanted w) throws Exception {
      JsonObject search = api(
         http,
         key,
         "https://api.curseforge.com/v1/mods/search?gameId=432&gameVersion=1.7.10&pageSize=10&sortField=6&sortOrder=desc&searchFilter="
            + URLEncoder.encode(w.search(), StandardCharsets.UTF_8)
      );
      Set<String> blocked = new LinkedHashSet<>();
      int tries = 0;

      for (JsonElement me : search.getAsJsonArray("data")) {
         JsonObject mod = me.getAsJsonObject();
         if (!mod.has("latestFiles")) {
            continue;
         }

         // El archivo más nuevo de 1.7.10 que sea un heropack (.zip / .jar)
         JsonObject file = null;

         for (JsonElement fe : mod.getAsJsonArray("latestFiles")) {
            JsonObject fo = fe.getAsJsonObject();
            String n = fo.get("fileName").getAsString().toLowerCase(Locale.ROOT);
            boolean old = false;

            for (JsonElement gv : fo.getAsJsonArray("gameVersions")) {
               old |= gv.getAsString().startsWith("1.7");
            }

            if ((n.endsWith(".zip") || n.endsWith(".jar")) && old && (file == null || fo.get("id").getAsLong() > file.get("id").getAsLong())) {
               file = fo;
            }
         }

         if (file == null) {
            continue;
         }

         JsonElement url = file.get("downloadUrl");
         if (url == null || url.isJsonNull()) {
            blocked.add(mod.get("name").getAsString());
            continue;
         }

         if (++tries > 4) {
            break;
         }

         String u = url.getAsString().replace(" ", "%20");
         if (!u.startsWith("https://edge.forgecdn.net/") && !u.startsWith("https://mediafilez.forgecdn.net/")) {
            continue;
         }

         String name = file.get("fileName").getAsString().replaceAll("[\\\\/:*?\"<>|]", "_");
         Path dir = PackInstaller.packDir();
         Path tmpDir = dir.resolve(".download");
         Files.createDirectories(tmpDir);
         Path tmp = tmpDir.resolve(name);

         try {
            HttpResponse<InputStream> r = http.send(
               HttpRequest.newBuilder(URI.create(u)).header("User-Agent", AGENT).timeout(Duration.ofMinutes(5)).build(), HttpResponse.BodyHandlers.ofInputStream()
            );
            if (r.statusCode() != 200) {
               continue;
            }

            long total = 0L;

            try (InputStream in = r.body(); OutputStream os = Files.newOutputStream(tmp)) {
               byte[] buf = new byte[65536];

               int n;
               while ((n = in.read(buf)) > 0) {
                  total += n;
                  if (total > MAX_SIZE) {
                     throw new java.io.IOException("demasiado grande");
                  }

                  os.write(buf, 0, n);
               }
            }

            PackInstaller.Entry probe = PackInstaller.read(tmp, true);
            if (probe != null && w.domain().equals(probe.domain())) {
               Path dest = dir.resolve(name);
               if (Files.exists(dest)) {
                  dest = dir.resolve(w.domain() + "-" + name);
               }

               Files.move(tmp, dest);
               markDone(w.domain(), name);
               return "instalado (" + name + ")";
            }
         } finally {
            Files.deleteIfExists(tmp);
         }
      }

      if (!blocked.isEmpty()) {
         return "su autor no permite descargarlo desde otros programas; bájalo a mano de CurseForge (" + String.join(", ", blocked) + ")";
      } else {
         return "no encontrado en CurseForge";
      }
   }
}

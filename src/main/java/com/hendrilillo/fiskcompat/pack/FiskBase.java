package com.hendrilillo.fiskcompat.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.FiskCompat;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.stream.Stream;

/**
 * El pack base de Fisk (el jar original del mod Fisk's Superheroes, del que salen los trajes, modelos, texturas y
 * sonidos base). Este mod no lo incluye: si no está en la carpeta de heropacks, se descarga solo de la página oficial
 * del mod en Modrinth la primera vez, y se comprueba que el archivo es el auténtico (su huella SHA-512).
 */
public final class FiskBase {
   private FiskBase() {
   }

   public static final String DOMAIN = "fiskheroes";
   private static final String API = "https://api.modrinth.com/v2/project/fiskheroes/version";
   private static final String AGENT = "Hendrilillo/fiskcompat (github.com/Hendrilillo/fiskcompat)";
   /** Por qué falló la última descarga (null si no se intentó o fue bien). */
   public static volatile String lastError;

   public static boolean present() {
      return HeroPackManager.packs().stream().anyMatch(p -> DOMAIN.equals(p.domain()));
   }

   /** ¿El usuario lo tiene desactivado a propósito en el instalador? Entonces no se vuelve a descargar. */
   private static boolean deselected(Path gameDir) {
      Path dir = gameDir.resolve(HeroPackManager.FOLDERS[0]).resolve(".deselected");
      if (!Files.isDirectory(dir)) {
         return false;
      } else {
         try (Stream<Path> s = Files.list(dir)) {
            return s.anyMatch(p -> p.getFileName().toString().toLowerCase().contains("fiskheroes"));
         } catch (Exception var7) {
            return false;
         }
      }
   }

   /**
    * Si falta el pack base (y no está desactivado a propósito), lo descarga. Devuelve true si ahora hay un archivo
    * nuevo en la carpeta de heropacks (hay que volver a leerla).
    */
   public static boolean ensure(Path gameDir) {
      if (!present() && !deselected(gameDir) && !"false".equals(System.getProperty("fiskcompat.downloadBase"))) {
         try {
            Path file = download(gameDir);
            lastError = null;
            FiskCompat.LOGGER.info("FiskCompat: pack base de Fisk descargado de Modrinth: {}", file.getFileName());
            return true;
         } catch (Throwable var2) {
            lastError = var2.getMessage() == null ? var2.toString() : var2.getMessage();
            FiskCompat.LOGGER
               .warn(
                  "FiskCompat: falta el pack base de Fisk y no se pudo descargar ({}). Descarga Fisk's Superheroes 1.7.10 y pon el .jar en la carpeta heropacks.",
                  lastError
               );
            return false;
         }
      } else {
         return false;
      }
   }

   /** Descarga la última versión del jar de Fisk desde Modrinth a la carpeta de heropacks. */
   public static Path download(Path gameDir) throws Exception {
      FiskCompat.LOGGER.info("FiskCompat: falta el pack base de Fisk; descargándolo de Modrinth (unos 14 MB)...");
      HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();
      HttpResponse<String> list = http.send(
         HttpRequest.newBuilder(URI.create(API)).header("User-Agent", AGENT).timeout(Duration.ofSeconds(30)).build(), HttpResponse.BodyHandlers.ofString()
      );
      if (list.statusCode() != 200) {
         throw new java.io.IOException("Modrinth respondió " + list.statusCode());
      } else {
         JsonArray versions = JsonParser.parseString(list.body()).getAsJsonArray();
         JsonObject chosen = null;

         // La lista viene de la más nueva a la más vieja: la primera con un .jar
         for (JsonElement v : versions) {
            for (JsonElement f : v.getAsJsonObject().getAsJsonArray("files")) {
               JsonObject fo = f.getAsJsonObject();
               if (fo.get("filename").getAsString().endsWith(".jar") && (chosen == null || fo.has("primary") && fo.get("primary").getAsBoolean())) {
                  chosen = fo;
               }
            }

            if (chosen != null) {
               break;
            }
         }

         if (chosen == null) {
            throw new java.io.IOException("Modrinth no tiene ningún archivo del mod");
         } else {
            String url = chosen.get("url").getAsString();
            if (!url.startsWith("https://cdn.modrinth.com/")) {
               throw new java.io.IOException("enlace de descarga inesperado");
            } else {
               String name = chosen.get("filename").getAsString().replaceAll("[\\\\/:*?\"<>|]", "_");
               String sha512 = chosen.getAsJsonObject("hashes").get("sha512").getAsString();
               Path dir = gameDir.resolve(HeroPackManager.FOLDERS[0]);
               Path tmpDir = dir.resolve(".download");
               Files.createDirectories(tmpDir);
               Path tmp = tmpDir.resolve(name + ".part");

               try {
                  HttpResponse<InputStream> res = http.send(
                     HttpRequest.newBuilder(URI.create(url)).header("User-Agent", AGENT).timeout(Duration.ofMinutes(5)).build(),
                     HttpResponse.BodyHandlers.ofInputStream()
                  );
                  if (res.statusCode() != 200) {
                     throw new java.io.IOException("la descarga respondió " + res.statusCode());
                  }

                  MessageDigest md = MessageDigest.getInstance("SHA-512");

                  try (InputStream in = res.body(); var out = Files.newOutputStream(tmp)) {
                     byte[] buf = new byte[65536];

                     int n;
                     while ((n = in.read(buf)) > 0) {
                        md.update(buf, 0, n);
                        out.write(buf, 0, n);
                     }
                  }

                  if (!HexFormat.of().formatHex(md.digest()).equalsIgnoreCase(sha512)) {
                     throw new java.io.IOException("el archivo descargado no coincide con el de Modrinth");
                  }

                  Path dest = dir.resolve(name);
                  Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
                  return dest;
               } finally {
                  Files.deleteIfExists(tmp);
               }
            }
         }
      }
   }
}

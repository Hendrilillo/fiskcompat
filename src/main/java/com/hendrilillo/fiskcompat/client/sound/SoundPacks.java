package com.hendrilillo.fiskcompat.client.sound;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import net.neoforged.fml.loading.FMLPaths;

public final class SoundPacks {
   private static final Map<String, FileSystem> ZIPS = new ConcurrentHashMap<>();
   private static final Map<String, SoundPacks.Range> RANGES = new ConcurrentHashMap<>();
   private static CompletableFuture<Void> ready = CompletableFuture.completedFuture(null);
   private static String signature;
   private static final Map<String, Map<String, String>> LOWER = new ConcurrentHashMap<>();

   private SoundPacks() {
   }

   public static Path cacheDir() {
      return FMLPaths.GAMEDIR.get().resolve("fiskcompat").resolve("sounds");
   }

   public static synchronized void ensureStarted() {
      List<SoundPacks.Repo> repos = new ArrayList<>();
      Map<String, SoundPacks.Range> ranges = new HashMap<>();

      for (HeroPack pack : HeroPackManager.packs()) {
         if (pack.info().has("sounds") && pack.info().get("sounds").isJsonObject()) {
            JsonObject s = pack.info().getAsJsonObject("sounds");
            if (s.has("download") && s.get("download").isJsonObject()) {
               JsonObject d = s.getAsJsonObject("download");

               try {
                  repos.add(new SoundPacks.Repo(pack.domain(), d.get("repository").getAsString(), (int)d.get("version").getAsDouble()));
               } catch (Exception var8) {
                  FiskCompat.LOGGER.warn("heropack.json de {}: 'sounds.download' no v\u00e1lido", pack.domain());
               }
            }

            if (s.has("range") && s.get("range").isJsonObject()) {
               for (Entry<String, JsonElement> e : s.getAsJsonObject("range").entrySet()) {
                  SoundPacks.Range r = SoundPacks.Range.read(e.getValue());
                  if (r != null) {
                     ranges.put(pack.domain() + ":" + e.getKey(), r);
                  }
               }
            }
         }
      }

      String sig = repos.toString();
      if (!sig.equals(signature)) {
         signature = sig;
         RANGES.clear();
         RANGES.putAll(ranges);
         closeAll();
         ready = CompletableFuture.runAsync(() -> {
            for (SoundPacks.Repo rx : repos) {
               try {
                  Path zip = fetch(rx);
                  if (zip != null) {
                     ZIPS.put(rx.domain(), FileSystems.newFileSystem(zip));
                  }
               } catch (Exception var4x) {
                  FiskCompat.LOGGER.error("No se pudieron cargar los sonidos de {} ({}): {}", new Object[]{rx.domain(), rx.url(), var4x.toString()});
               }
            }
         });
      }
   }

   private static void closeAll() {
      for (FileSystem fs : ZIPS.values()) {
         try {
            fs.close();
         } catch (IOException var3) {
         }
      }

      ZIPS.clear();
   }

   private static Path fetch(SoundPacks.Repo r) throws IOException {
      Path dir = cacheDir();
      Files.createDirectories(dir);
      Path file = dir.resolve(r.fileName());
      if (Files.isRegularFile(file) && Files.size(file) > 0L) {
         return file;
      } else {
         FiskCompat.LOGGER.info("Descargando los sonidos de {} desde {}", r.domain(), r.url());
         HttpURLConnection c = (HttpURLConnection)URI.create(r.url()).toURL().openConnection();
         c.setConnectTimeout(15000);
         c.setReadTimeout(60000);
         c.setRequestProperty("User-Agent", "FiskCompat");
         int code = c.getResponseCode();
         if (code != 200) {
            throw new IOException("HTTP " + code);
         } else {
            Path tmp = dir.resolve(r.fileName() + ".part");

            try (InputStream in = c.getInputStream()) {
               Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            }

            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);

            try (Stream<Path> s = Files.list(dir)) {
               s.filter(p -> {
                  String n = p.getFileName().toString();
                  return n.startsWith(r.domain() + "-") && n.endsWith(".zip") && !n.equals(r.fileName());
               }).forEach(p -> {
                  try {
                     Files.deleteIfExists(p);
                  } catch (IOException var2x) {
                  }
               });
            }

            FiskCompat.LOGGER.info("Sonidos de {} descargados ({} KB)", r.domain(), Files.size(file) / 1024L);
            return file;
         }
      }
   }

   private static void await() {
      try {
         ready.get(120L, TimeUnit.SECONDS);
      } catch (Exception var1) {
         FiskCompat.LOGGER.warn("Los sonidos de los heropacks a\u00fan no est\u00e1n listos: {}", var1.toString());
      }
   }

   public static boolean isSoundPath(String path) {
      return path.equals("sounds.json") || path.startsWith("sounds/");
   }

   public static InputStream open(String namespace, String path) throws IOException {
      ensureStarted();
      await();
      FileSystem fs = ZIPS.get(namespace);
      if (fs == null) {
         return null;
      } else {
         Path p = find(namespace, fs, path);
         if (p == null) {
            return null;
         } else {
            return (InputStream)(path.equals("sounds.json")
               ? new ByteArrayInputStream(convertSoundsJson(namespace, Files.readString(p)))
               : Files.newInputStream(p));
         }
      }
   }

   static byte[] convertSoundsJson(String namespace, String text) {
      try {
         JsonObject src = LenientJson.read(text).getAsJsonObject();
         JsonObject root = new JsonObject();

         for (Entry<String, JsonElement> ev : src.entrySet()) {
            root.add(ev.getKey().toLowerCase(Locale.ROOT), ev.getValue());
         }

         for (Entry<String, JsonElement> ev : root.entrySet()) {
            if (ev.getValue().isJsonObject()) {
               JsonObject o = ev.getValue().getAsJsonObject();
               o.remove("category");
               if (o.has("sounds") && o.get("sounds").isJsonArray()) {
                  JsonArray out = new JsonArray();

                  for (JsonElement snd : o.getAsJsonArray("sounds")) {
                     if (snd.isJsonPrimitive()) {
                        String n = snd.getAsString();
                        out.add((n.contains(":") ? n : namespace + ":" + n).toLowerCase(Locale.ROOT));
                     } else if (snd.isJsonObject()) {
                        JsonObject so = snd.getAsJsonObject();
                        boolean event = so.has("type") && "event".equals(so.get("type").getAsString());
                        if (!event && so.has("name") && !so.get("name").getAsString().contains(":")) {
                           so.addProperty("name", namespace + ":" + so.get("name").getAsString());
                        }

                        if (so.has("name")) {
                           so.addProperty("name", so.get("name").getAsString().toLowerCase(Locale.ROOT));
                        }

                        out.add(so);
                     }
                  }

                  o.add("sounds", out);
               }
            }
         }

         return root.toString().getBytes(StandardCharsets.UTF_8);
      } catch (Exception var12) {
         FiskCompat.LOGGER.error("sounds.json de {} no v\u00e1lido: {}", namespace, var12.toString());
         return text.getBytes(StandardCharsets.UTF_8);
      }
   }

   public static boolean has(String namespace, String path) {
      ensureStarted();
      await();
      FileSystem fs = ZIPS.get(namespace);
      return fs != null && find(namespace, fs, path) != null;
   }

   private static Path find(String namespace, FileSystem fs, String path) {
      Path p = fs.getPath("/" + path);
      if (Files.isRegularFile(p)) {
         return p;
      } else {
         Map<String, String> index = LOWER.computeIfAbsent(namespace, k -> {
            Map<String, String> m = new HashMap<>();

            try (Stream<Path> w = Files.walk(fs.getPath("/"))) {
               w.filter(x$0 -> Files.isRegularFile(x$0)).forEach(f -> m.put(f.toString().toLowerCase(Locale.ROOT), f.toString()));
            } catch (IOException var8) {
            }

            return m;
         });
         String real = index.get(("/" + path).toLowerCase(Locale.ROOT));
         return real == null ? null : fs.getPath(real);
      }
   }

   public static List<String> list(String namespace, String dir) {
      ensureStarted();
      await();
      List<String> out = new ArrayList<>();
      FileSystem fs = ZIPS.get(namespace);
      if (fs == null) {
         return out;
      } else {
         Path base = fs.getPath("/" + dir);
         if (!Files.isDirectory(base)) {
            return out;
         } else {
            try (Stream<Path> w = Files.walk(base)) {
               w.filter(x$0 -> Files.isRegularFile(x$0)).forEach(p -> out.add(p.toString().substring(1)));
            } catch (IOException var10) {
            }

            return out;
         }
      }
   }

   public static Set<String> namespaces() {
      return ZIPS.keySet();
   }

   public static SoundPacks.Range range(String eventId) {
      return RANGES.getOrDefault(eventId, SoundPacks.Range.DEFAULT);
   }

   public static record Range(float distance, boolean self, boolean others) {
      public static final SoundPacks.Range DEFAULT = new SoundPacks.Range(16.0F, true, true);

      static SoundPacks.Range read(JsonElement e) {
         if (e == null || e.isJsonNull()) {
            return new SoundPacks.Range(Float.POSITIVE_INFINITY, true, true);
         } else if (e.isJsonPrimitive()) {
            try {
               float f = e.getAsFloat();
               return new SoundPacks.Range(f < 0.0F ? Float.POSITIVE_INFINITY : f, true, true);
            } catch (NumberFormatException var7) {
               return null;
            }
         } else if (!e.isJsonObject()) {
            return null;
         } else {
            JsonObject o = e.getAsJsonObject();
            float d = 16.0F;
            if (o.has("distance")) {
               d = o.get("distance").isJsonNull() ? -1.0F : o.get("distance").getAsFloat();
            }

            boolean self = true;
            boolean others = true;
            if (o.has("target")) {
               String var5 = o.get("target").getAsString();
               switch (var5) {
                  case "ONLY_SELF":
                     others = false;
                     break;
                  case "OTHERS_IN_RANGE":
                  case "ALL_OTHERS":
                     self = false;
               }
            }

            return new SoundPacks.Range(d < 0.0F ? Float.POSITIVE_INFINITY : d, self, others);
         }
      }
   }

   private static record Repo(String domain, String repository, int version) {
      String url() {
         return "https://raw.githubusercontent.com/" + this.repository + "/master/sounds/" + this.version + ".zip";
      }

      String fileName() {
         return this.domain + "-" + this.version + ".zip";
      }
   }
}

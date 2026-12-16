package com.hendrilillo.fiskcompat.client.packs;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.neoforged.fml.loading.FMLPaths;

public final class PackInstaller {
   private PackInstaller() {
   }

   public static Path packDir() {
      return FMLPaths.GAMEDIR.get().resolve(HeroPackManager.FOLDERS[0]);
   }

   public static Path deselectedDir() {
      return packDir().resolve(".deselected");
   }

   public static List<PackInstaller.Entry> scan() {
      List<PackInstaller.Entry> out = new ArrayList<>();

      for (String folder : HeroPackManager.FOLDERS) {
         scanDir(FMLPaths.GAMEDIR.get().resolve(folder), true, out);
      }

      scanDir(deselectedDir(), false, out);
      out.sort(
         Comparator.<PackInstaller.Entry, Boolean>comparing(e -> !e.isBase()).thenComparing(e -> e.name().replaceAll("\u00a7.", "").toLowerCase(Locale.ROOT))
      );
      return out;
   }

   private static void scanDir(Path dir, boolean enabled, List<PackInstaller.Entry> out) {
      if (Files.isDirectory(dir)) {
         try (Stream<Path> s = Files.list(dir)) {
            for (Path p : s.sorted().toList()) {
               if (!p.getFileName().toString().startsWith(".")) {
                  PackInstaller.Entry e = read(p, enabled);
                  if (e != null) {
                     out.add(e);
                  }
               }
            }
         } catch (IOException var9) {
            FiskCompat.LOGGER.warn("No se pudo leer la carpeta {}", dir, var9);
         }
      }
   }

   public static PackInstaller.Entry read(Path p, boolean enabled) {
      try {
         PackInstaller.Entry var17;
         try (HeroPack pack = HeroPack.open(p)) {
            if (pack == null) {
               return null;
            }

            JsonObject info = pack.info();
            String name = str(info, "name", pack.domain());
            String desc = str(info, "description", "");
            String version = str(info, "version", "");
            byte[] icon = null;
            if (pack.has("heropack.png")) {
               try (InputStream in = pack.open("heropack.png")) {
                  icon = in.readAllBytes();
               }
            }

            var17 = new PackInstaller.Entry(p, enabled, name, desc, pack.domain(), version, icon);
         }

         return var17;
      } catch (Exception var15) {
         FiskCompat.LOGGER.warn("No se pudo leer el heropack {}: {}", p, var15.toString());
         return null;
      }
   }

   private static String str(JsonObject o, String key, String def) {
      try {
         return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : def;
      } catch (Exception var4) {
         return def;
      }
   }

   public static PackInstaller.Entry setEnabled(PackInstaller.Entry e, boolean enabled) throws IOException {
      if (e.enabled() == enabled) {
         return e;
      } else {
         Path dest = (enabled ? packDir() : deselectedDir()).resolve(e.fileName());
         Files.createDirectories(dest.getParent());
         dest = unique(dest);
         Files.move(e.file(), dest);
         return new PackInstaller.Entry(dest, enabled, e.name(), e.description(), e.domain(), e.version(), e.icon());
      }
   }

   private static Path unique(Path dest) {
      if (!Files.exists(dest)) {
         return dest;
      } else {
         String n = dest.getFileName().toString();
         int dot = n.lastIndexOf(46);
         String base = dot > 0 ? n.substring(0, dot) : n;
         String ext = dot > 0 ? n.substring(dot) : "";
         int i = 2;

         while (true) {
            Path p = dest.resolveSibling(base + " (" + i + ")" + ext);
            if (!Files.exists(p)) {
               return p;
            }

            i++;
         }
      }
   }

   public static PackInstaller.Installed install(Path src, boolean move) throws IOException {
      PackInstaller.Entry probe = read(src, true);
      if (probe == null) {
         throw new IOException("no_heropack");
      } else {
         Path dir = packDir();
         Files.createDirectories(dir);
         List<PackInstaller.Entry> replaced = new ArrayList<>();

         for (PackInstaller.Entry other : scan()) {
            if (other.enabled() && other.domain().equals(probe.domain()) && !other.file().toAbsolutePath().normalize().equals(src.toAbsolutePath().normalize())
               )
             {
               replaced.add(setEnabled(other, false));
            }
         }

         Path dest = dir.resolve(probe.fileName());
         if (Files.exists(dest)) {
            dest = unique(dest);
         }

         if (move) {
            Files.move(src, dest, StandardCopyOption.REPLACE_EXISTING);
         } else if (Files.isDirectory(src)) {
            Path to = dest;

            try (Stream<Path> walk = Files.walk(src)) {
               for (Path p : walk.toList()) {
                  Path t = to.resolve(src.relativize(p).toString());
                  if (Files.isDirectory(p)) {
                     Files.createDirectories(t);
                  } else {
                     Files.copy(p, t, StandardCopyOption.REPLACE_EXISTING);
                  }
               }
            }
         } else {
            Files.copy(src, dest);
         }

         return new PackInstaller.Installed(
            new PackInstaller.Entry(dest, true, probe.name(), probe.description(), probe.domain(), probe.version(), probe.icon()), replaced
         );
      }
   }

   public static CompletableFuture<PackInstaller.Installed> download(String url, Consumer<Float> progress) {
      return CompletableFuture.supplyAsync(() -> {
         Path tmpDir = packDir().resolve(".download");
         Path tmp = null;

         PackInstaller.Installed var32;
         try {
            Files.createDirectories(tmpDir);
            HttpURLConnection c = open(url.trim());
            String name = fileName(c);
            long total = c.getContentLengthLong();
            tmp = tmpDir.resolve(name);

            try (
               InputStream in = c.getInputStream();
               OutputStream out = Files.newOutputStream(tmp);
            ) {
               byte[] buf = new byte[65536];
               long done = 0L;

               int n;
               while ((n = in.read(buf)) > 0) {
                  out.write(buf, 0, n);
                  done += (long)n;
                  progress.accept(total > 0L ? (float)done / (float)total : -1.0F);
               }
            }

            PackInstaller.Installed r = install(tmp, true);
            FiskCompat.LOGGER.info("Heropack descargado e instalado: {} ({})", r.entry().domain(), r.entry().file());
            var32 = r;
         } catch (IOException var29) {
            throw new CompletionException(var29);
         } finally {
            if (tmp != null) {
               try {
                  Files.deleteIfExists(tmp);
               } catch (IOException var24) {
               }
            }
         }

         return var32;
      });
   }

   private static HttpURLConnection open(String url) throws IOException {
      if (!url.startsWith("http://") && !url.startsWith("https://")) {
         url = "https://" + url;
      }

      for (int i = 0; i < 8; i++) {
         HttpURLConnection c = (HttpURLConnection)URI.create(url).toURL().openConnection();
         c.setInstanceFollowRedirects(false);
         c.setConnectTimeout(15000);
         c.setReadTimeout(60000);
         c.setRequestProperty("User-Agent", "FiskCompat/fiskcompat");
         int code = c.getResponseCode();
         if (code / 100 != 3) {
            if (code != 200) {
               throw new IOException("HTTP " + code);
            }

            String type = c.getContentType();
            if (type != null && type.startsWith("text/html")) {
               throw new IOException("html");
            }

            return c;
         }

         String loc = c.getHeaderField("Location");
         if (loc == null) {
            throw new IOException("HTTP " + code);
         }

         url = URI.create(url).resolve(loc).toString();
      }

      throw new IOException("redirects");
   }

   private static String fileName(HttpURLConnection c) {
      String cd = c.getHeaderField("Content-Disposition");
      String name = null;
      if (cd != null) {
         Matcher m = Pattern.compile("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", 2).matcher(cd);
         if (m.find()) {
            name = URLDecoder.decode(m.group(1), StandardCharsets.UTF_8);
         }
      }

      if (name == null) {
         String path = c.getURL().getPath();
         name = URLDecoder.decode(path.substring(path.lastIndexOf(47) + 1), StandardCharsets.UTF_8);
      }

      name = name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
      if (name.isEmpty()) {
         name = "heropack";
      }

      String low = name.toLowerCase(Locale.ROOT);
      if (!low.endsWith(".zip") && !low.endsWith(".jar")) {
         name = name + ".zip";
      }

      return name;
   }

   public static record Entry(Path file, boolean enabled, String name, String description, String domain, String version, byte[] icon) {
      public boolean isBase() {
         return "fiskheroes".equals(this.domain);
      }

      public String fileName() {
         return this.file.getFileName().toString();
      }
   }

   public static record Installed(PackInstaller.Entry entry, List<PackInstaller.Entry> replaced) {
   }
}

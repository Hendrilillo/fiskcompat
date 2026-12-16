package com.hendrilillo.fiskcompat.pack;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class HeroPack implements Closeable {
   private final Path source;
   private final FileSystem fileSystem;
   private final Path root;
   private final JsonObject info;
   private final String domain;

   private HeroPack(Path source, FileSystem fileSystem, Path root, JsonObject info) {
      this.source = source;
      this.fileSystem = fileSystem;
      this.root = root;
      this.info = info;
      this.domain = info.has("domain") ? info.get("domain").getAsString() : "unknown";
   }

   public static HeroPack open(Path path) throws IOException {
      FileSystem fs = null;
      Path root;
      if (Files.isDirectory(path)) {
         root = path;
      } else {
         String name = path.getFileName().toString().toLowerCase();
         if (!name.endsWith(".zip") && !name.endsWith(".jar")) {
            return null;
         }

         fs = FileSystems.newFileSystem(path);
         root = fs.getPath("/");
      }

      Path infoFile = root.resolve("heropack.json");
      if (!Files.isRegularFile(infoFile)) {
         Path nested = null;

         try (Stream<Path> s = Files.list(root)) {
            nested = s.filter(x$0 -> Files.isDirectory(x$0))
               .filter(d -> !d.getFileName().toString().startsWith("__MACOSX"))
               .filter(d -> Files.isRegularFile(d.resolve("heropack.json")))
               .findFirst()
               .orElse(null);
         } catch (IOException var11) {
         }

         if (nested == null) {
            if (fs != null) {
               fs.close();
            }

            return null;
         }

         root = nested;
         infoFile = nested.resolve("heropack.json");
      }

      JsonObject info;
      try {
         info = LenientJson.parse(Files.readString(infoFile, StandardCharsets.UTF_8)).getAsJsonObject();
      } catch (Exception var8) {
         info = new JsonObject();
      }

      HeroPack pack = new HeroPack(path, fs, root, info);
      if (!info.has("domain")) {
         for (String ns : pack.namespaces()) {
            if (!ns.equals("fiskheroes") && !ns.equals("minecraft")) {
               info.addProperty("domain", ns);
               return new HeroPack(path, fs, root, info);
            }
         }
      }

      return pack;
   }

   public String domain() {
      return this.domain;
   }

   public JsonObject info() {
      return this.info;
   }

   public Path source() {
      return this.source;
   }

   public String displayName() {
      String n = this.info.has("name") ? this.info.get("name").getAsString() : this.domain;
      return n.replaceAll("\u00a7.", "");
   }

   private Path resolve(String rel) {
      return this.root.resolve(rel.startsWith("/") ? rel.substring(1) : rel);
   }

   public boolean has(String rel) {
      return Files.isRegularFile(this.resolve(rel));
   }

   public InputStream open(String rel) throws IOException {
      return Files.newInputStream(this.resolve(rel));
   }

   public String readString(String rel) throws IOException {
      return Files.readString(this.resolve(rel), StandardCharsets.UTF_8);
   }

   public List<String> listFiles(String relDir) {
      Path dir = this.resolve(relDir);
      List<String> out = new ArrayList<>();
      if (!Files.isDirectory(dir)) {
         return out;
      } else {
         try (Stream<Path> walk = Files.walk(dir)) {
            walk.filter(x$0 -> Files.isRegularFile(x$0)).forEach(p -> out.add(this.root.relativize(p).toString().replace('\\', '/')));
         } catch (IOException var9) {
         }

         return out;
      }
   }

   public Set<String> namespaces() {
      Set<String> out = new LinkedHashSet<>();
      Path assets = this.resolve("assets");
      if (Files.isDirectory(assets)) {
         try (Stream<Path> s = Files.list(assets)) {
            s.filter(x$0 -> Files.isDirectory(x$0)).forEach(p -> {
               String n = p.getFileName().toString();
               if (n.endsWith("/")) {
                  n = n.substring(0, n.length() - 1);
               }

               out.add(n);
            });
         } catch (IOException var8) {
         }
      }

      return out;
   }

   @Override
   public void close() throws IOException {
      if (this.fileSystem != null) {
         this.fileSystem.close();
      }
   }

   @Override
   public String toString() {
      return this.domain + " (" + this.source.getFileName() + ")";
   }
}

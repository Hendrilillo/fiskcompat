package com.hendrilillo.fiskcompat.client.packs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.js.AutoFix;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.PowerRegistry;
import com.hendrilillo.fiskcompat.power.modifier.Modifiers;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.neoforged.fml.loading.FMLPaths;

/**
 * "Descargar todos los compatibles": busca heropacks de Fisk en Modrinth (y en CurseForge si el usuario ha puesto su
 * clave), los descarga, los carga y se queda solo con los que cargan sin ningún fallo. Los demás se dejan desactivados.
 * <p>
 * Nada se incluye en el mod: cada heropack se baja de su página oficial.
 */
public final class Catalog {
   private Catalog() {
   }

   private static final String AGENT = "Hendrilillo/fiskcompat (github.com/Hendrilillo/fiskcompat)";
   private static final int MAX_PACKS = 300;
   private static final long MAX_SIZE = 100L * 1024 * 1024;
   private static final String[] QUERIES = new String[]{"heropack", "hero pack", "fiskheroes", "fisk"};

   public record Candidate(String source, String title, String fileName, String url) {
   }

   /** Un heropack recién descargado, pendiente de comprobar. */
   public record Downloaded(PackInstaller.Entry entry, String title, String source) {
   }

   public static final class Summary {
      public final List<String> installed = new ArrayList<>();
      public final List<String> rejected = new ArrayList<>();
      public int found;
      public int already;
      public int notPacks;
      public int failed;
      public int noDistribution;
      public boolean curseforgeUsed;
      public String curseforgeNote;
   }

   public static Path keyFile() {
      return FMLPaths.CONFIGDIR.get().resolve("fiskcompat-curseforge.txt");
   }

   /** La clave de CurseForge del usuario (null si no la ha puesto). Si no existe el archivo, se crea con las instrucciones. */
   public static String curseforgeKey() {
      Path f = keyFile();

      try {
         if (!Files.exists(f)) {
            Files.writeString(
               f,
               "# Clave de CurseForge para descargar heropacks desde el juego (opcional).\n"
                  + "# 1. Entra en https://console.curseforge.com y crea una cuenta (es gratis).\n"
                  + "# 2. En \"API keys\" copia tu clave.\n"
                  + "# 3. Pégala en la línea de abajo (sin el # delante) y guarda el archivo.\n"
                  + "# No compartas este archivo: la clave es personal.\n",
               StandardCharsets.UTF_8
            );
            return null;
         }

         for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
            line = line.trim();
            if (!line.isEmpty() && !line.startsWith("#")) {
               return line;
            }
         }
      } catch (Exception var4) {
      }

      return null;
   }

   private static HttpClient http() {
      return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();
   }

   private static JsonElement getJson(HttpClient http, String url, String key) throws Exception {
      HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).header("User-Agent", AGENT).header("Accept", "application/json").timeout(Duration.ofSeconds(30));
      if (key != null) {
         b.header("x-api-key", key);
      }

      HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
      if (r.statusCode() != 200) {
         throw new java.io.IOException("HTTP " + r.statusCode());
      } else {
         return JsonParser.parseString(r.body());
      }
   }

   private static String enc(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8);
   }

   private static boolean packFile(String name) {
      String n = name.toLowerCase(Locale.ROOT);
      return n.endsWith(".zip") || n.endsWith(".jar");
   }

   /** Heropacks de Fisk (1.7.10) publicados en Modrinth. */
   static List<Candidate> modrinth(HttpClient http, Consumer<String> progress) {
      Map<String, String> projects = new LinkedHashMap<>();

      for (String q : QUERIES) {
         try {
            String facets = enc("[[\"versions:1.7.10\"],[\"project_type:mod\"]]");
            JsonObject res = getJson(http, "https://api.modrinth.com/v2/search?limit=100&query=" + enc(q) + "&facets=" + facets, null).getAsJsonObject();

            for (JsonElement h : res.getAsJsonArray("hits")) {
               JsonObject o = h.getAsJsonObject();
               String slug = o.get("slug").getAsString();
               if (!slug.equals("fiskheroes")) {
                  projects.putIfAbsent(o.get("project_id").getAsString(), o.get("title").getAsString());
               }
            }
         } catch (Exception var10) {
            FiskCompat.LOGGER.warn("Catálogo: Modrinth no respondió a '{}': {}", q, var10.toString());
         }
      }

      List<Candidate> out = new ArrayList<>();

      for (Map.Entry<String, String> p : projects.entrySet()) {
         progress.accept("Modrinth: " + p.getValue());

         try {
            JsonArray versions = getJson(http, "https://api.modrinth.com/v2/project/" + p.getKey() + "/version", null).getAsJsonArray();
            JsonObject chosen = null;

            for (JsonElement v : versions) {
               JsonObject vo = v.getAsJsonObject();
               boolean old = false;

               for (JsonElement gv : vo.getAsJsonArray("game_versions")) {
                  old |= gv.getAsString().equals("1.7.10");
               }

               if (old) {
                  for (JsonElement f : vo.getAsJsonArray("files")) {
                     JsonObject fo = f.getAsJsonObject();
                     if (packFile(fo.get("filename").getAsString()) && (chosen == null || fo.get("primary").getAsBoolean())) {
                        chosen = fo;
                     }
                  }

                  if (chosen != null) {
                     break;
                  }
               }
            }

            if (chosen != null && chosen.get("size").getAsLong() <= MAX_SIZE && chosen.get("url").getAsString().startsWith("https://cdn.modrinth.com/")) {
               out.add(new Candidate("Modrinth", p.getValue(), chosen.get("filename").getAsString(), chosen.get("url").getAsString()));
            }
         } catch (Exception var13) {
            FiskCompat.LOGGER.warn("Catálogo: no se pudo leer {} de Modrinth: {}", p.getValue(), var13.toString());
         }
      }

      return out;
   }

   /** Heropacks de Fisk en CurseForge (hace falta la clave del usuario). */
   static List<Candidate> curseforge(HttpClient http, String key, Summary sum, Consumer<String> progress) {
      Map<Integer, Candidate> out = new LinkedHashMap<>();
      Set<Integer> noDist = new HashSet<>();

      for (String q : QUERIES) {
         for (int index = 0; index < 1000 && out.size() < MAX_PACKS; index += 50) {
            try {
               progress.accept("CurseForge: \"" + q + "\" (" + out.size() + ")");
               // gameId 432 = Minecraft; classId 4546 = Customization (donde se publican los heropacks)
               JsonObject res = getJson(
                     http,
                     "https://api.curseforge.com/v1/mods/search?gameId=432&classId=4546&gameVersion=1.7.10&sortField=6&sortOrder=desc&pageSize=50&index="
                        + index
                        + "&searchFilter="
                        + enc(q),
                     key
                  )
                  .getAsJsonObject();
               JsonArray data = res.getAsJsonArray("data");

               for (JsonElement e : data) {
                  JsonObject mod = e.getAsJsonObject();
                  int id = mod.get("id").getAsInt();
                  if (out.containsKey(id) || !mod.has("latestFiles")) {
                     continue;
                  }

                  JsonObject chosen = null;

                  for (JsonElement f : mod.getAsJsonArray("latestFiles")) {
                     JsonObject fo = f.getAsJsonObject();
                     if (packFile(fo.get("fileName").getAsString())) {
                        chosen = fo;
                     }
                  }

                  if (chosen != null) {
                     JsonElement url = chosen.get("downloadUrl");
                     if (url == null || url.isJsonNull()) {
                        // El autor no permite descargas desde fuera de CurseForge
                        noDist.add(id);
                     } else if (!chosen.has("fileLength") || chosen.get("fileLength").getAsLong() <= MAX_SIZE) {
                        String u = url.getAsString();
                        if (u.startsWith("https://edge.forgecdn.net/") || u.startsWith("https://mediafilez.forgecdn.net/")) {
                           out.put(id, new Candidate("CurseForge", mod.get("name").getAsString(), chosen.get("fileName").getAsString(), u.replace(" ", "%20")));
                        }
                     }
                  }
               }

               if (data.size() < 50) {
                  break;
               }
            } catch (Exception var16) {
               sum.curseforgeNote = var16.getMessage();
               FiskCompat.LOGGER.warn("Catálogo: CurseForge no respondió a '{}': {}", q, var16.toString());
               if (String.valueOf(var16.getMessage()).contains("403")) {
                  return new ArrayList<>(out.values());
               }
               break;
            }
         }
      }

      sum.noDistribution = noDist.size();
      return new ArrayList<>(out.values());
   }

   /**
    * Primera parte (en segundo plano): buscar y descargar. Devuelve los heropacks nuevos, ya puestos en la carpeta de
    * heropacks, pendientes de comprobar.
    */
   public static List<Downloaded> fetch(Summary sum, Consumer<String> progress) {
      HttpClient http = http();
      List<Candidate> candidates = new ArrayList<>(modrinth(http, progress));
      String key = curseforgeKey();
      if (key != null) {
         sum.curseforgeUsed = true;
         candidates.addAll(curseforge(http, key, sum, progress));
      }

      sum.found = candidates.size();
      Set<String> files = new HashSet<>();
      Set<String> domains = new HashSet<>();

      for (PackInstaller.Entry e : PackInstaller.scan()) {
         files.add(e.fileName().toLowerCase(Locale.ROOT));
         domains.add(e.domain());
      }

      List<Downloaded> out = new ArrayList<>();
      Path tmpDir = PackInstaller.packDir().resolve(".download");
      int n = 0;

      for (Candidate c : candidates) {
         n++;
         if (out.size() >= MAX_PACKS) {
            break;
         }

         String name = c.fileName().replaceAll("[\\\\/:*?\"<>|]", "_");
         if (!files.add(name.toLowerCase(Locale.ROOT))) {
            sum.already++;
            continue;
         }

         progress.accept(n + "/" + candidates.size() + "  " + c.title());
         Path tmp = tmpDir.resolve(name);

         try {
            Files.createDirectories(tmpDir);
            HttpResponse<InputStream> res = http.send(
               HttpRequest.newBuilder(URI.create(c.url())).header("User-Agent", AGENT).timeout(Duration.ofMinutes(5)).build(), HttpResponse.BodyHandlers.ofInputStream()
            );
            if (res.statusCode() != 200) {
               throw new java.io.IOException("HTTP " + res.statusCode());
            }

            long total = 0L;

            try (InputStream in = res.body(); var os = Files.newOutputStream(tmp)) {
               byte[] buf = new byte[65536];

               int r;
               while ((r = in.read(buf)) > 0) {
                  total += r;
                  if (total > MAX_SIZE) {
                     throw new java.io.IOException("demasiado grande");
                  }

                  os.write(buf, 0, r);
               }
            }

            PackInstaller.Entry probe = PackInstaller.read(tmp, true);
            if (probe == null) {
               // No es un heropack (un mod normal, un modpack...)
               sum.notPacks++;
            } else if (!domains.add(probe.domain())) {
               sum.already++;
            } else {
               Path dest = PackInstaller.packDir().resolve(name);
               Files.move(tmp, dest);
               out.add(new Downloaded(new PackInstaller.Entry(dest, true, probe.name(), probe.description(), probe.domain(), probe.version(), probe.icon()), c.title(), c.source()));
            }
         } catch (Exception var22) {
            sum.failed++;
            FiskCompat.LOGGER.warn("Catálogo: no se pudo descargar {} ({}): {}", c.title(), c.url(), var22.toString());
         } finally {
            try {
               Files.deleteIfExists(tmp);
            } catch (Exception var19) {
            }
         }
      }

      return out;
   }

   /**
    * Segunda parte (en el hilo del juego, poco a poco): con los heropacks ya recargados, comprobar cada traje de los
    * nuevos. Se llama a step() en cada tick hasta que devuelve true.
    */
   public static final class Checker {
      private final List<Downloaded> packs;
      private final Summary sum;
      private final Map<String, String> problems = new LinkedHashMap<>();
      private final Deque<Object[]> queue = new ArrayDeque<>();
      private int total;

      public Checker(List<Downloaded> packs, Summary sum) {
         this.packs = packs;
         this.sum = sum;

         for (Downloaded d : packs) {
            Set<String> namespaces = new HashSet<>();
            namespaces.add(d.entry().domain());

            for (HeroPack p : HeroPackManager.packs()) {
               if (p.domain().equals(d.entry().domain())) {
                  namespaces.addAll(p.namespaces());
               }
            }

            for (String ns : namespaces) {
               for (Map.Entry<String, String> err : HeroRegistry.errors().entrySet()) {
                  if (err.getKey().startsWith(ns + ":")) {
                     this.problem(d, "no carga el traje " + err.getKey());
                  }
               }

               // Arreglos de escritura aparte, cualquier otra nota (funciones desconocidas, cargas a medias...) lo descarta
               Map<AutoFix.Kind, Map<String, Integer>> notes = AutoFix.snapshot().get(ns);
               if (notes != null) {
                  for (AutoFix.Kind k : notes.keySet()) {
                     if (k != AutoFix.Kind.SYNTAX_FIXED) {
                        this.problem(d, AutoFix.title(k).toLowerCase(Locale.ROOT));
                     }
                  }
               }

               for (HeroDefinition h : HeroRegistry.all()) {
                  if (h.id().startsWith(ns + ":")) {
                     this.queue.add(new Object[]{d, h});
                  }
               }
            }
         }

         this.total = this.queue.size();
      }

      private void problem(Downloaded d, String what) {
         this.problems.putIfAbsent(d.entry().domain(), what);
      }

      public float progress() {
         return this.total == 0 ? 1.0F : 1.0F - (float)this.queue.size() / (float)this.total;
      }

      /** Comprueba trajes durante unos milisegundos. true cuando ha terminado. */
      public boolean step() {
         long until = System.nanoTime() + 40000000L;

         while (!this.queue.isEmpty() && System.nanoTime() < until) {
            Object[] job = this.queue.poll();
            Downloaded d = (Downloaded)job[0];
            HeroDefinition h = (HeroDefinition)job[1];
            if (this.problems.containsKey(d.entry().domain())) {
               continue;
            }

            try {
               for (String powerId : h.powers()) {
                  PowerRegistry.Power power = PowerRegistry.get(powerId);
                  if (power == null) {
                     this.problem(d, "falta el poder " + powerId);
                  } else {
                     for (ModifierEntry m : power.modifiers()) {
                        if (!Modifiers.isKnown(m.type)) {
                           this.problem(d, "habilidad sin programar: " + m.type);
                        }
                     }
                  }
               }

               int before = AutoFix.count(AutoFix.GENERAL, false);
               if (ClientHeroes.renderer(h.id()) == null) {
                  this.problem(d, "no carga el aspecto de " + h.id());
               } else if (AutoFix.count(AutoFix.GENERAL, false) > before) {
                  this.problem(d, "efectos sin programar en " + h.id());
               }

               Map<AutoFix.Kind, Map<String, Integer>> notes = AutoFix.snapshot().get(AutoFix.packOf(h.id()));
               if (notes != null) {
                  for (AutoFix.Kind k : notes.keySet()) {
                     if (k != AutoFix.Kind.SYNTAX_FIXED) {
                        this.problem(d, AutoFix.title(k).toLowerCase(Locale.ROOT));
                     }
                  }
               }
            } catch (Throwable var10) {
               this.problem(d, String.valueOf(var10.getMessage()));
            }
         }

         if (!this.queue.isEmpty()) {
            return false;
         } else {
            this.finish();
            return true;
         }
      }

      private void finish() {
         // Para mover archivos hay que soltarlos (en Windows no se pueden mover abiertos)
         HeroPackManager.closeAll();

         for (Downloaded d : this.packs) {
            String name = HeroPacksScreen.plain(d.entry().name());
            String why = this.problems.get(d.entry().domain());
            if (why == null) {
               this.sum.installed.add(name);
               FiskCompat.LOGGER.info("Catálogo: {} ({}) es compatible: instalado", name, d.source());
            } else {
               this.sum.rejected.add(name + " (" + why + ")");
               FiskCompat.LOGGER.info("Catálogo: {} ({}) no es 100% compatible ({}): se deja desactivado", name, d.source(), why);

               try {
                  PackInstaller.setEnabled(d.entry(), false);
               } catch (Exception var6) {
                  FiskCompat.LOGGER.warn("Catálogo: no se pudo desactivar {}: {}", name, var6.toString());
               }
            }
         }

         HeroPacksScreen.changed = true;
      }
   }
}

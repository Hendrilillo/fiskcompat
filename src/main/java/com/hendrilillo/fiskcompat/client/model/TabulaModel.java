package com.hendrilillo.fiskcompat.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

public final class TabulaModel {
   private static final Map<String, Optional<TabulaModel>> CACHE = new ConcurrentHashMap<>();
   private static final EnumSet<Direction> ALL_FACES = EnumSet.allOf(Direction.class);
   public final List<ModelPart> roots = new ArrayList<>();
   public final Map<String, List<ModelPart>> parts = new LinkedHashMap<>();
   public final Map<ModelPart, PartPose> defaults = new HashMap<>();
   public final Map<ModelPart, float[]> scales = new HashMap<>();
   public int texWidth = 64;
   public int texHeight = 32;
   private boolean invert;
   public final List<ModelPart> ordered = new ArrayList<>();
   public final Map<ModelPart, ModelPart> parent = new HashMap<>();

   public TabulaModel() {
   }

   public static void clearCache() {
      CACHE.clear();
   }

   public static TabulaModel get(String id) {
      return CACHE.computeIfAbsent(id, k -> load(k, false)).orElse(null);
   }

   public static TabulaModel getMirrored(String id) {
      return CACHE.computeIfAbsent(id + "#mirror", k -> load(id, true)).orElse(null);
   }

   public static void transferMirrored(TabulaModel src, TabulaModel dst) {
      int n = Math.min(src.ordered.size(), dst.ordered.size());

      for (int i = 0; i < n; i++) {
         ModelPart a = src.ordered.get(i);
         ModelPart b = dst.ordered.get(i);
         b.x = -a.x;
         b.y = a.y;
         b.z = a.z;
         b.xRot = a.xRot;
         b.yRot = -a.yRot;
         b.zRot = -a.zRot;
         b.visible = a.visible;
      }
   }

   private static Optional<TabulaModel> load(String id, boolean invert) {
      int c = id.indexOf(58);
      ResourceLocation rl = ResourceLocation.tryBuild(c < 0 ? "fiskheroes" : id.substring(0, c), "models/tabula/" + (c < 0 ? id : id.substring(c + 1)) + ".tbl");
      if (rl == null) {
         return Optional.empty();
      } else {
         Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(rl);
         if (res.isEmpty()) {
            FiskCompat.LOGGER.warn("Modelo Tabula no encontrado: {}", rl);
            return Optional.empty();
         } else {
            try {
               Optional var9;
               try (ZipInputStream zip = new ZipInputStream(res.get().open())) {
                  ZipEntry e;
                  do {
                     if ((e = zip.getNextEntry()) == null) {
                        return Optional.empty();
                     }
                  } while (!e.getName().equals("model.json"));

                  JsonObject json = LenientJson.read(new InputStreamReader(zip, StandardCharsets.UTF_8)).getAsJsonObject();
                  TabulaModel m = new TabulaModel();
                  m.invert = invert;
                  if (json.has("parts")) {
                     m.readV5(json);
                  } else {
                     m.readV2(json);
                  }

                  var9 = Optional.of(m);
               }

               return var9;
            } catch (Exception var12) {
               FiskCompat.LOGGER.error("Error leyendo el modelo {}: {}", rl, var12.toString());
               return Optional.empty();
            }
         }
      }
   }

   private static float f(JsonObject o, String k, float def) {
      return o.has(k) ? o.get(k).getAsFloat() : def;
   }

   private void register(String name, ModelPart part, PartPose pose) {
      this.ordered.add(part);
      part.getAllParts().skip(1L).forEach(ch -> this.parent.putIfAbsent(ch, part));
      part.setInitialPose(pose);
      float[] sc = part.xScale == 1.0F && part.yScale == 1.0F && part.zScale == 1.0F ? null : new float[]{part.xScale, part.yScale, part.zScale};
      part.loadPose(pose);
      this.defaults.put(part, pose);
      if (sc != null) {
         this.scales.put(part, sc);
         restoreScale(part, sc);
      }

      this.parts.computeIfAbsent(name, k -> new ArrayList<>()).add(part);
   }

   private void readV5(JsonObject json) {
      this.texWidth = json.get("texWidth").getAsInt();
      this.texHeight = json.get("texHeight").getAsInt();

      for (JsonElement p : json.getAsJsonArray("parts")) {
         this.roots.add(this.partV5(p.getAsJsonObject()));
      }
   }

   private ModelPart partV5(JsonObject o) {
      float tw = (float)this.texWidth;
      float th = (float)this.texHeight;
      if (o.has("matchProject") && !o.get("matchProject").getAsBoolean()) {
         tw = f(o, "texWidth", tw);
         th = f(o, "texHeight", th);
      }

      int pu = o.has("texOffX") ? o.get("texOffX").getAsInt() : 0;
      int pv = o.has("texOffY") ? o.get("texOffY").getAsInt() : 0;
      boolean mirror = o.has("mirror") && o.get("mirror").getAsBoolean() != this.invert;
      List<Cube> cubes = new ArrayList<>();

      for (JsonElement be : o.getAsJsonArray("boxes")) {
         JsonObject b = be.getAsJsonObject();
         float bx = this.invert ? -(f(b, "dimX", 0.0F) + f(b, "posX", 0.0F)) : f(b, "posX", 0.0F);
         cubes.add(
            new Cube(
               pu + b.get("texOffX").getAsInt(),
               pv + b.get("texOffY").getAsInt(),
               bx,
               f(b, "posY", 0.0F),
               f(b, "posZ", 0.0F),
               f(b, "dimX", 0.0F),
               f(b, "dimY", 0.0F),
               f(b, "dimZ", 0.0F),
               f(b, "expandX", 0.0F),
               f(b, "expandY", 0.0F),
               f(b, "expandZ", 0.0F),
               mirror,
               tw,
               th,
               ALL_FACES
            )
         );
      }

      Map<String, ModelPart> children = new LinkedHashMap<>();
      int i = 0;

      for (JsonElement ce : o.getAsJsonArray("children")) {
         children.put("c" + i++, this.partV5(ce.getAsJsonObject()));
      }

      ModelPart part = new ModelPart(cubes, children);
      part.visible = !o.has("showModel") || o.get("showModel").getAsBoolean();
      float sgn = this.invert ? -1.0F : 1.0F;
      PartPose pose = PartPose.offsetAndRotation(
         sgn * f(o, "rotPX", 0.0F),
         f(o, "rotPY", 0.0F),
         f(o, "rotPZ", 0.0F),
         (float)Math.toRadians((double)f(o, "rotAX", 0.0F)),
         sgn * (float)Math.toRadians((double)f(o, "rotAY", 0.0F)),
         sgn * (float)Math.toRadians((double)f(o, "rotAZ", 0.0F))
      );
      this.register(o.has("name") ? o.get("name").getAsString() : "", part, pose);
      return part;
   }

   private void readV2(JsonObject json) {
      this.texWidth = json.get("textureWidth").getAsInt();
      this.texHeight = json.get("textureHeight").getAsInt();
      if (json.has("cubes")) {
         for (JsonElement c : json.getAsJsonArray("cubes")) {
            this.roots.add(this.cubeV2(c.getAsJsonObject()));
         }
      }

      if (json.has("cubeGroups")) {
         for (JsonElement g : json.getAsJsonArray("cubeGroups")) {
            this.groupV2(g.getAsJsonObject());
         }
      }
   }

   private void groupV2(JsonObject g) {
      if (g.has("cubes")) {
         for (JsonElement c : g.getAsJsonArray("cubes")) {
            this.roots.add(this.cubeV2(c.getAsJsonObject()));
         }
      }

      if (g.has("cubeGroups")) {
         for (JsonElement c : g.getAsJsonArray("cubeGroups")) {
            this.groupV2(c.getAsJsonObject());
         }
      }
   }

   private static float[] arr(JsonObject o, String k) {
      JsonArray a = o.getAsJsonArray(k);
      float[] r = new float[a.size()];

      for (int i = 0; i < r.length; i++) {
         r[i] = a.get(i).getAsFloat();
      }

      return r;
   }

   private ModelPart cubeV2(JsonObject o) {
      float[] dim = arr(o, "dimensions");
      float[] pos = arr(o, "position");
      float[] off = arr(o, "offset");
      float[] rot = arr(o, "rotation");
      float[] tx = o.has("txOffset") ? arr(o, "txOffset") : new float[]{0.0F, 0.0F};
      float grow = f(o, "mcScale", 0.0F);
      boolean mirror = o.has("txMirror") && o.get("txMirror").getAsBoolean() != this.invert;
      if (this.invert) {
         off[0] = -(dim[0] + off[0]);
         pos[0] = -pos[0];
         rot[1] = -rot[1];
         rot[2] = -rot[2];
      }

      List<Cube> cubes = new ArrayList<>();
      if (dim[0] != 0.0F || dim[1] != 0.0F || dim[2] != 0.0F) {
         cubes.add(
            new Cube(
               (int)tx[0],
               (int)tx[1],
               off[0],
               off[1],
               off[2],
               dim[0],
               dim[1],
               dim[2],
               grow,
               grow,
               grow,
               mirror,
               (float)this.texWidth,
               (float)this.texHeight,
               ALL_FACES
            )
         );
      }

      Map<String, ModelPart> children = new LinkedHashMap<>();
      int i = 0;
      if (o.has("children")) {
         for (JsonElement ce : o.getAsJsonArray("children")) {
            children.put("c" + i++, this.cubeV2(ce.getAsJsonObject()));
         }
      }

      ModelPart part = new ModelPart(cubes, children);
      part.visible = !o.has("hidden") || !o.get("hidden").getAsBoolean();
      if (o.has("scale")) {
         float[] sc = arr(o, "scale");
         part.xScale = sc[0];
         part.yScale = sc[1];
         part.zScale = sc[2];
      }

      PartPose pose = PartPose.offsetAndRotation(
         pos[0], pos[1], pos[2], (float)Math.toRadians((double)rot[0]), (float)Math.toRadians((double)rot[1]), (float)Math.toRadians((double)rot[2])
      );
      this.register(o.get("name").getAsString(), part, pose);
      return part;
   }

   private static void restoreScale(ModelPart part, float[] sc) {
      part.xScale = sc[0];
      part.yScale = sc[1];
      part.zScale = sc[2];
   }

   public void reset() {
      this.defaults.forEach(ModelPart::loadPose);
      this.scales.forEach(TabulaModel::restoreScale);
   }
}

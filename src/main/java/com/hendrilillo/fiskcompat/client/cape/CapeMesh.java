package com.hendrilillo.fiskcompat.client.cape;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.js.ScriptEngines;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.util.ArrayList;
import java.util.List;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class CapeMesh extends AbstractJSObject {
   private final List<ScriptObjectMirror> layers = new ArrayList<>();
   private Object data;

   public CapeMesh(String id) {
      try {
         if (id.endsWith(".mesh.json")) {
            String base = id.substring(0, id.length() - ".mesh.json".length());
            String text = read(base + ".mesh.json");
            if (text != null) {
               JsonObject o = LenientJson.read(text).getAsJsonObject();

               for (JsonElement e : o.getAsJsonArray("layers")) {
                  this.addLayer(e.getAsString());
               }
            }
         } else {
            this.addLayer(id);
         }
      } catch (Exception var7) {
         FiskCompat.LOGGER.warn("Malla de capa {} no se pudo leer: {}", id, var7.toString());
      }
   }

   private static String read(String id) {
      int c = id.indexOf(58);
      String ns = c < 0 ? "fiskheroes" : id.substring(0, c);
      String path = id.substring(c + 1);
      return HeroPackManager.readAsset(ns, "models/mesh/" + path).orElse(null);
   }

   private void addLayer(String id) throws Exception {
      String src = read(id + ".js");
      if (src != null) {
         ScriptObjectMirror global = ScriptEngines.newGlobal();
         ScriptEngines.eval(src, id, global);
         this.layers.add(global);
      }
   }

   public void loadData(Object jsEntity, float width, float length, CapeMesh.Resolution res) {
      for (ScriptObjectMirror g : this.layers) {
         if (g.hasMember("loadData")) {
            try {
               g.callMember("loadData", new Object[]{jsEntity, this.data, width, length, res});
            } catch (Exception var8) {
            }
         }
      }
   }

   public CapeMesh.Vertex evaluate(float x, float y, float width, float length) {
      CapeMesh.Vertex v = new CapeMesh.Vertex();

      for (ScriptObjectMirror g : this.layers) {
         if (g.hasMember("evaluate")) {
            try {
               g.callMember("evaluate", new Object[]{v, x, y, width, length});
            } catch (Exception var9) {
            }
         }
      }

      return v;
   }

   public Object getMember(String name) {
      return name.equals("setData") ? new JsFunction(name, a -> {
         this.data = a.length > 0 ? a[0] : null;
         return null;
      }) : new Dummy("mesh." + name);
   }

   public static final class Resolution {
      public float widthSegs;
      public float lengthSegs;

      public Resolution() {
      }

      public void requestResolution(double w, double l) {
         this.widthSegs = Math.max(this.widthSegs, (float)w);
         this.lengthSegs = Math.max(this.lengthSegs, (float)l);
      }
   }

   public static final class Vertex {
      public double vertX;
      public double vertY;
      public double vertZ;

      public Vertex() {
      }
   }
}

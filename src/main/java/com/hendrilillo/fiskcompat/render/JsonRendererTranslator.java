package com.hendrilillo.fiskcompat.render;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Pattern;

public final class JsonRendererTranslator {
   private static final Gson GSON = new Gson();
   private static final Pattern DATA_NAME = Pattern.compile("^\\w+?:\\w+$|^\\w+?:dyn/\\w+$");
   private static final Set<String> SLOTS = Set.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS");
   private static final String RUNTIME = "function $in(list, layer) { return list.indexOf(layer) >= 0; }\nfunction $v(name, entity) { var f = $vars[name]; if (!f) return undefined; try { return f(entity, null); } catch (x) { return undefined; } }\nfunction $truthy(v) { if (v === true) return true; if (typeof v == \"number\") return v > 0; if (typeof v == \"string\") return v == \"true\"; return v == true; }\nfunction $c(list, entity) {\n  for (var i = 0; i < list.length; ++i) {\n    var name = list[i], neg = name.charAt(0) == \"!\";\n    if (neg) name = name.substring(1);\n    if (!(name in $vars)) continue;\n    var b = $truthy($v(name, entity));\n    if (neg ? b : !b) return false;\n  }\n  return true;\n}\nfunction $d(f, entity, def) {\n  if (f == null) return def;\n  try { var r = f(entity, null); return typeof r == \"number\" && !isNaN(r) ? r : def; } catch (x) { return def; }\n}\nfunction $curve(f) { f = Math.max(0, Math.min(1, f)); return (Math.sin((f * 2 - 1) * Math.PI / 2) + 1) / 2; }\nfunction $fn(name, entity, layer) {\n  if (name == \"renderLayer\") return layer;\n  if (name == \"heldItem\") { var h = entity.getHeldItem(); return h.isEmpty() ? \"null\" : h.name(); }\n  if (name == \"wornHelmet\") return \"\" + entity.getWornHelmet().suitType();\n  if (name == \"wornChestplate\") return \"\" + entity.getWornChestplate().suitType();\n  if (name == \"wornLeggings\") return \"\" + entity.getWornLeggings().suitType();\n  if (name == \"wornBoots\") return \"\" + entity.getWornBoots().suitType();\n  if (name.indexOf(\"vars:\") == 0) { var n = name.substring(5); if (!(n in $vars)) return undefined; return $v(n, entity); }\n  return undefined;\n}\nfunction $isFn(name) {\n  return name == \"renderLayer\" || name == \"heldItem\" || name == \"wornHelmet\" || name == \"wornChestplate\"\n      || name == \"wornLeggings\" || name == \"wornBoots\" || name.indexOf(\"vars:\") == 0;\n}\nfunction $match(key, value) {\n  if (value === undefined || value === null) return false;\n  if (key == String(value)) return true;\n  if (typeof value == \"number\") return parseFloat(key) == value;\n  return false;\n}\nfunction $switch(fname, node, entity, layer) {\n  var value = fname == null ? undefined : $fn(fname, entity, layer);\n  for (var k in node) {\n    var child = node[k];\n    if (fname == null || k == \"default\" || $match(k, value)) {\n      if (typeof child == \"string\") return child;\n      if (child != null && typeof child == \"object\") {\n        var r = $switch($isFn(k) ? k : null, child, entity, layer);\n        if (r == null || r != \"\") return r;\n      }\n    }\n  }\n  return \"\";\n}\nfunction $tg(node, entity, layer) {\n  if (node == null) return layer == \"LEGGINGS\" ? \"layer2\" : \"layer1\";\n  for (var k in node) {\n    var child = node[k];\n    if (typeof child == \"string\") { if (k == \"default\") return child; }\n    else if (child != null && typeof child == \"object\") {\n      var r = $switch($isFn(k) ? k : null, child, entity, layer);\n      if (r == null || r != \"\") return r;\n    }\n  }\n  return \"\";\n}\n";

   private JsonRendererTranslator() {
   }

   public static String translate(String id) {
      int c = id.indexOf(58);
      String ns = c < 0 ? "fiskheroes" : id.substring(0, c);
      String path = c < 0 ? id : id.substring(c + 1);
      if (HeroPackManager.findAsset(ns, "models/heroes/" + path + ".json").isEmpty()) {
         return null;
      } else {
         try {
            JsonRendererTranslator.Merged m = load(ns + ":" + path, 0);
            return m == null ? null : new JsonRendererTranslator.Builder(m).build();
         } catch (Exception var5) {
            FiskCompat.LOGGER.error("No se pudo traducir el renderer {}: {}", id, var5.toString());
            return null;
         }
      }
   }

   private static JsonRendererTranslator.Merged load(String id, int depth) {
      if (depth > 12) {
         return null;
      } else {
         int c = id.indexOf(58);
         String ns = c < 0 ? "fiskheroes" : id.substring(0, c);
         String path = c < 0 ? id : id.substring(c + 1);
         String text = HeroPackManager.readAsset(ns, "models/heroes/" + path + ".json").orElse(null);
         if (text != null && LenientJson.parse(text) instanceof JsonObject o) {
            JsonRendererTranslator.Merged var13 = new JsonRendererTranslator.Merged();
            if (o.has("parent") && o.get("parent").isJsonPrimitive()) {
               JsonRendererTranslator.Merged p = load(o.get("parent").getAsString(), depth + 1);
               if (p != null) {
                  var13.resources.putAll(p.resources);
                  var13.vars.putAll(p.vars);
                  var13.effects.putAll(p.effects);
                  var13.animations.putAll(p.animations);
                  var13.texture = p.texture;
                  var13.lights = p.lights;
                  var13.showModel = p.showModel;
                  var13.itemIcons = p.itemIcons;
                  var13.fixHatLayer = p.fixHatLayer;
               }
            }

            if (o.get("resources") instanceof JsonObject r) {
               for (Entry<String, JsonElement> e : r.entrySet()) {
                  if (e.getValue().isJsonPrimitive()) {
                     var13.resources.put(e.getKey(), e.getValue().getAsString());
                  }
               }
            }

            if (o.get("vars") instanceof JsonObject v) {
               for (Entry<String, JsonElement> ex : v.entrySet()) {
                  if (ex.getValue().isJsonPrimitive()) {
                     var13.vars.put(ex.getKey(), ex.getValue().getAsString());
                  }
               }
            }

            if (o.get("custom") instanceof JsonObject cu) {
               for (Entry<String, JsonElement> exx : cu.entrySet()) {
                  if (exx.getValue() instanceof JsonObject eo) {
                     String key = exx.getKey();
                     if (eo.has("effectId") && eo.get("effectId").isJsonPrimitive()) {
                        key = key + "|" + eo.get("effectId").getAsString();
                     }

                     var13.effects.put(key, eo);
                  }
               }
            }

            if (o.get("animations") instanceof JsonObject an) {
               for (Entry<String, JsonElement> exxx : an.entrySet()) {
                  var13.animations.put(exxx.getKey(), exxx.getValue());
               }
            }

            if (o.get("texture") instanceof JsonObject t) {
               var13.texture = t;
            }

            if (o.get("lights") instanceof JsonObject t) {
               var13.lights = t;
            }

            if (o.get("showModel") instanceof JsonObject t) {
               var13.showModel = t;
            }

            if (o.get("itemIcons") instanceof JsonObject t) {
               var13.itemIcons = t;
            }

            if (o.get("fixHatLayer") instanceof JsonArray t) {
               var13.fixHatLayer = t;
            }

            return var13;
         } else {
            return null;
         }
      }
   }

   private static String str(String s) {
      return GSON.toJson(new JsonPrimitive(s == null ? "" : s));
   }

   private static String json(JsonElement e) {
      return e == null ? "null" : GSON.toJson(e);
   }

   static final class Builder {
      final JsonRendererTranslator.Merged m;
      final StringBuilder head = new StringBuilder();
      final StringBuilder effects = new StringBuilder();
      final StringBuilder anims = new StringBuilder();
      final StringBuilder render = new StringBuilder();
      int n;
      JsonObject armAnimation;

      Builder(JsonRendererTranslator.Merged m) {
         this.m = m;
      }

      String build() {
         StringBuilder out = new StringBuilder();
         out.append("loadTextures(").append(JsonRendererTranslator.json(JsonRendererTranslator.GSON.toJsonTree(this.m.resources))).append(");\n");
         out.append(
            "function $in(list, layer) { return list.indexOf(layer) >= 0; }\nfunction $v(name, entity) { var f = $vars[name]; if (!f) return undefined; try { return f(entity, null); } catch (x) { return undefined; } }\nfunction $truthy(v) { if (v === true) return true; if (typeof v == \"number\") return v > 0; if (typeof v == \"string\") return v == \"true\"; return v == true; }\nfunction $c(list, entity) {\n  for (var i = 0; i < list.length; ++i) {\n    var name = list[i], neg = name.charAt(0) == \"!\";\n    if (neg) name = name.substring(1);\n    if (!(name in $vars)) continue;\n    var b = $truthy($v(name, entity));\n    if (neg ? b : !b) return false;\n  }\n  return true;\n}\nfunction $d(f, entity, def) {\n  if (f == null) return def;\n  try { var r = f(entity, null); return typeof r == \"number\" && !isNaN(r) ? r : def; } catch (x) { return def; }\n}\nfunction $curve(f) { f = Math.max(0, Math.min(1, f)); return (Math.sin((f * 2 - 1) * Math.PI / 2) + 1) / 2; }\nfunction $fn(name, entity, layer) {\n  if (name == \"renderLayer\") return layer;\n  if (name == \"heldItem\") { var h = entity.getHeldItem(); return h.isEmpty() ? \"null\" : h.name(); }\n  if (name == \"wornHelmet\") return \"\" + entity.getWornHelmet().suitType();\n  if (name == \"wornChestplate\") return \"\" + entity.getWornChestplate().suitType();\n  if (name == \"wornLeggings\") return \"\" + entity.getWornLeggings().suitType();\n  if (name == \"wornBoots\") return \"\" + entity.getWornBoots().suitType();\n  if (name.indexOf(\"vars:\") == 0) { var n = name.substring(5); if (!(n in $vars)) return undefined; return $v(n, entity); }\n  return undefined;\n}\nfunction $isFn(name) {\n  return name == \"renderLayer\" || name == \"heldItem\" || name == \"wornHelmet\" || name == \"wornChestplate\"\n      || name == \"wornLeggings\" || name == \"wornBoots\" || name.indexOf(\"vars:\") == 0;\n}\nfunction $match(key, value) {\n  if (value === undefined || value === null) return false;\n  if (key == String(value)) return true;\n  if (typeof value == \"number\") return parseFloat(key) == value;\n  return false;\n}\nfunction $switch(fname, node, entity, layer) {\n  var value = fname == null ? undefined : $fn(fname, entity, layer);\n  for (var k in node) {\n    var child = node[k];\n    if (fname == null || k == \"default\" || $match(k, value)) {\n      if (typeof child == \"string\") return child;\n      if (child != null && typeof child == \"object\") {\n        var r = $switch($isFn(k) ? k : null, child, entity, layer);\n        if (r == null || r != \"\") return r;\n      }\n    }\n  }\n  return \"\";\n}\nfunction $tg(node, entity, layer) {\n  if (node == null) return layer == \"LEGGINGS\" ? \"layer2\" : \"layer1\";\n  for (var k in node) {\n    var child = node[k];\n    if (typeof child == \"string\") { if (k == \"default\") return child; }\n    else if (child != null && typeof child == \"object\") {\n      var r = $switch($isFn(k) ? k : null, child, entity, layer);\n      if (r == null || r != \"\") return r;\n    }\n  }\n  return \"\";\n}\n"
         );
         out.append("var $vars = {};\n");

         for (Entry<String, String> e : this.m.vars.entrySet()) {
            out.append("$vars[").append(JsonRendererTranslator.str(e.getKey())).append("] = ").append(varFunction(e.getValue())).append(";\n");
         }

         for (Entry<String, JsonObject> e : this.m.effects.entrySet()) {
            if (e.getKey().split("\\|")[0].equals("fiskheroes:arm_animation")) {
               this.armAnimation = e.getValue();
            }
         }

         for (Entry<String, JsonObject> ex : this.m.effects.entrySet()) {
            this.effect(ex.getKey(), ex.getValue());
         }

         this.animations();
         out.append((CharSequence)this.head);
         out.append("function init(renderer) {\n");
         out.append("  renderer.setTexture(function(entity, renderLayer) { return $tg(")
            .append(JsonRendererTranslator.json(this.m.texture))
            .append(", entity, renderLayer); });\n");
         if (this.m.lights != null) {
            out.append("  renderer.setLights(function(entity, renderLayer) { var r = $tg(")
               .append(JsonRendererTranslator.json(this.m.lights))
               .append(", entity, renderLayer); return r == \"\" ? null : r; });\n");
         }

         if (this.m.itemIcons != null) {
            String[] icons = new String[4];
            int i = 0;

            for (String s : new String[]{"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"}) {
               JsonElement ex = this.m.itemIcons.get(s);
               icons[i++] = ex != null && ex.isJsonPrimitive() ? JsonRendererTranslator.str(ex.getAsString()) : "null";
            }

            out.append("  renderer.setItemIcons(").append(String.join(", ", icons)).append(");\n");
         }

         if (this.m.showModel != null) {
            Map<String, List<String>> bySlot = new LinkedHashMap<>();

            for (Entry<String, JsonElement> ex : this.m.showModel.entrySet()) {
               Object var27 = ex.getValue();
               if (var27 instanceof JsonArray) {
                  for (JsonElement s : (JsonArray)var27) {
                     if (s.isJsonPrimitive()) {
                        bySlot.computeIfAbsent(s.getAsString(), k -> new ArrayList<>()).add(ex.getKey());
                     }
                  }
               }
            }

            for (String slot : new String[]{"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"}) {
               List<String> parts = bySlot.getOrDefault(slot, List.of());
               StringBuilder args = new StringBuilder(JsonRendererTranslator.str(slot));

               for (String p : parts) {
                  args.append(", ").append(JsonRendererTranslator.str(p));
               }

               out.append("  renderer.showModel(").append((CharSequence)args).append(");\n");
            }
         }

         if (this.m.fixHatLayer != null) {
            List<String> slots = new ArrayList<>();

            for (JsonElement sx : this.m.fixHatLayer) {
               if (sx.isJsonPrimitive() && JsonRendererTranslator.SLOTS.contains(sx.getAsString())) {
                  slots.add(JsonRendererTranslator.str(sx.getAsString()));
               }
            }

            if (!slots.isEmpty()) {
               out.append("  renderer.fixHatLayer(").append(String.join(", ", slots)).append(");\n");
            }
         }

         out.append("  initEffects(renderer);\n  initAnimations(renderer);\n}\n");
         out.append("function initEffects(renderer) {\n").append((CharSequence)this.effects).append("}\n");
         out.append("function initAnimations(renderer) {\n").append((CharSequence)this.anims).append("}\n");
         out.append("function render(entity, renderLayer, isFirstPersonArm) {\n").append((CharSequence)this.render).append("}\n");
         return out.toString();
      }

      static String varFunction(String key) {
         return JsonRendererTranslator.DATA_NAME.matcher(key).matches()
            ? "function(entity, context) { return entity.getData(" + JsonRendererTranslator.str(key) + "); }"
            : "function(entity, context) { return (" + expr(key) + "\n); }";
      }

      static String expr(String key) {
         String k = key.trim();

         while (k.endsWith(";")) {
            k = k.substring(0, k.length() - 1).trim();
         }

         return k.isEmpty() ? "undefined" : k;
      }

      static String dataFunction(JsonElement e) {
         if (e == null || e.isJsonNull()) {
            return "null";
         } else if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
            return "function() { return " + e.getAsDouble() + "; }";
         } else if (!e.isJsonPrimitive()) {
            return "null";
         } else {
            String key = e.getAsString();
            return JsonRendererTranslator.DATA_NAME.matcher(key).matches()
               ? "function(entity, context) { return entity.getInterpolatedData(" + JsonRendererTranslator.str(key) + "); }"
               : "function(entity, context) { return (" + expr(key) + "\n); }";
         }
      }

      static String conditions(JsonObject o) {
         List<String> names = new ArrayList<>();
         JsonElement var3 = o.get("conditionals");
         if (var3 instanceof JsonArray) {
            for (JsonElement e : (JsonArray)var3) {
               if (e.isJsonPrimitive()) {
                  String s = e.getAsString();
                  if (s.startsWith("vars:")) {
                     names.add(JsonRendererTranslator.str(s.substring(5)));
                  } else if (s.startsWith("!vars:")) {
                     names.add(JsonRendererTranslator.str("!" + s.substring(6)));
                  }
               }
            }
         }

         return "[" + String.join(", ", names) + "]";
      }

      static String applicable(JsonObject o) {
         List<String> slots = new ArrayList<>();
         JsonElement var3 = o.get("applicable");
         if (var3 instanceof JsonArray) {
            for (JsonElement e : (JsonArray)var3) {
               if (e.isJsonPrimitive() && JsonRendererTranslator.SLOTS.contains(e.getAsString())) {
                  slots.add(JsonRendererTranslator.str(e.getAsString()));
               }
            }
         }

         return "[" + String.join(", ", slots) + "]";
      }

      static String string(JsonObject o, String key, String def) {
         JsonElement e = o.get(key);
         return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
      }

      static double number(JsonObject o, String key, double def) {
         JsonElement e = o.get(key);

         try {
            return e != null && e.isJsonPrimitive() ? e.getAsDouble() : def;
         } catch (Exception var6) {
            return def;
         }
      }

      static boolean bool(JsonObject o, String key) {
         JsonElement e = o.get(key);

         try {
            return e != null && e.isJsonPrimitive() && e.getAsBoolean();
         } catch (Exception var4) {
            return false;
         }
      }

      static String vec3(JsonObject o, String key) {
         float[] v = new float[3];
         if (o.get(key) instanceof JsonArray a) {
            for (int i = 0; i < 3 && i < a.size(); i++) {
               try {
                  v[i] = a.get(i).getAsFloat();
               } catch (Exception var6) {
               }
            }
         }

         return v[0] + ", " + v[1] + ", " + v[2];
      }

      static float[] floats(JsonObject o, String key, float... def) {
         float[] v = (float[])def.clone();
         if (o.get(key) instanceof JsonArray a) {
            for (int i = 0; i < v.length && i < a.size(); i++) {
               try {
                  v[i] = a.get(i).getAsFloat();
               } catch (Exception var7) {
               }
            }
         }

         return v;
      }

      static String[] multiTexture(JsonObject o) {
         JsonElement t = o.get("texture");
         if (t == null) {
            return new String[]{"null", "null"};
         } else if (t.isJsonPrimitive()) {
            return new String[]{texKey(t), "null"};
         } else {
            return t instanceof JsonArray a
               ? new String[]{a.size() > 0 ? texKey(a.get(0)) : "null", a.size() > 1 ? texKey(a.get(1)) : "null"}
               : new String[]{"null", "null"};
         }
      }

      private static String texKey(JsonElement e) {
         if (e != null && !e.isJsonNull() && e.isJsonPrimitive()) {
            String s = e.getAsString();
            return s.equals("null") ? "null" : JsonRendererTranslator.str(s);
         } else {
            return "null";
         }
      }

      static String color(JsonObject o, String key, int def) {
         return String.valueOf(LenientJson.readInt(o.get(key), def) & 16777215);
      }

      private void effect(String key, JsonObject o) {
         String type = key.split("\\|")[0];
         String v = "$e" + this.n++;
         String cond = conditions(o);
         switch (type) {
            case "fiskheroes:overlay":
               this.drawn(v, o, "fiskheroes:overlay", null, 1.0, "opacity", 1.0, "");
               break;
            case "fiskheroes:glowerlay": {
               String setup = v + ".color.set(" + color(o, "color", 16777215) + ");\n";
               this.drawn(v, o, "fiskheroes:glowerlay", null, 1.0, "opacity", 1.0, setup);
               break;
            }
            case "fiskheroes:metal_heat": {
               String tex = string(o, "texture", null);
               String setup = tex != null && !tex.equals("null") ? "  " + v + ".texture.set(" + JsonRendererTranslator.str(tex) + ");\n" : "";
               this.drawn(v, o, "fiskheroes:metal_heat", null, 1.0, "opacity", 1.0, setup);
               break;
            }
            case "fiskheroes:wingsuit":
               this.drawn(v, o, "fiskheroes:wingsuit", null, 1.0, "unfold", 1.0, "  " + v + ".opacity = " + number(o, "opacity", 1.0) + ";\n");
               break;
            case "fiskheroes:vibration":
               this.drawn(v, o, "fiskheroes:vibration", null, 1.0, null, 1.0, "");
               break;
            case "fiskheroes:shield": {
               float[] curve = floats(o, "curve", 0.0F, 0.0F);
               String setup = "  "
                  + v
                  + ".anchor.set("
                  + JsonRendererTranslator.str(string(o, "anchor", "rightArm"))
                  + ");\n  "
                  + v
                  + ".setOffset("
                  + vec3(o, "offset")
                  + ");\n  "
                  + v
                  + ".setRotation("
                  + vec3(o, "rotation")
                  + ");\n  "
                  + v
                  + ".setCurve("
                  + curve[0]
                  + ", "
                  + curve[1]
                  + ");\n  "
                  + v
                  + ".large = "
                  + bool(o, "large")
                  + ";\n  "
                  + v
                  + ".mirror = "
                  + bool(o, "mirror")
                  + ";\n  "
                  + v
                  + ".opacity = "
                  + number(o, "opacity", 1.0)
                  + ";\n  "
                  + v
                  + ".legacyJson = true;\n";
               this.drawn(v, o, "fiskheroes:shield", null, 0.0, "unfold", 1.0, setup);
               break;
            }
            case "fiskheroes:opening_mask": {
               String off = o.has("translation") ? vec3(o, "translation") : vec3(o, "offset");
               String setup = "  "
                  + v
                  + ".anchor.set("
                  + JsonRendererTranslator.str(string(o, "anchor", "head"))
                  + ");\n  "
                  + v
                  + ".setOffset("
                  + off
                  + ");\n  "
                  + v
                  + ".setRotation("
                  + vec3(o, "rotation")
                  + ");\n  "
                  + v
                  + ".legacyJson = true;\n";
               this.drawn(v, o, "fiskheroes:opening_mask", null, 0.0, "progress", 1.0, setup);
               break;
            }
            case "fiskheroes:booster": {
               float[] size = floats(o, "scale", 2.0F, 4.0F);
               String icon = string(o, "icon", null);
               String setup = "  "
                  + v
                  + ".anchor.set("
                  + JsonRendererTranslator.str(string(o, "anchor", "body"))
                  + ");\n  "
                  + v
                  + ".setOffset("
                  + vec3(o, "offset")
                  + ");\n  "
                  + v
                  + ".setRotation("
                  + vec3(o, "rotation")
                  + ");\n  "
                  + v
                  + ".setSize("
                  + size[0]
                  + ", "
                  + size[1]
                  + ");\n"
                  + (icon != null ? "  " + v + ".setIcon(renderer.createResource(\"ICON\", " + JsonRendererTranslator.str(icon) + "));\n" : "")
                  + "  "
                  + v
                  + ".mirror = "
                  + bool(o, "mirror")
                  + ";\n  "
                  + v
                  + ".opacity = "
                  + number(o, "opacity", 1.0)
                  + ";\n  "
                  + v
                  + ".legacyJson = true;\n";
               String extra = bool(o, "hideFirstPerson") ? "!isFirstPersonArm && " : "";
               this.drawnWith(v, o, "fiskheroes:booster", 0.0, "progress", setup, extra);
               break;
            }
            case "fiskheroes:model": {
               String model = "$m" + v.substring(2);
               String[] t = multiTexture(o);
               StringBuilder setup = new StringBuilder();
               setup.append("  var ")
                  .append(model)
                  .append(" = renderer.createResource(\"MODEL\", ")
                  .append(JsonRendererTranslator.str(string(o, "modelType", "")))
                  .append(");\n");
               setup.append("  ").append(model).append(".texture.set(").append(t[0]).append(", ").append(t[1]).append(");\n");
               JsonElement var70 = o.get("animations");
               if (var70 instanceof JsonArray) {
                  for (JsonElement ae : (JsonArray)var70) {
                     if (ae instanceof JsonObject) {
                        JsonObject ao = (JsonObject)ae;
                        if (ao.has("animation")) {
                           setup.append("  ")
                              .append(model)
                              .append(".bindAnimation(")
                              .append(JsonRendererTranslator.str(string(ao, "animation", "")))
                              .append(")")
                              .append(".setData(function(entity, data) {")
                              .append(dataLoads(ao.get("data")))
                              .append("});\n");
                        }
                     }
                  }
               }

               if (bool(o, "mirror")) {
                  setup.append("  ").append(model).append(".generateMirror();\n");
               }

               setup.append("  ").append(v).append(".setModel(").append(model).append(");\n");
               setup.append("  ").append(v).append(".anchor.set(").append(JsonRendererTranslator.str(string(o, "anchor", "body"))).append(");\n");
               setup.append("  ").append(v).append(".mirror = ").append(bool(o, "mirror")).append(";\n");
               setup.append("  ").append(v).append(".opacity = ").append(number(o, "opacity", 1.0)).append(";\n");
               this.drawn(v, o, "fiskheroes:model", "skipTexture", 1.0, null, 1.0, setup.toString());
               break;
            }
            case "fiskheroes:spell": {
               float[] off = floats(o, "offset", 0.0F, 0.0F, 0.0F);
               double sc = number(o, "scale", 0.0);
               String setup = "  "
                  + v
                  + ".setShape(renderer.createResource(\"SHAPE\", "
                  + JsonRendererTranslator.str(string(o, "shape", ""))
                  + "));\n  "
                  + v
                  + ".anchor.set("
                  + JsonRendererTranslator.str(string(o, "anchor", "rightArm"))
                  + ");\n  "
                  + v
                  + ".setOffset("
                  + -off[0]
                  + ", "
                  + (5.0F + off[1])
                  + ", "
                  + off[2]
                  + ");\n  "
                  + v
                  + ".setRotation("
                  + vec3(o, "rotation")
                  + ");\n  "
                  + v
                  + ".setScale("
                  + sc * 16.0
                  + ");\n  "
                  + v
                  + ".legacySpell = true;\n  "
                  + v
                  + ".mirror = "
                  + bool(o, "mirror")
                  + ";\n  "
                  + v
                  + ".color.set("
                  + color(o, "color", 0)
                  + ");\n";
               this.drawnWith(v, o, "fiskheroes:lines", 0.0, "progress", setup, "", "$curve");
               break;
            }
            case "fiskheroes:beam": {
               String setup = "  "
                  + v
                  + ".setJson("
                  + JsonRendererTranslator.str(JsonRendererTranslator.json(o))
                  + ");\n  "
                  + v
                  + ".anchor.set("
                  + JsonRendererTranslator.str(string(o, "anchor", "rightArm"))
                  + ");\n  "
                  + v
                  + ".setOffset("
                  + vec3(o, "offset")
                  + ");\n  "
                  + v
                  + ".setRotation("
                  + vec3(o, "rotation")
                  + ");\n  "
                  + v
                  + ".mirror = "
                  + bool(o, "mirror")
                  + ";\n";
               this.head.append("var ").append(v).append("_data = ").append(dataFunction(o.get("length"))).append(";\n");
               this.effects.append("  ").append(v).append(" = renderer.createEffect(\"fiskcompat:legacy_beam\");\n").append(setup);
               this.render
                  .append("  if ($in(")
                  .append(applicable(o))
                  .append(", renderLayer) && $c(")
                  .append(cond)
                  .append(", entity)) {\n")
                  .append("    ")
                  .append(v)
                  .append(".length = $d(")
                  .append(v)
                  .append("_data, entity, 0);\n")
                  .append("    if (")
                  .append(v)
                  .append(".length > 0) ")
                  .append(v)
                  .append(".render();\n  }\n");
               this.head.append("var ").append(v).append(";\n");
               break;
            }
            case "fiskheroes:cape": {
               boolean glider = o.has("data");
               String[] t = multiTexture(o);
               String phys = "$p" + v.substring(2);
               String mesh = "$h" + v.substring(2);
               String setup = "  var "
                  + phys
                  + " = renderer.createResource(\"CAPE_PHYSICS\", null);\n  "
                  + mesh
                  + " = renderer.createResource(\"MESH\", "
                  + JsonRendererTranslator.str(glider ? "fiskheroes:cape_batman.mesh.json" : "fiskheroes:cape_default.mesh.json")
                  + ");\n  "
                  + v
                  + ".setMesh("
                  + mesh
                  + ");\n  "
                  + v
                  + ".length = "
                  + number(o, "length", 24.0)
                  + ";\n"
                  + (bool(o, "wide") ? "  " + v + ".width = 16;\n" : "")
                  + "  "
                  + v
                  + ".setAnchor("
                  + JsonRendererTranslator.str(string(o, "anchor", "body"))
                  + ");\n  "
                  + v
                  + ".texture.set("
                  + t[0]
                  + ", "
                  + t[1]
                  + ");\n  "
                  + v
                  + "_phys = "
                  + phys
                  + ";\n";
               this.head.append("var ").append(v).append(", ").append(mesh).append(", ").append(v).append("_phys;\n");
               this.head.append("var ").append(v).append("_data = ").append(dataFunction(o.get("data"))).append(";\n");
               this.effects.append("  ").append(v).append(" = renderer.createEffect(\"fiskheroes:cape\");\n").append(setup);
               this.render.append("  if ($in(").append(applicable(o)).append(", renderLayer) && $c(").append(cond).append(", entity)) {\n");
               if (glider) {
                  this.render
                     .append("    var f = $d(")
                     .append(v)
                     .append("_data, entity, 0);\n")
                     .append("    ")
                     .append(mesh)
                     .append(".setData({\"unfold\": f, \"wind\": 1 - f, \"flutter\": ")
                     .append(v)
                     .append("_phys.getFlutter(entity), \"flare\": ")
                     .append(v)
                     .append("_phys.getFlare(entity) * (1 - f)});\n")
                     .append("    ")
                     .append(v)
                     .append(".rigid = f;\n");
               } else {
                  this.render
                     .append("    ")
                     .append(mesh)
                     .append(".setData({\"flutter\": ")
                     .append(v)
                     .append("_phys.getFlutter(entity), \"flare\": ")
                     .append(v)
                     .append("_phys.getFlare(entity)});\n");
               }

               this.render.append("    ").append(v).append(".render();\n  }\n");
               break;
            }
            case "fiskheroes:wings": {
               String[] t = multiTexture(o);
               String setup = "  "
                  + v
                  + ".texture.set("
                  + t[0]
                  + ", "
                  + t[1]
                  + ");\n  "
                  + v
                  + ".anchor.set("
                  + JsonRendererTranslator.str(string(o, "anchor", "body"))
                  + ");\n"
                  + (o.has("yOffset") ? "  " + v + ".setYOffset(" + number(o, "yOffset", 0.0) + ");\n" : "");
               JsonElement dw = o.has("dataWings") ? o.get("dataWings") : o.get("data");
               this.head
                  .append("var ")
                  .append(v)
                  .append(", ")
                  .append(v)
                  .append("_w = ")
                  .append(dataFunction(dw))
                  .append(", ")
                  .append(v)
                  .append("_s = ")
                  .append(dataFunction(o.get("dataShield")))
                  .append(";\n");
               this.effects.append("  ").append(v).append(" = renderer.createEffect(\"fiskheroes:wings\");\n").append(setup);
               this.render
                  .append("  if ($in(")
                  .append(applicable(o))
                  .append(", renderLayer) && $c(")
                  .append(cond)
                  .append(", entity)) {\n")
                  .append("    ")
                  .append(v)
                  .append(".unfold = $d(")
                  .append(v)
                  .append("_w, entity, 0);\n")
                  .append("    ")
                  .append(v)
                  .append(".shieldUnfold = $d(")
                  .append(v)
                  .append("_s, entity, 0);\n")
                  .append("    ")
                  .append(v)
                  .append(".render();\n  }\n");
               break;
            }
            case "fiskheroes:chest": {
               String setup = "  "
                  + v
                  + ".setExtrude("
                  + number(o, "extrude", 0.0)
                  + ");\n  "
                  + v
                  + ".setYOffset("
                  + number(o, "offset", 0.0)
                  + ");\n  "
                  + v
                  + ".setAnchor("
                  + JsonRendererTranslator.str(string(o, "anchor", "body"))
                  + ");\n";
               this.drawn(v, o, "fiskheroes:chest", "skipTexture", 1.0, null, 1.0, setup);
               break;
            }
            case "fiskheroes:ears": {
               String setup = "  "
                  + v
                  + ".angle = "
                  + number(o, "angle", 0.0)
                  + ";\n  "
                  + v
                  + ".inset = "
                  + number(o, "inset", 0.0)
                  + ";\n  "
                  + v
                  + ".anchor.set("
                  + JsonRendererTranslator.str(string(o, "anchor", "head"))
                  + ");\n";
               this.drawn(v, o, "fiskheroes:ears", "skipTexture", 1.0, null, 1.0, setup);
               break;
            }
            case "fiskheroes:antennae": {
               String setup = "  "
                  + v
                  + ".angle = "
                  + number(o, "angle", 0.0)
                  + ";\n  "
                  + v
                  + ".offset = "
                  + number(o, "offset", 0.0)
                  + ";\n  "
                  + v
                  + ".setSegments("
                  + (int)number(o, "segments", 8.0)
                  + ");\n  "
                  + v
                  + ".anchor.set("
                  + JsonRendererTranslator.str(string(o, "anchor", "head"))
                  + ");\n";
               this.drawn(v, o, "fiskheroes:antennae", "skipTexture", 1.0, null, 1.0, setup);
               break;
            }
            case "fiskheroes:arm_overlay": {
               String setup = "  "
                  + v
                  + ".setSide("
                  + JsonRendererTranslator.str(string(o, "side", "RIGHT"))
                  + ");\n  "
                  + v
                  + ".setOffset("
                  + vec3(o, "offset")
                  + ");\n  "
                  + v
                  + ".setRotation("
                  + vec3(o, "rotation")
                  + ");\n";
               this.drawn(v, o, "fiskheroes:arm_overlay", null, 1.0, "opacity", 1.0, setup);
               break;
            }
            case "fiskheroes:animation":
               String anim = string(o, "animation", null);
               if (anim == null) {
                  return;
               }

               this.anims
                  .append("  var ")
                  .append(v)
                  .append(" = renderer.createResource(\"ANIMATION\", ")
                  .append(JsonRendererTranslator.str(anim))
                  .append(");\n")
                  .append("  ")
                  .append(v)
                  .append(".setData(function(entity, data) {")
                  .append(dataLoads(o.get("data")))
                  .append("});\n")
                  .append("  ")
                  .append(v)
                  .append(".setCondition(function(entity) { return $c(")
                  .append(cond)
                  .append(", entity); });\n")
                  .append("  ")
                  .append(v)
                  .append(".priority = -1;\n")
                  .append("  renderer.addCustomAnimation(")
                  .append(JsonRendererTranslator.str("json." + key))
                  .append(", ")
                  .append(v)
                  .append(");\n");
            case "fiskheroes:arm_animation":
            default:
               break;
            case "fiskheroes:trail":
               this.prop(
                  v,
                  o,
                  "fiskheroes:trail",
                  "  "
                     + v
                     + ".setTrail(renderer.createResource(\"TRAIL\", "
                     + JsonRendererTranslator.str(string(o, "type", "fiskheroes:velocity_nine"))
                     + "));\n"
               );
               break;
            case "fiskheroes:particles":
               String px = string(o, "particleType", null);
               if (px != null) {
                  this.prop(
                     v,
                     o,
                     "fiskheroes:particles",
                     "  " + v + ".setParticles(renderer.createResource(\"PARTICLE_EMITTER\", " + JsonRendererTranslator.str(px) + "));\n"
                  );
               }
               break;
            case "fiskheroes:particle_cloud":
            case "fiskheroes:teleportation":
            case "fiskheroes:telekinesis":
            case "fiskheroes:telekinesis_chain":
               String p = string(o, "particles", null);
               if (p != null) {
                  this.prop(v, o, type, "  " + v + ".setCloud(renderer.createResource(\"PARTICLE_CLOUD\", " + JsonRendererTranslator.str(p) + "));\n");
               }
               break;
            case "fiskheroes:charged_beam":
            case "fiskheroes:energy_projection":
            case "fiskheroes:heat_vision":
            case "fiskheroes:repulsor_blast":
            case "fiskheroes:energy_manipulation":
            case "fiskheroes:lightning_attack":
            case "fiskheroes:energy_bolt":
            case "fiskheroes:energy_blast":
            case "fiskheroes:cold_gun":
               this.beamProp(v, o, type.equals("fiskheroes:lightning_attack") ? "fiskheroes:lightning_cast" : type);
               break;
            case "fiskheroes:equipment_wheel":
            case "fiskheroes:gravity_manipulation":
               this.prop(v, o, type, "  " + v + ".color.set(" + color(o, "color", 16777215) + ");\n");
               break;
            case "fiskheroes:spellcasting": {
               StringBuilder setup = new StringBuilder();

               for (String kx : new String[]{"colorGeneric", "colorEarthCrack", "colorAtmosphere", "colorWhip"}) {
                  if (o.has(kx)) {
                     setup.append("  ").append(v).append(".").append(kx).append(".set(").append(color(o, kx, 16777215)).append(");\n");
                  }
               }

               this.prop(v, o, type, setup.toString());
               break;
            }
            case "fiskheroes:invisibility":
               double min = number(o, "opacityMin", 0.0);
               double max = number(o, "opacityMax", 1.0);
               this.head.append("var ").append(v).append("_data = ").append(dataFunction(o.get("data"))).append(";\n");
               this.prop(
                  v,
                  o,
                  "fiskheroes:opacity",
                  "  "
                     + v
                     + ".setOpacity(function(entity, renderLayer) { var t = $d("
                     + v
                     + "_data, entity, 1); return "
                     + max
                     + " + ("
                     + min
                     + " - "
                     + max
                     + ") * t; });\n"
               );
               break;
            case "fiskheroes:forcefield": {
               float[] shape = floats(o, "shape", 36.0F, 18.0F);
               float[] sc = floats(o, "scale", 1.0F, 1.0F, 1.0F);
               String off = o.has("translation") ? vec3(o, "translation") : vec3(o, "offset");
               this.head.append("var ").append(v).append("_data = ").append(dataFunction(o.get("data"))).append(";\n");
               String setup = "  "
                  + v
                  + ".color.set("
                  + color(o, "color", 16777215)
                  + ");\n  "
                  + v
                  + ".setShape("
                  + (int)shape[0]
                  + ", "
                  + (int)shape[1]
                  + ");\n  "
                  + v
                  + ".setOffset("
                  + off
                  + ");\n  "
                  + v
                  + ".setRotation("
                  + vec3(o, "rotation")
                  + ");\n  "
                  + v
                  + ".setScale("
                  + sc[0]
                  + ", "
                  + sc[1]
                  + ", "
                  + sc[2]
                  + ");\n";
               this.effects
                  .append("  ")
                  .append(v)
                  .append(" = renderer.bindProperty(\"fiskheroes:forcefield\");\n")
                  .append(setup)
                  .append("  ")
                  .append(v)
                  .append(".setCondition(function(entity) { if (!$c(")
                  .append(cond)
                  .append(", entity)) return false; ")
                  .append(v)
                  .append(".opacity = $d(")
                  .append(v)
                  .append("_data, entity, 0); return true; });\n");
               this.head.append("var ").append(v).append(";\n");
               break;
            }
            case "fiskheroes:tentacles": {
               StringBuilder setup = new StringBuilder();
               if (o.get("tentacles") instanceof JsonArray t) {
                  setup.append("  ").append(v).append(".setTentacles(").append(JsonRendererTranslator.json(t)).append(");\n");
               }

               String seg = modelResource(o.get("segment"), setup, "$s" + v.substring(2));
               String hd = modelResource(o.get("head"), setup, "$q" + v.substring(2));
               if (seg != null) {
                  setup.append("  ").append(v).append(".setSegmentModel(").append(seg).append(");\n");
               }

               if (hd != null) {
                  setup.append("  ").append(v).append(".setHeadModel(").append(hd).append(");\n");
               }

               setup.append("  ").append(v).append(".anchor.set(").append(JsonRendererTranslator.str(string(o, "anchor", "body"))).append(");\n");
               if (o.has("segmentLength")) {
                  setup.append("  ").append(v).append(".segmentLength = ").append(number(o, "segmentLength", 2.0)).append(";\n");
               }

               if (o.has("segmentLinks")) {
                  setup.append("  ").append(v).append(".segments = ").append((int)number(o, "segmentLinks", 16.0)).append(";\n");
               }

               this.prop(v, o, type, setup.toString());
               break;
            }
            case "fiskheroes:equipped_item": {
               StringBuilder setup = new StringBuilder();
               if (o.get("items") instanceof JsonArray items) {
                  setup.append("  ").append(v).append(".setItems(").append(JsonRendererTranslator.json(items)).append(");\n");
               }

               if (o.get("offsetFrom") instanceof JsonObject from) {
                  for (String k : from.keySet()) {
                     JsonElement aex = from.get(k);
                     if (aex instanceof JsonArray) {
                        JsonArray a = (JsonArray)aex;
                        if (a.size() >= 3) {
                           setup.append("  ")
                              .append(v)
                              .append(".addOffset(")
                              .append(JsonRendererTranslator.str(k))
                              .append(", ")
                              .append(a.get(0).getAsDouble())
                              .append(", ")
                              .append(a.get(1).getAsDouble())
                              .append(", ")
                              .append(a.get(2).getAsDouble())
                              .append(");\n");
                        }
                     }
                  }
               }

               if (o.has("slotIndex")) {
                  setup.append("  ").append(v).append(".slotIndex = ").append((int)number(o, "slotIndex", 0.0)).append(";\n");
               }

               this.prop(v, o, type, setup.toString());
               break;
            }
            case "fiskheroes:livery": {
               String[] t = multiTexture(o);
               String setup = "  "
                  + v
                  + ".weaponType = "
                  + JsonRendererTranslator.str(string(o, "weaponType", ""))
                  + ";\n"
                  + (o.has("texture") ? "  " + v + ".texture.set(" + t[0] + ", " + t[1] + ");\n" : "");
               this.prop(v, o, type, setup);
            }
         }
      }

      private void drawn(String v, JsonObject o, String jsType, String unused, double def, String dataField, double mult, String setup) {
         String[] t = multiTexture(o);
         String texSetup = !"skipTexture".equals(unused) && o.has("texture") ? "  " + v + ".texture.set(" + t[0] + ", " + t[1] + ");\n" : "";
         this.head.append("var ").append(v).append(";\n");
         if (dataField != null) {
            this.head.append("var ").append(v).append("_data = ").append(dataFunction(o.get("data"))).append(";\n");
         }

         this.effects
            .append("  ")
            .append(v)
            .append(" = renderer.createEffect(")
            .append(JsonRendererTranslator.str(jsType))
            .append(");\n")
            .append(texSetup)
            .append(setup);
         this.render.append("  if ($in(").append(applicable(o)).append(", renderLayer) && $c(").append(conditions(o)).append(", entity)) {\n");
         if (dataField != null) {
            this.render.append("    var $t = $d(").append(v).append("_data, entity, ").append(def).append(");\n");
            if (dataField.equals("opacity")) {
               double base = number(o, "opacity", 1.0) * mult;
               this.render.append("    ").append(v).append(".opacity = ").append(base).append(" * $t;\n");
            } else {
               this.render.append("    ").append(v).append(".").append(dataField).append(" = $t;\n");
            }

            this.render.append("    if ($t > 0) ").append(v).append(".render();\n  }\n");
         } else {
            this.render.append("    ").append(v).append(".render();\n  }\n");
         }
      }

      private void drawnWith(String v, JsonObject o, String jsType, double def, String dataField, String setup, String extra) {
         this.drawnWith(v, o, jsType, def, dataField, setup, extra, "");
      }

      private void drawnWith(String v, JsonObject o, String jsType, double def, String dataField, String setup, String extra, String wrap) {
         String[] t = multiTexture(o);
         String texSetup = o.has("texture") ? "  " + v + ".texture.set(" + t[0] + ", " + t[1] + ");\n" : "";
         this.head.append("var ").append(v).append(";\n");
         this.head.append("var ").append(v).append("_data = ").append(dataFunction(o.get("data"))).append(";\n");
         this.effects
            .append("  ")
            .append(v)
            .append(" = renderer.createEffect(")
            .append(JsonRendererTranslator.str(jsType))
            .append(");\n")
            .append(texSetup)
            .append(setup);
         this.render
            .append("  if (")
            .append(extra)
            .append("$in(")
            .append(applicable(o))
            .append(", renderLayer) && $c(")
            .append(conditions(o))
            .append(", entity)) {\n")
            .append("    var $t = $d(")
            .append(v)
            .append("_data, entity, ")
            .append(def)
            .append(");\n")
            .append("    ")
            .append(v)
            .append(".")
            .append(dataField)
            .append(" = ")
            .append(wrap.isEmpty() ? "$t" : wrap + "($t)")
            .append(";\n")
            .append("    if ($t > 0) ")
            .append(v)
            .append(".render();\n  }\n");
      }

      private void prop(String v, JsonObject o, String type, String setup) {
         this.head.append("var ").append(v).append(";\n");
         this.effects
            .append("  ")
            .append(v)
            .append(" = renderer.bindProperty(")
            .append(JsonRendererTranslator.str(type))
            .append(");\n")
            .append(setup)
            .append("  ")
            .append(v)
            .append(".setCondition(function(entity) { return $c(")
            .append(conditions(o))
            .append(", entity); });\n");
      }

      private void beamProp(String v, JsonObject o, String type) {
         StringBuilder setup = new StringBuilder();
         String anchor = string(o, "anchor", null);
         if (anchor != null) {
            setup.append("  ").append(v).append(".setAnchor(").append(JsonRendererTranslator.str(anchor)).append(");\n");
         }

         if (o.get("beams") instanceof JsonArray beams && !beams.isEmpty()) {
            String cons = "$k" + v.substring(2);
            setup.append("  var ").append(cons).append(" = renderer.createResource(\"BEAM_CONSTELLATION\", null);\n");
            List<JsonObject> all = new ArrayList<>();

            for (JsonElement b : beams) {
               if (b instanceof JsonObject bo) {
                  all.add(bo);
               }
            }

            if (bool(o, "mirror")) {
               for (JsonElement bx : beams) {
                  if (bx instanceof JsonObject) {
                     JsonObject bo = (JsonObject)bx;
                     JsonObject c = bo.deepCopy();
                     String a = c.has("anchor") ? c.get("anchor").getAsString() : anchor;
                     if (a != null) {
                        c.addProperty("anchor", opposite(a));
                     }

                     flipX(c, "offset");
                     flipX(c, "firstPerson");
                     all.add(c);
                  }
               }
            }

            for (JsonObject bxx : all) {
               setup.append("  ").append(cons).append(".bindBeam(").append(JsonRendererTranslator.json(bxx)).append(");\n");
            }

            setup.append("  ").append(v).append(".setConstellation(").append(cons).append(");\n");
         }

         String r = string(o, "renderer", null);
         if (r != null) {
            setup.append("  ")
               .append(v)
               .append(".setRenderer(renderer.createResource(\"BEAM_RENDERER\", ")
               .append(JsonRendererTranslator.str(r))
               .append("));\n");
         }

         if (o.has("color")) {
            setup.append("  ").append(v).append(".color.set(").append(color(o, "color", 16777215)).append(");\n");
         }

         String p = string(o, "particleType", null);
         if (p != null) {
            setup.append("  ")
               .append(v)
               .append(".setParticles(renderer.createResource(\"PARTICLE_EMITTER\", ")
               .append(JsonRendererTranslator.str(p))
               .append("));\n");
         }

         this.prop(v, o, type, setup.toString());
      }

      private static void flipX(JsonObject o, String key) {
         if (o.get(key) instanceof JsonArray a && !a.isEmpty()) {
            try {
               a.set(0, new JsonPrimitive(-a.get(0).getAsDouble()));
            } catch (Exception var4) {
            }
         }
      }

      private static String opposite(String part) {
         return switch (part) {
            case "rightArm" -> "leftArm";
            case "leftArm" -> "rightArm";
            case "rightLeg" -> "leftLeg";
            case "leftLeg" -> "rightLeg";
            default -> part;
         };
      }

      private static String modelResource(JsonElement e, StringBuilder setup, String var) {
         if (e instanceof JsonObject o && o.has("modelType")) {
            String[] t = multiTexture(o);
            setup.append("  var ")
               .append(var)
               .append(" = renderer.createResource(\"MODEL\", ")
               .append(JsonRendererTranslator.str(string(o, "modelType", "")))
               .append(");\n");
            setup.append("  ").append(var).append(".texture.set(").append(t[0]).append(", ").append(t[1]).append(");\n");
            JsonElement var6 = o.get("animations");
            if (var6 instanceof JsonArray) {
               for (JsonElement ae : (JsonArray)var6) {
                  if (ae instanceof JsonObject) {
                     JsonObject ao = (JsonObject)ae;
                     if (ao.has("animation")) {
                        setup.append("  ")
                           .append(var)
                           .append(".bindAnimation(")
                           .append(JsonRendererTranslator.str(string(ao, "animation", "")))
                           .append(")")
                           .append(".setData(function(entity, data) {")
                           .append(dataLoads(ao.get("data")))
                           .append("});\n");
                     }
                  }
               }
            }

            return var;
         }

         return null;
      }

      private static String dataLoads(JsonElement e) {
         List<JsonElement> list = new ArrayList<>();
         if (e instanceof JsonArray a) {
            a.forEach(list::add);
         } else if (e != null) {
            list.add(e);
         }

         StringBuilder sb = new StringBuilder();

         for (int i = 0; i < list.size(); i++) {
            String f = dataFunction(list.get(i));
            if (!f.equals("null")) {
               sb.append(" data.load(").append(i).append(", $d(").append(f).append(", entity, 0));");
            }
         }

         return sb.append(" ").toString();
      }

      private void animations() {
         for (Entry<String, JsonElement> e : this.m.animations.entrySet()) {
            String key = e.getKey();
            List<String> files = new ArrayList<>();
            Object priority = e.getValue();
            if (priority instanceof JsonArray) {
               for (JsonElement s : (JsonArray)priority) {
                  if (s.isJsonPrimitive()) {
                     files.add(s.getAsString());
                  }
               }
            } else if (e.getValue() != null && e.getValue().isJsonPrimitive()) {
               files.add(e.getValue().getAsString());
            }

            if (!files.isEmpty()) {
               String data = switch (key) {
                  case "PROPELLED_FLIGHT" -> "entity.getData(\"fiskheroes:flight_animation\")";
                  case "BLOCKING" -> "entity.getInterpolatedData(\"fiskheroes:shield_blocking_timer\")";
                  case "AIMING" -> this.armData("dataRArmPose", "entity.getInterpolatedData(\"fiskheroes:aiming_timer\")");
                  case "AIMING_LEFT" -> this.armData("dataLArmPose", "0");
                  case "SWORD_POSE" -> this.armData("dataSwordPose", "0");
                  case "HEAT_VISION" -> "entity.getInterpolatedData(\"fiskheroes:heat_vision_timer\")";
                  case "ENERGY_PROJECTION" -> "entity.getInterpolatedData(\"fiskheroes:energy_projection_timer\")";
                  case "CHARGED_BEAM" -> "entity.getInterpolatedData(\"fiskheroes:beam_shooting_timer\")";
                  case "WEB_RAPPEL" -> "entity.getInterpolatedData(\"fiskheroes:web_rappel_timer\")";
                  default -> null;
               };

               double priorityx = switch (key) {
                  case "PROPELLED_FLIGHT" -> -10.0;
                  case "BLOCKING" -> -5.0;
                  case "AIMING", "AIMING_LEFT" -> 10.0;
                  default -> 0.0;
               };
               if (data == null) {
                  String ev = "$ev" + this.n++;
                  this.anims.append("  var ").append(ev).append(" = renderer.createResource(\"ANIMATION_EVENT\", null);\n");

                  for (String f : files) {
                     this.anims
                        .append("  ")
                        .append(ev)
                        .append(".bindAnimation(renderer.createResource(\"ANIMATION\", ")
                        .append(JsonRendererTranslator.str(f))
                        .append("), 1);\n");
                  }

                  this.anims.append("  renderer.addAnimationEvent(").append(JsonRendererTranslator.str(key)).append(", ").append(ev).append(");\n");
               } else {
                  int i = 0;

                  for (String f : files) {
                     String a = "$an" + this.n++;
                     this.anims
                        .append("  var ")
                        .append(a)
                        .append(" = renderer.createResource(\"ANIMATION\", ")
                        .append(JsonRendererTranslator.str(f))
                        .append(");\n")
                        .append("  ")
                        .append(a)
                        .append(".setData(function(entity, data) { data.load(")
                        .append(data)
                        .append("); });\n");
                     if (key.equals("AIMING")) {
                        this.anims
                           .append("  ")
                           .append(a)
                           .append(".setCondition(function(entity) { var h = entity.getHeldItem(); return !h.doesNeedTwoHands() && !h.isRifle(); });\n");
                     }

                     this.anims
                        .append("  ")
                        .append(a)
                        .append(".priority = ")
                        .append(priorityx)
                        .append(";\n")
                        .append("  renderer.addCustomAnimation(")
                        .append(JsonRendererTranslator.str("json." + key + (i++ == 0 ? "" : "." + i)))
                        .append(", ")
                        .append(a)
                        .append(");\n");
                  }
               }
            }
         }
      }

      private String armData(String field, String def) {
         if (this.armAnimation != null && this.armAnimation.has(field)) {
            String f = dataFunction(this.armAnimation.get(field));
            return f.equals("null") ? def : "$d(" + f + ", entity, 0)";
         } else {
            return def;
         }
      }
   }

   static final class Merged {
      final Map<String, String> resources = new LinkedHashMap<>();
      final Map<String, String> vars = new LinkedHashMap<>();
      final Map<String, JsonObject> effects = new LinkedHashMap<>();
      final Map<String, JsonElement> animations = new LinkedHashMap<>();
      JsonObject texture;
      JsonObject lights;
      JsonObject showModel;
      JsonObject itemIcons;
      JsonArray fixHatLayer;

      Merged() {
      }
   }
}

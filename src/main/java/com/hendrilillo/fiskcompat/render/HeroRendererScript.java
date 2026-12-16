package com.hendrilillo.fiskcompat.render;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.js.ScriptLoader;
import com.hendrilillo.fiskcompat.js.Unimplemented;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class HeroRendererScript {
   public static final ScriptLoader RENDERERS = new ScriptLoader("renderers/heroes/");
   private final String id;
   private ScriptObjectMirror script;
   final Map<String, String> textures = new LinkedHashMap<>();
   BiFunction<Object, Object, Object> textureFunc;
   BiFunction<Object, Object, Object> lightsFunc;
   final String[] itemIcons = new String[4];
   final Map<HeroRendererScript.Slot, List<String>> shownParts = new EnumMap<>(HeroRendererScript.Slot.class);
   final List<HeroRendererScript.Slot> fixHatLayer = new ArrayList<>();
   final List<Object> effects = new ArrayList<>();
   public static HeroRendererScript.EffectFactory effectFactory = (type, renderer) -> {
      Unimplemented.report("renderer.createEffect(" + type + ")");
      return new Dummy("effect[" + type + "]");
   };
   final Set<String> effectTypes = new HashSet<>();
   public static HeroRendererScript.EffectFactory propertyFactory = null;
   private final List<Object> properties = new ArrayList<>();
   public static HeroRendererScript.EffectFactory resourceFactory = null;
   final Map<String, Object> customAnimations = new LinkedHashMap<>();
   final Map<String, Object> animationEvents = new LinkedHashMap<>();

   private HeroRendererScript(String id) {
      this.id = id;
   }

   public static HeroRendererScript load(String heroId) throws Exception {
      String file = heroId.replace('/', '_');
      HeroRendererScript r = new HeroRendererScript(heroId);
      ScriptObjectMirror global = RENDERERS.load(file, (g, loader) -> {
         HeroRegistry.PackGlobals.bind(g, loader);
         g.put("loadTextures", new JsFunction("loadTextures", a -> {
            if (a.length > 0 && a[0] instanceof ScriptObjectMirror m) {
               for (String k : m.keySet()) {
                  r.textures.put(k, String.valueOf(m.get(k)));
               }
            }

            return null;
         }));
      });
      r.script = global;

      try {
         r.call("init", r);
      } catch (Throwable var5) {
         if (r.textures.isEmpty()) {
            throw var5;
         }

         FiskCompat.LOGGER
            .warn(
               "El renderer de {} falló a medias al cargar ({}); se usa lo que llegó a cargar",
               heroId,
               var5.getMessage() != null ? var5.getMessage() : var5.toString()
            );
         com.hendrilillo.fiskcompat.js.AutoFix.note(com.hendrilillo.fiskcompat.js.AutoFix.Kind.PARTIAL_LOAD, "aspecto de " + heroId + ": " + String.valueOf(var5.getMessage()).split("\n")[0], com.hendrilillo.fiskcompat.js.AutoFix.packOf(heroId));
         com.hendrilillo.fiskcompat.js.ScriptGuard.learn(heroId + " aspecto", var5);
      }

      return r;
   }

   public Object call(String function, Object... args) {
      if (this.script.get(function) instanceof ScriptObjectMirror m && m.isFunction()) {
         return m.call(null, args);
      }

      return null;
   }

   public boolean hasFunction(String function) {
      if (this.script.get(function) instanceof ScriptObjectMirror m && m.isFunction()) {
         return true;
      }

      return false;
   }

   public void setTexture(BiFunction<Object, Object, Object> f) {
      this.textureFunc = f;
   }

   public void setLights(BiFunction<Object, Object, Object> f) {
      this.lightsFunc = f;
   }

   public void setItemIcons(String... icons) {
      for (int i = 0; i < 4 && i < icons.length; i++) {
         this.itemIcons[i] = icons[i];
      }
   }

   public void setItemIcon(String slot, String icon) {
      this.itemIcons[HeroRendererScript.Slot.valueOf(slot).ordinal()] = icon;
   }

   public void showModel(String slot, String... parts) {
      this.shownParts.put(HeroRendererScript.Slot.valueOf(slot), List.of(parts));
   }

   public void fixHatLayer(String... slots) {
      for (String s : slots) {
         this.fixHatLayer.add(HeroRendererScript.Slot.valueOf(s));
      }
   }

   public boolean hasEffect(String type) {
      return this.effectTypes.contains(type);
   }

   public Object createEffect(String type) {
      this.effectTypes.add(type);
      Object effect = effectFactory.create(type, this);
      this.effects.add(effect);
      return effect;
   }

   public Object bindProperty(String type) {
      if (propertyFactory != null) {
         Object p = propertyFactory.create(type, this);
         if (p != null) {
            this.properties.add(p);
            return p;
         }
      }

      Unimplemented.report("renderer.bindProperty(" + type + ")");
      return new Dummy("property[" + type + "]");
   }

   public List<Object> properties() {
      return this.properties;
   }

   public Object createResource(String type, String path) {
      if (resourceFactory != null) {
         Object r = resourceFactory.create(type + "|" + path, this);
         if (r != null) {
            return r;
         }
      }

      Unimplemented.report("renderer.createResource(" + type + ")");
      return new Dummy("resource[" + type + ":" + path + "]");
   }

   public void unbindResource(Object resource) {
   }

   public void addAnimationEvent(String key, Object holder) {
      this.animationEvents.put(key, holder);
   }

   public Map<String, Object> animationEvents() {
      return this.animationEvents;
   }

   public void addCustomAnimation(String key, Object holder) {
      this.customAnimations.put(key, holder);
   }

   public void removeCustomAnimation(String key) {
      this.customAnimations.remove(key);
   }

   public Map<String, Object> customAnimations() {
      return this.customAnimations;
   }

   public void reprioritizeDefaultAnimation(String key, double priority) {
   }

   public String id() {
      return this.id;
   }

   public String textureKey(Object entity, HeroRendererScript.Slot slot) {
      if (this.textureFunc != null) {
         Object v = this.textureFunc.apply(entity, slot.name());
         if (v != null) {
            return String.valueOf(v);
         }
      }

      return slot == HeroRendererScript.Slot.LEGGINGS ? "layer2" : "layer1";
   }

   public String lightsKey(Object entity, HeroRendererScript.Slot slot) {
      if (this.lightsFunc == null) {
         return null;
      } else {
         Object v = this.lightsFunc.apply(entity, slot.name());
         return v == null ? null : String.valueOf(v);
      }
   }

   public String texturePath(String key) {
      return key == null ? null : this.textures.get(key);
   }

   public String itemIcon(int slot) {
      String icon = this.itemIcons[slot];
      if (icon == null) {
         return null;
      } else {
         String file = this.id.replace('/', '_');
         int c = file.indexOf(58);
         return file.substring(0, c + 1) + icon.replace("%s", file.substring(c + 1));
      }
   }

   public List<String> shownParts(HeroRendererScript.Slot slot) {
      return this.shownParts.get(slot);
   }

   public boolean fixesHatLayer(HeroRendererScript.Slot slot) {
      return this.fixHatLayer.contains(slot);
   }

   public interface EffectFactory {
      Object create(String var1, HeroRendererScript var2);
   }

   public static enum Slot {
      HELMET,
      CHESTPLATE,
      LEGGINGS,
      BOOTS;

      private Slot() {
      }
   }
}

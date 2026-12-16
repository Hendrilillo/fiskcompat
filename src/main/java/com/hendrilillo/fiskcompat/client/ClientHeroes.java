package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class ClientHeroes {
   private static final Map<String, Optional<HeroRendererScript>> RENDERERS = new ConcurrentHashMap<>();
   private static final Map<String, Optional<ResourceLocation>> TEXTURES = new ConcurrentHashMap<>();

   private ClientHeroes() {
   }

   public static void clearTextures() {
      TEXTURES.clear();
      TxTextures.clear();
   }

   public static void clear() {
      RENDERERS.clear();
      TEXTURES.clear();
   }

   public static HeroRendererScript renderer(String suitId) {
      return suitId == null ? null : RENDERERS.computeIfAbsent(suitId, id -> {
         String file = id.replace('/', '_');
         String toLoad = HeroRendererScript.RENDERERS.exists(file) ? id : (id.contains("/") ? id.substring(0, id.indexOf(47)) : id);

         try {
            return Optional.of(HeroRendererScript.load(toLoad));
         } catch (Throwable var4) {
            FiskCompat.LOGGER.error("Error cargando el renderer de {}: {}", id, var4.getMessage());
            com.hendrilillo.fiskcompat.js.AutoFix.note(com.hendrilillo.fiskcompat.js.AutoFix.Kind.LOAD_FAILED, "aspecto de " + id + ": " + String.valueOf(var4.getMessage()).split("\n")[0], com.hendrilillo.fiskcompat.js.AutoFix.packOf(id));
            com.hendrilillo.fiskcompat.js.ScriptGuard.learn(id + " aspecto", var4);
            return Optional.empty();
         }
      }).orElse(null);
   }

   public static ResourceLocation heroTexture(String fiskPath, Object entity) {
      if (fiskPath == null) {
         return null;
      } else {
         return fiskPath.endsWith(".tx.json") ? TxTextures.resolve(fiskPath, entity) : heroTexture(fiskPath);
      }
   }

   public static ResourceLocation heroTexture(String fiskPath) {
      return fiskPath == null ? null : TEXTURES.computeIfAbsent(fiskPath, p -> {
         if (p.endsWith(".tx.json")) {
            return Optional.empty();
         } else {
            int c = p.indexOf(58);
            String ns = c < 0 ? "fiskheroes" : p.substring(0, c);
            String path = c < 0 ? p : p.substring(c + 1);
            ResourceLocation rl = ResourceLocation.tryBuild(ns, "textures/heroes/" + path + ".png");
            if (rl == null) {
               return Optional.empty();
            } else {
               return Minecraft.getInstance().getResourceManager().getResource(rl).isEmpty() ? Optional.empty() : Optional.of(rl);
            }
         }
      }).orElse(null);
   }
}

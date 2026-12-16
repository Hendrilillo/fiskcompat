package com.hendrilillo.fiskcompat.client.effect;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.util.LenientJson;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public final class IconRef {
   public final String spec;
   private final Map<Integer, IconRef.Layer> layers = new HashMap<>();

   public IconRef(String spec) {
      this.spec = spec;
   }

   public IconRef.Layer layer(int i) {
      return this.layers.computeIfAbsent(i, this::load);
   }

   private IconRef.Layer load(int i) {
      String s = this.spec.replace("%s", String.valueOf(i));
      int c = s.indexOf(58);
      String ns = c < 0 ? "minecraft" : s.substring(0, c);
      String path = c < 0 ? s : s.substring(c + 1);
      ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(ns, "textures/icons/" + path + ".png");
      int frames = 1;
      int frameTime = 1;
      ResourceManager rm = Minecraft.getInstance().getResourceManager();

      try (InputStream in = rm.open(rl)) {
         NativeImage img = NativeImage.read(in);

         try {
            frames = Math.max(img.getHeight() / Math.max(img.getWidth(), 1), 1);
         } catch (Throwable var17) {
            if (img != null) {
               try {
                  img.close();
               } catch (Throwable var15) {
                  var17.addSuppressed(var15);
               }
            }

            throw var17;
         }

         if (img != null) {
            img.close();
         }
      } catch (Exception var21) {
         return new IconRef.Layer(rl, 1, 1);
      }

      try (InputStream in = rm.open(ResourceLocation.fromNamespaceAndPath(ns, "textures/icons/" + path + ".png.mcmeta"))) {
         JsonObject o = LenientJson.read(new InputStreamReader(in)).getAsJsonObject();
         if (o.has("animation") && o.getAsJsonObject("animation").has("frametime")) {
            frameTime = o.getAsJsonObject("animation").get("frametime").getAsInt();
         }
      } catch (Exception var20) {
      }

      return new IconRef.Layer(rl, frames, frameTime);
   }

   public static record Layer(ResourceLocation texture, int frames, int frameTime) {
      public float[] v(float ticks) {
         int f = this.frames <= 1 ? 0 : (int)(ticks / (float)Math.max(this.frameTime, 1)) % this.frames;
         return new float[]{(float)f / (float)this.frames, (float)(f + 1) / (float)this.frames};
      }
   }
}

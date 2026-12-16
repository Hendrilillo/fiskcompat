package com.hendrilillo.fiskcompat.client.power;

import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

public final class DisguiseSkins {
   private static final Map<String, PlayerSkin> SKINS = new HashMap<>();
   private static final Map<String, Boolean> LOADING = new HashMap<>();

   private DisguiseSkins() {
   }

   public static synchronized PlayerSkin get(String name) {
      String key = name.toLowerCase(Locale.ROOT);
      PlayerSkin s = SKINS.get(key);
      if (s != null) {
         return s;
      } else {
         if (LOADING.putIfAbsent(key, true) == null) {
            try {
               SkullBlockEntity.fetchGameProfile(name).thenAccept(opt -> opt.ifPresent(profile -> load(key, profile)));
            } catch (Throwable var4) {
            }
         }

         return DefaultPlayerSkin.get(UUIDUtil.createOfflinePlayerUUID(name));
      }
   }

   private static void load(String key, GameProfile profile) {
      Minecraft.getInstance().getSkinManager().getOrLoad(profile).thenAccept(skin -> {
         synchronized (DisguiseSkins.class) {
            SKINS.put(key, skin);
         }
      });
   }
}

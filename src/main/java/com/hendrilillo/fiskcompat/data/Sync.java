package com.hendrilillo.fiskcompat.data;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.world.entity.Entity;

public final class Sync {
   private static final Map<String, Object> PENDING = new HashMap<>();
   private static final Map<String, Object> SENT = new HashMap<>();
   private static WeakReference<Entity> owner = new WeakReference<>(null);

   private Sync() {
   }

   public static synchronized void setLocal(Entity player, String name, Object value) {
      if (owner.get() != player) {
         owner = new WeakReference<>(player);
         SENT.clear();
      }

      boolean changed = DataStore.set(player, name, value);
      Object now = DataStore.get(player, name);
      if (changed || !Objects.equals(SENT.get(name), now)) {
         PENDING.put(name, now);
      }

      DataStore.markOwnerSynced(player, name, player.level().getGameTime());
   }

   public static synchronized Map<String, Object> drain() {
      if (PENDING.isEmpty()) {
         return Map.of();
      } else {
         Map<String, Object> out = new HashMap<>(PENDING);
         SENT.putAll(PENDING);
         PENDING.clear();
         return out;
      }
   }
}

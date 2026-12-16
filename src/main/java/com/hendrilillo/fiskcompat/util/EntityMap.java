package com.hendrilillo.fiskcompat.util;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.world.entity.Entity;

public final class EntityMap<K extends Entity, V> {
   private final Map<K, V> client = new WeakHashMap<>();
   private final Map<K, V> server = new WeakHashMap<>();

   public EntityMap() {
   }

   private Map<K, V> side(Entity e) {
      return e.level().isClientSide ? this.client : this.server;
   }

   public synchronized V get(K e) {
      return this.side(e).get(e);
   }

   public synchronized V getOrDefault(K e, V def) {
      return this.side(e).getOrDefault(e, def);
   }

   public synchronized V put(K e, V v) {
      return this.side(e).put(e, v);
   }

   public synchronized V remove(K e) {
      return this.side(e).remove(e);
   }

   public synchronized boolean containsKey(K e) {
      return this.side(e).containsKey(e);
   }

   public synchronized V computeIfAbsent(K e, Function<? super K, ? extends V> f) {
      return this.side(e).computeIfAbsent(e, f);
   }

   public synchronized Map<K, V> snapshot(boolean clientSide) {
      return new HashMap<>(clientSide ? this.client : this.server);
   }

   public synchronized void clear(boolean clientSide) {
      (clientSide ? this.client : this.server).clear();
   }
}

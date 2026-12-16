package com.hendrilillo.fiskcompat.data;

import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class DataStore {
   private static final EntityMap<Entity, DataStore.Entry> ENTRIES = new EntityMap<>();
   private static final Object NULL = new Object();

   private DataStore() {
   }

   private static DataStore.Entry entry(Entity e) {
      return ENTRIES.computeIfAbsent(e, k -> new DataStore.Entry());
   }

   public static synchronized Object get(Entity entity, String name) {
      if (entity instanceof DataProxy dp && dp.dataOwner() != null) {
         entity = dp.dataOwner();
      }

      DataStore.Entry en = ENTRIES.get(entity);
      Object v = en == null ? null : en.values.get(name);
      if (v == NULL) {
         return null;
      } else {
         return v != null ? v : DataVars.defaultValue(name);
      }
   }

   public static synchronized Object getInterpolated(Entity entity, String name, float partialTicks) {
      if (entity instanceof DataProxy dp && dp.dataOwner() != null) {
         entity = dp.dataOwner();
      }

      Object now = get(entity, name);
      if (now instanceof Number n && !(now instanceof Byte) && !(now instanceof Short) && !(now instanceof Integer)) {
         DataStore.Entry en = ENTRIES.get(entity);
         double p = (en == null ? null : en.prev.get(name)) instanceof Number pn ? pn.doubleValue() : n.doubleValue();
         return p + (n.doubleValue() - p) * (double)partialTicks;
      }

      return now;
   }

   public static synchronized boolean set(Entity entity, String name, Object value) {
      if (entity instanceof DataProxy) {
         return false;
      } else if (DataVars.isObject(name) || value == null && DataVars.isNullable(name)) {
         DataStore.Entry en = entry(entity);
         Object old = en.values.get(name);
         if (old == NULL) {
            old = null;
         }

         if (Objects.equals(old, value)) {
            return false;
         } else {
            en.values.put(name, value == null ? NULL : value);
            en.dirty.add(name);
            return true;
         }
      } else {
         Object v = DataVars.coerce(name, value);
         if (v == null) {
            return false;
         } else {
            DataStore.Entry enx = entry(entity);
            Object oldx = enx.values.get(name);
            if (oldx == null) {
               oldx = DataVars.defaultValue(name);
            }

            if (v.equals(oldx)) {
               return false;
            } else {
               enx.values.put(name, v);
               enx.dirty.add(name);
               return true;
            }
         }
      }
   }

   public static synchronized void setNoInterp(Entity entity, String name, Object value) {
      set(entity, name, value);
      DataStore.Entry en = entry(entity);
      Object v = en.values.get(name);
      if (v != null) {
         en.prev.put(name, v);
      }
   }

   public static synchronized void snapshot(Entity entity) {
      DataStore.Entry en = ENTRIES.get(entity);
      if (en != null) {
         en.prev = new HashMap<>(en.values);
      }
   }

   public static synchronized void snapshotAll(Level level) {
      ENTRIES.snapshot(level.isClientSide).forEach((e, en) -> {
         if (e.level() == level) {
            en.prev = new HashMap<>(en.values);
         }
      });
   }

   public static synchronized Map<String, Object> drainDirty(Entity entity) {
      DataStore.Entry en = ENTRIES.get(entity);
      if (en != null && !en.dirty.isEmpty()) {
         Map<String, Object> out = new HashMap<>();

         for (String k : en.dirty) {
            out.put(k, unwrap(en.values.get(k)));
         }

         en.dirty.clear();
         return out;
      } else {
         return Map.of();
      }
   }

   public static synchronized Map<String, Object> all(Entity entity) {
      DataStore.Entry en = ENTRIES.get(entity);
      if (en == null) {
         return Map.of();
      } else {
         Map<String, Object> out = new HashMap<>();
         en.values.forEach((k, v) -> out.put(k, unwrap(v)));
         return out;
      }
   }

   private static Object unwrap(Object v) {
      return v == NULL ? null : v;
   }

   public static synchronized void markDirty(Entity entity, String name) {
      entry(entity).dirty.add(name);
   }

   public static synchronized void markOwnerSynced(Entity entity, String name, long time) {
      entry(entity).ownerSynced.put(name, time);
   }

   public static synchronized boolean ownerSyncedRecently(Entity entity, String name, long time) {
      DataStore.Entry en = ENTRIES.get(entity);
      Long t = en == null ? null : en.ownerSynced.get(name);
      return t != null && time - t < 20L;
   }

   public static synchronized void resetWithoutSuit(Entity entity) {
      DataStore.Entry en = ENTRIES.get(entity);
      if (en != null) {
         for (String k : new HashSet<>(en.values.keySet())) {
            DataVars.Var v = DataVars.get(k);
            if (v != null && v.resetWithoutSuit()) {
               set(entity, k, v.defaultValue());
            }
         }
      }
   }

   static final class Entry {
      final Map<String, Object> values = new HashMap<>();
      Map<String, Object> prev = new HashMap<>();
      final Set<String> dirty = new HashSet<>();
      final Map<String, Long> ownerSynced = new HashMap<>();

      Entry() {
      }
   }
}

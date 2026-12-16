package com.hendrilillo.fiskcompat.hero;

import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.world.entity.Entity;

public final class KeyState {
   public static final int USE = 32;
   public static final int ATTACK = 64;
   public static final int JUMP = 128;
   public static final int MASK = 256;
   private static final EntityMap<Entity, Integer> HELD = new EntityMap<>();

   private KeyState() {
   }

   public static synchronized void set(Entity e, int mask) {
      HELD.put(e, mask);
   }

   public static synchronized int get(Entity e) {
      Integer v = HELD.get(e);
      return v == null ? 0 : v;
   }

   public static int slotBit(int slot) {
      return slot == -1 ? 64 : abilityBit(slot);
   }

   public static int abilityBit(int slot) {
      return slot >= 1 && slot <= 5 ? 1 << slot - 1 : 0;
   }
}

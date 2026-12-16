package com.hendrilillo.fiskcompat.power.modifier;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import net.minecraft.world.entity.LivingEntity;

public final class ModifierContext {
   public final LivingEntity entity;
   public final JSEntity js;
   public final ActiveHero hero;
   public final boolean local;
   public final int keys;

   public ModifierContext(LivingEntity entity, JSEntity js, ActiveHero hero, boolean local, int keys) {
      this.entity = entity;
      this.js = js;
      this.hero = hero;
      this.local = local;
      this.keys = keys;
   }

   public Object get(String var) {
      return DataStore.get(this.entity, var);
   }

   public boolean bool(String var) {
      Object v = this.get(var);
      boolean var10000;
      if (v instanceof Boolean b) {
         var10000 = b;
      } else {
         if (v instanceof Number n && n.doubleValue() != 0.0) {
            return true;
         }

         var10000 = false;
      }

      return var10000;
   }

   public double num(String var) {
      Object v = this.get(var);
      double var10000;
      if (v instanceof Number n) {
         var10000 = n.doubleValue();
      } else {
         if (v instanceof Boolean b && b) {
            return 1.0;
         }

         var10000 = 0.0;
      }

      return var10000;
   }

   public void set(String var, Object value) {
      DataStore.set(this.entity, var, value);
   }

   public void setLocal(String var, Object value) {
      if (this.local) {
         Sync.setLocal(this.entity, var, value);
      }
   }

   public boolean keyPressed(String key) {
      return this.hero.isKeyPressed(this.js, this.entity, key, this.keys);
   }
}

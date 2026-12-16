package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.openjdk.nashorn.api.scripting.JSObject;

public final class HeroOpacity {
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   private HeroOpacity() {
   }

   public static float of(LivingEntity e, HeroRendererScript r, JSEntity js, HeroRendererScript.Slot slot) {
      if (r == null) {
         return 1.0F;
      } else {
         for (Object o : r.properties()) {
            if (o instanceof PropertyBinding pb && pb.type.equals("fiskheroes:opacity") && pb.test(js)) {
               if (pb.opacityFunc instanceof JSObject f && f.isFunction()) {
                  try {
                     return f.call(null, new Object[]{js, slot.name()}) instanceof Number n ? Mth.clamp(n.floatValue(), 0.0F, 1.0F) : 1.0F;
                  } catch (Throwable var10) {
                     return 1.0F;
                  }
               }

               return 1.0F;
            }
         }

         return 1.0F;
      }
   }

   public static float min(LivingEntity e) {
      float min = 1.0F;
      JSEntity js = null;

      for (int i = 0; i < 4; i++) {
         String id = SuitItem.heroId(e.getItemBySlot(SLOTS[i]));
         HeroRendererScript r = id == null ? null : ClientHeroes.renderer(id);
         if (r != null) {
            if (js == null) {
               js = JSEntity.of(e);
            }

            min = Math.min(min, of(e, r, js, HeroRendererScript.Slot.values()[i]));
         }
      }

      return min;
   }
}

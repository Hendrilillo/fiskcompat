package com.hendrilillo.fiskcompat.client.anim;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.effect.EffectObject;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.util.RandomSource;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class AnimationEvent extends AbstractJSObject {
   final Map<BipedAnimation, Double> animations = new LinkedHashMap<>();
   public double priority;

   public AnimationEvent() {
   }

   public Object getMember(String name) {
      return switch (name) {
         case "bindAnimation" -> new JsFunction(name, a -> {
         if (a.length > 0 && a[0] instanceof BipedAnimation b) {
            this.animations.put(b, a.length > 1 ? EffectObject.num(a[1]) : 1.0);
            return b;
         } else {
            return null;
         }
      });
         case "priority" -> this.priority;
         default -> new Dummy("animationEvent." + name);
      };
   }

   public void setMember(String name, Object value) {
      if (name.equals("priority")) {
         this.priority = EffectObject.num(value);
      }
   }

   public BipedAnimation random(JSEntity entity, RandomSource rand) {
      List<Entry<BipedAnimation, Double>> set = new ArrayList<>();
      Iterator total = this.animations.entrySet().iterator();

      while (true) {
         Entry<BipedAnimation, Double> e;
         while (true) {
            if (!total.hasNext()) {
               double totalx = 0.0;

               for (Entry<BipedAnimation, Double> ex : set) {
                  totalx += ex.getValue();
               }

               double r = (double)rand.nextFloat() * totalx;

               for (Entry<BipedAnimation, Double> ex : set) {
                  r -= ex.getValue();
                  if (r <= 0.0) {
                     return ex.getKey();
                  }
               }

               return null;
            }

            e = (Entry<BipedAnimation, Double>)total.next();
            if (!(e.getKey().condition instanceof ScriptObjectMirror m) || !m.isFunction()) {
               break;
            }

            try {
               if (m.call(null, new Object[]{entity}) instanceof Boolean b && b) {
                  break;
               }
            } catch (Throwable var10) {
            }
         }

         set.add(e);
      }
   }
}

package com.hendrilillo.fiskcompat.client.beam;

import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import java.util.ArrayList;
import java.util.List;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.api.scripting.JSObject;

public final class BeamConstellation extends AbstractJSObject {
   public final List<BeamConstellation.Entry> entries = new ArrayList<>();

   public BeamConstellation() {
   }

   public Object getMember(String name) {
      return name.equals("bindBeam")
         ? new JsFunction(
            name,
            a -> {
               if (a.length > 0 && a[0] instanceof JSObject o) {
                  this.entries
                     .add(
                        new BeamConstellation.Entry(
                           vec(o, "offset", 3),
                           vec(o, "firstPerson", 3),
                           vec(o, "size", 2),
                           o.hasMember("anchor") && o.getMember("anchor") != null ? String.valueOf(o.getMember("anchor")) : null
                        )
                     );
               }

               return this;
            }
         )
         : new Dummy("constellation." + name);
   }

   private static float[] vec(JSObject o, String key, int n) {
      if (!o.hasMember(key)) {
         return null;
      } else if (o.getMember(key) instanceof JSObject arr) {
         float[] out = new float[n];

         for (int i = 0; i < n; i++) {
            out[i] = arr.getSlot(i) instanceof Number num ? num.floatValue() : 0.0F;
         }

         return out;
      } else {
         return null;
      }
   }

   public static record Entry(float[] offset, float[] firstPerson, float[] size, String anchor) {
   }
}

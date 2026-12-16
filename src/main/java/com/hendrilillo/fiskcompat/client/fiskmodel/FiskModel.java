package com.hendrilillo.fiskcompat.client.fiskmodel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.MethodNode;

public final class FiskModel {
   private static final Map<String, Optional<FiskModel>> CACHE = new ConcurrentHashMap<>();
   public final String className;
   public final FiskVM.Obj obj;

   private FiskModel(String className, FiskVM.Obj obj) {
      this.className = className;
      this.obj = obj;
   }

   public static FiskModel get(String name) {
      String cls = name.contains("/") ? name : "com/fiskmods/heroes/client/model/item/" + name;
      return CACHE.computeIfAbsent(cls, c -> {
         FiskVM.Obj o = FiskVM.instantiate(c);
         return o == null ? Optional.empty() : Optional.of(new FiskModel(c, o));
      }).orElse(null);
   }

   public static void clearCache() {
      CACHE.clear();
      FiskVM.clearCache();
   }

   public Part part(String field) {
      return this.obj.fields.get(field) instanceof Part p ? p : null;
   }

   public void render(PoseStack pose, VertexConsumer vc, int light, int color, String method, Object... args) {
      MethodNode m = method == null ? null : FiskVM.method(this.obj.cls, method);
      FiskDraw canvas = new FiskDraw(pose, vc, light, color);
      if (m == null) {
         for (String n : new String[]{"render", "renderModel"}) {
            m = FiskVM.method(this.obj.cls, n);
            if (m != null) {
               break;
            }
         }
      }

      if (m != null) {
         Object[] a = args.length > 0 ? args : defaults(m.desc);
         int depth = canvas.depth();
         FiskVM.call(this.obj, m.name, m.desc, canvas, a);
         canvas.popAll(depth);
      }
   }

   private static Object[] defaults(String desc) {
      Type[] ts = Type.getArgumentTypes(desc);
      Object[] a = new Object[ts.length];

      for (int i = 0; i < ts.length; i++) {
         a[i] = switch (ts[i].getSort()) {
            case 6 -> 0.0625F;
            case 8 -> 0.0625;
            default -> FiskVM.defaultFor(ts[i]);
         };
      }

      return a;
   }

   public static void renderPart(Part p, PoseStack pose, VertexConsumer vc, int light, int color) {
      new FiskDraw(pose, vc, light, color).renderPart(p, 0.0625F);
   }
}

package com.hendrilillo.fiskcompat.js;

import org.openjdk.nashorn.api.scripting.AbstractJSObject;

public final class JavaShim extends AbstractJSObject {
   public static final JavaShim INSTANCE = new JavaShim();

   private JavaShim() {
   }

   public Object getMember(String name) {
      return name.equals("type") ? new JsFunction("type", a -> type(a.length > 0 ? String.valueOf(a[0]) : "")) : null;
   }

   private static Object type(String cls) {
      return cls.endsWith(".DimensionalCoords") ? new JavaShim.Constructor(cls) {
         public Object newObject(Object... a) {
            return new JavaShim.DimensionalCoords(JavaShim.i(a, 0), JavaShim.i(a, 1), JavaShim.i(a, 2), JavaShim.i(a, 3));
         }
      } : new JavaShim.Constructor(cls) {
         public Object newObject(Object... a) {
            return null;
         }
      };
   }

   private static int i(Object[] a, int k) {
      return k < a.length && a[k] instanceof Number n ? (int)Math.floor(n.doubleValue()) : 0;
   }

   private abstract static class Constructor extends AbstractJSObject {
      final String name;

      Constructor(String name) {
         this.name = name;
      }

      public boolean isFunction() {
         return true;
      }

      public Object call(Object thiz, Object... args) {
         return this.newObject(args);
      }

      public String getClassName() {
         return this.name;
      }
   }

   public static record DimensionalCoords(int posX, int posY, int posZ, int dimension) {
   }
}

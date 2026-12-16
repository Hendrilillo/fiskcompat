package com.hendrilillo.fiskcompat.js;

import org.openjdk.nashorn.api.scripting.AbstractJSObject;

public final class JsFunction extends AbstractJSObject {
   private final String name;
   private final JsFunction.Body body;

   public JsFunction(String name, JsFunction.Body body) {
      this.name = name;
      this.body = body;
   }

   public Object call(Object thiz, Object... args) {
      try {
         return this.body.call(args);
      } catch (RuntimeException var4) {
         throw var4;
      } catch (Exception var5) {
         throw new RuntimeException(this.name + ": " + var5.getMessage(), var5);
      }
   }

   public boolean isFunction() {
      return true;
   }

   public String getClassName() {
      return "Function";
   }

   public String toString() {
      return "function " + this.name + "() { [native code] }";
   }

   public interface Body {
      Object call(Object[] var1) throws Exception;
   }
}

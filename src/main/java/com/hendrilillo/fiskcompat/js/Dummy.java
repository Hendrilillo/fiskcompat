package com.hendrilillo.fiskcompat.js;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;

public class Dummy extends AbstractJSObject {
   private final String path;
   private final Map<String, Object> members = new HashMap<>();

   public Dummy(String path) {
      this.path = path;
   }

   public String path() {
      return this.path;
   }

   public Object getMember(String name) {
      Object v = this.members.get(name);
      if (v != null) {
         return v;
      } else if (!name.equals("toString") && !name.equals("valueOf")) {
         Dummy child = new Dummy(this.path + "." + name);
         this.members.put(name, child);
         return child;
      } else {
         return new JsFunction(name, a -> this.path);
      }
   }

   public void setMember(String name, Object value) {
      this.members.put(name, value);
   }

   public boolean hasMember(String name) {
      return true;
   }

   public Set<String> keySet() {
      return this.members.keySet();
   }

   public Object call(Object thiz, Object... args) {
      Unimplemented.report(this.path + "()");
      return new Dummy(this.path + "()");
   }

   public Object newObject(Object... args) {
      return new Dummy("new " + this.path);
   }

   public boolean isFunction() {
      return true;
   }

   public Object getDefaultValue(Class<?> hint) {
      return hint == String.class ? "" : 0;
   }

   public String toString() {
      return "[stub " + this.path + "]";
   }
}

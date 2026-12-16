package com.hendrilillo.fiskcompat.js;

import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptException;
import javax.script.SimpleScriptContext;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class ScriptEngines {
   private static ScriptEngine engine;

   private ScriptEngines() {
   }

   public static synchronized ScriptEngine get() {
      if (engine == null) {
         engine = new NashornScriptEngineFactory().getScriptEngine(new String[]{"--no-java", "--optimistic-types=false"}, ScriptEngines.class.getClassLoader());
      }

      return engine;
   }

   public static ScriptObjectMirror newGlobal() {
      ScriptObjectMirror g = (ScriptObjectMirror)get().createBindings();
      g.put("Java", JavaShim.INSTANCE);

      try {
         g.eval("Object.defineProperty(this, '__noSuchProperty__', { value: function(name) { return undefined; }, enumerable: false, writable: true });");
      } catch (Exception var2) {
      }

      try {
         g.eval(ScriptGuard.HELPERS);
         g.put("__fcx", new ScriptGuard.Bridge(null));
      } catch (Exception var3) {
      }

      return g;
   }

   public static Object eval(String source, String fileName, ScriptObjectMirror global) throws ScriptException {
      ScriptEngine e = get();
      ScriptContext ctx = new SimpleScriptContext();
      ctx.setBindings(global, 100);
      ctx.setAttribute("javax.script.filename", fileName, 100);
      return e.eval(source, ctx);
   }
}

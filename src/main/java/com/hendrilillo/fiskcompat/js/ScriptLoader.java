package com.hendrilillo.fiskcompat.js;

import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.render.JsonRendererTranslator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.script.ScriptException;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class ScriptLoader {
   private static final Pattern EXTEND = Pattern.compile("(?m)^\\s*extend\\(\\s*\"([^\"]+)\"\\s*\\)\\s*[;,]?");
   private static final Pattern PARENT_REF = Pattern.compile("(?<![\\w$.])parent(?=\\s*\\.)");
   private final String dir;

   public ScriptLoader(String dir) {
      this.dir = dir;
   }

   public String dir() {
      return this.dir;
   }

   public boolean exists(String id) {
      String[] p = split(id);
      return HeroPackManager.findAsset(p[0], this.dir + p[1] + ".js").isPresent()
         || this.dir.equals("renderers/heroes/") && HeroPackManager.findAsset(p[0], "models/heroes/" + p[1] + ".json").isPresent();
   }

   private static String[] split(String id) {
      int i = id.indexOf(58);
      return i < 0 ? new String[]{"fiskheroes", id} : new String[]{id.substring(0, i), id.substring(i + 1)};
   }

   private String source(String id) throws ScriptException {
      String[] p = split(id);
      if (this.dir.equals("renderers/heroes/") && Boolean.getBoolean("fiskcompat.forceJson")) {
         String translated = JsonRendererTranslator.translate(p[0] + ":" + p[1]);
         if (translated != null) {
            return translated;
         }
      }

      Optional<String> js = HeroPackManager.readAsset(p[0], this.dir + p[1] + ".js");
      if (js.isPresent()) {
         return ArrowFunctionConverter.convert(js.get());
      } else {
         if (this.dir.equals("renderers/heroes/")) {
            String translated = JsonRendererTranslator.translate(p[0] + ":" + p[1]);
            if (translated != null && AutoTest.ENABLED) {
               try {
                  Path out = Path.of("translated", p[0] + "_" + p[1] + ".js");
                  Files.createDirectories(out.getParent());
                  Files.writeString(out, translated);
               } catch (Exception var6) {
               }
            }

            if (translated != null) {
               return translated;
            }
         }

         throw new ScriptException("No se encuentra el script " + id + " (" + this.dir + ")");
      }
   }

   public ScriptObjectMirror load(String id, BiConsumer<ScriptObjectMirror, ScriptLoader> globals) throws ScriptException {
      ScriptObjectMirror global = ScriptEngines.newGlobal();
      global.put("$SUIT_NAME", id);
      global.put("__fcx", new ScriptGuard.Bridge(id));
      globals.accept(global, this);
      global.put("implement", new JsFunction("implement", args -> this.implement(String.valueOf(args[0]), globals)));
      global.put("extend", new JsFunction("extend", args -> null));
      this.evalWithParents(id, global, new ArrayDeque<>());
      return global;
   }

   public ScriptObjectMirror implement(String id, BiConsumer<ScriptObjectMirror, ScriptLoader> globals) throws ScriptException {
      return this.load(id, globals);
   }

   private void evalWithParents(String id, ScriptObjectMirror global, Deque<String> chain) throws ScriptException {
      if (chain.contains(id)) {
         throw new ScriptException("Herencia circular: " + chain + " -> " + id);
      } else {
         chain.push(id);
         int depth = chain.size();
         String src = this.source(id).replace("\ufeff", "");
         Matcher m = EXTEND.matcher(src);
         if (m.find()) {
            String parentId = m.group(1);
            src = src.substring(0, m.start()) + src.substring(m.end());
            this.evalWithParents(parentId, global, chain);
            ScriptObjectMirror snapshot = (ScriptObjectMirror)global.eval("({})");

            for (String key : global.keySet()) {
               Object v = global.get(key);
               if (v instanceof ScriptObjectMirror) {
                  ScriptObjectMirror f = (ScriptObjectMirror)v;
                  if (f.isFunction()) {
                     snapshot.setMember(key, f);
                  }
               }
            }

            String parentVar = "$parent" + depth;
            global.put(parentVar, snapshot);
            src = PARENT_REF.matcher(src).replaceAll(Matcher.quoteReplacement(parentVar));
         }

         ScriptRepair.eval(src, id + ".js", global);
         chain.pop();
      }
   }
}

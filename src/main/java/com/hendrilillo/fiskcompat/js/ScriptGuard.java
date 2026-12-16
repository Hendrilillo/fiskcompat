package com.hendrilillo.fiskcompat.js;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.script.Compilable;
import javax.script.ScriptException;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

/**
 * Autoarreglo de los scripts de heropacks que usan cosas que este mod no tiene.
 * <p>
 * Antes de ejecutar un script se buscan las llamadas a funciones cuyo nombre el mod no conoce (no es de su API, ni de
 * JavaScript, ni está definida en ningún script de los heropacks). Esas llamadas se "protegen": si al ejecutarse la
 * función existe, se llama normal; si no existe, en vez de dar error y cortar todo lo demás del traje, devuelve un
 * valor vacío, se apunta en el informe y el script sigue.
 * <p>
 * Además aprende: si en el juego salta un error "X is not a function" de un nombre que sí conocía (existe en otro
 * objeto), lo apunta en config/fiskcompat-autofix.json y desde la siguiente carga de heropacks también lo protege.
 * <p>
 * Nunca se toca el archivo del heropack: solo el texto que se ejecuta. Si el texto protegido no se pudiera leer, se
 * usa el original.
 */
public final class ScriptGuard {
   private ScriptGuard() {
   }

   /** Funciones auxiliares que se definen en cada script (no enumerables). */
   public static final String HELPERS = "Object.defineProperty(this, '__fcm', { enumerable: false, value: function(r, m) {"
      + " if (r !== null && r !== undefined) { var f = r[m]; if (typeof f === 'function') return function(a,b,c,d,e,g,h,i,j,k) {"
      + " switch (arguments.length) { case 0: return r[m](); case 1: return r[m](a); case 2: return r[m](a,b); case 3: return r[m](a,b,c);"
      + " case 4: return r[m](a,b,c,d); case 5: return r[m](a,b,c,d,e); case 6: return r[m](a,b,c,d,e,g); case 7: return r[m](a,b,c,d,e,g,h);"
      + " case 8: return r[m](a,b,c,d,e,g,h,i); case 9: return r[m](a,b,c,d,e,g,h,i,j); case 10: return r[m](a,b,c,d,e,g,h,i,j,k);"
      + " default: return f.apply(r, arguments); } }; }"
      + " return __fcx.missing(String(m), r === null || r === undefined); } });"
      + "Object.defineProperty(this, '__fcf', { enumerable: false, value: function(f, n) {"
      + " return typeof f === 'function' ? f : __fcx.missing(String(n), false); } });";

   /** Lo que ven los scripts como __fcx. */
   public static final class Bridge {
      private final String file;

      public Bridge(String file) {
         this.file = file;
      }

      public Object missing(String name, boolean nullReceiver) {
         AutoFix.note(AutoFix.Kind.MISSING_FUNCTION, name + "()" + (this.file == null ? "" : "  (" + this.file + ")"), AutoFix.current(this.file));
         return defaultFunction(name);
      }
   }

   /** Lo que devuelve una función que no existe: falso para las preguntas (is/has/can...), y un objeto vacío para lo demás. */
   static Object defaultFunction(String name) {
      boolean question = name.matches("(is|has|can|should|are|was|does)[A-Z_].*");
      return new JsFunction(name, a -> question ? Boolean.FALSE : new Dummy("falta." + name + "()"));
   }

   // ------------------------------------------------------------------ nombres conocidos

   private static final Set<String> JS_BUILTINS = Set.of(
      ("toString valueOf hasOwnProperty isPrototypeOf propertyIsEnumerable toLocaleString constructor call apply bind "
         + "push pop shift unshift slice splice concat join reverse sort indexOf lastIndexOf forEach map filter reduce reduceRight some every isArray "
         + "charAt charCodeAt fromCharCode substring substr split replace match search toLowerCase toUpperCase trim localeCompare startsWith endsWith "
         + "contains includes repeat length "
         + "abs acos asin atan atan2 ceil cos exp floor log max min pow random round sin sqrt tan sign cbrt hypot trunc "
         + "parse stringify keys create defineProperty defineProperties getOwnPropertyNames getPrototypeOf freeze seal "
         + "toFixed toPrecision toExponential isNaN isFinite parseInt parseFloat "
         + "getTime now getFullYear getMonth getDate getDay getHours getMinutes getSeconds getMilliseconds "
         + "test exec type from to extend "
         + "size get put set add remove clear isEmpty containsKey containsValue keySet values entrySet getKey getValue iterator hasNext next "
         + "equals hashCode getClass name ordinal compareTo format intValue floatValue doubleValue longValue booleanValue "
         + "print eval String Number Boolean Array Object Math Date RegExp Error TypeError JSON Function "
         + "implement loadTextures").split(" ")
   );
   private static final Set<String> KEYWORDS = Set.of(
      ("if for while switch catch function return typeof new delete void throw case else do in of instanceof var with try finally "
         + "this super null true false undefined NaN Infinity").split(" ")
   );
   private static final Pattern DEFINED = Pattern.compile(
      "(?:function\\s+([A-Za-z_$][\\w$]*))|(?:var\\s+([A-Za-z_$][\\w$]*))|(?:\\.([A-Za-z_$][\\w$]*)\\s*=(?!=))|(?:([A-Za-z_$][\\w$]*)\\s*:)"
   );
   private static final Pattern QUOTED_KEY = Pattern.compile("[\"']([A-Za-z_$][\\w$]*)[\"']\\s*:");
   private static final Pattern IDENT = Pattern.compile("[A-Za-z_$][\\w$]*");
   private static final Pattern PARAMS = Pattern.compile("function\\s*[\\w$]*\\s*\\(([^)]*)\\)");
   private static volatile Set<String> apiNames;
   private static volatile Set<String> scriptNames;
   private static final Set<String> LEARNED = ConcurrentHashMap.newKeySet();
   private static boolean learnedLoaded;

   /** Al recargar los heropacks: los nombres definidos en los scripts pueden haber cambiado. */
   public static void reset() {
      scriptNames = null;
   }

   /** Nombres de los métodos públicos de las clases del mod que ven los scripts (leídos sin cargar las clases). */
   private static Set<String> apiNames() {
      Set<String> names = apiNames;
      if (names == null) {
         names = new HashSet<>();

         try {
            ClassLoader cl = ScriptGuard.class.getClassLoader();
            Set<String> out = names;

            for (var data : ModList.get().getModFileById(FiskCompat.MODID).getFile().getScanResult().getClasses()) {
               String internal = data.clazz().getInternalName();
               if (!internal.startsWith("com/hendrilillo/fiskcompat/") || internal.contains("/mixin/") || internal.contains("/dev/")) {
                  continue;
               }

               try (InputStream in = cl.getResourceAsStream(internal + ".class")) {
                  if (in == null) {
                     continue;
                  }

                  new ClassReader(in.readAllBytes()).accept(new ClassVisitor(589824) {
                     public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                        if ((access & 1) != 0 && (access & 4096) == 0 && !name.startsWith("<")) {
                           out.add(name);
                           // Nashorn deja leer getX()/isX() como propiedad x
                           if (name.length() > 3 && name.startsWith("get")) {
                              out.add(Character.toLowerCase(name.charAt(3)) + name.substring(4));
                           }
                        }

                        // Los objetos que responden por nombre (efectos, propiedades...) llevan sus funciones como textos
                        return new MethodVisitor(589824) {
                           public void visitLdcInsn(Object value) {
                              if (value instanceof String str && str.length() < 48 && IDENT.matcher(str).matches()) {
                                 out.add(str);
                              }
                           }
                        };
                     }

                     public FieldVisitor visitField(int access, String name, String desc, String sig, Object value) {
                        if ((access & 1) != 0) {
                           out.add(name);
                        }

                        return null;
                     }
                  }, 6);
               } catch (Throwable var10) {
               }
            }
         } catch (Throwable var11) {
            FiskCompat.LOGGER.warn("[FiskCompat] Autoarreglo: no se pudo leer la lista de funciones del mod: {}", var11.toString());
         }

         apiNames = names;
      }

      return names;
   }

   /** Nombres definidos en algún script de algún heropack (funciones, variables, claves de objetos). */
   private static Set<String> scriptNames() {
      Set<String> names = scriptNames;
      if (names == null) {
         names = new HashSet<>();

         for (HeroPack pack : HeroPackManager.packs()) {
            for (String ns : pack.namespaces()) {
               try {
                  for (String file : pack.listFiles("assets/" + ns)) {
                     if (file.endsWith(".js")) {
                        try {
                           String text = pack.readString(file);
                           collectDefined(mask(text), text, names);
                        } catch (Exception var8) {
                        }
                     }
                  }
               } catch (Exception var9) {
               }
            }
         }

         scriptNames = names;
      }

      return names;
   }

   private static void collectDefined(String masked, String raw, Set<String> out) {
      Matcher m = QUOTED_KEY.matcher(raw);

      while (m.find()) {
         out.add(m.group(1));
      }

      m = DEFINED.matcher(masked);

      while (m.find()) {
         for (int g = 1; g <= 4; g++) {
            if (m.group(g) != null) {
               out.add(m.group(g));
            }
         }
      }

      m = PARAMS.matcher(masked);

      while (m.find()) {
         for (String p : m.group(1).split(",")) {
            p = p.trim();
            if (!p.isEmpty()) {
               out.add(p);
            }
         }
      }
   }

   // ------------------------------------------------------------------ aprendizaje

   private static Path learnedFile() {
      return FMLPaths.CONFIGDIR.get().resolve("fiskcompat-autofix.json");
   }

   private static synchronized void loadLearned() {
      if (!learnedLoaded) {
         learnedLoaded = true;

         try {
            Path f = learnedFile();
            if (Files.exists(f)) {
               for (JsonElement e : JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("protegidas")) {
                  LEARNED.add(e.getAsString());
               }
            }
         } catch (Exception var3) {
         }
      }
   }

   private static synchronized void saveLearned() {
      try {
         JsonArray arr = new JsonArray();
         new TreeSet<>(LEARNED).forEach(arr::add);
         com.google.gson.JsonObject o = new com.google.gson.JsonObject();
         o.addProperty(
            "_", "Funciones que dieron error en algún heropack. FiskCompat las protege al cargar los scripts. Se puede borrar este archivo sin problema."
         );
         o.add("protegidas", arr);
         Files.writeString(learnedFile(), new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(o), StandardCharsets.UTF_8);
      } catch (Exception var2) {
      }
   }

   private static final Pattern NOT_A_FUNCTION = Pattern.compile("([A-Za-z_$][\\w$]*)\\s*(?:\\([^()]*\\))?\\s+is not a function");
   private static final Pattern NO_SUCH_METHOD = Pattern.compile("has no such function \"([A-Za-z_$][\\w$]*)\"");
   private static final Pattern CANNOT_CALL = Pattern.compile("Cannot call (?:undefined|null)");

   /**
    * Un error de un script en pleno juego. Si es una función que no existe, se apunta para protegerla en la siguiente
    * carga. Devuelve true si se ha aprendido algo nuevo.
    */
   public static boolean learn(String where, Throwable t) {
      String msg = t == null ? null : t.getMessage();
      if (msg == null) {
         return false;
      } else {
         Matcher m = NOT_A_FUNCTION.matcher(msg);
         String name = null;
         if (m.find()) {
            name = m.group(1);
         } else {
            m = NO_SUCH_METHOD.matcher(msg);
            if (m.find()) {
               name = m.group(1);
            }
         }

         AutoFix.note(AutoFix.Kind.RUNTIME_ERROR, where + ": " + firstLine(msg), AutoFix.packOf(where));
         if (name != null && !KEYWORDS.contains(name)) {
            loadLearned();
            if (LEARNED.add(name)) {
               saveLearned();
               AutoFix.note(AutoFix.Kind.LEARNED, name + "()", AutoFix.packOf(where));
               FiskCompat.LOGGER.info(
                  "[FiskCompat] Autoarreglo: {}() no existe ({}). Queda apuntada: se protegerá al volver a cargar los heropacks.", name, where
               );
               return true;
            }
         }

         return false;
      }
   }

   private static String firstLine(String s) {
      int i = s.indexOf('\n');
      return i < 0 ? s : s.substring(0, i);
   }

   // ------------------------------------------------------------------ protección

   private static final Pattern METHOD_CALL = Pattern.compile("\\.\\s*([A-Za-z_$][\\w$]*)\\s*\\(");
   private static final Pattern BARE_CALL = Pattern.compile("(?<![\\w$.])([A-Za-z_$][\\w$]*)\\s*\\(");

   private record Edit(int at, int end, String text) {
   }

   /** Devuelve el script con las llamadas desconocidas protegidas (o el mismo texto si no hay ninguna o algo falla). */
   public static String apply(String src, String fileName, ScriptObjectMirror global) {
      try {
         loadLearned();
         String masked = mask(src);
         Set<String> api = apiNames();
         if (api.isEmpty()) {
            return src;
         }

         Set<String> scripts = scriptNames();
         Set<String> local = new HashSet<>();
         collectDefined(masked, src, local);
         List<Edit> edits = new ArrayList<>();
         Set<String> guarded = new TreeSet<>();
         Matcher m = METHOD_CALL.matcher(masked);

         while (m.find()) {
            String name = m.group(1);
            boolean known = api.contains(name) || JS_BUILTINS.contains(name) || scripts.contains(name) || local.contains(name);
            if (known && !LEARNED.contains(name)) {
               continue;
            }

            int dot = m.start();
            int start = receiverStart(masked, dot);
            if (start < 0) {
               continue;
            }

            // "new a.b.Clase()" no es una llamada a una función
            int before = start - 1;

            while (before >= 0 && Character.isWhitespace(masked.charAt(before))) {
               before--;
            }

            if (before >= 2 && masked.startsWith("new", before - 2) && (before < 3 || !isIdent(masked.charAt(before - 3)))) {
               continue;
            }

            edits.add(new Edit(start, start, "__fcm("));
            edits.add(new Edit(dot, m.start(1) + name.length(), ",\"" + name + "\")"));
            if (!known) {
               guarded.add(name);
            }
         }

         m = BARE_CALL.matcher(masked);

         while (m.find()) {
            String name = m.group(1);
            if (KEYWORDS.contains(name) || JS_BUILTINS.contains(name) || scripts.contains(name) || local.contains(name) || name.startsWith("__fc")) {
               continue;
            }

            if (global != null && global.containsKey(name)) {
               continue;
            }

            // "function nombre(" es una definición
            int before = m.start() - 1;

            while (before >= 0 && Character.isWhitespace(masked.charAt(before))) {
               before--;
            }

            if (before >= 7 && masked.startsWith("function", before - 7)) {
               continue;
            }

            edits.add(new Edit(m.start(1), m.start(1) + name.length(), "__fcf(" + name + ",\"" + name + "\")"));
            guarded.add(name);
         }

         if (edits.isEmpty()) {
            return src;
         } else {
            // De atrás hacia delante; en la misma posición, primero el cambio y luego lo que se inserta delante
            edits.sort(Comparator.comparingInt(Edit::at).thenComparingInt(Edit::end).reversed());
            StringBuilder sb = new StringBuilder(src);

            for (Edit e : edits) {
               sb.replace(e.at, e.end, e.text);
            }

            String out = sb.toString();

            try {
               ((Compilable)ScriptEngines.get()).compile(out);
            } catch (ScriptException var15) {
               // Si el original tampoco se puede leer, lo arreglará ScriptRepair y se volverá a intentar con el arreglado
               FiskCompat.LOGGER.debug("[FiskCompat] Autoarreglo: no se pudo proteger {}: {}", fileName, var15.getMessage());
               return src;
            }

            if (!guarded.isEmpty()) {
               AutoFix.note(AutoFix.Kind.GUARDED, fileName + ": " + String.join(", ", guarded), AutoFix.current(fileName));
            }
            FiskCompat.LOGGER.debug("[FiskCompat] Autoarreglo: {} usa funciones que el mod no conoce, protegidas: {}", fileName, guarded);
            return out;
         }
      } catch (Throwable var16) {
         FiskCompat.LOGGER.debug("[FiskCompat] Autoarreglo: fallo protegiendo {}: {}", fileName, var16.toString());
         return src;
      }
   }

   private static boolean isIdent(char c) {
      return Character.isLetterOrDigit(c) || c == '_' || c == '$';
   }

   /**
    * Dónde empieza lo que hay delante del punto ("entidad.getX().otra" en "entidad.getX().otra.fn("). -1 si no es algo
    * que se pueda envolver.
    */
   private static int receiverStart(String s, int dot) {
      int i = dot - 1;

      while (true) {
         while (i >= 0 && Character.isWhitespace(s.charAt(i))) {
            i--;
         }

         if (i < 0) {
            return -1;
         }

         char c = s.charAt(i);
         if (c == ')' || c == ']') {
            // grupos equilibrados: llamadas e índices encadenados  a(b)[c](d)
            while (i >= 0 && (s.charAt(i) == ')' || s.charAt(i) == ']')) {
               int depth = 0;

               for (; i >= 0; i--) {
                  char ch = s.charAt(i);
                  if (ch == ')' || ch == ']' || ch == '}') {
                     depth++;
                  } else if (ch == '(' || ch == '[' || ch == '{') {
                     if (--depth == 0) {
                        break;
                     }
                  }
               }

               if (i < 0) {
                  return -1;
               }

               i--;
            }

            int end = i;

            while (i >= 0 && isIdent(s.charAt(i))) {
               i--;
            }

            if (i == end) {
               // "(expresión).fn(" o "[lista].fn(": el grupo es el principio
               return end + 1;
            }

            String word = s.substring(i + 1, end + 1);
            if (KEYWORDS.contains(word) && !word.equals("this") && !word.equals("super")) {
               // "return (x).fn(": el grupo es el principio, sin la palabra
               return end + 1;
            }
         } else if (isIdent(c)) {
            int end = i;

            while (i >= 0 && isIdent(s.charAt(i))) {
               i--;
            }

            String word = s.substring(i + 1, end + 1);
            if (Character.isDigit(word.charAt(0)) || KEYWORDS.contains(word) && !word.equals("this") && !word.equals("super")) {
               return -1;
            }
         } else {
            return -1;
         }

         // ¿sigue la cadena hacia atrás con otro punto?
         int j = i;

         while (j >= 0 && Character.isWhitespace(s.charAt(j))) {
            j--;
         }

         if (j >= 0 && s.charAt(j) == '.') {
            i = j - 1;
         } else {
            return i + 1;
         }
      }
   }

   /** El script con las cadenas, los comentarios y las expresiones regulares tapados con espacios (misma longitud). */
   static String mask(String s) {
      char[] out = s.toCharArray();
      int n = out.length;
      int i = 0;
      char prev = '\n';

      while (i < n) {
         char c = out[i];
         char nx = i + 1 < n ? out[i + 1] : 0;
         if (c == '/' && nx == '/') {
            while (i < n && out[i] != '\n') {
               out[i++] = ' ';
            }
         } else if (c == '/' && nx == '*') {
            int end = s.indexOf("*/", i + 2);
            end = end < 0 ? n : end + 2;

            for (; i < end; i++) {
               if (out[i] != '\n') {
                  out[i] = ' ';
               }
            }
         } else if (c == '"' || c == '\'') {
            int j = i + 1;

            while (j < n && out[j] != c && out[j] != '\n') {
               if (out[j] == '\\') {
                  j++;
               }

               j++;
            }

            for (int k = i; k <= j && k < n; k++) {
               if (out[k] != '\n') {
                  out[k] = '\u0001';
               }
            }

            i = Math.min(j + 1, n);
            prev = '"';
         } else if (c == '/' && "(,=:[!&|?{};\n".indexOf(prev) >= 0) {
            // expresión regular
            int j = i + 1;
            boolean cls = false;

            while (j < n && out[j] != '\n' && (cls || out[j] != '/')) {
               if (out[j] == '\\') {
                  j++;
               } else if (out[j] == '[') {
                  cls = true;
               } else if (out[j] == ']') {
                  cls = false;
               }

               j++;
            }

            for (int k = i; k <= j && k < n; k++) {
               if (out[k] != '\n') {
                  out[k] = '\u0001';
               }
            }

            i = Math.min(j + 1, n);
            prev = '"';
         } else {
            if (!Character.isWhitespace(c)) {
               prev = c;
            }

            i++;
         }
      }

      return new String(out);
   }
}

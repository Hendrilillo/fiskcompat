package com.hendrilillo.fiskcompat.client.fiskmodel;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class FiskVM {
   private static final Map<String, Optional<ClassNode>> CLASSES = new ConcurrentHashMap<>();
   private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
   public static final Object UNHANDLED = new Object();
   private static final Map<String, Map<String, Object>> STATICS = new ConcurrentHashMap<>();
   private static final Set<String> INITED = ConcurrentHashMap.newKeySet();
   private static final ArrayDeque<String> TRACE = new ArrayDeque<>();
   private static List<String> overflowTrace;
   public static final Object NULL = new Object() {
      @Override
      public String toString() {
         return "null";
      }
   };
   private static final Map<String, FiskVM.Obj> SINGLETONS = new ConcurrentHashMap<>();

   private FiskVM() {
   }

   public static ClassNode classNode(String internalName) {
      return CLASSES.computeIfAbsent(internalName, n -> {
         for (HeroPack pack : HeroPackManager.packs()) {
            if (pack.has(n + ".class")) {
               try {
                  Optional<ClassNode> var5;
                  try (InputStream in = pack.open(n + ".class")) {
                     ClassNode cn = new ClassNode();
                     new ClassReader(in.readAllBytes()).accept(cn, 6);
                     var5 = Optional.of(cn);
                  }

                  return var5;
               } catch (Exception var8) {
                  FiskCompat.LOGGER.warn("No se pudo leer {}: {}", n, var8.toString());
               }
            }
         }

         return Optional.<ClassNode>empty();
      }).orElse(null);
   }

   public static void clearCache() {
      CLASSES.clear();
      STATICS.clear();
      INITED.clear();
      SINGLETONS.clear();
   }

   public static boolean interpretable(String owner) {
      return owner.startsWith("com/fiskmods/heroes/client/model/")
         || owner.startsWith("com/fiskmods/heroes/client/render/item/")
         || owner.startsWith("com/fiskmods/heroes/client/render/entity/projectile/")
         || owner.startsWith("com/fiskmods/heroes/client/render/arrow/")
         || owner.startsWith("com/fiskmods/heroes/client/render/equipment/");
   }

   private static Map<String, Object> statics(String owner) {
      Map<String, Object> m = STATICS.computeIfAbsent(owner, k -> new ConcurrentHashMap<>());
      if (INITED.add(owner)) {
         ClassNode cn = classNode(owner);
         MethodNode cl = cn == null ? null : find(cn, "<clinit>", "()V");
         if (cl != null) {
            try {
               run(null, cn, cl, new Object[0], null);
            } catch (Throwable var5) {
               report("clinit " + owner, var5);
            }
         }
      }

      return m;
   }

   public static Object getStatic(String owner, String name) {
      Object v = statics(owner).get(name);
      return v != null && v != NULL ? v : null;
   }

   public static Object callOn(FiskVM.Obj o, String owner, String name, String desc, FiskVM.Canvas canvas, Object... args) {
      try {
         ClassNode cn = o != null ? o.cls : classNode(owner);
         return cn == null ? null : invoke(o, cn, name, desc, args, canvas);
      } catch (Throwable var7) {
         report((o != null ? o.cls.name : owner) + "." + name, var7);
         return null;
      }
   }

   public static FiskVM.Obj instantiate(String internalName) {
      ClassNode cn = classNode(internalName);
      if (cn == null) {
         return null;
      } else {
         FiskVM.Obj o = new FiskVM.Obj(cn);

         try {
            invoke(o, cn, "<init>", "()V", new Object[0], null);
         } catch (Throwable var4) {
            report("ctor " + internalName, var4);
         }

         return o;
      }
   }

   public static Object call(FiskVM.Obj o, String name, String desc, FiskVM.Canvas canvas, Object... args) {
      try {
         return invoke(o, o.cls, name, desc, args, canvas);
      } catch (Throwable var6) {
         report(o.cls.name + "." + name, var6);
         return null;
      }
   }

   public static MethodNode method(ClassNode cn, String name) {
      for (MethodNode m : cn.methods) {
         if (m.name.equals(name)) {
            return m;
         }
      }

      return null;
   }

   public static void report(String what, Throwable t) {
      if (REPORTED.add(what)) {
         FiskCompat.LOGGER.warn("Modelo de Fisk {}: {}", what, t.toString());
         if (t instanceof StackOverflowError && overflowTrace != null) {
            FiskCompat.LOGGER.warn("  pila: {}", overflowTrace);
         }
      }

      if (t instanceof StackOverflowError) {
         overflowTrace = null;
      }
   }

   private static MethodNode find(ClassNode cn, String name, String desc) {
      for (MethodNode m : cn.methods) {
         if (m.name.equals(name) && m.desc.equals(desc)) {
            return m;
         }
      }

      return null;
   }

   private static Object invoke(FiskVM.Obj self, ClassNode cn, String name, String desc, Object[] args, FiskVM.Canvas canvas) {
      ClassNode c = cn;

      MethodNode m;
      for (m = null; c != null; c = c.superName != null && c.superName.startsWith("com/fiskmods/") ? classNode(c.superName) : null) {
         m = find(c, name, desc);
         if (m != null && (m.access & 1024) == 0) {
            break;
         }

         m = null;
      }

      if (m == null) {
         ClassNode[] found = new ClassNode[1];
         m = findDefault(cn, name, desc, found, new HashSet<>());
         c = found[0];
      }

      return m == null ? null : run(self, c, m, args, canvas);
   }

   private static MethodNode findDefault(ClassNode cn, String name, String desc, ClassNode[] where, Set<String> seen) {
      for (ClassNode k = cn; k != null; k = k.superName != null && k.superName.startsWith("com/fiskmods/") ? classNode(k.superName) : null) {
         for (String itf : k.interfaces) {
            if (itf.startsWith("com/fiskmods/") && seen.add(itf)) {
               ClassNode ic = classNode(itf);
               if (ic != null) {
                  MethodNode m = find(ic, name, desc);
                  if (m != null && (m.access & 1024) == 0) {
                     where[0] = ic;
                     return m;
                  }

                  m = findDefault(ic, name, desc, where, seen);
                  if (m != null) {
                     return m;
                  }
               }
            }
         }
      }

      return null;
   }

   private static boolean wide(Object v) {
      return v instanceof Long || v instanceof Double;
   }

   private static Object run(FiskVM.Obj self, ClassNode cn, MethodNode m, Object[] args, FiskVM.Canvas canvas) {
      TRACE.push(cn.name.substring(cn.name.lastIndexOf(47) + 1) + "." + m.name);

      Object e;
      try {
         e = run0(self, cn, m, args, canvas);
      } catch (StackOverflowError var9) {
         if (overflowTrace == null) {
            overflowTrace = new ArrayList<>(TRACE).subList(0, Math.min(40, TRACE.size()));
         }

         throw var9;
      } finally {
         TRACE.pop();
      }

      return e;
   }

   private static Object run0(FiskVM.Obj self, ClassNode cn, MethodNode m, Object[] args, FiskVM.Canvas canvas) {
      Object[] locals = new Object[Math.max(m.maxLocals, 1) + 2];
      int li = 0;
      boolean isStatic = (m.access & 8) != 0;
      if (!isStatic) {
         locals[li++] = self;
      }

      Type[] at = Type.getArgumentTypes(m.desc);

      for (int i = 0; i < at.length; i++) {
         locals[li] = i < args.length ? args[i] : defaultFor(at[i]);
         li += at[i].getSize();
      }

      InsnList code = m.instructions;
      Map<LabelNode, Integer> labels = new IdentityHashMap<>();
      AbstractInsnNode[] insns = code.toArray();

      for (int i = 0; i < insns.length; i++) {
         if (insns[i] instanceof LabelNode l) {
            labels.put(l, i);
         }
      }

      ArrayDeque<Object> st = new ArrayDeque<>();
      int pc = 0;
      int steps = 0;

      while (pc < insns.length) {
         if (++steps > 2000000) {
            throw new IllegalStateException("demasiadas instrucciones");
         }

         AbstractInsnNode in = insns[pc++];
         int op = in.getOpcode();
         if (op >= 0) {
            switch (op) {
               case 0:
               case 192:
                  break;
               case 1:
                  st.push(NULL);
                  break;
               case 2:
               case 3:
               case 4:
               case 5:
               case 6:
               case 7:
               case 8:
                  st.push(op - 3);
                  break;
               case 9:
               case 10:
                  st.push((long)(op - 9));
                  break;
               case 11:
               case 12:
               case 13:
                  st.push((float)(op - 11));
                  break;
               case 14:
               case 15:
                  st.push((double)(op - 14));
                  break;
               case 16:
               case 17:
                  st.push(((IntInsnNode)in).operand);
                  break;
               case 18:
                  Object c = ((LdcInsnNode)in).cst;
                  st.push(c instanceof Type t ? new FiskVM.ClassConst(t.getInternalName()) : c);
                  break;
               case 19:
               case 20:
               case 26:
               case 27:
               case 28:
               case 29:
               case 30:
               case 31:
               case 32:
               case 33:
               case 34:
               case 35:
               case 36:
               case 37:
               case 38:
               case 39:
               case 40:
               case 41:
               case 42:
               case 43:
               case 44:
               case 45:
               case 59:
               case 60:
               case 61:
               case 62:
               case 63:
               case 64:
               case 65:
               case 66:
               case 67:
               case 68:
               case 69:
               case 70:
               case 71:
               case 72:
               case 73:
               case 74:
               case 75:
               case 76:
               case 77:
               case 78:
               case 93:
               case 94:
               case 121:
               case 123:
               case 125:
               case 127:
               case 129:
               case 131:
               case 168:
               case 169:
               case 196:
               default:
                  throw new IllegalStateException("instrucci\u00f3n no soportada " + op);
               case 21:
               case 22:
               case 23:
               case 24:
               case 25: {
                  Object v = locals[((VarInsnNode)in).var];
                  st.push(v == null ? (op == 25 ? NULL : zero(op)) : v);
                  break;
               }
               case 46:
               case 47:
               case 48:
               case 49:
               case 50:
               case 51:
               case 52:
               case 53: {
                  Object var143;
                  label407: {
                     int idxx = i(st.pop());
                     if (st.pop() instanceof Object[] a && idxx >= 0 && idxx < a.length && a[idxx] != null) {
                        var143 = a[idxx];
                        break label407;
                     }

                     var143 = op == 50 ? NULL : 0;
                  }

                  st.push(var143);
                  break;
               }
               case 54:
               case 55:
               case 56:
               case 57:
               case 58:
                  locals[((VarInsnNode)in).var] = st.pop();
                  break;
               case 79:
               case 80:
               case 81:
               case 82:
               case 83:
               case 84:
               case 85:
               case 86: {
                  Object v = st.pop();
                  int idx = i(st.pop());
                  if (st.pop() instanceof Object[] a && idx >= 0 && idx < a.length) {
                     a[idx] = v;
                  }
                  break;
               }
               case 87:
                  st.pop();
                  break;
               case 88: {
                  Object v = st.pop();
                  if (!wide(v)) {
                     st.pop();
                  }
                  break;
               }
               case 89:
                  st.push(st.peek());
                  break;
               case 90: {
                  Object a = st.pop();
                  Object b = st.pop();
                  st.push(a);
                  st.push(b);
                  st.push(a);
                  break;
               }
               case 91: {
                  Object a = st.pop();
                  Object b = st.pop();
                  if (wide(b)) {
                     st.push(a);
                     st.push(b);
                     st.push(a);
                  } else {
                     Object c_477 = st.pop();
                     st.push(a);
                     st.push(c_477);
                     st.push(b);
                     st.push(a);
                  }
                  break;
               }
               case 92: {
                  Object a = st.peek();
                  if (wide(a)) {
                     st.push(a);
                  } else {
                     Object x = st.pop();
                     Object y = st.pop();
                     st.push(y);
                     st.push(x);
                     st.push(y);
                     st.push(x);
                  }
                  break;
               }
               case 95: {
                  Object a = st.pop();
                  Object b = st.pop();
                  st.push(a);
                  st.push(b);
                  break;
               }
               case 96: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a + b);
                  break;
               }
               case 97: {
                  long b = l(st.pop());
                  long a = l(st.pop());
                  st.push(a + b);
                  break;
               }
               case 98: {
                  float b = f(st.pop());
                  float a = f(st.pop());
                  st.push(a + b);
                  break;
               }
               case 99: {
                  double b = d(st.pop());
                  double a = d(st.pop());
                  st.push(a + b);
                  break;
               }
               case 100: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a - b);
                  break;
               }
               case 101: {
                  long b = l(st.pop());
                  long a = l(st.pop());
                  st.push(a - b);
                  break;
               }
               case 102: {
                  float b = f(st.pop());
                  float a = f(st.pop());
                  st.push(a - b);
                  break;
               }
               case 103: {
                  double b = d(st.pop());
                  double a = d(st.pop());
                  st.push(a - b);
                  break;
               }
               case 104: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a * b);
                  break;
               }
               case 105: {
                  long b = l(st.pop());
                  long a = l(st.pop());
                  st.push(a * b);
                  break;
               }
               case 106: {
                  float b = f(st.pop());
                  float a = f(st.pop());
                  st.push(a * b);
                  break;
               }
               case 107: {
                  double b = d(st.pop());
                  double a = d(st.pop());
                  st.push(a * b);
                  break;
               }
               case 108: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(b == 0 ? 0 : a / b);
                  break;
               }
               case 109: {
                  long b = l(st.pop());
                  long a = l(st.pop());
                  st.push(b == 0L ? 0L : a / b);
                  break;
               }
               case 110: {
                  float b = f(st.pop());
                  float a = f(st.pop());
                  st.push(a / b);
                  break;
               }
               case 111: {
                  double b = d(st.pop());
                  double a = d(st.pop());
                  st.push(a / b);
                  break;
               }
               case 112: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(b == 0 ? 0 : a % b);
                  break;
               }
               case 113: {
                  long b = l(st.pop());
                  long a = l(st.pop());
                  st.push(b == 0L ? 0L : a % b);
                  break;
               }
               case 114: {
                  float b = f(st.pop());
                  float a = f(st.pop());
                  st.push(a % b);
                  break;
               }
               case 115: {
                  double b = d(st.pop());
                  double a = d(st.pop());
                  st.push(a % b);
                  break;
               }
               case 116:
                  st.push(-i(st.pop()));
                  break;
               case 117:
                  st.push(-l(st.pop()));
                  break;
               case 118:
                  st.push(-f(st.pop()));
                  break;
               case 119:
                  st.push(-d(st.pop()));
                  break;
               case 120: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a << b);
                  break;
               }
               case 122: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a >> b);
                  break;
               }
               case 124: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a >>> b);
                  break;
               }
               case 126: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a & b);
                  break;
               }
               case 128: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a | b);
                  break;
               }
               case 130: {
                  int b = i(st.pop());
                  int a = i(st.pop());
                  st.push(a ^ b);
                  break;
               }
               case 132: {
                  IincInsnNode n = (IincInsnNode)in;
                  locals[n.var] = i(locals[n.var]) + n.incr;
                  break;
               }
               case 133:
                  st.push((long)i(st.pop()));
                  break;
               case 134:
                  st.push((float)i(st.pop()));
                  break;
               case 135:
                  st.push((double)i(st.pop()));
                  break;
               case 136:
                  st.push((int)l(st.pop()));
                  break;
               case 137:
                  st.push((float)l(st.pop()));
                  break;
               case 138:
                  st.push((double)l(st.pop()));
                  break;
               case 139:
                  st.push((int)f(st.pop()));
                  break;
               case 140:
                  st.push((long)f(st.pop()));
                  break;
               case 141:
                  st.push((double)f(st.pop()));
                  break;
               case 142:
                  st.push((int)d(st.pop()));
                  break;
               case 143:
                  st.push((long)d(st.pop()));
                  break;
               case 144:
                  st.push((float)d(st.pop()));
                  break;
               case 145:
                  st.push(Integer.valueOf((byte)i(st.pop())));
                  break;
               case 146:
                  st.push(Integer.valueOf((char)i(st.pop())));
                  break;
               case 147:
                  st.push(Integer.valueOf((short)i(st.pop())));
                  break;
               case 148: {
                  long b = l(st.pop());
                  long a = l(st.pop());
                  st.push(Long.compare(a, b));
                  break;
               }
               case 149:
               case 150: {
                  float b = f(st.pop());
                  float a = f(st.pop());
                  st.push(!Float.isNaN(a) && !Float.isNaN(b) ? (Float.compare(a, b) == 0 ? 0 : (a < b ? -1 : 1)) : (op == 150 ? 1 : -1));
                  break;
               }
               case 151:
               case 152: {
                  double b = d(st.pop());
                  double a = d(st.pop());
                  st.push(!Double.isNaN(a) && !Double.isNaN(b) ? (a == b ? 0 : (a < b ? -1 : 1)) : (op == 152 ? 1 : -1));
                  break;
               }
               case 153:
               case 154:
               case 155:
               case 156:
               case 157:
               case 158:
                  int v = i(st.pop());

                  boolean jump = switch (op) {
                     case 153 -> v == 0;
                     case 154 -> v != 0;
                     case 155 -> v < 0;
                     case 156 -> v >= 0;
                     case 157 -> v > 0;
                     default -> v <= 0;
                  };
                  if (jump) {
                     pc = labels.get(((JumpInsnNode)in).label);
                  }
                  break;
               case 159:
               case 160:
               case 161:
               case 162:
               case 163:
               case 164:
                  int b = i(st.pop());
                  int a = i(st.pop());

                  boolean jump_773 = switch (op) {
                     case 159 -> a == b;
                     case 160 -> a != b;
                     case 161 -> a < b;
                     case 162 -> a >= b;
                     case 163 -> a > b;
                     default -> a <= b;
                  };
                  if (jump_773) {
                     pc = labels.get(((JumpInsnNode)in).label);
                  }
                  break;
               case 165:
               case 166: {
                  Object b_787 = st.pop();
                  Object a_788 = st.pop();
                  if (a_788 == b_787 == (op == 165)) {
                     pc = labels.get(((JumpInsnNode)in).label);
                  }
                  break;
               }
               case 167:
                  pc = labels.get(((JumpInsnNode)in).label);
                  break;
               case 170: {
                  TableSwitchInsnNode n = (TableSwitchInsnNode)in;
                  int v_799 = i(st.pop());
                  pc = labels.get(v_799 >= n.min && v_799 <= n.max ? n.labels.get(v_799 - n.min) : n.dflt);
                  break;
               }
               case 171: {
                  LookupSwitchInsnNode n = (LookupSwitchInsnNode)in;
                  int v_805 = i(st.pop());
                  int k = n.keys.indexOf(v_805);
                  pc = labels.get(k >= 0 ? n.labels.get(k) : n.dflt);
                  break;
               }
               case 172:
               case 173:
               case 174:
               case 175:
               case 176:
                  return st.pop();
               case 177:
                  return null;
               case 178: {
                  FieldInsnNode f = (FieldInsnNode)in;
                  st.push(staticField(f, canvas));
                  break;
               }
               case 179: {
                  FieldInsnNode f = (FieldInsnNode)in;
                  Object v_825 = unwrap(st.pop());
                  if (interpretable(f.owner)) {
                     statics(declaring(f.owner, f.name)).put(f.name, v_825 == null ? NULL : v_825);
                  }
                  break;
               }
               case 180: {
                  FieldInsnNode f = (FieldInsnNode)in;
                  Object target = st.pop();
                  st.push(getField(target, f, canvas));
                  break;
               }
               case 181: {
                  FieldInsnNode f = (FieldInsnNode)in;
                  Object v_839 = st.pop();
                  Object target = st.pop();
                  putField(target, f, v_839);
                  break;
               }
               case 182:
               case 183:
               case 184:
               case 185: {
                  MethodInsnNode mi = (MethodInsnNode)in;
                  Type[] ats = Type.getArgumentTypes(mi.desc);
                  Object[] a_850 = new Object[ats.length];

                  for (int k = ats.length - 1; k >= 0; k--) {
                     a_850[k] = st.pop();
                  }

                  Object target = op == 184 ? null : st.pop();
                  Object r = call(self, target, mi, a_850, canvas, op);
                  if (Type.getReturnType(mi.desc).getSort() != 0) {
                     st.push(r == null ? defaultFor(Type.getReturnType(mi.desc)) : r);
                  }
                  break;
               }
               case 186: {
                  InvokeDynamicInsnNode n = (InvokeDynamicInsnNode)in;
                  Type[] ats = Type.getArgumentTypes(n.desc);
                  Object[] cap = new Object[ats.length];

                  for (int k = ats.length - 1; k >= 0; k--) {
                     cap[k] = unwrap(st.pop());
                  }

                  if (n.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory") && n.bsmArgs.length > 1 && n.bsmArgs[1] instanceof Handle h) {
                     st.push(new FiskVM.Lambda(h, cap));
                     break;
                  }

                  st.push(NULL);
                  break;
               }
               case 187:
                  st.push(new FiskVM.Pending(((TypeInsnNode)in).desc));
                  break;
               case 188:
               case 189:
                  st.push(new Object[Math.max(0, i(st.pop()))]);
                  break;
               case 190:
                  st.push(st.pop() instanceof Object[] arr ? arr.length : 0);
                  break;
               case 191:
                  throw new IllegalStateException("throw en el modelo");
               case 193: {
                  Object v_893 = unwrap(st.pop());
                  st.push(instanceOf(v_893, ((TypeInsnNode)in).desc) ? 1 : 0);
                  break;
               }
               case 194:
               case 195:
                  st.pop();
                  break;
               case 197: {
                  MultiANewArrayInsnNode n = (MultiANewArrayInsnNode)in;
                  int[] dims = new int[n.dims];

                  for (int k = n.dims - 1; k >= 0; k--) {
                     dims[k] = Math.max(0, i(st.pop()));
                  }

                  st.push(multiArray(dims, 0));
                  break;
               }
               case 198:
               case 199: {
                  Object v_914 = st.pop();
                  if (v_914 == NULL == (op == 198)) {
                     pc = labels.get(((JumpInsnNode)in).label);
                  }
               }
            }
         }
      }

      return null;
   }

   private static Object zero(int op) {
      return switch (op) {
         case 22 -> 0L;
         case 23 -> 0.0F;
         case 24 -> 0.0;
         default -> 0;
      };
   }

   static Object defaultFor(Type t) {
      return switch (t.getSort()) {
         case 1, 2, 3, 4, 5 -> 0;
         case 6 -> 0.0F;
         case 7 -> 0L;
         case 8 -> 0.0;
         default -> NULL;
      };
   }

   public static int i(Object o) {
      if (o instanceof Number n) {
         return n.intValue();
      } else if (o instanceof Boolean b) {
         return b ? 1 : 0;
      } else {
         return 0;
      }
   }

   public static long l(Object o) {
      return o instanceof Number n ? n.longValue() : 0L;
   }

   public static float f(Object o) {
      return o instanceof Number n ? n.floatValue() : 0.0F;
   }

   public static double d(Object o) {
      return o instanceof Number n ? n.doubleValue() : 0.0;
   }

   private static Object unwrap(Object o) {
      if (o instanceof FiskVM.Pending p) {
         return p.made == null ? NULL : p.made;
      } else {
         return o;
      }
   }

   private static Object staticField(FieldInsnNode f, FiskVM.Canvas canvas) {
      if (canvas != null) {
         Object h = canvas.hostStatic(f.owner, f.name, f.desc);
         if (h != UNHANDLED) {
            return h == null ? defaultFor(Type.getType(f.desc)) : h;
         }
      }

      if (interpretable(f.owner)) {
         Object v = statics(declaring(f.owner, f.name)).get(f.name);
         return v != null ? v : defaultFor(Type.getType(f.desc));
      } else if (f.owner.startsWith("com/fiskmods/") && f.name.equals("INSTANCE") && f.desc.startsWith("L") && f.desc.contains("/model/")) {
         String t = f.desc.substring(1, f.desc.length() - 1);
         FiskVM.Obj o = SINGLETONS.computeIfAbsent(t, FiskVM::instantiate);
         return o == null ? NULL : o;
      } else {
         return !f.desc.startsWith("L") && !f.desc.startsWith("[") ? defaultFor(Type.getType(f.desc)) : FiskVM.Token.of(f.owner + "." + f.name);
      }
   }

   private static String declaring(String owner, String field) {
      for (ClassNode c = classNode(owner); c != null; c = c.superName != null && c.superName.startsWith("com/fiskmods/") ? classNode(c.superName) : null) {
         for (FieldNode fn : c.fields) {
            if (fn.name.equals(field)) {
               return c.name;
            }
         }
      }

      return owner;
   }

   private static Object multiArray(int[] dims, int k) {
      Object[] a = new Object[dims[k]];
      if (k + 1 < dims.length) {
         for (int i = 0; i < a.length; i++) {
            a[i] = multiArray(dims, k + 1);
         }
      }

      return a;
   }

   private static boolean instanceOf(Object v, String type) {
      if (v == null || v == NULL) {
         return false;
      } else if (v instanceof FiskVM.Obj o) {
         return o.cls == null ? type.equals("java/lang/Object") : isSubclass(o.cls, type, new HashSet<>());
      } else if (v instanceof FiskVM.Lambda) {
         return true;
      } else if (!(v instanceof FiskVM.Token) && !(v instanceof Record)) {
         return switch (type) {
            case "net/minecraft/entity/player/EntityPlayer", "net/minecraft/client/entity/EntityClientPlayerMP", "net/minecraft/client/entity/AbstractClientPlayer" -> v instanceof Player;
            case "net/minecraft/entity/EntityLivingBase" -> v instanceof LivingEntity;
            case "net/minecraft/entity/Entity" -> v instanceof Entity;
            case "net/minecraft/item/ItemStack" -> v instanceof ItemStack;
            case "java/lang/Number" -> v instanceof Number;
            case "java/lang/String" -> v instanceof String;
            default -> !(v instanceof Number) && !(v instanceof String) || type.startsWith("java/lang/");
         };
      } else {
         return false;
      }
   }

   private static boolean isSubclass(ClassNode cn, String type, Set<String> seen) {
      if (cn != null && seen.add(cn.name)) {
         if (!cn.name.equals(type) && !type.equals("java/lang/Object") && !type.equals(cn.superName) && !cn.interfaces.contains(type)) {
            if (cn.superName != null && cn.superName.startsWith("com/fiskmods/") && isSubclass(classNode(cn.superName), type, seen)) {
               return true;
            } else {
               for (String i : cn.interfaces) {
                  if (i.startsWith("com/fiskmods/") && isSubclass(classNode(i), type, seen)) {
                     return true;
                  }
               }

               return false;
            }
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private static Object getField(Object target, FieldInsnNode f, FiskVM.Canvas canvas) {
      target = unwrap(target);
      if (canvas != null && !(target instanceof FiskVM.Obj) && !(target instanceof Part) && !(target instanceof Shape) && !(target instanceof FiskVM.Vec)) {
         Object h = canvas.hostField(target, f.owner, f.name, f.desc);
         if (h != UNHANDLED) {
            return h == null ? defaultFor(Type.getType(f.desc)) : h;
         }
      }

      if (target instanceof Part p) {
         return p.get(f.name, f.desc);
      } else if (target instanceof Shape s) {
         return s.get(f.name, f.desc);
      } else if (target instanceof FiskVM.Vec v) {
         String var11 = f.name;

         return switch (var11) {
            case "field_72450_a" -> v.x;
            case "field_72448_b" -> v.y;
            case "field_72449_c" -> v.z;
            default -> 0.0;
         };
      } else if (target instanceof FiskVM.Obj o) {
         Object v = o.fields.get(f.name);
         if (v != null) {
            return v;
         } else {
            return f.name.equals("field_78092_r") ? o.fields.computeIfAbsent("field_78092_r", k -> new FiskVM.JList()) : defaultFor(Type.getType(f.desc));
         }
      } else {
         return defaultFor(Type.getType(f.desc));
      }
   }

   private static void putField(Object target, FieldInsnNode f, Object v) {
      target = unwrap(target);
      v = unwrap(v);
      if (target instanceof Part p) {
         p.set(f.name, v);
      } else if (target instanceof Shape s) {
         s.set(f.name, v);
      } else if (target instanceof FiskVM.Vec vec) {
         String var7 = f.name;
         switch (var7) {
            case "field_72450_a":
               vec.x = d(v);
               break;
            case "field_72448_b":
               vec.y = d(v);
               break;
            case "field_72449_c":
               vec.z = d(v);
         }
      } else if (target instanceof FiskVM.Obj o) {
         o.fields.put(f.name, v);
      }
   }

   private static Object call(FiskVM.Obj self, Object target, MethodInsnNode mi, Object[] a, FiskVM.Canvas canvas, int op) {
      for (int k = 0; k < a.length; k++) {
         a[k] = unwrap(a[k]);
      }

      String owner = mi.owner;
      String name = mi.name;
      String desc = mi.desc;
      if (name.equals("<init>")) {
         if (target instanceof FiskVM.Pending p) {
            p.made = construct(self, p.type, desc, a, canvas);
         } else {
            if (target instanceof FiskVM.Obj o && owner.equals("java/lang/Enum") && a.length >= 2) {
               o.fields.put("$name", a[0]);
               o.fields.put("$ordinal", a[1]);
               return null;
            }

            if (target instanceof FiskVM.Obj o && owner.startsWith("com/fiskmods/") && o.cls != null && !owner.equals(o.cls.name)) {
               ClassNode sup = classNode(owner);
               if (sup != null) {
                  invoke(o, sup, "<init>", desc, a, canvas);
               }
            }
         }

         return null;
      } else {
         target = unwrap(target);
         if (target instanceof FiskVM.Lambda l) {
            return callLambda(self, l, a, canvas);
         } else {
            Object builtin = builtins(owner, name, desc, target, a);
            if (builtin != UNHANDLED) {
               return builtin;
            } else {
               switch (owner) {
                  case "org/lwjgl/opengl/GL11":
                     return gl(name, a, canvas);
                  case "net/minecraft/client/renderer/OpenGlHelper":
                     if (name.equals("func_148821_a")) {
                        return gl("glBlendFunc", new Object[]{a[0], a[1]}, canvas);
                     }

                     return null;
                  case "java/lang/Math":
                  case "java/lang/StrictMath":
                     return math(name, desc, a);
                  case "net/minecraft/util/MathHelper":
                     return switch (name) {
                        case "func_76126_a" -> (float)Math.sin((double)f(a[0]));
                        case "func_76134_b" -> (float)Math.cos((double)f(a[0]));
                        case "func_76129_c" -> (float)Math.sqrt((double)f(a[0]));
                        case "func_76133_a" -> (float)Math.sqrt(d(a[0]));
                        case "func_76131_a" -> Math.max(f(a[1]), Math.min(f(a[2]), f(a[0])));
                        case "func_76125_a" -> Math.max(i(a[1]), Math.min(i(a[2]), i(a[0])));
                        case "func_151237_a" -> Math.max(d(a[1]), Math.min(d(a[2]), d(a[0])));
                        case "func_76141_d", "func_76128_c" -> (int)Math.floor(d(a[0]));
                        case "func_76135_e" -> Math.abs(f(a[0]));
                        default -> null;
                     };
                  case "com/fiskmods/heroes/util/FiskMath":
                     return switch (name) {
                        case "lerp" -> desc.startsWith("(DDD") ? d(a[0]) + (d(a[1]) - d(a[0])) * d(a[2]) : (double)(f(a[0]) + (f(a[1]) - f(a[0])) * f(a[2]));
                        case "curve" -> (float)((Math.sin((double)(f(a[0]) * 2.0F - 1.0F) * Math.PI / 2.0) + 1.0) / 2.0);
                        default -> null;
                     };
                  case "com/fiskmods/heroes/util/Vectors":
                     if (a.length > 0 && a[0] instanceof FiskVM.Vec v) {
                        double ang = a.length > 1 ? d(a[1]) : 0.0;
                        double c = Math.cos(ang);
                        double s = Math.sin(ang);

                        return switch (name) {
                           case "rotateAroundX" -> new FiskVM.Vec(v.x, v.y * c + v.z * s, v.z * c - v.y * s);
                           case "rotateAroundY" -> new FiskVM.Vec(v.x * c + v.z * s, v.y, v.z * c - v.x * s);
                           case "rotateAroundZ" -> new FiskVM.Vec(v.x * c + v.y * s, v.y * c - v.x * s, v.z);
                           case "copy" -> new FiskVM.Vec(v.x, v.y, v.z);
                           default -> null;
                        };
                     }

                     return null;
                  case "net/minecraft/util/Vec3":
                     return vec(name, target, a);
                  case "java/util/List":
                  case "java/util/ArrayList":
                  case "java/util/Collection":
                     if (target instanceof FiskVM.JList l) {
                        switch (name) {
                           case "add":
                              l.items.add(a[a.length - 1]);
                              return 1;
                           case "size":
                              return l.items.size();
                           case "get":
                              int k = i(a[0]);
                              return k >= 0 && k < l.items.size() ? l.items.get(k) : NULL;
                           default:
                              return null;
                        }
                     }

                     return null;
                  default:
                     if (target instanceof Part p) {
                        return p.call(name, desc, a, canvas);
                     } else if (target instanceof Shape s) {
                        return s.call(name, desc, a, canvas);
                     } else {
                        if (target instanceof FiskVM.Obj ox && ox.fields.containsKey("$name")) {
                           if (name.equals("name") && desc.equals("()Ljava/lang/String;")) {
                              return ox.fields.get("$name");
                           }

                           if (name.equals("ordinal") && desc.equals("()I")) {
                              return ox.fields.get("$ordinal");
                           }
                        }

                        if (owner.equals("net/minecraft/client/Minecraft") && name.equals("func_71410_x")) {
                           return Minecraft.getInstance();
                        } else {
                           if (canvas != null) {
                              Object h = canvas.host(owner, name, desc, target, a);
                              if (h != UNHANDLED) {
                                 return h;
                              }
                           }

                           if (owner.startsWith("com/fiskmods/")
                              && (interpretable(owner) || target instanceof FiskVM.Obj || owner.startsWith("com/fiskmods/heroes/util/"))) {
                              ClassNode cn = classNode(owner);
                              if (cn != null) {
                                 FiskVM.Obj on = target instanceof FiskVM.Obj ox ? ox : self;
                                 ClassNode actual = op == 183 ? cn : (target instanceof FiskVM.Obj oxx ? oxx.cls : cn);
                                 Object r = invoke(on, actual, name, desc, a, canvas);
                                 if (r == null && actual != cn) {
                                    r = invoke(on, cn, name, desc, a, canvas);
                                 }

                                 return r;
                              }
                           }

                           if (owner.equals("net/minecraft/client/model/ModelBase")) {
                              return null;
                           } else {
                              report(
                                 "llamada " + owner + "." + name + desc,
                                 new UnsupportedOperationException(
                                    new ArrayList<>(TRACE).subList(0, Math.min(4, TRACE.size()))
                                       + " objetivo="
                                       + (target == null ? "null" : target.getClass().getName() + ":" + target)
                                 )
                              );
                              return null;
                           }
                        }
                     }
               }
            }
         }
      }
   }

   private static Object construct(FiskVM.Obj self, String type, String desc, Object[] a, FiskVM.Canvas canvas) {
      switch (type) {
         case "java/lang/StringBuilder":
         case "java/lang/StringBuffer":
            return new StringBuilder(a.length > 0 && a[0] instanceof String s ? s : "");
         case "java/util/Random":
            return a.length > 0 ? new Random(l(a[0])) : new Random();
         case "com/fiskmods/heroes/common/registry/FiskSimpleRegistry":
         case "com/fiskmods/heroes/common/registry/FiskRegistryNumerical":
            FiskVM.Registry r = new FiskVM.Registry();
            if (a.length >= 2 && a[1] instanceof String def) {
               r.fallback = def;
            }

            return r;
         case "net/minecraft/util/ResourceLocation":
            try {
               if (a.length >= 2) {
                  return ResourceLocation.fromNamespaceAndPath(String.valueOf(a[0]).toLowerCase(Locale.ROOT), String.valueOf(a[1]).toLowerCase(Locale.ROOT));
               }

               String s = String.valueOf(a[0]).toLowerCase(Locale.ROOT);
               return ResourceLocation.parse(s.contains(":") ? s : "minecraft:" + s);
            } catch (Exception var10) {
               return NULL;
            }
         case "net/minecraft/client/model/ModelRenderer": {
            FiskVM.Obj model = a.length > 0 && a[0] instanceof FiskVM.Obj o ? o : self;
            Part p = new Part(
               model == null ? 64.0F : (float)i(model.fields.getOrDefault("field_78090_t", 64)),
               model == null ? 32.0F : (float)i(model.fields.getOrDefault("field_78089_u", 32))
            );
            if (a.length >= 3 && a[1] instanceof Number) {
               p.texU = i(a[1]);
               p.texV = i(a[2]);
            }

            return p;
         }
         case "com/fiskmods/heroes/client/model/shape/ShapeRenderer":
            if (a.length >= 2 && a[0] instanceof Number) {
               return new Shape(f(a[0]), f(a[1]));
            }

            FiskVM.Obj model = a.length > 0 && a[0] instanceof FiskVM.Obj o ? o : self;
            return new Shape(
               (float)i(model == null ? 64 : model.fields.getOrDefault("field_78090_t", 64)),
               (float)i(model == null ? 32 : model.fields.getOrDefault("field_78089_u", 32))
            );
         case "net/minecraft/client/model/ModelBox": {
            Part p = a[0] instanceof Part pp ? pp : null;
            boolean mirror = a.length > 10 ? i(a[10]) != 0 : p != null && p.mirror;
            return new Part.Box(i(a[1]), i(a[2]), f(a[3]), f(a[4]), f(a[5]), i(a[6]), i(a[7]), i(a[8]), f(a[9]), mirror);
         }
         case "net/minecraft/util/Vec3":
            return new FiskVM.Vec(d(a[0]), d(a[1]), d(a[2]));
         case "java/util/ArrayList":
         case "java/util/LinkedList":
            return new FiskVM.JList();
         case "java/lang/Object":
            return new FiskVM.Obj(null);
         default:
            if (canvas != null) {
               Object h = canvas.host(type, "<init>", desc, null, a);
               if (h != UNHANDLED) {
                  return h;
               }
            }

            if (type.startsWith("com/fiskmods/")) {
               ClassNode cn = classNode(type);
               if (cn != null) {
                  FiskVM.Obj o = new FiskVM.Obj(cn);
                  invoke(o, cn, "<init>", desc, a, canvas);
                  return o;
               }
            }

            return new FiskVM.Obj(null);
      }
   }

   private static Object gl(String name, Object[] a, FiskVM.Canvas c) {
      switch (name) {
         case "glPushMatrix":
            if (c != null) {
               c.push();
            }
            break;
         case "glPopMatrix":
            if (c != null) {
               c.pop();
            }
            break;
         case "glTranslatef":
         case "glTranslated":
            if (c != null) {
               c.translate(f(a[0]), f(a[1]), f(a[2]));
            }
            break;
         case "glRotatef":
         case "glRotated":
            if (c != null) {
               c.rotate(f(a[0]), f(a[1]), f(a[2]), f(a[3]));
            }
            break;
         case "glScalef":
         case "glScaled":
            if (c != null) {
               c.scale(f(a[0]), f(a[1]), f(a[2]));
            }
            break;
         case "glGetBoolean":
         case "glIsEnabled":
            return 1;
         case "glGetInteger":
            return 0;
         case "glGetFloat":
            return 1.0F;
         default:
            return c == null ? null : c.gl(name, a);
      }

      return null;
   }

   private static Object builtins(String owner, String name, String desc, Object target, Object[] a) {
      switch (owner) {
         case "java/lang/StringBuilder":
         case "java/lang/StringBuffer":
            if (target instanceof StringBuilder sb) {
               switch (name) {
                  case "append":
                     Type t = Type.getArgumentTypes(desc)[0];
                     Object v = a[0];

                     sb.append(switch (t.getSort()) {
                        case 1 -> String.valueOf(i(v) != 0);
                        case 2 -> String.valueOf((char)i(v));
                        case 3, 4, 5 -> String.valueOf(i(v));
                        case 6 -> String.valueOf(f(v));
                        case 7 -> String.valueOf(l(v));
                        case 8 -> String.valueOf(d(v));
                        default -> v == NULL ? "null" : String.valueOf(v);
                     });
                     return sb;
                  case "toString":
                     return sb.toString();
                  case "length":
                     return sb.length();
                  default:
                     return null;
               }
            }

            return null;
         case "java/lang/String":
            if (name.equals("valueOf")) {
               return String.valueOf(a[0] == NULL ? "null" : a[0]);
            } else if (name.equals("format") && a.length >= 2 && a[1] instanceof Object[] fa) {
               try {
                  Object[] args = new Object[fa.length];

                  for (int k = 0; k < fa.length; k++) {
                     args[k] = fa[k] == NULL ? null : fa[k];
                  }

                  return String.format(String.valueOf(a[0]), args);
               } catch (Exception var12) {
                  return String.valueOf(a[0]);
               }
            } else if (target instanceof String s) {
               return switch (name) {
                  case "toLowerCase" -> s.toLowerCase(Locale.ROOT);
                  case "toUpperCase" -> s.toUpperCase(Locale.ROOT);
                  case "equals" -> s.equals(a[0]) ? 1 : 0;
                  case "equalsIgnoreCase" -> {
                     byte var38;
                     label423: {
                        if (a[0] instanceof String o && s.equalsIgnoreCase(o)) {
                           var38 = 1;
                           break label423;
                        }

                        var38 = 0;
                     }

                     yield Integer.valueOf(var38);
                  }
                  case "length" -> s.length();
                  case "isEmpty" -> s.isEmpty() ? 1 : 0;
                  case "hashCode" -> s.hashCode();
                  case "concat" -> s + a[0];
                  case "startsWith" -> {
                     byte var37;
                     label418: {
                        if (a[0] instanceof String o && s.startsWith(o)) {
                           var37 = 1;
                           break label418;
                        }

                        var37 = 0;
                     }

                     yield Integer.valueOf(var37);
                  }
                  case "endsWith" -> {
                     byte var36;
                     label413: {
                        if (a[0] instanceof String o && s.endsWith(o)) {
                           var36 = 1;
                           break label413;
                        }

                        var36 = 0;
                     }

                     yield Integer.valueOf(var36);
                  }
                  case "contains" -> a[0] != null && s.contains(String.valueOf(a[0])) ? 1 : 0;
                  case "replace" -> s.replace(String.valueOf(a[0]), String.valueOf(a[1]));
                  default -> null;
               };
            } else {
               return null;
            }
         case "java/lang/Boolean":
         case "java/lang/Integer":
         case "java/lang/Float":
         case "java/lang/Double":
         case "java/lang/Short":
         case "java/lang/Byte":
         case "java/lang/Long":
         case "java/lang/Number":
         case "java/lang/Character":
            Object v = name.equals("valueOf") ? a[0] : target;

            return switch (name) {
               case "booleanValue", "intValue", "shortValue", "byteValue", "charValue" -> v instanceof Boolean b ? (b ? 1 : 0) : i(v);
               case "floatValue" -> f(v);
               case "doubleValue" -> d(v);
               case "longValue" -> l(v);
               case "valueOf" -> v;
               default -> UNHANDLED;
            };
         case "java/util/Random":
            if (target instanceof Random r) {
               return switch (name) {
                  case "nextFloat" -> r.nextFloat();
                  case "nextDouble" -> r.nextDouble();
                  case "nextGaussian" -> r.nextGaussian();
                  case "nextBoolean" -> r.nextBoolean() ? 1 : 0;
                  case "nextInt" -> a.length > 0 ? r.nextInt(Math.max(1, i(a[0]))) : r.nextInt();
                  case "nextLong" -> r.nextLong();
                  case "setSeed" -> {
                     r.setSeed(l(a[0]));
                     yield null;
                  }
                  default -> UNHANDLED;
               };
            }

            return UNHANDLED;
         case "com/fiskmods/heroes/common/registry/FiskSimpleRegistry":
         case "com/fiskmods/heroes/common/registry/FiskRegistryNumerical":
         case "com/fiskmods/heroes/common/registry/FiskRegistry":
            if (target instanceof FiskVM.Registry reg) {
               return switch (name) {
                  case "putObject" -> {
                     reg.map.put(String.valueOf(a[0]), a[1]);
                     yield null;
                  }
                  case "addObject" -> {
                     reg.map.put(String.valueOf(a[1]), a[2]);
                     yield null;
                  }
                  case "getObject" -> {
                     Object v_1563 = reg.map.get(String.valueOf(a[0]));
                     if (v_1563 == null && reg.fallback != null) {
                        v_1563 = reg.map.get(reg.fallback);
                     }

                     yield v_1563 == null ? NULL : v_1563;
                  }
                  case "containsKey" -> reg.map.containsKey(String.valueOf(a[0])) ? 1 : 0;
                  default -> UNHANDLED;
               };
            }

            return UNHANDLED;
         case "java/lang/Object":
         case "java/util/Objects":
            if (name.equals("getClass")) {
               return target;
            } else if (name.equals("requireNonNull")) {
               return a[0];
            } else {
               if (!name.equals("equals")) {
                  if (name.equals("hashCode")) {
                     return System.identityHashCode(target);
                  }

                  return UNHANDLED;
               }

               return target != a[0] && (target == null || !target.equals(a[0])) ? 0 : 1;
            }
         default:
            return UNHANDLED;
      }
   }

   public static Object callLambda(FiskVM.Lambda l, FiskVM.Canvas canvas, Object... args) {
      try {
         return callLambda(null, l, args, canvas);
      } catch (Throwable var4) {
         report("lambda " + l.impl().getOwner() + "." + l.impl().getName(), var4);
         return null;
      }
   }

   private static Object callLambda(FiskVM.Obj self, FiskVM.Lambda l, Object[] a, FiskVM.Canvas canvas) {
      Handle h = l.impl();
      Object[] all = new Object[l.captured().length + a.length];
      System.arraycopy(l.captured(), 0, all, 0, l.captured().length);
      System.arraycopy(a, 0, all, l.captured().length, a.length);
      switch (h.getTag()) {
         case 5:
         case 7:
         case 9:
            if (all.length == 0) {
               return null;
            }

            Object recv = all[0];
            Object[] rest = Arrays.copyOfRange(all, 1, all.length);
            return call(
               recv instanceof FiskVM.Obj o ? o : self,
               recv,
               new MethodInsnNode(182, h.getOwner(), h.getName(), h.getDesc(), h.isInterface()),
               rest,
               canvas,
               182
            );
         case 6:
            return call(self, null, new MethodInsnNode(184, h.getOwner(), h.getName(), h.getDesc(), h.isInterface()), all, canvas, 184);
         case 8:
            return construct(self, h.getOwner(), h.getDesc(), all, canvas);
         default:
            return null;
      }
   }

   private static Object math(String name, String desc, Object[] a) {
      return switch (name) {
         case "toRadians" -> Math.toRadians(d(a[0]));
         case "toDegrees" -> Math.toDegrees(d(a[0]));
         case "sin" -> Math.sin(d(a[0]));
         case "cos" -> Math.cos(d(a[0]));
         case "tan" -> Math.tan(d(a[0]));
         case "atan" -> Math.atan(d(a[0]));
         case "atan2" -> Math.atan2(d(a[0]), d(a[1]));
         case "sqrt" -> Math.sqrt(d(a[0]));
         case "pow" -> Math.pow(d(a[0]), d(a[1]));
         case "log1p" -> Math.log1p(d(a[0]));
         case "log" -> Math.log(d(a[0]));
         case "floor" -> Math.floor(d(a[0]));
         case "ceil" -> Math.ceil(d(a[0]));
         case "signum" -> desc.startsWith("(F") ? Math.signum(f(a[0])) : Math.signum(d(a[0]));
         case "abs" -> desc.startsWith("(I") ? Math.abs(i(a[0])) : (desc.startsWith("(F") ? Math.abs(f(a[0])) : Math.abs(d(a[0])));
         case "max" -> desc.startsWith("(II") ? Math.max(i(a[0]), i(a[1])) : (desc.startsWith("(FF") ? Math.max(f(a[0]), f(a[1])) : Math.max(d(a[0]), d(a[1])));
         case "min" -> desc.startsWith("(II") ? Math.min(i(a[0]), i(a[1])) : (desc.startsWith("(FF") ? Math.min(f(a[0]), f(a[1])) : Math.min(d(a[0]), d(a[1])));
         case "round" -> desc.startsWith("(F") ? Math.round(f(a[0])) : Math.round(d(a[0]));
         default -> null;
      };
   }

   private static Object vec(String name, Object target, Object[] a) {
      FiskVM.Vec v = target instanceof FiskVM.Vec vv ? vv : null;

      return switch (name) {
         case "func_72443_a" -> new FiskVM.Vec(d(a[0]), d(a[1]), d(a[2]));
         case "func_72441_c" -> v == null ? null : new FiskVM.Vec(v.x + d(a[0]), v.y + d(a[1]), v.z + d(a[2]));
         case "func_72432_b" -> {
            if (v == null) {
               yield null;
            } else {
               double len = Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
               yield len < 1.0E-4 ? new FiskVM.Vec(0.0, 0.0, 0.0) : new FiskVM.Vec(v.x / len, v.y / len, v.z / len);
            }
         }
         case "func_72444_a" -> {
            if (a[0] instanceof FiskVM.Vec o && v != null) {
               yield new FiskVM.Vec(o.x - v.x, o.y - v.y, o.z - v.z);
            }

            yield null;
         }
         case "func_72433_c" -> v == null ? 0.0 : Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
         case "func_72431_c" -> {
            if (a[0] instanceof FiskVM.Vec o && v != null) {
               yield new FiskVM.Vec(v.y * o.z - v.z * o.y, v.z * o.x - v.x * o.z, v.x * o.y - v.y * o.x);
            }

            yield null;
         }
         case "func_72438_d" -> {
            double var29;
            label94: {
               if (a[0] instanceof FiskVM.Vec o && v != null) {
                  var29 = Math.sqrt((o.x - v.x) * (o.x - v.x) + (o.y - v.y) * (o.y - v.y) + (o.z - v.z) * (o.z - v.z));
                  break label94;
               }

               var29 = 0.0;
            }

            yield var29;
         }
         case "func_72440_a" -> {
            if (v != null) {
               double c = Math.cos((double)f(a[0]));
               double s = Math.sin((double)f(a[0]));
               double y = v.y * c + v.z * s;
               double z = v.z * c - v.y * s;
               v.y = y;
               v.z = z;
            }

            yield null;
         }
         case "func_72442_b" -> {
            if (v != null) {
               double c = Math.cos((double)f(a[0]));
               double s = Math.sin((double)f(a[0]));
               double x = v.x * c + v.z * s;
               double z = v.z * c - v.x * s;
               v.x = x;
               v.z = z;
            }

            yield null;
         }
         case "func_72446_c" -> {
            if (v != null) {
               double c = Math.cos((double)f(a[0]));
               double s = Math.sin((double)f(a[0]));
               double x = v.x * c + v.y * s;
               double y = v.y * c - v.x * s;
               v.x = x;
               v.y = y;
            }

            yield null;
         }
         default -> null;
      };
   }

   public static Set<String> reported() {
      return new HashSet<>(REPORTED);
   }

   public interface Canvas {
      void push();

      void pop();

      void translate(float var1, float var2, float var3);

      void rotate(float var1, float var2, float var3, float var4);

      void scale(float var1, float var2, float var3);

      void renderPart(Part var1, float var2);

      void renderShape(Shape var1, float var2);

      default Object host(String owner, String name, String desc, Object target, Object[] args) {
         return FiskVM.UNHANDLED;
      }

      default Object hostStatic(String owner, String name, String desc) {
         return FiskVM.UNHANDLED;
      }

      default Object hostField(Object target, String owner, String name, String desc) {
         return FiskVM.UNHANDLED;
      }

      default Object gl(String name, Object[] args) {
         return null;
      }
   }

   public static record ClassConst(String name) {
   }

   public static final class JList {
      public final List<Object> items = new ArrayList<>();

      public JList() {
      }
   }

   public static record Lambda(Handle impl, Object[] captured) {
   }

   public static final class Obj {
      public final ClassNode cls;
      public final Map<String, Object> fields = new HashMap<>();

      Obj(ClassNode cls) {
         this.cls = cls;
      }
   }

   private static final class Pending {
      final String type;
      Object made;

      Pending(String type) {
         this.type = type;
      }
   }

   public static final class Registry {
      public final Map<String, Object> map = new LinkedHashMap<>();
      String fallback;

      public Registry() {
      }
   }

   private static final class Ret extends RuntimeException {
      final Object value;

      Ret(Object value) {
         super(null, null, false, false);
         this.value = value;
      }
   }

   public static record Token(String id) {
      private static final Map<String, FiskVM.Token> ALL = new ConcurrentHashMap<>();

      public static FiskVM.Token of(String id) {
         return ALL.computeIfAbsent(id, FiskVM.Token::new);
      }

      public String simple() {
         int i = this.id.lastIndexOf(47);
         return i < 0 ? this.id : this.id.substring(i + 1);
      }
   }

   public static final class Vec {
      public double x;
      public double y;
      public double z;

      public Vec(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }
}

package com.hendrilillo.fiskcompat.client.beam;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.particle.CloudDef;
import com.hendrilillo.fiskcompat.client.trail.TrailDef;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.api.scripting.JSObject;

public final class PropertyBinding extends AbstractJSObject {
   public final String type;
   public String anchor;
   public BeamConstellation constellation;
   public BeamRendererDef beam;
   public final PropertyBinding.ColorRef color = new PropertyBinding.ColorRef();
   /** prop.anchor.set("leftArm") / ignoreAnchor(true), como en los efectos */
   public final AbstractJSObject anchorRef = new AbstractJSObject() {
      public Object getMember(String name) {
         return switch (name) {
            case "set" -> new JsFunction("set", a -> {
               PropertyBinding.this.anchor = a.length > 0 && a[0] != null ? String.valueOf(a[0]) : null;
               return this;
            });
            case "ignoreAnchor" -> new JsFunction("ignoreAnchor", a -> {
               PropertyBinding.this.ignoreAnchor = a.length == 0 || Boolean.TRUE.equals(a[0]);
               return this;
            });
            case "hasMirror" -> new JsFunction("hasMirror", a -> PropertyBinding.this.anchor != null && (PropertyBinding.this.anchor.endsWith("Arm") || PropertyBinding.this.anchor.endsWith("Leg")));
            default -> new Dummy("property.anchor." + name);
         };
      }
   };
   public boolean ignoreAnchor;
   private Object condition;
   public Object particles;
   private final Map<String, Object> members = new HashMap<>();
   public final List<PropertyBinding.TentacleDef> tentacles = new ArrayList<>();
   public Object segmentModel;
   public Object headModel;
   public CloudDef cloud;
   public float[] offset = new float[3];
   public float[] firstPerson = new float[3];
   public TrailDef trail;
   public Object opacityFunc;
   public int[] shape = new int[]{36, 18};
   public float[] rotation = new float[3];
   public float[] scale = new float[]{1.0F, 1.0F, 1.0F};
   public final List<PropertyBinding.EquippedItem> items = new ArrayList<>();
   public final Map<String, float[]> itemOffsets = new HashMap<>();

   private static float num(Object o) {
      return o instanceof Number n ? n.floatValue() : 0.0F;
   }

   private void readItems(Object arr) {
      this.items.clear();
      if (arr instanceof JSObject list) {
         for (Object o : list.values()) {
            if (o instanceof JSObject t) {
               String anchor = t.hasMember("anchor") && t.getMember("anchor") != null ? String.valueOf(t.getMember("anchor")) : "body";
               float scale = t.hasMember("scale") ? num(t.getMember("scale")) : 1.0F;
               this.items.add(new PropertyBinding.EquippedItem(anchor, scale == 0.0F ? 1.0F : scale, vec(t, "offset"), vec(t, "rotation")));
            }
         }
      }
   }

   public PropertyBinding(String type) {
      this.type = type;
   }

   public boolean test(Object jsEntity) {
      if (this.condition instanceof JSObject f && f.isFunction()) {
         try {
            Object ok = f.call(null, new Object[]{jsEntity});
            boolean var10000;
            if (ok instanceof Boolean b) {
               var10000 = b;
            } else {
               if (ok instanceof Number n && n.doubleValue() != 0.0) {
                  return true;
               }

               var10000 = false;
            }

            return var10000;
         } catch (Throwable var6) {
            return false;
         }
      }

      return true;
   }

   public Object getMember(String name) {
      switch (name) {
         case "color":
            return this.color;
         case "anchor":
            return this.anchorRef;
         case "setAnchor":
            return new JsFunction(name, a -> {
               this.anchor = a.length > 0 && a[0] != null ? String.valueOf(a[0]) : null;
               return this;
            });
         case "setConstellation":
            return new JsFunction(name, a -> {
               if (a.length > 0 && a[0] instanceof BeamConstellation c) {
                  this.constellation = c;
               }

               return this;
            });
         case "setRenderer":
            return new JsFunction(name, a -> {
               if (a.length > 0 && a[0] instanceof BeamRendererDef b) {
                  this.beam = b;
               }

               return this;
            });
         case "setParticles":
            return new JsFunction(name, a -> {
               this.particles = a.length > 0 ? a[0] : null;
               return this;
            });
         case "setCondition":
            return new JsFunction(name, a -> {
               this.condition = a.length > 0 ? a[0] : null;
               return this;
            });
         case "setSegmentModel":
            return new JsFunction(name, a -> {
               this.segmentModel = a.length > 0 ? a[0] : null;
               return this;
            });
         case "setHeadModel":
            return new JsFunction(name, a -> {
               this.headModel = a.length > 0 ? a[0] : null;
               return this;
            });
         case "setTentacles":
            return new JsFunction(name, a -> {
               this.readTentacles(a.length > 0 ? a[0] : null);
               return this;
            });
         case "setCloud":
            return new JsFunction(name, a -> {
               this.cloud = a.length > 0 && a[0] instanceof CloudDef c ? c : null;
               return this;
            });
         case "setOpacity":
            return new JsFunction(name, a -> {
               this.opacityFunc = a.length > 0 ? a[0] : null;
               return this;
            });
         case "setShape":
            return new JsFunction(name, a -> {
               if (a.length > 0 && a[0] instanceof Number x) {
                  this.shape[0] = Math.max(3, x.intValue());
               }

               if (a.length > 1 && a[1] instanceof Number y) {
                  this.shape[1] = Math.max(2, y.intValue());
               }

               return this;
            });
         case "setRotation":
            return new JsFunction(name, a -> {
               this.rotation = floats(a);
               return this;
            });
         case "setScale":
            return new JsFunction(name, a -> {
               if (a.length == 1 && a[0] instanceof Number n) {
                  this.scale = new float[]{n.floatValue(), n.floatValue(), n.floatValue()};
               } else if (a.length >= 3) {
                  this.scale = floats(a);
               }

               return this;
            });
         case "setTrail":
            return new JsFunction(name, a -> {
               this.trail = a.length > 0 && a[0] instanceof TrailDef t ? t : null;
               return this;
            });
         case "setOffset":
            return new JsFunction(name, a -> {
               this.offset = floats(a);
               return this;
            });
         case "setItems":
            return new JsFunction(name, a -> {
               this.readItems(a.length > 0 ? a[0] : null);
               return this;
            });
         case "addOffset":
            return new JsFunction(name, a -> {
               if (a.length >= 4 && a[0] != null) {
                  this.itemOffsets.put(String.valueOf(a[0]), new float[]{num(a[1]), num(a[2]), num(a[3])});
               }

               return this;
            });
         case "setFirstPerson":
            return new JsFunction(name, a -> {
               this.firstPerson = floats(a);
               return this;
            });
         default:
            Object v = this.members.get(name);
            if (v != null) {
               return v;
            } else if (name.startsWith("color")) {
               PropertyBinding.ColorRef c = new PropertyBinding.ColorRef();
               c.rgb = -1;
               this.members.put(name, c);
               return c;
            } else if (name.startsWith("texture")) {
               PropertyBinding.TextureRef t = new PropertyBinding.TextureRef();
               this.members.put(name, t);
               return t;
            } else if (!name.startsWith("set") && !name.startsWith("add") && !name.startsWith("bind")) {
               Dummy d = new Dummy("property[" + this.type + "]." + name);
               this.members.put(name, d);
               return d;
            } else {
               return new JsFunction(name, a -> this);
            }
      }
   }

   private static float[] floats(Object[] a) {
      float[] out = new float[3];

      for (int i = 0; i < 3 && i < a.length; i++) {
         if (a[i] instanceof Number n) {
            out[i] = n.floatValue();
         }
      }

      return out;
   }

   public int namedColor(String name, int def) {
      if (this.members.get(name) instanceof PropertyBinding.ColorRef c && c.rgb != -1) {
         return c.rgb;
      }

      return def;
   }

   private void readTentacles(Object arr) {
      this.tentacles.clear();
      if (arr instanceof JSObject list) {
         for (Object o : list.values()) {
            if (o instanceof JSObject t) {
               this.tentacles
                  .add(new PropertyBinding.TentacleDef(vec(t, "offset"), t.hasMember("firstPerson") ? vec(t, "firstPerson") : null, vec(t, "direction")));
            }
         }
      }
   }

   private static float[] vec(JSObject o, String key) {
      float[] out = new float[3];
      if (o.hasMember(key) && o.getMember(key) instanceof JSObject a) {
         for (int i = 0; i < 3; i++) {
            if (a.getSlot(i) instanceof Number n) {
               out[i] = n.floatValue();
            }
         }
      }

      return out;
   }

   public double num(String name, double def) {
      Object v = this.members.get(name);
      if (v instanceof Number n) {
         return n.doubleValue();
      } else if (v instanceof Boolean b) {
         return b ? 1.0 : 0.0;
      } else {
         return def;
      }
   }

   public String str(String name) {
      Object v = this.members.get(name);
      return v != null && !(v instanceof Dummy) ? String.valueOf(v) : null;
   }

   public ResourceLocation textureLights(String name, HeroRendererScript r, Object js) {
      if (this.members.get(name) instanceof PropertyBinding.TextureRef t && t.lights != null) {
         return ClientHeroes.heroTexture(r.texturePath(t.lights), (JSEntity)js);
      }

      return null;
   }

   public boolean bool(String name, boolean def) {
      Object v = this.members.get(name);
      if (v instanceof Boolean b) {
         return b;
      } else {
         return v instanceof Number n ? n.doubleValue() != 0.0 : def;
      }
   }

   public void setMember(String name, Object value) {
      this.members.put(name, value);
   }

   public boolean hasMember(String name) {
      return true;
   }

   public ResourceLocation texture(String name, HeroRendererScript r, Object js) {
      if (this.members.get(name) instanceof PropertyBinding.TextureRef t && t.key != null) {
         return ClientHeroes.heroTexture(r.texturePath(t.key), (JSEntity)js);
      }

      return null;
   }

   public static final class ColorRef extends AbstractJSObject {
      public int rgb = 16777215;

      public ColorRef() {
      }

      public Object getMember(String name) {
         if (name.equals("setRGB")) {
            return new JsFunction("setRGB", a -> {
               if (a.length >= 3 && a[0] instanceof Number r && a[1] instanceof Number g && a[2] instanceof Number b) {
                  this.rgb = Math.round(clamp(r) * 255.0F) << 16 | Math.round(clamp(g) * 255.0F) << 8 | Math.round(clamp(b) * 255.0F);
               }

               return this;
            });
         } else if (name.equals("setHSB")) {
            return new JsFunction("setHSB", a -> {
               if (a.length >= 3 && a[0] instanceof Number h && a[1] instanceof Number s && a[2] instanceof Number b) {
                  this.rgb = java.awt.Color.HSBtoRGB(h.floatValue(), s.floatValue(), b.floatValue()) & 16777215;
               }

               return this;
            });
         } else if (name.equals("isNull")) {
            return new JsFunction("isNull", a -> this.rgb == -1);
         }

         return name.equals("set") ? new JsFunction("set", a -> {
            if (a.length >= 3 && a[0] instanceof Number r && a[1] instanceof Number g && a[2] instanceof Number b) {
               this.rgb = (int)(r.doubleValue() * 255.0) << 16 | (int)(g.doubleValue() * 255.0) << 8 | (int)(b.doubleValue() * 255.0);
            } else if (a.length > 0 && a[0] instanceof Number n) {
               this.rgb = (int)n.longValue() & 16777215;
            }

            return null;
         }) : new Dummy("color." + name);
      }
   }

   private static float clamp(Number n) {
      return Math.max(0.0F, Math.min(1.0F, n.floatValue()));
   }

   public static record EquippedItem(String anchor, float scale, float[] offset, float[] rotation) {
   }

   public static record TentacleDef(float[] offset, float[] firstPerson, float[] direction) {
   }

   public static final class TextureRef extends AbstractJSObject {
      public String key;
      public String lights;

      public TextureRef() {
      }

      public Object getMember(String name) {
         return name.equals("set") ? new JsFunction("set", a -> {
            this.key = a.length > 0 && a[0] != null ? String.valueOf(a[0]) : null;
            this.lights = a.length > 1 && a[1] != null ? String.valueOf(a[1]) : null;
            return null;
         }) : new Dummy("texture." + name);
      }
   }
}

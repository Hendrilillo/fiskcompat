package com.hendrilillo.fiskcompat.client.cape;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.api.scripting.JSObject;

public final class CapePhysics extends AbstractJSObject {
   public float weight = 1.4F;
   public float maxFlare = 0.1F;
   public float flareDegree = 1.0F;
   public float flareFactor = 1.0F;
   public float flareElasticity = 3.0F;
   public float headingAngle = 90.0F;
   public float restAngle;
   public float restFlare;
   public float idleFlutter = 0.15F;
   public float flutterSpeed = 0.5F;
   public float flutterFactor = 1.0F;
   private Object tickHandler;
   private String slot = "CHESTPLATE";
   public static final Map<HeroRendererScript, List<CapePhysics>> BY_RENDERER = new WeakHashMap<>();
   private static final Map<LivingEntity, CapePhysics.State> STATES = new WeakHashMap<>();
   private static final CapePhysics.State STILL = new CapePhysics.State();

   public CapePhysics(HeroRendererScript renderer) {
      BY_RENDERER.computeIfAbsent(renderer, k -> new ArrayList<>()).add(this);
   }

   public static CapePhysics.State state(LivingEntity e) {
      return STATES.getOrDefault(e, STILL);
   }

   public void tick(LivingEntity e) {
      if (this.tickHandler instanceof JSObject f && f.isFunction()) {
         try {
            f.call(null, new Object[]{JSEntity.of(e)});
         } catch (Exception var4) {
         }
      }

      STATES.computeIfAbsent(e, k -> new CapePhysics.State()).tick(e, this);
   }

   public String slot() {
      return this.slot;
   }

   public Object getMember(String name) {
      return switch (name) {
         case "setTickHandler" -> new JsFunction(name, a -> {
         this.tickHandler = a.length > 0 ? a[0] : null;
         return this;
      });
         case "setSlot" -> new JsFunction(name, a -> {
         this.slot = a.length > 0 ? String.valueOf(a[0]) : this.slot;
         return this;
      });
         case "getCurve" -> new JsFunction(name, a -> (double)state(living(a)).curve(JSEntity.partialTicks));
         case "getFlare" -> new JsFunction(name, a -> (double)state(living(a)).flare(JSEntity.partialTicks));
         case "getFlutter" -> new JsFunction(name, a -> (double)state(living(a)).flutter(JSEntity.partialTicks));
         case "weight" -> (double)this.weight;
         case "maxFlare" -> (double)this.maxFlare;
         case "flareDegree" -> (double)this.flareDegree;
         case "flareFactor" -> (double)this.flareFactor;
         case "flareElasticity" -> (double)this.flareElasticity;
         case "headingAngle" -> (double)this.headingAngle;
         case "restAngle" -> (double)this.restAngle;
         case "restFlare" -> (double)this.restFlare;
         case "idleFlutter" -> (double)this.idleFlutter;
         case "flutterSpeed" -> (double)this.flutterSpeed;
         case "flutterFactor" -> (double)this.flutterFactor;
         default -> new Dummy("capePhysics." + name);
      };
   }

   private static LivingEntity living(Object[] a) {
      return a.length > 0 && a[0] instanceof JSEntity js && js.mc() instanceof LivingEntity l ? l : null;
   }

   public void setMember(String name, Object value) {
      float v = value instanceof Number n ? n.floatValue() : 0.0F;
      switch (name) {
         case "weight":
            this.weight = v;
            break;
         case "maxFlare":
            this.maxFlare = v;
            break;
         case "flareDegree":
            this.flareDegree = v;
            break;
         case "flareFactor":
            this.flareFactor = v;
            break;
         case "flareElasticity":
            this.flareElasticity = v;
            break;
         case "headingAngle":
            this.headingAngle = v;
            break;
         case "restAngle":
            this.restAngle = v;
            break;
         case "restFlare":
            this.restFlare = v;
            break;
         case "idleFlutter":
            this.idleFlutter = v;
            break;
         case "flutterSpeed":
            this.flutterSpeed = v;
            break;
         case "flutterFactor":
            this.flutterFactor = v;
      }
   }

   public boolean hasMember(String name) {
      return true;
   }

   public static final class State {
      public float angle;
      public float prevAngle;
      public float curve;
      public float prevCurve;
      public float flare;
      public float prevFlare;
      public float flutter;
      public float prevFlutter;

      public State() {
      }

      public float angle(float pt) {
         return Mth.lerp(pt, this.prevAngle, this.angle);
      }

      public float curve(float pt) {
         return Mth.lerp(pt, this.prevCurve, this.curve);
      }

      public float flare(float pt) {
         return Mth.lerp(pt, this.prevFlare, this.flare);
      }

      public float flutter(float pt) {
         return Mth.lerp(pt, this.prevFlutter, this.flutter);
      }

      void tick(LivingEntity e, CapePhysics p) {
         this.prevAngle = this.angle;
         this.prevCurve = this.curve;
         this.prevFlare = this.flare;
         this.prevFlutter = this.flutter;
         float bodyAngle = 0.0F;
         Vec3 m = new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo);
         float heading = -((float)Math.toDegrees(Math.atan2(m.y, Math.sqrt(m.x * m.x + m.z * m.z))));
         float speed = (float)m.length();
         this.angle = rotLerp(this.angle, heading + p.headingAngle - 6.0F, 0.4F * Math.min(speed / p.weight, 2.0F));
         this.flare = this.flare
            + (float)(
               (
                     Math.min((double)p.restFlare + (double)p.flareDegree * Math.log1p((double)(p.flareFactor * speed)), 1.0) * (double)p.maxFlare
                        - (double)this.flare
                  )
                  / (double)p.flareElasticity
            );
         float angle0 = this.angle;
         this.angle = this.angle - (bodyAngle + p.restAngle);
         this.angle = this.angle + (Math.min(speed, 1.0F) - 1.0F) * this.angle / 14.0F * Mth.sqrt(p.weight);
         this.angle = this.angle + bodyAngle + p.restAngle;
         this.curve = Mth.clamp((angle0 - this.angle) / 3.0F, 0.0F, 1.0F) * (1.0F - Math.min(speed, 1.0F));
         Vec3 local = m.yRot((float)Math.toRadians((double)e.yBodyRot));
         float reverse = 1.0F - 0.9F * Mth.clamp((float)(-local.z) * 4.0F, 0.0F, 1.0F);
         this.angle = (this.angle - bodyAngle) * reverse + bodyAngle;
         this.curve *= reverse;
         angle0 = this.angle;
         this.angle %= 360.0F;
         if (this.angle >= 180.0F) {
            this.angle -= 360.0F;
         }

         if (this.angle < -180.0F) {
            this.angle += 360.0F;
         }

         if (this.angle != angle0) {
            this.prevAngle = this.prevAngle + (this.angle - angle0);
         }

         if (this.angle < bodyAngle || Float.isNaN(this.angle)) {
            this.angle = bodyAngle;
         }

         this.flutter = this.flutter + (float)((double)p.idleFlutter + (double)p.flutterSpeed * Math.log1p((double)(p.flutterFactor * speed)));
      }

      private static float rotLerp(float a, float b, float t) {
         return a + Mth.wrapDegrees(b - a) * t;
      }
   }
}

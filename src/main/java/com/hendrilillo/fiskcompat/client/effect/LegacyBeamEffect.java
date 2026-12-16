package com.hendrilillo.fiskcompat.client.effect;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.BeamRender;
import com.hendrilillo.fiskcompat.client.beam.BeamRendererDef;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.hendrilillo.fiskcompat.util.LenientJson;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class LegacyBeamEffect extends EffectObject {
   private final List<LegacyBeamEffect.Component> components = new ArrayList<>();
   private BeamRendererDef beam;
   private int color = 16777215;
   public double length;

   public LegacyBeamEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
      this.anchor.part = "rightArm";
      this.legacy = true;
   }

   @Override
   public Object getMember(String name) {
      return switch (name) {
         case "length" -> this.length;
         case "setJson" -> new JsFunction(name, a -> {
         this.read(a.length > 0 ? String.valueOf(a[0]) : "{}");
         return this;
      });
         default -> super.getMember(name);
      };
   }

   @Override
   public void setMember(String name, Object value) {
      if (name.equals("length")) {
         this.length = num(value);
      } else {
         super.setMember(name, value);
      }
   }

   private void read(String json) {
      if (LenientJson.parse(json) instanceof JsonObject o) {
         this.color = LenientJson.readInt(o.get("color"), 16777215) & 16777215;
         if (o.has("renderer")) {
            this.beam = BeamRendererDef.get(o.get("renderer").getAsString());
         }

         JsonElement var4 = o.get("componentBeams");
         if (var4 instanceof JsonArray) {
            for (JsonElement e : (JsonArray)var4) {
               if (e instanceof JsonObject) {
                  JsonObject c = (JsonObject)e;
                  float[] off = new float[3];
                  float[] size = new float[]{1.0F, 1.0F};
                  float[] dir = new float[3];
                  if (c.get("beam") instanceof JsonObject b) {
                     vec(b.get("offset"), off);
                     vec(b.get("size"), size);
                  }

                  vec(c.get("direction"), dir);
                  this.components.add(new LegacyBeamEffect.Component(off, size, dir));
               }
            }
         }
      }
   }

   private static void vec(JsonElement e, float[] out) {
      if (e instanceof JsonArray a) {
         for (int i = 0; i < out.length && i < a.size(); i++) {
            try {
               out[i] = a.get(i).getAsFloat();
            } catch (Exception var5) {
            }
         }
      }
   }

   @Override
   protected void render(RenderContext ctx) {
      if (!(this.length <= 0.0) && !this.components.isEmpty() && !(this.opacity <= 0.0)) {
         float ticks = (float)ctx.entity.tickCount + JSEntity.partialTicks;
         List<LegacyBeamEffect.Seg> segs = new ArrayList<>();
         this.renderAll(
            ctx,
            mirrored -> {
               Matrix4f m = ctx.poseStack.last().pose();

               for (LegacyBeamEffect.Component c : this.components) {
                  float[] p = c.offset();
                  Vector3f a = m.transformPosition(p[0] / 16.0F, p[1] / 16.0F, p[2] / 16.0F, new Vector3f());
                  Vector3f b = m.transformPosition(
                     (p[0] + c.direction()[0] * (float)this.length) / 16.0F,
                     (p[1] + c.direction()[1] * (float)this.length) / 16.0F,
                     (p[2] + c.direction()[2] * (float)this.length) / 16.0F,
                     new Vector3f()
                  );
                  segs.add(new LegacyBeamEffect.Seg(a, b, c.size()[0] / 16.0F, c.size()[1] / 16.0F));
               }
            }
         );
         if (!segs.isEmpty()) {
            VertexConsumer vc = ctx.buffers.getBuffer(BeamRender.Types.BEAM);
            BeamRendererDef def = this.beam != null ? this.beam : BeamRendererDef.get("fiskheroes:energy_projection");

            for (LegacyBeamEffect.Seg s : segs) {
               BeamRender.drawBeam(vc, s.a(), s.b(), s.w(), s.h(), def, this.color, (float)Math.min(this.opacity, 1.0), (double)ticks);
            }
         }
      }
   }

   private static record Component(float[] offset, float[] size, float[] direction) {
   }

   private static record Seg(Vector3f a, Vector3f b, float w, float h) {
   }
}

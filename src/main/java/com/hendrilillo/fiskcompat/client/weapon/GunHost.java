package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.content.weapon.gun.Bullets;
import com.hendrilillo.fiskcompat.content.weapon.gun.GunItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.ModeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

final class GunHost {
   private GunHost() {
   }

   static int side(Object o) {
      if (o instanceof FiskVM.Token t) {
         return t.id().endsWith("LEFT") ? 0 : 1;
      } else {
         return 1;
      }
   }

   private static void muzzleFlash(FiskHost h, Object[] a) {
      float amount = 1.0F - FiskVM.f(a[1]);
      if (!(amount <= 0.0F)) {
         float scale = FiskVM.f(a[2]);
         ItemStack stack = a[0] instanceof ItemStack s ? s : ItemStack.EMPTY;
         int type = GunItem.ammoType(stack);
         String flash = type < 0 ? null : Bullets.propellant(type).flash();
         if (flash == null) {
            flash = "yellow_flash";
         }

         h.push();
         int depth = h.depth();
         if (a[3] instanceof FiskVM.Lambda l) {
            FiskVM.callLambda(l, h, scale);
         }

         PoseStack pose = h.pose;
         Matrix4f m = pose.last().pose();
         float k = Math.min(1.0F, amount);
         float len = (0.35F + 0.25F * (float)Math.random()) * k * 16.0F * scale;
         float w = 0.22F * k * 16.0F * scale;
         long ticks = Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();

         for (int layer = 0; layer < 2; layer++) {
            ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/items/muzzle/" + flash + "_layer_" + layer + ".png");
            VertexConsumer vc = h.buffers().getBuffer(RenderType.eyes(tex));
            float v0 = (float)((ticks + (long)(layer * 7)) % 32L) / 32.0F;
            float v1 = v0 + 0.03125F;

            for (int i = 0; i < 2; i++) {
               float ang = (float)((Math.PI / 4) + (double)i * Math.PI / 2.0 + (double)layer * Math.PI / 4.0);
               float dx = Mth.cos(ang) * w / 2.0F;
               float dz = Mth.sin(ang) * w / 2.0F;
               quad(vc, m, -dx, 0.0F, -dz, dx, len, dz, v0, v1);
            }
         }

         h.popAll(depth);
         h.pop();
      }
   }

   private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float v0, float v1) {
      int light = 15728880;
      int ov = OverlayTexture.NO_OVERLAY;
      float[][] p = new float[][]{{x0, y0, z0, 0.0F, v1}, {x1, y0, z1, 1.0F, v1}, {x1, y1, z1, 1.0F, v0}, {x0, y1, z0, 0.0F, v0}};

      for (int pass = 0; pass < 2; pass++) {
         for (int i = 0; i < 4; i++) {
            float[] q = p[pass == 0 ? i : 3 - i];
            vc.addVertex(m, q[0], q[1], q[2]).setColor(1.0F, 1.0F, 1.0F, 0.7F).setUv(q[3], q[4]).setOverlay(ov).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
         }
      }
   }

   static Object host(FiskHost h, String owner, String name, String desc, Object target, Object[] a) {
      switch (owner) {
         case "com/fiskmods/heroes/client/SHRenderHooks":
            if (name.equals("renderMuzzleFlash")) {
               muzzleFlash(h, a);
               return null;
            }
            break;
         case "com/fiskmods/heroes/common/item/mode/ModeState":
            if (name.equals("get") && target instanceof FiskVM.Token t && a.length == 1 && a[0] instanceof ItemStack s && s.getItem() instanceof ModeItem m) {
               String cls = t.id().substring(0, t.id().lastIndexOf(46));
               int mode = ModeItem.mode(s, m.modes());
               String[] names = cls.endsWith("ColdGunMode") ? new String[]{"BEAM", "GRENADE"} : new String[]{"BURST", "SINGLE"};
               return FiskVM.Token.of(cls + "." + names[Math.min(mode, 1)]);
            }
            break;
         case "com/fiskmods/heroes/client/GunEffectManager":
            if (name.equals("getTimers")) {
               return a[0] instanceof Entity e ? GunClient.timers(e) : FiskVM.NULL;
            }
            break;
         case "com/fiskmods/heroes/client/GunEffectManager$GunEffectTimers":
            if (target instanceof GunClient.Timers t) {
               int side = side(a.length > 1 ? a[1] : null);

               return switch (name) {
                  case "getFlash" -> t.flash(side, h.pt);
                  case "getRecoil" -> t.recoil(side, h.pt);
                  default -> FiskVM.UNHANDLED;
               };
            }

            return 0.0F;
         case "com/fiskmods/heroes/common/item/weapon/ItemGun":
         case "com/fiskmods/heroes/common/item/weapon/ItemDualOptGun":
            if (name.equals("applyItemAnimations") && desc.startsWith("(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;FFF")) {
               float reload = FiskVM.f(a[2]);
               float recoil = FiskVM.f(a[3]);
               boolean reloading = FiskVM.i(a[6]) != 0;
               if (!reloading) {
                  h.rotate(-10.0F * recoil, 1.0F, 0.0F, 0.0F);
               } else if (reload > 0.0F) {
                  h.translate(0.0F, Math.min(Mth.sin((float) Math.PI * reload) * 1.5F, 1.0F) * 0.8F, 0.0F);
               }

               return null;
            }
      }

      return FiskVM.UNHANDLED;
   }
}

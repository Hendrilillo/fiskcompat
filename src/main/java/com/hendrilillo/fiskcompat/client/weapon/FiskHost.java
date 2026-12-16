package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.client.fiskmodel.FiskDraw;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class FiskHost extends FiskDraw {
   public final ItemStack stack;
   public LivingEntity entity;
   public HumanoidModel<?> biped;
   public final int baseLight;
   ItemStack lastPotion;
   boolean offhand;
   final float pt = FiskItemRenderer.partialTick();

   public FiskHost(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, LivingEntity entity) {
      super(pose, buffers, null, light);
      this.baseLight = light;
      this.stack = stack;
      this.entity = entity;
   }

   @Override
   public Object hostStatic(String owner, String name, String desc) {
      Object arch = ArcheryHost.hostStatic(this, owner, name, desc);
      if (arch != FiskVM.UNHANDLED) {
         return arch;
      } else {
         switch (owner) {
            case "net/minecraftforge/client/IItemRenderer$ItemRenderType":
            case "com/fiskmods/heroes/util/SHEnumHelper":
               return FiskItemRenderer.type(name);
            case "net/minecraftforge/client/IItemRenderer$ItemRendererHelper":
               return FiskItemRenderer.helper(name);
            case "com/fiskmods/heroes/common/event/ClientRenderHandler":
               return name.equals("renderTick") ? this.pt : FiskVM.UNHANDLED;
            case "net/minecraft/client/renderer/Tessellator":
               return FiskVM.Token.of("TESS");
            default:
               return FiskVM.UNHANDLED;
         }
      }
   }

   @Override
   public Object hostField(Object target, String owner, String name, String desc) {
      Object arch = ArcheryHost.hostField(this, target, owner, name, desc);
      if (arch != FiskVM.UNHANDLED) {
         return arch;
      } else {
         if (target instanceof Minecraft mc && name.equals("field_71439_g")) {
            return mc.player;
         }

         if (target instanceof LivingEntity le) {
            switch (name) {
               case "field_82175_bq":
                  return le.swinging ? 1 : 0;
               case "field_70173_aa":
                  return le.tickCount;
               case "field_70170_p":
                  return le.level();
               case "field_70737_aN":
                  return le.hurtTime;
            }
         }

         if (target instanceof FiskVM.Token t && t.id().equals("RENDERITEM")) {
            return 0.0F;
         }

         return FiskVM.UNHANDLED;
      }
   }

   @Override
   public Object host(String owner, String name, String desc, Object target, Object[] a) {
      Object arch = ArcheryHost.host(this, owner, name, desc, target, a);
      if (arch != FiskVM.UNHANDLED) {
         return arch;
      } else {
         Object gun = GunHost.host(this, owner, name, desc, target, a);
         if (gun != FiskVM.UNHANDLED) {
            return gun;
         } else if ((!(target instanceof FiskVM.Token t) || !t.id().equals("TESS")) && !owner.equals("net/minecraft/client/renderer/Tessellator")) {
            switch (owner) {
               case "net/minecraft/client/Minecraft":
                  return switch (name) {
                     case "func_71410_x" -> Minecraft.getInstance();
                     case "func_110434_K" -> FiskVM.Token.of("TEXMAN");
                     case "func_71386_F" -> Util.getMillis();
                     default -> FiskVM.UNHANDLED;
                  };
               case "net/minecraft/client/renderer/texture/TextureManager":
                  if (name.equals("func_110577_a") && a[0] instanceof ResourceLocation rl) {
                     this.texture = rl;
                  }

                  return null;
               case "net/minecraft/client/renderer/entity/RenderItem":
                  return name.equals("getInstance") ? FiskVM.Token.of("RENDERITEM") : null;
               case "com/fiskmods/heroes/client/render/item/weapon/LiveryRenderer":
                  if (name.equals("render") && a.length == 5) {
                     this.livery(a[0] instanceof Entity e ? e : null, a[1] instanceof ItemStack s ? s : this.stack, String.valueOf(a[2]), a[3], a[4]);
                     return null;
                  }

                  return FiskVM.UNHANDLED;
               case "com/fiskmods/heroes/client/render/TexturePair":
                  if (name.equals("of")) {
                     return new FiskItemRenderer.TexPair(
                        a[0] instanceof ResourceLocation rl ? rl : null, a.length > 1 && a[1] instanceof ResourceLocation l2 ? l2 : null
                     );
                  } else {
                     if (name.equals("coloredLights") && target instanceof FiskItemRenderer.TexPair p) {
                        if (a[0] instanceof FiskVM.Vec v) {
                           int c = 0xFF000000
                              | (int)(Mth.clamp(v.x, 0.0, 1.0) * 255.0) << 16
                              | (int)(Mth.clamp(v.y, 0.0, 1.0) * 255.0) << 8
                              | (int)(Mth.clamp(v.z, 0.0, 1.0) * 255.0);
                           return new FiskItemRenderer.TexPair(p.tex(), p.lights(), c);
                        }

                        return p;
                     }

                     if (name.equals("render") && target instanceof FiskItemRenderer.TexPair p) {
                        this.drawWith(p, a[0], FiskVM.i(a[1]) != 0);
                        return null;
                     }

                     if (!name.equals("orElse")) {
                        return FiskVM.UNHANDLED;
                     } else {
                        if (target instanceof FiskItemRenderer.TexPair p && p.tex() != null) {
                           return p;
                        }

                        return a[0];
                     }
                  }
               case "com/fiskmods/heroes/common/item/weapon/IDualItem":
                  if (!name.equals("test")) {
                     return FiskVM.UNHANDLED;
                  } else {
                     if (a[0] instanceof ItemStack s && Weapons.isDual(s)) {
                        return 1;
                     }

                     return 0;
                  }
               case "com/fiskmods/heroes/common/item/weapon/ItemCapsShield":
                  if (!name.equals("isElectromagnetic")) {
                     return FiskVM.UNHANDLED;
                  } else {
                     if (a[0] instanceof ItemStack s && Weapons.isElectromagnetic(s)) {
                        return 1;
                     }

                     return 0;
                  }
               case "com/fiskmods/heroes/client/SHRenderHooks":
                  if (name.equals("getSwingProgress") && a[0] instanceof LivingEntity le) {
                     return le.swingingArm == InteractionHand.OFF_HAND ? le.getAttackAnim(FiskVM.f(a[1])) : 0.0F;
                  }

                  return null;
               case "com/fiskmods/heroes/util/SHRenderHelper":
                  switch (name) {
                     case "setupRenderLightning":
                        this.additive = true;
                        this.light = 15728880;
                        break;
                     case "finishRenderLightning":
                        this.additive = false;
                  }

                  return null;
               case "com/fiskmods/heroes/common/hero/HeroTracker":
                  if (!name.equals("iter")) {
                     return FiskVM.UNHANDLED;
                  } else {
                     if (a[0] instanceof LivingEntity le && ActiveHero.of(le) != null) {
                        return FiskVM.Token.of("ITER");
                     }

                     return FiskVM.NULL;
                  }
               case "com/fiskmods/heroes/client/render/hero/property/AbstractRenderPropColor":
                  return a.length > 3 ? a[3] : FiskVM.NULL;
               case "com/fiskmods/heroes/common/RandFunc":
                  return null;
               case "com/fiskmods/heroes/common/data/type/TonfaState":
                  if (name.equals("get") && target instanceof FiskVM.Token tx && a[0] instanceof Entity e) {
                     return Weapons.tonfaFlipped(e, tx.simple().endsWith("LEFT")) ? 1 : 0;
                  }

                  return FiskVM.UNHANDLED;
               case "com/fiskmods/heroes/common/data/type/CooldownContainer$Cooldown":
                  if (target instanceof FiskVM.Token tx && a.length > 0 && a[0] instanceof LivingEntity le) {
                     String cd = tx.simple().substring(tx.simple().lastIndexOf(46) + 1);
                     if (name.equals("getProgress")) {
                        return Weapons.cooldownProgress(le, cd);
                     }

                     if (name.equals("available")) {
                        return Weapons.cooldownProgress(le, cd) <= 0.0F ? 1 : 0;
                     }
                  }

                  return FiskVM.UNHANDLED;
               case "com/fiskmods/heroes/common/data/var/DataVar":
               case "com/fiskmods/heroes/common/data/var/DataVarInterp":
                  if (target instanceof FiskVM.Token tx && a.length > 0 && a[0] instanceof Entity e) {
                     return this.dataVar(tx, name, e, a);
                  }

                  return FiskVM.UNHANDLED;
               default:
                  if (target instanceof LivingEntity le) {
                     switch (name) {
                        case "func_70678_g":
                           return le.getAttackAnim(FiskVM.f(a[0]));
                        case "func_71039_bw":
                           return le.isUsingItem() ? 1 : 0;
                        case "func_71057_bx":
                           return le.getTicksUsingItem();
                        case "func_70694_bm":
                           return le.getMainHandItem();
                        case "func_70093_af":
                           return le.isShiftKeyDown() ? 1 : 0;
                     }
                  }

                  if (target instanceof ItemStack s) {
                     switch (name) {
                        case "func_77973_b":
                           return s.getItem();
                        case "hasEffect":
                        case "func_77962_s":
                           return s.hasFoil() ? 1 : 0;
                        case "func_77960_j":
                           return s.getDamageValue();
                        case "func_94608_d":
                           return 1;
                        case "func_77942_o":
                           return 0;
                     }
                  }

                  if (target instanceof Item) {
                     switch (name) {
                        case "func_77623_v":
                           return 0;
                        case "getRenderPasses":
                           return 1;
                     }
                  }

                  return FiskVM.UNHANDLED;
            }
         } else {
            return this.tessellator(name, a);
         }
      }
   }

   private Object dataVar(FiskVM.Token t, String name, Entity e, Object[] a) {
      String var = t.simple().substring(t.simple().lastIndexOf(46) + 1);
      Object v;
      if (var.equals("IS_SWING_IN_PROGRESS")) {
         boolean var10000;
         label40: {
            if (e instanceof LivingEntity le && le.swinging && le.swingingArm == InteractionHand.OFF_HAND) {
               var10000 = true;
               break label40;
            }

            var10000 = false;
         }

         v = var10000;
      } else {
         String key = "fiskheroes:" + var.toLowerCase(Locale.ROOT);
         v = name.equals("interpolate") ? DataStore.getInterpolated(e, key, this.pt) : DataStore.get(e, key);
      }

      if (v instanceof Boolean b) {
         return b ? 1 : 0;
      } else if (v == null) {
         return name.equals("interpolate") ? 0.0F : FiskVM.NULL;
      } else {
         return v;
      }
   }

   private void livery(Entity e, ItemStack s, String weaponType, Object runnable, Object fallback) {
      FiskItemRenderer.TexPair pair = WeaponLivery.find(e, weaponType);
      if (pair == null) {
         if (fallback instanceof FiskItemRenderer.TexPair p) {
            pair = p;
         } else {
            pair = new FiskItemRenderer.TexPair(fallback instanceof ResourceLocation rl ? rl : null, null);
         }
      }

      this.drawWith(pair, runnable, s != null && s.hasFoil());
   }

   private void drawWith(FiskItemRenderer.TexPair p, Object runnable, boolean glint) {
      if (runnable instanceof FiskVM.Lambda l) {
         ResourceLocation prevTex = this.texture;
         boolean prevGlint = this.glint;
         int prevLight = this.light;
         this.texture = p.tex();
         this.glint = glint;
         this.run(l);
         this.glint = false;
         if (p.lights() != null) {
            this.texture = p.lights();
            this.light = 15728880;
            float pr = this.r;
            float pg = this.g;
            float pb = this.b;
            if (p.lightColor() != -1) {
               this.r = this.r * ((float)(p.lightColor() >> 16 & 0xFF) / 255.0F);
               this.g = this.g * ((float)(p.lightColor() >> 8 & 0xFF) / 255.0F);
               this.b = this.b * ((float)(p.lightColor() & 0xFF) / 255.0F);
            }

            boolean b = this.blend;
            this.blend = true;
            this.run(l);
            this.blend = b;
            this.light = prevLight;
            this.r = pr;
            this.g = pg;
            this.b = pb;
         }

         this.texture = prevTex;
         this.glint = prevGlint;
      }
   }

   private void run(FiskVM.Lambda l) {
      FiskVM.callLambda(l, this);
   }
}

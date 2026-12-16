package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.SuitEquipment;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class SuitWeapons {
   private SuitWeapons() {
   }

   public static void init() {
   }

   private static HeroRendererScript chestRenderer(LivingEntity e) {
      String id = SuitItem.heroId(e.getItemBySlot(EquipmentSlot.CHEST));
      return id == null ? null : ClientHeroes.renderer(id);
   }

   public static void render(LivingEntity e, HumanoidModel<?> model, PoseStack pose, MultiBufferSource buffers, int light) {
      ItemStack chest = e.getItemBySlot(EquipmentSlot.CHEST);
      HeroDefinition def = SuitItem.hero(chest);
      if (def != null && !def.weapons().isEmpty()) {
         HeroRendererScript r = chestRenderer(e);
         if (r != null) {
            ItemStack[] weapons = SuitEquipment.weapons(chest, def, e.registryAccess());
            JSEntity js = null;

            for (int slot = 0; slot < weapons.length; slot++) {
               ItemStack w = weapons[slot];
               if (w != null && !w.isEmpty() && FiskItemRenderer.handles(w.getItem())) {
                  for (Object o : r.properties()) {
                     if (o instanceof PropertyBinding) {
                        PropertyBinding pb = (PropertyBinding)o;
                        if (pb.type.equals("fiskheroes:equipped_item") && (int)pb.num("slotIndex", 0.0) == slot) {
                           if (js == null) {
                              js = JSEntity.of(e);
                           }

                           if (pb.test(js)) {
                              for (PropertyBinding.EquippedItem it : pb.items) {
                                 float ox = it.offset()[0];
                                 float oy = it.offset()[1];
                                 float oz = it.offset()[2];
                                 ModelPart part = part(model, it.anchor());
                                 if (part != null) {
                                    pose.pushPose();
                                    part.translateAndRotate(pose);
                                    pose.translate(ox / 16.0F, oy / 16.0F, oz / 16.0F);
                                    pose.mulPose(Axis.ZP.rotationDegrees(it.rotation()[2]));
                                    pose.mulPose(Axis.YP.rotationDegrees(it.rotation()[1]));
                                    pose.mulPose(Axis.XP.rotationDegrees(it.rotation()[0]));
                                    if (it.scale() != 1.0F) {
                                       pose.scale(it.scale(), it.scale(), it.scale());
                                    }

                                    FiskItemRenderer.renderOnSuit(e, w, pose, buffers, light);
                                    pose.popPose();
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static ModelPart part(HumanoidModel<?> m, String anchor) {
      return switch (anchor) {
         case "head" -> m.head;
         case "body", "chest" -> m.body;
         case "rightArm" -> m.rightArm;
         case "leftArm" -> m.leftArm;
         case "rightLeg" -> m.rightLeg;
         case "leftLeg" -> m.leftLeg;
         default -> null;
      };
   }

   private static FiskItemRenderer.TexPair livery(Entity e, String weaponType) {
      if (e instanceof LivingEntity le) {
         HeroRendererScript r = chestRenderer(le);
         if (r == null) {
            return null;
         } else {
            JSEntity js = null;

            for (Object o : r.properties()) {
               if (o instanceof PropertyBinding) {
                  PropertyBinding pb = (PropertyBinding)o;
                  if (pb.type.equals("fiskheroes:livery") && weaponType.equals(pb.str("weaponType"))) {
                     if (js == null) {
                        js = JSEntity.of(le);
                     }

                     if (pb.test(js)) {
                        ResourceLocation tex = pb.texture("texture", r, js);
                        if (tex == null) {
                           return null;
                        }

                        ResourceLocation lights = pb.textureLights("texture", r, js);
                        return new FiskItemRenderer.TexPair(tex, lights);
                     }
                  }
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   static {
      WeaponLivery.lookup = SuitWeapons::livery;
   }
}

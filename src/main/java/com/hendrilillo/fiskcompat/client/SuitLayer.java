package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.BeamRender;
import com.hendrilillo.fiskcompat.client.effect.RenderContext;
import com.hendrilillo.fiskcompat.client.particle.ParticleEmitters;
import com.hendrilillo.fiskcompat.client.weapon.ArcheryClient;
import com.hendrilillo.fiskcompat.client.weapon.SuitWeapons;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.power.ShapeShift;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class SuitLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final Set<String> REPORTED = new HashSet<>();
   private final SuitModel<T> model;
   public static final String PREVIEW_TAG = "fiskcompat_preview";

   public SuitLayer(RenderLayerParent<T, M> parent, SuitModel<T> model) {
      super(parent);
      this.model = model;
   }

   public void render(
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight,
      T entity,
      float limbSwing,
      float limbSwingAmount,
      float partialTick,
      float ageInTicks,
      float netHeadYaw,
      float headPitch
   ) {
      JSEntity.partialTicks = partialTick;
      LocalPlayer viewer = Minecraft.getInstance().player;
      if (!entity.isInvisible() || viewer == null || !entity.isInvisibleTo(viewer) || entity.getTags().contains("fiskcompat_preview")) {
         float opacity = ShapeShift.suitOpacity(entity);
         if (!(opacity <= 0.01F)) {
            JSEntity js = null;
            boolean captured = false;

            try {
               ArcheryClient.renderQuiver(entity, (HumanoidModel<?>)this.getParentModel(), poseStack, buffer, packedLight);
               SuitWeapons.render(entity, (HumanoidModel<?>)this.getParentModel(), poseStack, buffer, packedLight);
            } catch (Throwable var30) {
               if (REPORTED.add("equipped_item")) {
                  FiskCompat.LOGGER.error("Error dibujando armas del traje: {}", var30.toString());
               }
            }

            for (int i = 0; i < 4; i++) {
               ItemStack stack = entity.getItemBySlot(SLOTS[i]);
               String suitId = SuitItem.heroId(stack);
               if (suitId != null) {
                  HeroRendererScript r = ClientHeroes.renderer(suitId);
                  if (r != null) {
                     if (js == null) {
                        js = JSEntity.of(entity);
                     }

                     HeroRendererScript.Slot slot = HeroRendererScript.Slot.values()[i];
                     float alpha = opacity * HeroOpacity.of(entity, r, js, slot);

                     try {
                        ((HumanoidModel)this.getParentModel()).copyPropertiesTo(this.model);
                        if (!captured) {
                           captured = true;
                           BeamRender.capture(entity, js, r, this.model, poseStack, partialTick);
                           if (BeamRender.inWorld()) {
                              ParticleEmitters.capture(entity, (HumanoidModel<?>)this.getParentModel(), poseStack, partialTick);
                           }
                        }

                        List<String> parts = r.shownParts(slot);
                        this.model.showParts(parts != null ? parts : SuitModel.defaultParts(slot));
                        ResourceLocation tex = ClientHeroes.heroTexture(r.texturePath(r.textureKey(js, slot)), js);
                        if (tex != null && alpha > 0.004F) {
                           if (alpha < 1.0F) {
                              this.model
                                 .renderToBuffer(
                                    poseStack,
                                    buffer.getBuffer(RenderType.entityTranslucent(tex)),
                                    packedLight,
                                    OverlayTexture.NO_OVERLAY,
                                    ARGB32.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F)
                                 );
                           } else {
                              this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(tex)), packedLight, OverlayTexture.NO_OVERLAY);
                           }
                        }

                        ResourceLocation lights = ClientHeroes.heroTexture(r.texturePath(r.lightsKey(js, slot)), js);
                        if (lights != null && alpha > 0.004F) {
                           this.model
                              .renderToBuffer(
                                 poseStack, buffer.getBuffer(LightsRender.type(lights)), packedLight, OverlayTexture.NO_OVERLAY, LightsRender.fade(alpha)
                              );
                        }

                        if (r.hasFunction("render")) {
                           RenderContext.current = new RenderContext(
                              poseStack, buffer, packedLight, this.model, entity, js, slot, r, parts != null ? parts : SuitModel.defaultParts(slot)
                           );
                           RenderContext.current.alpha = alpha;

                           try {
                              r.call("render", js, slot.name(), false);
                           } finally {
                              RenderContext.current = null;
                           }
                        }
                     } catch (Throwable var29) {
                        if (REPORTED.add(suitId + ":" + slot)) {
                           FiskCompat.LOGGER.error("Error dibujando {} ({}): {}", new Object[]{suitId, slot, var29.toString()});
                           com.hendrilillo.fiskcompat.js.ScriptGuard.learn(suitId + " dibujo", var29);
                        }
                     }
                  }
               }
            }
         }
      }
   }
}

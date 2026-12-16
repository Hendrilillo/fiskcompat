package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.pack.PackLang;
import com.hendrilillo.fiskcompat.power.Equipment;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "fiskcompat",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class KeyHud {
   private static float open;
   private static float prevOpen;
   private static float scroll;
   private static float prevScroll;
   private static long lastTick = -1L;

   private KeyHud() {
   }

   @SubscribeEvent
   public static void register(RegisterGuiLayersEvent event) {
      event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath("fiskcompat", "keys"), KeyHud::render);
   }

   private static void render(GuiGraphics g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui) {
         ActiveHero hero = ActiveHero.of(mc.player);
         if (hero != null) {
            JSEntity js = JSEntity.of(mc.player);
            int y = 0;

            for (int slot = 1; slot <= 5; slot++) {
               List<String> keys = hero.keysInSlot(js, slot);
               if (!keys.isEmpty()) {
                  HeroDefinition.KeyBind kb = hero.def.keyBinds().get(keys.get(0));
                  String name = kb.name().startsWith("key.") ? PackLang.get(kb.name()) : kb.name();
                  String bind = ClientKeys.ABILITIES[slot - 1].getTranslatedKeyMessage().getString();
                  String line = "\u00a7e" + bind + "\u00a77 - \u00a7r" + name;
                  int w = mc.font.width(line);
                  g.fill(18, 18 + y, 18 + w + 4, 18 + y + 9 + 2, 1291845632);
                  g.drawString(mc.font, line, 20, 20 + y, 16777215, false);
                  y += 9 + 2;
               }
            }

            drawWheel(g, mc, delta.getGameTimeDeltaPartialTick(false));
            Equipment.HudInfo info = Equipment.hud(mc.player, delta.getGameTimeDeltaPartialTick(false));
            if (info != null) {
               String key = "equipment." + info.type().replace(':', '.') + ".name";
               String name = PackLang.get(key);
               if (name == null || name.equals(key)) {
                  name = info.type().substring(info.type().indexOf(58) + 1);
               }

               String line = "\u00a7b" + name + " \u00a77(" + info.uses() + "/" + info.maxUses() + ")";
               int w = mc.font.width(line);
               y += 4;
               g.fill(18, 18 + y, 18 + w + 4, 18 + y + 9 + 4, 1291845632);
               g.drawString(mc.font, line, 20, 20 + y, 16777215, false);
               if (info.cooldown() > 0.0F) {
                  int bar = (int)((float)(w + 4) * (1.0F - info.cooldown()));
                  g.fill(18, 18 + y + 9 + 2, 18 + bar, 18 + y + 9 + 4, -16721153);
               }
            }
         }
      }
   }

   private static float wheelStep(int n) {
      return Math.min(360.0F / (float)n, 22.0F);
   }

   private static String gadgetName(String type) {
      String key = "equipment." + type.replace(':', '.') + ".name";
      String name = PackLang.get(key);
      return name != null && !name.equals(key) ? name : type.substring(type.indexOf(58) + 1);
   }

   private static void drawWheel(GuiGraphics g, Minecraft mc, float pt) {
      Equipment.Wheel w = Equipment.wheel(mc.player, pt);
      long now = mc.level == null ? 0L : mc.level.getGameTime();
      if (now != lastTick) {
         lastTick = now;
         prevOpen = open;
         prevScroll = scroll;
         boolean held = w != null && Equipment.beltKeyHeld(mc.player);
         open = held ? Math.min(1.0F, open + 0.25F) : Math.max(0.0F, open - 0.25F);
         if (w != null) {
            int n = w.gadgets().size();
            float target = (float)Math.max(0, w.selected()) * wheelStep(n);

            while (target - scroll > 180.0F) {
               scroll += 360.0F;
            }

            while (scroll - target > 180.0F) {
               scroll -= 360.0F;
            }

            if (Math.abs(target - scroll) > 180.0F) {
               prevScroll = scroll;
            }

            scroll = scroll + (target - scroll) / 2.0F;
         }
      }

      float o = prevOpen + (open - prevOpen) * pt;
      if (w != null && !(o <= 0.0F)) {
         int n = w.gadgets().size();
         float step = wheelStep(n);
         float sc = prevScroll + (scroll - prevScroll) * pt;
         float cx = -170.0F + 120.0F * o;
         float cy = (float)g.guiHeight() / 2.0F;
         float r0 = 110.0F;
         float r1 = 190.0F;
         Matrix4f pose = g.pose().last().pose();
         RenderSystem.enableBlend();
         RenderSystem.disableCull();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         BufferBuilder buf = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

         for (int i = 0; i < n; i++) {
            boolean sel = i == w.selected();
            if (!(Math.cos(Math.toRadians((double)((float)i * step - sc))) < 0.3)) {
               float a0 = (float)i * step - sc - step / 2.0F + 1.0F;
               float a1 = (float)i * step - sc + step / 2.0F - 1.0F;
               int seg = Math.max(2, (int)(step / 6.0F));
               int alpha = (int)(o * (float)(sel ? 200 : 150));
               int cIn = alpha << 24 | (sel ? 4210752 : 0);
               int cOut = (int)((float)alpha * 0.7F) << 24 | (sel ? 6316128 : 0);

               for (int k = 0; k < seg; k++) {
                  double b0 = Math.toRadians((double)(a0 + (a1 - a0) * (float)k / (float)seg));
                  double b1 = Math.toRadians((double)(a0 + (a1 - a0) * (float)(k + 1) / (float)seg));
                  buf.addVertex(pose, cx + (float)Math.cos(b0) * r0, cy + (float)Math.sin(b0) * r0, 0.0F).setColor(cIn);
                  buf.addVertex(pose, cx + (float)Math.cos(b0) * r1, cy + (float)Math.sin(b0) * r1, 0.0F).setColor(cOut);
                  buf.addVertex(pose, cx + (float)Math.cos(b1) * r1, cy + (float)Math.sin(b1) * r1, 0.0F).setColor(cOut);
                  buf.addVertex(pose, cx + (float)Math.cos(b1) * r0, cy + (float)Math.sin(b1) * r0, 0.0F).setColor(cIn);
               }
            }
         }

         MeshData mesh = buf.build();
         if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
         }

         RenderSystem.enableCull();

         for (int ix = 0; ix < n; ix++) {
            Equipment.HudInfo info = w.gadgets().get(ix);
            boolean sel = ix == w.selected();
            double a = Math.toRadians((double)((float)ix * step - sc));
            if (!(Math.cos(a) < 0.3)) {
               float tx = cx + (float)Math.cos(a) * (r0 + r1) / 2.0F;
               float ty = cy + (float)Math.sin(a) * (r0 + r1) / 2.0F;
               int ta = Math.max(4, (int)(o * (float)(sel ? 255 : 160)));
               String name = gadgetName(info.type());
               g.pose().pushPose();
               g.pose().translate(tx, ty, 0.0F);
               g.pose().scale(0.75F, 0.75F, 1.0F);
               g.drawCenteredString(mc.font, name, 0, -10, ta << 24 | 16777215);
               String uses = (info.uses() == 0 ? "\u00a7c" : "\u00a77") + info.uses() + "/" + info.maxUses();
               g.drawCenteredString(mc.font, uses, 0, 1, ta << 24 | 16777215);
               if (info.cooldown() > 0.0F) {
                  g.fill(-18, 12, 18, 14, ta / 2 << 24);
                  g.fill(-18, 12, -18 + (int)(36.0F * (1.0F - info.cooldown())), 14, ta << 24 | 56063);
               }

               g.pose().popPose();
            }
         }
      }
   }
}

package com.hendrilillo.fiskcompat.client.power;

import com.hendrilillo.fiskcompat.power.ShapeShift;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DisguiseScreen extends Screen {
   static final List<String> RECENT = new ArrayList<>();
   private EditBox name;

   public DisguiseScreen() {
      super(Component.translatable("gui.disguise"));
   }

   protected void init() {
      int x = this.width / 2 - 100;
      int y = this.height / 2 - 40;
      this.name = new EditBox(this.font, x, y, 200, 20, Component.literal(""));
      this.name.setMaxLength(16);
      this.name.setFilter(s -> s.matches("[A-Za-z0-9_]*"));
      this.addRenderableWidget(this.name);
      this.setInitialFocus(this.name);
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.disguise.done"), b -> this.done(this.name.getValue())).bounds(x, y + 26, 98, 20).build()
      );
      this.addRenderableWidget(Button.builder(Component.translatable("gui.disguise.cancel"), b -> this.onClose()).bounds(x + 102, y + 26, 98, 20).build());
      int i = 0;

      for (int j = RECENT.size() - 1; j >= 0 && i < 6; i++) {
         String n = RECENT.get(j);
         this.addRenderableWidget(Button.builder(Component.literal(n), b -> this.done(n)).bounds(x + i % 2 * 102, y + 56 + i / 2 * 22, 98, 20).build());
         j--;
      }
   }

   private void done(String n) {
      if (n != null && !n.isBlank() && Minecraft.getInstance().player != null) {
         ShapeShift.startDisguise(Minecraft.getInstance().player, n);
         RECENT.remove(n);
         RECENT.add(n);

         while (RECENT.size() > 10) {
            RECENT.remove(0);
         }
      }

      this.onClose();
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key != 257 && key != 335) {
         return super.keyPressed(key, scan, mods);
      } else {
         this.done(this.name.getValue());
         return true;
      }
   }

   public void render(GuiGraphics g, int mx, int my, float pt) {
      super.render(g, mx, my, pt);
      g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 60, 16777215);
   }

   public boolean isPauseScreen() {
      return false;
   }
}

package com.hendrilillo.fiskcompat.client.fab;

import com.hendrilillo.fiskcompat.content.AlloySmelteryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class AlloySmelteryScreen extends AbstractContainerScreen<AlloySmelteryMenu> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/gui/container/alloy_smeltery.png");

   public AlloySmelteryScreen(AlloySmelteryMenu menu, Inventory inv, Component title) {
      super(menu, inv, title);
      this.imageHeight = 161;
      this.inventoryLabelY = this.imageHeight - 94;
   }

   protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
      g.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
      g.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
   }

   protected void renderBg(GuiGraphics g, float pt, int mouseX, int mouseY) {
      g.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
      int burn = ((AlloySmelteryMenu)this.menu).burnTime();
      if (burn > 0 && burn < 200) {
         int i = burn * 13 / 200;
         g.blit(TEXTURE, this.leftPos + 85, this.topPos + 46 + 12 - i, 176, 12 - i, 14, i + 1);
      }

      int fuel = ((AlloySmelteryMenu)this.menu).fuelAmount();
      if (fuel > 0) {
         int i = fuel * 17 / 8;
         g.blit(TEXTURE, this.leftPos + 83, this.topPos + 63, 176, 14, i + 1, 6);
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
      super.render(g, mouseX, mouseY, pt);
      this.renderTooltip(g, mouseX, mouseY);
   }
}

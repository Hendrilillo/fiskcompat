package com.hendrilillo.fiskcompat.client.fab;

import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.SuitDriveItem;
import com.hendrilillo.fiskcompat.fab.Fab;
import com.hendrilillo.fiskcompat.fab.FabNet;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.pack.PackLang;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class SuitDownloadScreen extends Screen {
   private static final int LIST_W = 180;
   private static final int LIST_H = 164;
   private static final int ROW = 20;
   private final List<String> selected = new ArrayList<>();
   private final List<String> available = new ArrayList<>();
   private EditBox search;
   private int scrollLeft;
   private int scrollRight;

   public SuitDownloadScreen() {
      super(Component.translatable("gui.fiskcompat.download.title"));
      ItemStack drive = drive();
      if (!drive.isEmpty()) {
         for (String s : SuitDriveItem.suits(drive)) {
            if (Fab.client.isSuitUnlocked(s)) {
               this.selected.add(s);
            }
         }
      }
   }

   private static ItemStack drive() {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p == null) {
         return ItemStack.EMPTY;
      } else {
         for (InteractionHand h : InteractionHand.values()) {
            ItemStack s = p.getItemInHand(h);
            if (s.is((Item)FiskContent.SUIT_DATA_DRIVE.get())) {
               return s;
            }
         }

         return ItemStack.EMPTY;
      }
   }

   private int leftX() {
      return this.width / 2 - 180 - 6;
   }

   private int rightX() {
      return this.width / 2 + 6;
   }

   private int topY() {
      return (this.height - 164) / 2;
   }

   protected void init() {
      String prev = this.search == null ? "" : this.search.getValue();
      this.search = new EditBox(this.font, this.leftX(), this.topY() - 18, 180, 14, Component.translatable("gui.fiskcompat.database.search"));
      this.search.setHint(Component.translatable("gui.fiskcompat.database.search").withStyle(ChatFormatting.DARK_GRAY));
      this.search.setValue(prev);
      this.search.setResponder(s -> this.refresh());
      this.addRenderableWidget(this.search);
      this.addRenderableWidget(Button.builder(Component.translatable("gui.fiskcompat.download.save"), b -> {
         PacketDistributor.sendToServer(new FabNet.Download(List.copyOf(this.selected)), new CustomPacketPayload[0]);
         this.onClose();
      }).bounds(this.width / 2 - 60, this.topY() + 164 + 8, 120, 20).build());
      this.refresh();
   }

   private void refresh() {
      this.available.clear();
      String s = this.search == null ? "" : this.search.getValue().trim().toLowerCase(Locale.ROOT);

      for (String id : Fab.client.unlockedSuits()) {
         if (!this.selected.contains(id)) {
            HeroDefinition h = HeroRegistry.get(id);
            if (h != null && (s.isEmpty() || name(id).toLowerCase(Locale.ROOT).contains(s) || id.contains(s))) {
               this.available.add(id);
            }
         }
      }

      this.available.sort(Comparator.comparing(SuitDownloadScreen::name));
      this.scrollLeft = Mth.clamp(this.scrollLeft, 0, Math.max(0, this.available.size() - 8));
   }

   private static String name(String id) {
      HeroDefinition h = HeroRegistry.get(id);
      return h == null ? id : PackLang.get(h.name());
   }

   private static ItemStack icon(String id) {
      for (int i : new int[]{1, 0, 2, 3}) {
         ItemStack s = ModItems.suitItems()[i].create(id);
         if (!s.isEmpty()) {
            return s;
         }
      }

      return ItemStack.EMPTY;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
      super.render(g, mouseX, mouseY, pt);
      g.drawCenteredString(this.font, this.title, this.width / 2, this.topY() - 46, 16777215);
      this.drawList(g, this.leftX(), Component.translatable("gui.fiskcompat.download.unlocked"), this.available, this.scrollLeft, mouseX, mouseY);
      this.drawList(g, this.rightX(), Component.translatable("gui.fiskcompat.download.selected"), this.selected, this.scrollRight, mouseX, mouseY);
      if (this.available.isEmpty() && this.selected.isEmpty()) {
         g.drawCenteredString(this.font, Component.translatable("gui.fiskcompat.download.none"), this.leftX() + 90, this.topY() + 20, 10526880);
      }
   }

   private void drawList(GuiGraphics g, int x, Component label, List<String> list, int scroll, int mouseX, int mouseY) {
      int y = this.topY();
      g.drawString(this.font, label, x, y - 30, 12632256);
      g.fill(x - 1, y - 1, x + 180 + 1, y + 164 + 1, -11513776);
      g.fill(x, y, x + 180, y + 164, -15724528);
      g.enableScissor(x, y, x + 180, y + 164);

      for (int i = scroll; i < list.size(); i++) {
         int ry = y + (i - scroll) * 20;
         if (ry > y + 164) {
            break;
         }

         boolean hover = mouseX >= x && mouseX < x + 180 && mouseY >= ry && mouseY < ry + 20 && mouseY < y + 164;
         if (hover) {
            g.fill(x, ry, x + 180, ry + 20, -13617088);
         }

         g.renderItem(icon(list.get(i)), x + 2, ry + 2);
         g.drawString(this.font, this.font.plainSubstrByWidth(name(list.get(i)), 156), x + 22, ry + 6, 16777215);
      }

      g.disableScissor();
   }

   private int rowAt(int x, List<String> list, int scroll, double mx, double my) {
      int y = this.topY();
      if (!(mx < (double)x) && !(mx >= (double)(x + 180)) && !(my < (double)y) && !(my >= (double)(y + 164))) {
         int i = (int)((my - (double)y) / 20.0) + scroll;
         return i < list.size() ? i : -1;
      } else {
         return -1;
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (super.mouseClicked(mx, my, button)) {
         return true;
      } else {
         int i = this.rowAt(this.leftX(), this.available, this.scrollLeft, mx, my);
         if (i >= 0 && this.selected.size() < 8) {
            this.selected.add(this.available.get(i));
            this.refresh();
            return true;
         } else {
            i = this.rowAt(this.rightX(), this.selected, this.scrollRight, mx, my);
            if (i >= 0) {
               this.selected.remove(i);
               this.refresh();
               return true;
            } else {
               return false;
            }
         }
      }
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      int d = sy > 0.0 ? -1 : 1;
      if (mx < (double)this.width / 2.0) {
         this.scrollLeft = Mth.clamp(this.scrollLeft + d, 0, Math.max(0, this.available.size() - 8));
      } else {
         this.scrollRight = Mth.clamp(this.scrollRight + d, 0, Math.max(0, this.selected.size() - 8));
      }

      return true;
   }

   public void removed() {
      SuitDatabaseOpen.close();
      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }
}

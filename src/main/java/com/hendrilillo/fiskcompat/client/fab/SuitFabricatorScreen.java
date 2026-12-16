package com.hendrilillo.fiskcompat.client.fab;

import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.SuitDriveItem;
import com.hendrilillo.fiskcompat.content.SuitFabricatorBlockEntity;
import com.hendrilillo.fiskcompat.content.SuitFabricatorMenu;
import com.hendrilillo.fiskcompat.fab.FabRegistry;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.pack.PackLang;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class SuitFabricatorScreen extends AbstractContainerScreen<SuitFabricatorMenu> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/gui/container/suit_fabricator.png");
   private static final int PRINT_X = 92;
   private static final int PRINT_Y = 73;
   private static final int PRINT_W = 72;
   private static final int PRINT_H = 15;
   private ArmorStand preview;
   private String previewHero;
   private List<Component> hoverMissing;

   public SuitFabricatorScreen(SuitFabricatorMenu menu, Inventory inv, Component title) {
      super(menu, inv, title);
      this.imageHeight = 182;
      this.inventoryLabelY = this.imageHeight - 94;
   }

   private SuitFabricatorBlockEntity be() {
      return ((SuitFabricatorMenu)this.menu).be;
   }

   private HeroDefinition result() {
      return this.be() == null ? null : this.be().result();
   }

   private boolean isCosmic() {
      return this.be() != null && this.be().isCosmic();
   }

   private boolean canPrint() {
      return this.be() != null && !((SuitFabricatorMenu)this.menu).printing() && this.be().canPrint();
   }

   private boolean in(int mx, int my, int x, int y, int w, int h) {
      return mx >= this.leftPos + x && my >= this.topPos + y && mx < this.leftPos + x + w && my < this.topPos + y + h;
   }

   protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
      g.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
      g.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
   }

   protected void renderBg(GuiGraphics g, float pt, int mouseX, int mouseY) {
      g.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
      SuitFabricatorBlockEntity be = this.be();
      boolean done = be != null && be.hasFinishedOutput();
      if (((SuitFabricatorMenu)this.menu).printing() || done) {
         int w = ((SuitFabricatorMenu)this.menu).printing() ? Math.min(110, 110 * ((SuitFabricatorMenu)this.menu).printTime() / 1200) : 110;
         if (w > 0) {
            g.blit(TEXTURE, this.leftPos + 53, this.topPos + 60, 0, 182 + (this.isCosmic() ? 6 : 0), w, 6);
         }
      }

      boolean active = this.canPrint();
      boolean hover = active && this.in(mouseX, mouseY, 92, 73, 72, 15);
      g.blit(TEXTURE, this.leftPos + 92, this.topPos + 73, 176, (active ? (hover ? 2 : 1) : 0) * 15, 72, 15);
      Component label = Component.translatable("gui.fiskcompat.fabricator.print");
      g.drawString(
         this.font, label, this.leftPos + 92 + (72 - this.font.width(label)) / 2, this.topPos + 73 + 4, !active ? 9539985 : (hover ? 16777120 : 6842472), false
      );
      HeroDefinition hero = this.result();
      if (hero != null) {
         FabRegistry.Recipe recipe = FabRegistry.recipe(hero.id());
         if (recipe != null && recipe.cosmic() && !this.isCosmic()) {
            g.blit(TEXTURE, this.leftPos + 17, this.topPos + 28, 176, 45, 26, 26);
         } else {
            this.renderPreview(g, hero, pt);
         }
      }
   }

   private void renderPreview(GuiGraphics g, HeroDefinition hero, float pt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (this.preview == null || !hero.id().equals(this.previewHero)) {
            this.preview = new ArmorStand(mc.level, 0.0, 0.0, 0.0);
            this.preview.setInvisible(true);
            this.preview.setShowArms(true);
            this.preview.setNoBasePlate(true);
            SuitItem[] pieces = ModItems.suitItems();
            EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

            for (int i = 0; i < 4; i++) {
               this.preview.setItemSlot(slots[i], pieces[i].create(hero.id()));
            }

            this.previewHero = hero.id();
         }

         float angle = ((float)mc.player.tickCount + pt) * 2.0F;
         this.preview.yBodyRot = angle;
         this.preview.setYRot(angle);
         this.preview.yHeadRot = angle;
         this.preview.yHeadRotO = angle;
         int x0 = this.leftPos + 13;
         int y0 = this.topPos + 18;
         int x1 = this.leftPos + 47;
         int y1 = this.topPos + 64;
         g.enableScissor(x0, y0, x1, y1);
         Quaternionf q = new Quaternionf().rotateZ((float) Math.PI).mul(new Quaternionf().rotateX((float)Math.toRadians(-10.0)));
         InventoryScreen.renderEntityInInventory(
            g, (float)(this.leftPos + 30), (float)(this.topPos + 62), 22.0F, new Vector3f(0.0F, 0.0F, 0.0F), q, null, this.preview
         );
         g.disableScissor();
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
      super.render(g, mouseX, mouseY, pt);
      this.hoverMissing = null;
      this.renderGhosts(g, mouseX, mouseY);
      if (this.hoverMissing != null) {
         g.renderComponentTooltip(this.font, this.hoverMissing, mouseX, mouseY);
      } else {
         this.renderInfoTooltips(g, mouseX, mouseY);
         this.renderTooltip(g, mouseX, mouseY);
      }
   }

   private void renderGhosts(GuiGraphics g, int mouseX, int mouseY) {
      HeroDefinition hero = this.result();
      if (hero != null) {
         ItemStack core = ModItems.suitItems()[1].create(hero.id());
         if (core.isEmpty()) {
            core = ModItems.suitItems()[0].create(hero.id());
         }

         boolean hoverDrive = !((SuitFabricatorMenu)this.menu).printing() && this.in(mouseX, mouseY, 30, 65, 18, 18);
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 200.0F);
         if (!hoverDrive) {
            g.setColor(1.0F, 1.0F, 1.0F, 0.5F);
         }

         g.renderItem(core, this.leftPos + 31, this.topPos + 66);
         g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         g.pose().popPose();
         FabRegistry.Recipe recipe = FabRegistry.recipe(hero.id());
         if (recipe != null && this.be() != null) {
            int[] missing = this.be().missing(recipe);
            List<ItemStack> list = new ArrayList<>();

            for (int i = 0; i < missing.length; i++) {
               if (missing[i] > 0) {
                  list.add(recipe.items().get(i).ref().display(missing[i]));
               }
            }

            list.sort(Comparator.comparingInt(s -> -s.getCount()));
            int index = 0;

            for (int ix = 0; ix < 10 && index < list.size(); ix++) {
               Slot slot = (Slot)((SuitFabricatorMenu)this.menu).slots.get(ix);
               if (!slot.hasItem()) {
                  ItemStack want = list.get(index);
                  int n = Math.min(64, want.getCount());
                  ItemStack show = want.copyWithCount(1);
                  this.drawMissing(g, show, n, slot.x, slot.y, mouseX, mouseY);
                  want.shrink(n);
                  if (want.isEmpty()) {
                     index++;
                  }
               }
            }

            Slot coreSlot = (Slot)((SuitFabricatorMenu)this.menu).slots.get(11);
            if (!coreSlot.hasItem()) {
               this.drawMissing(g, new ItemStack((ItemLike)FiskContent.SUIT_CORE.get()), 1, coreSlot.x, coreSlot.y, mouseX, mouseY);
            }
         }
      }
   }

   private void drawMissing(GuiGraphics g, ItemStack stack, int count, int x, int y, int mouseX, int mouseY) {
      int sx = this.leftPos + x;
      int sy = this.topPos + y;
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 100.0F);
      g.fill(sx, sy, sx + 16, sy + 16, 1442775040);
      g.setColor(1.0F, 1.0F, 1.0F, 0.6F);
      g.renderFakeItem(stack, sx, sy);
      g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
      g.pose().translate(0.0F, 0.0F, 200.0F);
      String s = String.valueOf(count);
      g.drawString(this.font, s, sx + 17 - this.font.width(s), sy + 9, 16777215, true);
      g.pose().popPose();
      if (mouseX >= sx - 1 && mouseY >= sy - 1 && mouseX < sx + 17 && mouseY < sy + 17) {
         this.hoverMissing = List.of(stack.getHoverName(), Component.translatable("gui.fiskcompat.fabricator.missing").withStyle(ChatFormatting.RED));
      }
   }

   private void renderInfoTooltips(GuiGraphics g, int mouseX, int mouseY) {
      HeroDefinition hero = this.result();
      ItemStack drive = this.be() == null ? ItemStack.EMPTY : this.be().getItem(10);
      FabRegistry.Recipe recipe = hero == null ? null : FabRegistry.recipe(hero.id());
      if (this.in(mouseX, mouseY, 12, 17, 36, 48)) {
         if (drive.isEmpty()) {
            g.renderTooltip(this.font, Component.translatable("gui.fiskcompat.fabricator.no_drive").withStyle(ChatFormatting.RED), mouseX, mouseY);
            return;
         }

         if (hero != null && recipe == null) {
            g.renderTooltip(this.font, Component.translatable("gui.fiskcompat.fabricator.no_recipe").withStyle(ChatFormatting.RED), mouseX, mouseY);
            return;
         }

         if (recipe != null && recipe.cosmic() && !this.isCosmic()) {
            List<FormattedCharSequence> lines = this.font
               .split(Component.translatable("gui.fiskcompat.fabricator.not_cosmic").withStyle(ChatFormatting.RED), 180);
            g.renderTooltip(this.font, lines, mouseX, mouseY);
            return;
         }
      }

      boolean done = this.be() != null && this.be().hasFinishedOutput();
      if ((((SuitFabricatorMenu)this.menu).printing() || done) && this.in(mouseX, mouseY, 52, 59, 112, 8)) {
         int pct = ((SuitFabricatorMenu)this.menu).printing() ? Math.min(100, ((SuitFabricatorMenu)this.menu).printTime() * 100 / 1200) : 100;
         g.renderComponentTooltip(
            this.font,
            List.of(
               Component.translatable("gui.fiskcompat.fabricator." + (((SuitFabricatorMenu)this.menu).printing() ? "printing" : "printed")),
               Component.literal(pct + "%")
            ),
            mouseX,
            mouseY
         );
      } else if (!((SuitFabricatorMenu)this.menu).printing() && hero != null) {
         if (recipe != null && this.in(mouseX, mouseY, 92, 73, 72, 15)) {
            List<Component> list = new ArrayList<>();

            for (FabRegistry.Entry e : recipe.items()) {
               list.add(Component.literal("\u00a7e" + e.count() + "\u00a77x \u00a7r").append(e.ref().display(1).getHoverName()));
            }

            g.renderComponentTooltip(this.font, list, mouseX, mouseY);
         } else if (this.in(mouseX, mouseY, 30, 65, 18, 18)) {
            int n = SuitDriveItem.heroes(drive).size();
            int i = n == 0 ? 0 : Math.abs(SuitDriveItem.index(drive)) % n + 1;
            g.renderComponentTooltip(
               this.font,
               List.of(
                  Component.literal(PackLang.get(hero.name())),
                  Component.translatable("gui.fiskcompat.fabricator.slot", new Object[]{i, n}).withStyle(ChatFormatting.GRAY)
               ),
               mouseX,
               mouseY
            );
         }
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (button == 0 && !((SuitFabricatorMenu)this.menu).printing()) {
         if (this.canPrint() && this.in((int)mx, (int)my, 92, 73, 72, 15)) {
            this.click(0);
            return true;
         }

         if (this.result() != null && this.in((int)mx, (int)my, 30, 65, 18, 18)) {
            this.click(1);
            return true;
         }
      }

      return super.mouseClicked(mx, my, button);
   }

   private void click(int id) {
      Minecraft mc = Minecraft.getInstance();
      mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      if (mc.gameMode != null) {
         mc.gameMode.handleInventoryButtonClick(((SuitFabricatorMenu)this.menu).containerId, id);
      }
   }
}

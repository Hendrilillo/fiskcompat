package com.hendrilillo.fiskcompat.client.packs;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.ObjectSelectionList.Entry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

public class HeroPacksScreen extends Screen {
   private static final ResourceLocation DEFAULT_ICON = ResourceLocation.withDefaultNamespace("textures/misc/unknown_pack.png");
   private static final ResourceLocation SELECT = ResourceLocation.withDefaultNamespace("transferable_list/select");
   private static final ResourceLocation SELECT_HL = ResourceLocation.withDefaultNamespace("transferable_list/select_highlighted");
   private static final ResourceLocation UNSELECT = ResourceLocation.withDefaultNamespace("transferable_list/unselect");
   private static final ResourceLocation UNSELECT_HL = ResourceLocation.withDefaultNamespace("transferable_list/unselect_highlighted");
   static boolean changed;
   private final Screen parent;
   private Button baseButton;
   private HeroPacksScreen.PackList available;
   private HeroPacksScreen.PackList enabled;
   private final Map<Path, ResourceLocation> icons = new HashMap<>();
   private final List<DynamicTexture> textures = new ArrayList<>();
   private Component status = Component.empty();
   private int statusColor = 10526880;
   private List<PackInstaller.Entry> entries = List.of();
   private Set<String> duplicates = Set.of();

   public HeroPacksScreen(Screen parent) {
      super(Component.translatable("gui.fiskcompat.heropacks.title"));
      this.parent = parent;
   }

   private boolean inWorld() {
      return Minecraft.getInstance().level != null;
   }

   protected void init() {
      int listW = Math.min(200, this.width / 2 - 12);
      int top = 32;
      int bottom = this.height - 58;
      this.available = new HeroPacksScreen.PackList(false, listW, bottom - top, top, Component.translatable("gui.fiskcompat.heropacks.available"));
      this.available.setX(this.width / 2 - 4 - listW);
      this.enabled = new HeroPacksScreen.PackList(true, listW, bottom - top, top, Component.translatable("gui.fiskcompat.heropacks.enabled"));
      this.enabled.setX(this.width / 2 + 4);
      this.addRenderableWidget(this.available);
      this.addRenderableWidget(this.enabled);
      int bw = 76;
      int y = this.height - 50;
      int x0 = this.width / 2 - (bw * 4 + 12) / 2;
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.fiskcompat.heropacks.folder"), b -> this.openFolder()).bounds(x0, y, bw, 20).build()
      );
      Button url = (Button)this.addRenderableWidget(
         Button.builder(Component.translatable("gui.fiskcompat.heropacks.url"), b -> this.minecraft.setScreen(new UrlInstallScreen(this)))
            .bounds(x0 + bw + 4, y, bw, 20)
            .build()
      );
      url.active = !this.inWorld();
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.fiskcompat.report.button"), b -> this.minecraft.setScreen(new ReportScreen(this)))
            .bounds(x0 + (bw + 4) * 2, y, bw, 20)
            .build()
      );
      this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose()).bounds(x0 + (bw + 4) * 3, y, bw, 20).build());
      if (PackInstaller.scan().stream().noneMatch(PackInstaller.Entry::isBase) && !this.inWorld()) {
         // Falta el pack base de Fisk (no se pudo descargar al arrancar): botón para volver a intentarlo
         this.baseButton = (Button)this.addRenderableWidget(
            Button.builder(Component.translatable("gui.fiskcompat.heropacks.base_download"), b -> this.downloadBase())
               .bounds(this.width / 2 - 120, this.height - 27, 240, 20)
               .build()
         );
      }
      this.refresh();
   }

   void refresh() {
      this.entries = PackInstaller.scan();
      Map<String, Integer> count = new HashMap<>();

      for (PackInstaller.Entry e : this.entries) {
         if (e.enabled()) {
            count.merge(e.domain(), 1, Integer::sum);
         }
      }

      Set<String> dup = new HashSet<>();
      count.forEach((d, n) -> {
         if (n > 1) {
            dup.add(d);
         }
      });
      this.duplicates = dup;
      this.available.fill(this.entries.stream().filter(ex -> !ex.enabled()).toList());
      this.enabled.fill(this.entries.stream().filter(PackInstaller.Entry::enabled).toList());
   }

   void setStatus(Component c, int color) {
      this.status = c;
      this.statusColor = color;
   }

   static void releaseFiles() {
      if (!changed) {
         HeroPackManager.closeAll();
         changed = true;
      }
   }

   private void toggle(PackInstaller.Entry e) {
      if (this.inWorld()) {
         this.setStatus(Component.translatable("gui.fiskcompat.heropacks.in_world"), 16733525);
      } else {
         try {
            releaseFiles();
            PackInstaller.setEnabled(e, !e.enabled());
            this.setStatus(
               Component.translatable(
                  e.enabled() ? "gui.fiskcompat.heropacks.disabled_one" : "gui.fiskcompat.heropacks.enabled_one", new Object[]{plain(e.name())}
               ),
               5635925
            );
         } catch (Exception var3) {
            FiskCompat.LOGGER.error("No se pudo mover el heropack {}", e.file(), var3);
            this.setStatus(Component.translatable("gui.fiskcompat.heropacks.error", new Object[]{var3.getMessage()}), 16733525);
         }

         this.refresh();
      }
   }

   static String plain(String s) {
      return colors(s).replaceAll("§.", "");
   }

   static String colors(String s) {
      return s.replaceAll("&([0-9a-fk-orA-FK-OR])", "§$1");
   }

   public void onFilesDrop(List<Path> files) {
      if (this.inWorld()) {
         this.setStatus(Component.translatable("gui.fiskcompat.heropacks.in_world"), 16733525);
      } else {
         List<String> ok = new ArrayList<>();
         List<String> bad = new ArrayList<>();

         for (Path f : files) {
            try {
               releaseFiles();
               PackInstaller.Installed r = PackInstaller.install(f, false);
               ok.add(plain(r.entry().name()));
            } catch (Exception var7) {
               FiskCompat.LOGGER.warn("No se pudo instalar {}: {}", f, var7.toString());
               bad.add(f.getFileName().toString());
            }
         }

         if (!bad.isEmpty()) {
            this.setStatus(Component.translatable("gui.fiskcompat.heropacks.not_pack", new Object[]{String.join(", ", bad)}), 16733525);
         } else if (!ok.isEmpty()) {
            this.setStatus(Component.translatable("gui.fiskcompat.heropacks.installed", new Object[]{String.join(", ", ok)}), 5635925);
         }

         this.refresh();
      }
   }

   private void downloadBase() {
      this.baseButton.active = false;
      this.baseButton.setMessage(Component.translatable("gui.fiskcompat.heropacks.url.downloading"));
      releaseFiles();
      java.util.concurrent.CompletableFuture.runAsync(() -> {
         String error = null;

         try {
            com.hendrilillo.fiskcompat.pack.FiskBase.download(net.neoforged.fml.loading.FMLPaths.GAMEDIR.get());
         } catch (Throwable var3) {
            error = var3.getMessage() == null ? var3.toString() : var3.getMessage();
         }

         String err = error;
         Minecraft.getInstance().execute(() -> {
            if (err == null) {
               this.removeWidget(this.baseButton);
               this.setStatus(Component.translatable("gui.fiskcompat.heropacks.base_done"), 5635925);
               this.refresh();
            } else {
               this.baseButton.active = true;
               this.baseButton.setMessage(Component.translatable("gui.fiskcompat.heropacks.base_failed", new Object[]{err}));
            }
         });
      });
   }

   private void openFolder() {
      try {
         Files.createDirectories(PackInstaller.packDir());
      } catch (Exception var2) {
      }

      Util.getPlatform().openPath(PackInstaller.packDir());
   }

   public void onClose() {
      if (changed) {
         changed = false;
         reload(this.minecraft, this.parent);
      } else {
         this.minecraft.setScreen(this.parent);
      }
   }

   public static void reload(Minecraft mc, Screen next) {
      FiskCompat.reloadHeroPacks();
      ClientHeroes.clear();
      mc.setScreen(next);
      mc.reloadResourcePacks();
   }

   public void removed() {
      for (DynamicTexture t : this.textures) {
         t.close();
      }

      this.textures.clear();
      this.icons.values().forEach(rl -> Minecraft.getInstance().getTextureManager().release(rl));
      this.icons.clear();
   }

   private ResourceLocation icon(PackInstaller.Entry e) {
      return e.icon() == null
         ? DEFAULT_ICON
         : this.icons
            .computeIfAbsent(
               e.file(),
               p -> {
                  try {
                     NativeImage img = NativeImage.read(new ByteArrayInputStream(e.icon()));
                     DynamicTexture t = new DynamicTexture(img);
                     this.textures.add(t);
                     ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(
                        "fiskcompat", "heropack_icon/" + Integer.toHexString(p.toString().hashCode()) + "_" + this.icons.size()
                     );
                     Minecraft.getInstance().getTextureManager().register(rl, t);
                     return rl;
                  } catch (Exception var6) {
                     return DEFAULT_ICON;
                  }
               }
            );
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
      super.render(g, mouseX, mouseY, pt);
      g.drawCenteredString(this.font, this.title, this.width / 2, 8, 16777215);
      g.drawCenteredString(this.font, Component.translatable("gui.fiskcompat.heropacks.drop").withStyle(ChatFormatting.GRAY), this.width / 2, 20, 8421504);
      g.drawCenteredString(this.font, this.status, this.width / 2, this.height - 24, this.statusColor);
      if (changed) {
         g.drawCenteredString(this.font, Component.translatable("gui.fiskcompat.heropacks.reload_hint"), this.width / 2, this.height - 13, 16777045);
      }
   }

   public void toggleForTest(String domain) {
      for (PackInstaller.Entry e : this.entries) {
         if (e.domain().equals(domain)) {
            this.toggle(e);
            return;
         }
      }
   }

   class PackList extends ObjectSelectionList<HeroPacksScreen.PackList.Row> {
      private final boolean enabledSide;
      private final Component header;

      PackList(boolean enabledSide, int w, int h, int top, Component header) {
         super(HeroPacksScreen.this.minecraft, w, h, top, 36);
         this.setRenderHeader(true, 13);
         this.enabledSide = enabledSide;
         this.header = header;
      }

      void fill(List<PackInstaller.Entry> list) {
         HeroPacksScreen.PackList.Row sel = (HeroPacksScreen.PackList.Row)this.getSelected();
         Path selPath = sel == null ? null : sel.entry.file().getFileName();
         this.clearEntries();

         for (PackInstaller.Entry e : list) {
            HeroPacksScreen.PackList.Row r = new HeroPacksScreen.PackList.Row(e);
            this.addEntry(r);
            if (selPath != null && e.file().getFileName().equals(selPath)) {
               this.setSelected(r);
            }
         }

         this.setScrollAmount(this.getScrollAmount());
      }

      protected void renderHeader(GuiGraphics g, int x, int y) {
         Component c = Component.empty().append(this.header).withStyle(new ChatFormatting[]{ChatFormatting.UNDERLINE, ChatFormatting.BOLD});
         g.drawString(HeroPacksScreen.this.font, c, x + this.width / 2 - HeroPacksScreen.this.font.width(c) / 2, Math.min(this.getY() + 3, y), 16777215, false);
      }

      public int getRowWidth() {
         return this.width;
      }

      protected int getScrollbarPosition() {
         return this.getRight() - 6;
      }

      class Row extends Entry<HeroPacksScreen.PackList.Row> {
         final PackInstaller.Entry entry;
         private long lastClick;

         Row(PackInstaller.Entry entry) {
            this.entry = entry;
         }

         public Component getNarration() {
            return Component.literal(HeroPacksScreen.plain(this.entry.name()));
         }

         public void render(GuiGraphics g, int index, int top, int left, int w, int h, int mouseX, int mouseY, boolean hovered, float pt) {
            boolean dup = PackList.this.enabledSide && HeroPacksScreen.this.duplicates.contains(this.entry.domain());
            g.blit(HeroPacksScreen.this.icon(this.entry), left, top, 0.0F, 0.0F, 32, 32, 32, 32);
            int textW = w - 32 - 10;
            FormattedCharSequence name = this.trim(HeroPacksScreen.colors(this.entry.name()), textW);
            g.drawString(HeroPacksScreen.this.font, name, left + 32 + 2, top + 1, dup ? 16733525 : 16777215);
            String desc = this.entry.description().isEmpty() ? this.entry.domain() : this.entry.description();
            List<FormattedCharSequence> lines = HeroPacksScreen.this.font.split(FormattedText.of(desc), textW);

            for (int i = 0; i < Math.min(2, lines.size()); i++) {
               g.drawString(HeroPacksScreen.this.font, lines.get(i), left + 32 + 2, top + 12 + 10 * i, 8421504);
            }

            boolean overIcon = mouseX >= left && mouseX < left + 32 && mouseY >= top && mouseY < top + 32;
            if (hovered && !HeroPacksScreen.this.inWorld()) {
               g.fill(left, top, left + 32, top + 32, -1601138544);
               g.blitSprite(
                  PackList.this.enabledSide
                     ? (overIcon ? HeroPacksScreen.UNSELECT_HL : HeroPacksScreen.UNSELECT)
                     : (overIcon ? HeroPacksScreen.SELECT_HL : HeroPacksScreen.SELECT),
                  left,
                  top,
                  32,
                  32
               );
            }

            if (hovered) {
               List<Component> tip = new ArrayList<>();
               tip.add(Component.literal(HeroPacksScreen.colors(this.entry.name())));
               if (!this.entry.description().isEmpty()) {
                  tip.add(Component.literal(this.entry.description()).withStyle(ChatFormatting.GRAY));
               }

               tip.add(Component.translatable("gui.fiskcompat.heropacks.domain", new Object[]{this.entry.domain()}).withStyle(ChatFormatting.DARK_GRAY));
               int fixedN = com.hendrilillo.fiskcompat.js.AutoFix.count(this.entry.domain(), true);
               int pendingN = com.hendrilillo.fiskcompat.js.AutoFix.count(this.entry.domain(), false);
               if (fixedN + pendingN > 0) {
                  tip.add(Component.translatable("gui.fiskcompat.heropacks.fixes", new Object[]{fixedN, pendingN}).withStyle(pendingN > 0 ? ChatFormatting.GOLD : ChatFormatting.GREEN));
               }
               if (!this.entry.version().isEmpty()) {
                  tip.add(Component.translatable("gui.fiskcompat.heropacks.version", new Object[]{this.entry.version()}).withStyle(ChatFormatting.DARK_GRAY));
               }

               tip.add(Component.literal(this.entry.fileName()).withStyle(ChatFormatting.DARK_GRAY));
               if (this.entry.isBase()) {
                  tip.add(Component.translatable("gui.fiskcompat.heropacks.base").withStyle(ChatFormatting.YELLOW));
               }

               if (dup) {
                  tip.add(Component.translatable("gui.fiskcompat.heropacks.duplicate").withStyle(ChatFormatting.RED));
               }

               HeroPacksScreen.this.setTooltipForNextRenderPass(tip.stream().map(Component::getVisualOrderText).toList());
            }
         }

         private FormattedCharSequence trim(String s, int w) {
            Component c = Component.literal(s);
            if (HeroPacksScreen.this.font.width(c) <= w) {
               return c.getVisualOrderText();
            } else {
               FormattedText t = HeroPacksScreen.this.font.substrByWidth(c, w - HeroPacksScreen.this.font.width("..."));
               return Language.getInstance().getVisualOrder(FormattedText.composite(new FormattedText[]{t, FormattedText.of("...")}));
            }
         }

         public boolean mouseClicked(double mx, double my, int button) {
            PackList.this.setSelected(this);
            int left = PackList.this.getRowLeft();
            long now = Util.getMillis();
            boolean dbl = now - this.lastClick < 250L;
            this.lastClick = now;
            if (!(mx - (double)left < 32.0) && !dbl) {
               return true;
            } else {
               HeroPacksScreen.this.toggle(this.entry);
               return true;
            }
         }
      }
   }
}

package com.hendrilillo.fiskcompat.client.packs;

import com.hendrilillo.fiskcompat.FiskCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class UrlInstallScreen extends Screen {
   private final HeroPacksScreen parent;
   private EditBox url;
   private Button download;
   private Button cancel;
   private volatile float progress = -2.0F;
   private volatile Component message = Component.empty();
   private volatile int messageColor = 10526880;
   private volatile boolean busy;
   private MultiLineLabel help = MultiLineLabel.EMPTY;

   public UrlInstallScreen(HeroPacksScreen parent) {
      super(Component.translatable("gui.fiskcompat.heropacks.url.title"));
      this.parent = parent;
   }

   protected void init() {
      String old = this.url == null ? "" : this.url.getValue();
      this.url = new EditBox(this.font, this.width / 2 - 150, this.height / 2 - 20, 300, 20, Component.translatable("gui.fiskcompat.heropacks.url.field"));
      this.url.setMaxLength(2048);
      this.url.setValue(old);
      this.url.setHint(Component.literal("https://.../heropack.zip"));
      this.addRenderableWidget(this.url);
      this.setInitialFocus(this.url);
      this.download = (Button)this.addRenderableWidget(
         Button.builder(Component.translatable("gui.fiskcompat.heropacks.url.download"), b -> this.start())
            .bounds(this.width / 2 - 152, this.height / 2 + 10, 148, 20)
            .build()
      );
      this.cancel = (Button)this.addRenderableWidget(
         Button.builder(Component.translatable("gui.cancel"), b -> this.onClose()).bounds(this.width / 2 + 4, this.height / 2 + 10, 148, 20).build()
      );
      this.help = MultiLineLabel.create(this.font, Component.translatable("gui.fiskcompat.heropacks.url.help"), 300);
   }

   private void start() {
      String u = this.url.getValue().trim();
      if (!u.isEmpty() && !this.busy) {
         this.busy = true;
         this.progress = -1.0F;
         this.message = Component.translatable("gui.fiskcompat.heropacks.url.downloading");
         this.messageColor = 16777045;
         HeroPacksScreen.releaseFiles();
         PackInstaller.download(u, p -> this.progress = p)
            .whenComplete(
               (r, ex) -> Minecraft.getInstance()
                     .execute(
                        () -> {
                           this.busy = false;
                           this.progress = -2.0F;
                           if (ex != null) {
                              Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                              FiskCompat.LOGGER.warn("No se pudo descargar el heropack de {}: {}", u, c.toString());
                              String why = c.getMessage() == null ? c.toString() : c.getMessage();

                              this.message = switch (why) {
                                 case "no_heropack" -> Component.translatable("gui.fiskcompat.heropacks.url.not_pack");
                                 case "html" -> Component.translatable("gui.fiskcompat.heropacks.url.html");
                                 default -> Component.translatable("gui.fiskcompat.heropacks.url.failed", new Object[]{why});
                              };
                              this.messageColor = 16733525;
                           } else {
                              String name = HeroPacksScreen.plain(r.entry().name());
                              Component status = r.replaced().isEmpty()
                                 ? Component.translatable("gui.fiskcompat.heropacks.installed", new Object[]{name})
                                 : Component.translatable("gui.fiskcompat.heropacks.updated", new Object[]{name});
                              this.parent.setStatus(status, 5635925);
                              this.minecraft.setScreen(this.parent);
                           }
                        }
                     )
            );
      }
   }

   public void tick() {
      this.download.active = !this.busy && !this.url.getValue().isBlank();
      this.url.setEditable(!this.busy);
   }

   public void onClose() {
      if (!this.busy) {
         this.minecraft.setScreen(this.parent);
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
      super.render(g, mouseX, mouseY, pt);
      g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 70, 16777215);
      this.help.renderCentered(g, this.width / 2, this.height / 2 - 55, 10, 10526880);
      Component m = this.message;
      if (this.busy && this.progress >= 0.0F) {
         m = Component.translatable("gui.fiskcompat.heropacks.url.progress", new Object[]{Math.round(this.progress * 100.0F)});
      }

      g.drawCenteredString(this.font, m, this.width / 2, this.height / 2 + 40, this.messageColor);
      if (this.busy && this.progress >= 0.0F) {
         int x0 = this.width / 2 - 100;
         int y0 = this.height / 2 + 54;
         g.fill(x0, y0, x0 + 200, y0 + 4, -12566464);
         g.fill(x0, y0, x0 + Math.round(200.0F * this.progress), y0 + 4, -11141291);
      }
   }
}

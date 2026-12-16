package com.hendrilillo.fiskcompat.client.packs;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.components.Tooltip;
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
   private Button all;
   private Catalog.Checker checker;
   private Catalog.Summary summary;
   private Component detail = Component.empty();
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
      this.all = (Button)this.addRenderableWidget(
         Button.builder(Component.translatable("gui.fiskcompat.heropacks.all"), b -> this.startAll())
            .bounds(this.width / 2 - 152, this.height / 2 + 34, 304, 20)
            .tooltip(Tooltip.create(Component.translatable(this.minecraft.level == null ? "gui.fiskcompat.heropacks.all.tip" : "gui.fiskcompat.heropacks.in_world")))
            .build()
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

   /** Descargar todos los heropacks compatibles: buscar y bajar (en segundo plano) y luego comprobarlos uno a uno. */
   public void startAll() {
      if (!this.busy && this.minecraft.level == null) {
         this.busy = true;
         this.progress = -2.0F;
         this.detail = Component.empty();
         this.message = Component.translatable("gui.fiskcompat.heropacks.all.searching");
         this.messageColor = 16777045;
         HeroPacksScreen.releaseFiles();
         Catalog.Summary sum = new Catalog.Summary();
         CompletableFuture.supplyAsync(() -> Catalog.fetch(sum, txt -> this.detail = Component.literal(txt)))
            .whenComplete((list, ex) -> Minecraft.getInstance().execute(() -> {
               if (ex != null) {
                  FiskCompat.LOGGER.warn("Catálogo: fallo al buscar heropacks", ex);
                  this.busy = false;
                  this.detail = Component.empty();
                  this.message = Component.translatable("gui.fiskcompat.heropacks.url.failed", new Object[]{String.valueOf(ex.getMessage())});
                  this.messageColor = 16733525;
               } else {
                  this.summary = sum;
                  this.detail = Component.empty();
                  this.message = Component.translatable("gui.fiskcompat.heropacks.all.checking", new Object[]{list.size()});
                  this.beginCheck(list);
               }
            }));
      }
   }

   private void beginCheck(List<Catalog.Downloaded> list) {
      if (!list.isEmpty()) {
         FiskCompat.reloadHeroPacks();
         ClientHeroes.clear();
      }

      this.checker = new Catalog.Checker(list, this.summary);
   }

   private void finishAll() {
      Catalog.Summary sum = this.summary;
      this.checker = null;
      this.busy = false;
      this.progress = -2.0F;
      FiskCompat.LOGGER.info(
         "Catálogo: encontrados {}, instalados {}, descartados {}, ya los tenías {}, no eran heropacks {}, fallos de descarga {}, sin permiso de descarga {}",
         sum.found, sum.installed.size(), sum.rejected.size(), sum.already, sum.notPacks, sum.failed, sum.noDistribution
      );
      this.message = Component.translatable(
         "gui.fiskcompat.heropacks.all.done", new Object[]{sum.installed.size(), sum.rejected.size(), sum.already}
      );
      this.messageColor = 5635925;
      String key = !sum.curseforgeUsed
         ? "gui.fiskcompat.heropacks.all.no_key"
         : (sum.curseforgeNote != null ? "gui.fiskcompat.heropacks.all.cf_failed" : "gui.fiskcompat.heropacks.all.cf_ok");
      this.detail = Component.translatable(key, new Object[]{sum.curseforgeNote == null ? String.valueOf(sum.noDistribution) : sum.curseforgeNote});
   }

   public boolean busy() {
      return this.busy;
   }

   public void tick() {
      if (this.checker != null) {
         this.progress = this.checker.progress();
         if (this.checker.step()) {
            this.finishAll();
         }
      }

      this.all.active = !this.busy && this.minecraft.level == null;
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
      if (this.busy && this.progress >= 0.0F && this.checker == null) {
         m = Component.translatable("gui.fiskcompat.heropacks.url.progress", new Object[]{Math.round(this.progress * 100.0F)});
      }

      g.drawCenteredString(this.font, m, this.width / 2, this.height / 2 + 62, this.messageColor);
      g.drawCenteredString(this.font, this.detail, this.width / 2, this.height / 2 + 74, 10526880);
      if (this.busy && this.progress >= 0.0F) {
         int x0 = this.width / 2 - 100;
         int y0 = this.height / 2 + 88;
         g.fill(x0, y0, x0 + 200, y0 + 4, -12566464);
         g.fill(x0, y0, x0 + Math.round(200.0F * this.progress), y0 + 4, -11141291);
      }
   }
}

package com.hendrilillo.fiskcompat.client.packs;

import com.hendrilillo.fiskcompat.js.AutoFix;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.fml.loading.FMLPaths;

/** El informe del autoarreglo: qué ha arreglado solo el mod en cada heropack y qué queda pendiente. */
public class ReportScreen extends Screen {
   private record Line(FormattedCharSequence text, int color, int indent) {
   }

   private final Screen parent;
   private final List<Line> lines = new ArrayList<>();
   private double scroll;
   private Component status = Component.empty();

   public ReportScreen(Screen parent) {
      super(Component.translatable("gui.fiskcompat.report.title"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.fiskcompat.report.save"), b -> this.save()).bounds(this.width / 2 - 154, this.height - 28, 150, 20).build()
      );
      this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose()).bounds(this.width / 2 + 4, this.height - 28, 150, 20).build());
      this.build();
   }

   private void add(String text, int color, int indent) {
      for (FormattedCharSequence s : this.font.split(Component.literal(text), this.width - 40 - indent)) {
         this.lines.add(new Line(s, color, indent));
      }
   }

   private void build() {
      this.lines.clear();
      Map<String, Map<AutoFix.Kind, Map<String, Integer>>> snap = AutoFix.snapshot();
      if (!com.hendrilillo.fiskcompat.pack.MyPacks.lastReport.isEmpty()) {
         this.add(Component.translatable("gui.fiskcompat.report.mypacks").getString(), 0xFFFFFF, 0);

         for (String l : com.hendrilillo.fiskcompat.pack.MyPacks.lastReport) {
            this.add(l, l.contains(": instalado") ? 0x55FF55 : 0xFFAA00, 8);
         }

         this.lines.add(new Line(FormattedCharSequence.EMPTY, 0, 0));
      }

      if (snap.isEmpty()) {
         this.add(Component.translatable("gui.fiskcompat.report.empty").getString(), 0x55FF55, 0);
      } else {
         snap.forEach((pack, kinds) -> {
            this.add(AutoFix.packName(pack), 0xFFFFFF, 0);
            kinds.forEach((kind, texts) -> {
               this.add((kind.fixed ? "✔ " : "✖ ") + AutoFix.title(kind) + " (" + texts.size() + ")", kind.fixed ? 0x55FF55 : 0xFFAA00, 8);
               List<String> sorted = new ArrayList<>(texts.keySet());
               Collections.sort(sorted);

               for (String t : sorted) {
                  this.add(t, 0xA0A0A0, 20);
               }
            });
            this.lines.add(new Line(FormattedCharSequence.EMPTY, 0, 0));
         });
      }

      this.scroll = Mth.clamp(this.scroll, 0.0, this.maxScroll());
   }

   private double maxScroll() {
      return Math.max(0, this.lines.size() * 10 - (this.height - 76));
   }

   private void save() {
      try {
         Path f = FMLPaths.GAMEDIR.get().resolve("fiskcompat-informe.txt");
         Files.write(f, AutoFix.report(), StandardCharsets.UTF_8);
         this.status = Component.translatable("gui.fiskcompat.report.saved", f.getFileName().toString());
         Util.getPlatform().openPath(f);
      } catch (Exception var2) {
         this.status = Component.literal(String.valueOf(var2.getMessage()));
      }
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double dx, double dy) {
      this.scroll = Mth.clamp(this.scroll - dy * 20.0, 0.0, this.maxScroll());
      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
      super.render(g, mouseX, mouseY, pt);
      g.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
      g.drawCenteredString(this.font, Component.translatable("gui.fiskcompat.report.hint"), this.width / 2, 20, 0x808080);
      int top = 36;
      int bottom = this.height - 40;
      g.fill(10, top - 2, this.width - 10, bottom + 2, 0x80000000);
      g.enableScissor(10, top, this.width - 10, bottom);
      int y = top - (int)this.scroll;

      for (Line l : this.lines) {
         if (y > top - 10 && y < bottom) {
            g.drawString(this.font, l.text, 16 + l.indent, y, l.color, false);
         }

         y += 10;
      }

      g.disableScissor();
      g.drawCenteredString(this.font, this.status, this.width / 2, this.height - 38, 0x55FF55);
   }
}

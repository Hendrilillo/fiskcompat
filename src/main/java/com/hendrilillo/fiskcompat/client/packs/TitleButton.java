package com.hendrilillo.fiskcompat.client.packs;

import com.hendrilillo.fiskcompat.content.FiskContent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent.Init.Post;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class TitleButton {
   private TitleButton() {
   }

   @SubscribeEvent
   public static void init(Post event) {
      if (event.getScreen() instanceof TitleScreen title) {
         int var8 = title.height / 4 + 48 + 72 + 12;

         for (GuiEventListener w : event.getListenersList()) {
            if (w instanceof Button) {
               Button b = (Button)w;
               ComponentContents var7 = b.getMessage().getContents();
               if (var7 instanceof TranslatableContents) {
                  TranslatableContents t = (TranslatableContents)var7;
                  if (t.getKey().equals("menu.options")) {
                     var8 = b.getY();
                  }
               }
            }
         }

         int x = title.width / 2 - 124 - 24;
         Button b = new Button(
            x,
            var8,
            20,
            20,
            Component.translatable("gui.fiskcompat.heropacks.title"),
            btn -> title.getMinecraft().setScreen(new HeroPacksScreen(title)),
            s -> (MutableComponent)s.get()
         ) {
            private final ItemStack icon = new ItemStack((ItemLike)FiskContent.SUIT_CORE.get());

            protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float pt) {
               Component msg = this.getMessage();
               this.setMessage(Component.empty());
               super.renderWidget(g, mouseX, mouseY, pt);
               this.setMessage(msg);
               g.renderItem(this.icon, this.getX() + 2, this.getY() + 2);
            }
         };
         b.setTooltip(Tooltip.create(Component.translatable("gui.fiskcompat.heropacks.title")));
         event.addListener(b);
      }
   }
}

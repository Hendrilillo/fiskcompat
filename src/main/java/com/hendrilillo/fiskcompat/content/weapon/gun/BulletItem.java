package com.hendrilillo.fiskcompat.content.weapon.gun;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class BulletItem extends Item {
   private static final ChatFormatting[] BAR = new ChatFormatting[]{
      ChatFormatting.GREEN, ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.RED, ChatFormatting.DARK_RED
   };

   public BulletItem() {
      super(new Properties());
   }

   public String getDescriptionId(ItemStack stack) {
      return "item.fiskheroes.bullet." + Bullets.tip(Bullets.get(stack)).name();
   }

   public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
      int h = Bullets.get(stack);
      Bullets.Tip t = Bullets.tip(h);
      Bullets.Casing c = Bullets.casing(h);
      Bullets.Propellant p = Bullets.propellant(h);
      tip.add(Component.translatable("tooltip.fiskheroes.bullet.casing." + c.name()).withStyle(ChatFormatting.GRAY));
      tip.add(Component.translatable("tooltip.fiskheroes.bullet.propellant." + p.name()).withStyle(ChatFormatting.GRAY));

      for (Bullets.Mod m : t.mods()) {
         tip.add(Component.translatable("tooltip.fiskheroes.bullet.modifier." + m.key()).withColor(m.color()));
         if (Screen.hasShiftDown()) {
            tip.add(
               Component.literal("  ")
                  .append(Component.translatable("tooltip.fiskheroes.bullet.modifier." + m.key() + ".desc"))
                  .withStyle(new ChatFormatting[]{ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC})
            );
         }
      }

      tip.add(
         Component.translatable(
               "tooltip.fiskheroes.bullet.damage",
               new Object[]{Component.literal(String.format(Locale.ROOT, "%.1f", Bullets.damage(h))).withStyle(ChatFormatting.GOLD)}
            )
            .withStyle(ChatFormatting.GRAY)
      );
      percent(tip, "accuracy", Bullets.accuracy(h));
      percent(tip, "range", Bullets.range(h));
      percent(tip, "speed", Bullets.speed(h));
      if (p.recoil() != 1.0F) {
         percent(tip, "recoil", p.recoil());
      }

      tip.add(Component.translatable("gui.fiskheroes.bullet_press.tolerance", new Object[]{strength(c.tolerance())}).withStyle(ChatFormatting.DARK_GRAY));
      tip.add(Component.translatable("gui.fiskheroes.bullet_press.power", new Object[]{strength(p.power())}).withStyle(ChatFormatting.DARK_GRAY));
   }

   private static void percent(List<Component> tip, String key, float v) {
      int pct = Math.round((v - 1.0F) * 100.0F);
      if (pct != 0) {
         boolean good = key.equals("recoil") ? pct < 0 : pct > 0;
         tip.add(
            Component.translatable(
                  "tooltip.fiskheroes.bullet." + key,
                  new Object[]{Component.literal((pct > 0 ? "+" : "") + pct + "%").withStyle(good ? ChatFormatting.BLUE : ChatFormatting.RED)}
               )
               .withStyle(ChatFormatting.GRAY)
         );
      }
   }

   public static Component strength(int n) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < 5; i++) {
         sb.append((char)(i < n ? '|' : '.'));
      }

      return Component.literal(sb.toString()).withStyle(BAR[Math.max(0, Math.min(4, n - 1))]);
   }
}

package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class BerettaItem extends GunItem implements ModeItem {
   public static final String BURST = "Burst";
   private static final float[] MODE_COOLDOWN = new float[]{1.0F, 0.4F};

   public BerettaItem() {
      super(15, 75.0F, 1.2F, 20, 16, 0.8F, 0.4F);
   }

   @Override
   public int modes() {
      return 2;
   }

   @Override
   public String modeKey(int mode) {
      return "tooltip.fiskheroes.beretta_93r.mode." + (mode == 0 ? "burst" : "single");
   }

   @Override
   public int modeColor() {
      return 8487366;
   }

   @Override
   public void onChangeMode(Player p, ItemStack s, int from, int to) {
      p.level()
         .playSound(
            null,
            p.getX(),
            p.getY(),
            p.getZ(),
            SoundEvent.createVariableRangeEvent(ResourceLocation.parse("fiskheroes:item.gun.beretta.switch")),
            SoundSource.PLAYERS,
            1.0F,
            0.9F + (float)to * 0.1F
         );
   }

   @Override
   public int cooldown(ItemStack s) {
      return Math.round((float)this.cooldown * (Weapons.isDual(s) ? 1.2F : 1.0F) * MODE_COOLDOWN[ModeItem.mode(s, this.modes())]);
   }

   private static int burst(ItemStack s) {
      return Weapons.tag(s).getByte("Burst") & 0xFF;
   }

   private static void setBurst(ItemStack s, int v) {
      CompoundTag t = Weapons.tag(s);
      if (v == 0) {
         t.remove("Burst");
      } else {
         t.putByte("Burst", (byte)v);
      }

      if (t.isEmpty()) {
         s.remove(DataComponents.CUSTOM_DATA);
      } else {
         s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
      }
   }

   @Override
   protected void trigger(ItemStack stack, LivingEntity e, int cooldown, boolean dual) {
      if (ModeItem.mode(stack, this.modes()) == 1) {
         super.trigger(stack, e, cooldown, dual);
      } else {
         int burst = burst(stack);
         if (ammo(stack) <= 0) {
            play(e, "item.gun.click", 1.0F, 1.0F / (e.getRandom().nextFloat() * 0.1F + 0.9F));
         } else {
            int l = ticks(e, 0);
            int r = ticks(e, 1);
            if (dual && l >= cooldown && Math.min(l, r) >= 15 && (burst & 240) == 0 && (ammo(stack) & 1) == 1) {
               setTicks(e, 0, r);
               setBurst(stack, burst & 15 | 96);
               this.shoot(e, stack, 0);
            } else if (r >= cooldown && (burst & 15) == 0) {
               setTicks(e, l, 0);
               setBurst(stack, burst & 240 | 6);
               this.shoot(e, stack, 1);
            }
         }
      }
   }

   @Override
   protected void shoot(LivingEntity e, ItemStack stack, int side) {
      if (ammo(stack) <= 0) {
         play(e, "item.gun.click", 1.0F, 1.0F / (e.getRandom().nextFloat() * 0.1F + 0.9F));
      } else {
         super.shoot(e, stack, side);
      }
   }

   public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
      if (!level.isClientSide && e instanceof LivingEntity le) {
         int burst = burst(stack);
         if (burst != 0) {
            if (selected && this.canUse(le)) {
               int out = 0;

               for (int side = 0; side < 2; side++) {
                  int shift = (1 - side) * 4;
                  int n = burst >> shift & 15;
                  if (n > 0) {
                     if (--n % 3 == 0) {
                        this.shoot(le, stack, side);
                     }
                  }

                  out |= n << shift;
               }

               setBurst(stack, out);
            } else {
               setBurst(stack, 0);
            }
         }
      }
   }

   @Override
   protected void shootSound(LivingEntity e) {
      play(e, "item.gun.beretta.shoot", 4.0F, 1.0F / (e.getRandom().nextFloat() * 0.3F + 0.7F));
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
      tip.add(
         Component.translatable(
               "tooltip.fiskheroes.mode",
               new Object[]{Component.translatable(this.modeKey(ModeItem.mode(stack, this.modes()))).withStyle(ChatFormatting.YELLOW)}
            )
            .withStyle(ChatFormatting.GRAY)
      );
      super.appendHoverText(stack, ctx, tip, flag);
   }
}

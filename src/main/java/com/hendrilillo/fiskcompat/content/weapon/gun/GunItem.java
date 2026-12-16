package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public abstract class GunItem extends Item implements Weapons.DualOptional {
   public static final String AMMO = "Ammo";
   public static final String AMMO_TYPE = "AmmoType";
   public static final String TICKS = "fiskheroes:ticks_since_gunshot";
   public static final String RECOIL = "fiskheroes:recoil";
   public static final String RELOAD = "fiskheroes:reload_timer";
   public static final String PREV_COOLDOWN = "fiskheroes:prev_weapon_cooldown";
   public static final String AIMING = "fiskheroes:aiming";
   public final int maxAmmo;
   public final int cooldown;
   public final int reloadTicks;
   public final float range;
   public final float spread;
   public final float damageMult;
   public final float recoil;

   protected GunItem(int maxAmmo, float range, float spread, int cooldown, int reloadTicks, float damageMult, float recoil) {
      super(new Properties().stacksTo(1));
      this.maxAmmo = maxAmmo;
      this.range = range;
      this.spread = spread;
      this.cooldown = cooldown;
      this.reloadTicks = reloadTicks;
      this.damageMult = damageMult;
      this.recoil = recoil;
   }

   public static int ammo(ItemStack s) {
      return Weapons.tag(s).getShort("Ammo") & 65535;
   }

   public static int ammoType(ItemStack s) {
      CompoundTag t = Weapons.tag(s);
      return t.contains("AmmoType") ? t.getShort("AmmoType") & 65535 : -1;
   }

   public static void setAmmo(ItemStack s, int ammo, int type) {
      CompoundTag t = Weapons.tag(s);
      t.putShort("Ammo", (short)ammo);
      if (type >= 0) {
         t.putShort("AmmoType", (short)type);
      } else {
         t.remove("AmmoType");
      }

      s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
   }

   public int maxAmmo(ItemStack s) {
      return this.maxAmmo;
   }

   public boolean isBarVisible(ItemStack stack) {
      return true;
   }

   public int getBarWidth(ItemStack stack) {
      return Math.round(13.0F * (float)ammo(stack) / (float)this.maxAmmo(stack));
   }

   public int getBarColor(ItemStack stack) {
      return 16760832;
   }

   public boolean canUse(LivingEntity e) {
      if (DataStore.get(e, "fiskheroes:aiming") instanceof Boolean b
         && b
         && num(e, "fiskheroes:reload_timer") == 0.0F
         && ActiveHero.hasPermission(e, this.permission())) {
         return true;
      }

      return false;
   }

   protected String permission() {
      return "USE_GUN";
   }

   static float num(LivingEntity e, String var) {
      return DataStore.get(e, var) instanceof Number n ? n.floatValue() : 0.0F;
   }

   public int cooldown(ItemStack s) {
      return this.cooldown;
   }

   public float spread(ItemStack s, LivingEntity e) {
      float f = this.spread * (Weapons.isDual(s) ? 1.3F : 1.0F);
      if (e.isSprinting()) {
         f *= 1.6F;
      }

      if (!e.onGround()
         && (!(DataStore.get(e, "fiskheroes:hovering") instanceof Boolean h) || !h)
         && (!(DataStore.get(e, "fiskheroes:flying") instanceof Boolean fl) || !fl)) {
         f *= 1.4F;
      }

      return f * (1.0F - 0.6F * num(e, "fiskheroes:scope_timer"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (hand == InteractionHand.MAIN_HAND && this.canUse(player)) {
         if (!level.isClientSide) {
            this.trigger(stack, player, this.cooldown(stack), Weapons.isDual(stack));
         }

         return InteractionResultHolder.fail(stack);
      } else {
         return InteractionResultHolder.pass(stack);
      }
   }

   static int ticks(LivingEntity e, int side) {
      int v = DataStore.get(e, "fiskheroes:ticks_since_gunshot") instanceof Number n ? n.intValue() & 65535 : '\uffff';
      return side == 0 ? v >> 8 & 0xFF : v & 0xFF;
   }

   static void setTicks(LivingEntity e, int left, int right) {
      DataStore.set(e, "fiskheroes:ticks_since_gunshot", (short)((left & 0xFF) << 8 | right & 0xFF));
   }

   protected void trigger(ItemStack stack, LivingEntity e, int cooldown, boolean dual) {
      int ammo = ammo(stack);
      if (ammo <= 0) {
         play(e, "item.gun.click", 1.0F, 1.0F / (e.getRandom().nextFloat() * 0.1F + 0.9F));
      } else {
         int l = ticks(e, 0);
         int r = ticks(e, 1);
         if (dual && l >= cooldown && (ammo & 1) == 1) {
            setTicks(e, 0, r);
            this.shoot(e, stack, 0);
         } else if (r >= cooldown) {
            setTicks(e, l, 0);
            this.shoot(e, stack, 1);
         }
      }
   }

   protected void shoot(LivingEntity e, ItemStack stack, int side) {
      int type = ammoType(stack);
      if (type < 0) {
         type = 0;
      }

      Bullets.Propellant p = Bullets.propellant(type);
      if (e.level() instanceof ServerLevel sl) {
         GunShots.fire(sl, e, type, this.range, this.spread(stack, e), this.damageMult, side);
         setAmmo(stack, ammo(stack) - 1, type);
      }

      float kick = p.recoil() * this.recoil;
      e.setXRot(e.getXRot() - kick);
      DataStore.set(e, "fiskheroes:prev_weapon_cooldown", this.cooldown(stack));
      DataStore.set(e, "fiskheroes:recoil", 1.0F);
      this.shootSound(e);
   }

   protected abstract void shootSound(LivingEntity var1);

   public static void play(LivingEntity e, String sound, float volume, float pitch) {
      e.level()
         .playSound(
            null,
            e.getX(),
            e.getY(),
            e.getZ(),
            SoundEvent.createVariableRangeEvent(ResourceLocation.parse("fiskheroes:" + sound)),
            SoundSource.PLAYERS,
            volume,
            pitch
         );
   }

   public boolean canReload(ItemStack stack, Player p) {
      if (ammo(stack) >= this.maxAmmo(stack)) {
         return false;
      } else if (p.getAbilities().instabuild) {
         return true;
      } else {
         int type = ammo(stack) > 0 ? ammoType(stack) : -1;
         return GunAmmo.find(p, type) != null;
      }
   }

   public void reload(ItemStack stack, Player p) {
      int max = this.maxAmmo(stack);
      int have = ammo(stack);
      int need = max - have;
      int type = have > 0 ? ammoType(stack) : -1;

      while (need > 0) {
         ItemStack b = GunAmmo.find(p, type);
         if (b == null) {
            break;
         }

         type = Bullets.get(b);
         int n = Math.min(b.getCount(), need);
         if (!p.getAbilities().instabuild) {
            GunAmmo.take(p, b, n);
         }

         have += n;
         need -= n;
         if (p.getAbilities().instabuild) {
            break;
         }
      }

      if (p.getAbilities().instabuild) {
         have = max;
         if (type < 0) {
            type = 0;
         }
      }

      if (type >= 0) {
         setAmmo(stack, have, type);
      }
   }

   public int reloadTicks(ItemStack s) {
      return this.reloadTicks;
   }

   public Component getName(ItemStack stack) {
      return Component.translatable(this.getDescriptionId() + (Weapons.isDual(stack) ? ".dual" : ""));
   }

   public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
      int type = ammoType(stack);
      tip.add(Component.translatable("tooltip.fiskheroes.gun.ammo", new Object[]{ammo(stack), this.maxAmmo(stack)}).withStyle(ChatFormatting.GRAY));
      if (type >= 0 && ammo(stack) > 0) {
         tip.add(Component.translatable("item.fiskheroes.bullet." + Bullets.tip(type).name()).withStyle(ChatFormatting.DARK_GRAY));
      }

      tip.add(
         Component.translatable(
               "tooltip.fiskheroes.gun.damage",
               new Object[]{
                  Component.literal(Math.round(this.damageMult * 100.0F) + "%").withStyle(this.damageMult >= 1.0F ? ChatFormatting.BLUE : ChatFormatting.RED)
               }
            )
            .withStyle(ChatFormatting.GRAY)
      );
      tip.add(
         Component.translatable(
               "tooltip.fiskheroes.gun.rate",
               new Object[]{
                  Component.literal(String.format(Locale.ROOT, "%.0f", 1200.0F / (float)this.cooldown(stack) * (float)(Weapons.isDual(stack) ? 2 : 1)))
                     .withStyle(ChatFormatting.GOLD)
               }
            )
            .withStyle(ChatFormatting.GRAY)
      );
   }
}

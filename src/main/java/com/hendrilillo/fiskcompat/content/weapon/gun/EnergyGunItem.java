package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.PowerProjectile;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class EnergyGunItem extends Item implements GunLike {
   private final String permission;
   private final String sound;
   private final String profile;
   private final int cooldown;
   private final boolean explosive;

   public EnergyGunItem(String permission, String sound, String profile, int cooldown, boolean explosive) {
      super(new Properties().stacksTo(1));
      this.permission = permission;
      this.sound = sound;
      this.profile = profile;
      this.cooldown = cooldown;
      this.explosive = explosive;
   }

   public static EnergyGunItem ripHunter() {
      return new EnergyGunItem("USE_RIPS_GUN", "item.ripsgun.shoot", "{\"damage\":6,\"types\":{\"ENERGY\":1}}", 5, false);
   }

   public static EnergyGunItem chronos() {
      return new EnergyGunItem("USE_CHRONOS_RIFLE", "item.chronosrifle.shoot", "{\"damage\":9,\"types\":{\"ENERGY\":1}}", 20, true);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
      ItemStack stack;
      boolean var10000;
      label26: {
         stack = p.getItemInHand(hand);
         if (DataStore.get(p, "fiskheroes:aiming") instanceof Boolean b && b) {
            var10000 = true;
            break label26;
         }

         var10000 = false;
      }

      boolean aiming = var10000;
      if (hand == InteractionHand.MAIN_HAND && aiming && GunItem.num(p, "fiskheroes:recoil") == 0.0F && ActiveHero.hasPermission(p, this.permission)) {
         if (!level.isClientSide) {
            PowerProjectile bolt = PowerProjectile.shoot(
                  p, PowerProjectile.Kind.ENERGY_BOLT, DamageProfile.of(JsonParser.parseString(this.profile).getAsJsonObject())
               )
               .explosive(this.explosive);
            level.addFreshEntity(bolt);
            GunItem.play(p, this.sound, 1.0F, 1.0F / (p.getRandom().nextFloat() * 0.3F + 0.7F));
            DataStore.set(p, "fiskheroes:prev_weapon_cooldown", this.cooldown);
            DataStore.set(p, "fiskheroes:recoil", 1.0F);
         }

         return InteractionResultHolder.fail(stack);
      } else {
         return InteractionResultHolder.pass(stack);
      }
   }
}

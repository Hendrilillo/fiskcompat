package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class GunTicker {
   private GunTicker() {
   }

   public static void reloadKey(Player p) {
      ItemStack held = p.getMainHandItem();
      if (AutoTest.ENABLED) {
         FiskCompat.LOGGER
            .info(
               "[autotest] tecla recargar con {} apuntando={} recarga={}",
               new Object[]{held, DataStore.get(p, "fiskheroes:aiming"), DataStore.get(p, "fiskheroes:reload_timer")}
            );
      }

      if (held.getItem() instanceof GunItem gun) {
         if (DataStore.get(p, "fiskheroes:aiming") instanceof Boolean b && b) {
            return;
         }

         if (DataStore.get(p, "fiskheroes:scoping") instanceof Boolean sc && sc) {
            return;
         }

         if (GunItem.num(p, "fiskheroes:reload_timer") % 1.0F == 0.0F && gun.canReload(held, p)) {
            GunItem.play(p, Weapons.isDual(held) ? "item.gun.reload.dual" : "item.gun.reload", 1.0F, 1.0F / (p.getRandom().nextFloat() * 0.1F + 0.9F));
            DataStore.set(p, "fiskheroes:reload_timer", 1.0E-9F);
         }
      }
   }

   @SubscribeEvent
   public static void tick(Post event) {
      Player p = event.getEntity();
      if (!p.level().isClientSide) {
         float recoil = GunItem.num(p, "fiskheroes:recoil");
         if (recoil > 0.0F) {
            int cd = DataStore.get(p, "fiskheroes:prev_weapon_cooldown") instanceof Number n ? Math.max(1, n.intValue()) : 1;
            recoil = Math.max(0.0F, recoil - 1.0F / (float)cd);
            DataStore.set(p, "fiskheroes:recoil", recoil);
            if (recoil <= 0.0F) {
               DataStore.set(p, "fiskheroes:prev_weapon_cooldown", 0);
            }
         }

         ItemStack held = p.getMainHandItem();
         float reload = GunItem.num(p, "fiskheroes:reload_timer");
         if (reload > 0.0F && held.getItem() instanceof GunItem gun && gun.canReload(held, p)) {
            reload += 1.0F / (float)Math.max(1, gun.reloadTicks(held));
            if (reload > 1.0F) {
               reload = 1.0F;
               gun.reload(held, p);
            }

            DataStore.set(p, "fiskheroes:reload_timer", reload);
         } else if (reload != 0.0F) {
            DataStore.set(p, "fiskheroes:reload_timer", 0.0F);
         }

         int l = GunItem.ticks(p, 0);
         int r = GunItem.ticks(p, 1);
         if (l < 255 || r < 255) {
            GunItem.setTicks(p, Math.min(255, l + 1), Math.min(255, r + 1));
         }

         int bag = AmmoBagItem.locate(p);
         if (!(DataStore.get(p, "fiskheroes:equipped_ammo_bag") instanceof Number n) || n.intValue() != bag) {
            DataStore.set(p, "fiskheroes:equipped_ammo_bag", (byte)bag);
         }
      }
   }
}

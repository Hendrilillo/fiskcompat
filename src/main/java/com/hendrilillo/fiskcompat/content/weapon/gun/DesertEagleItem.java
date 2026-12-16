package com.hendrilillo.fiskcompat.content.weapon.gun;

import net.minecraft.world.entity.LivingEntity;

public class DesertEagleItem extends GunItem {
   public DesertEagleItem() {
      super(8, 75.0F, 1.0F, 8, 16, 1.2F, 0.7F);
   }

   @Override
   protected void shootSound(LivingEntity e) {
      play(e, "item.gun.deagle.shoot", 4.0F, 1.0F / (e.getRandom().nextFloat() * 0.3F + 0.7F));
   }
}

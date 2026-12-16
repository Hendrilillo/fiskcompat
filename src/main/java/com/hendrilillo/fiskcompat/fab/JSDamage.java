package com.hendrilillo.fiskcompat.fab;

import com.hendrilillo.fiskcompat.api.JSEntity;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

public final class JSDamage {
   private final DamageSource source;

   public JSDamage(DamageSource source) {
      this.source = source;
   }

   public String name() {
      return this.source.getMsgId();
   }

   public boolean isProjectile() {
      return this.source.is(DamageTypeTags.IS_PROJECTILE);
   }

   public boolean isFireDamage() {
      return this.source.is(DamageTypeTags.IS_FIRE);
   }

   public boolean isExplosion() {
      return this.source.is(DamageTypeTags.IS_EXPLOSION);
   }

   public boolean isMagicDamage() {
      return this.source.is(DamageTypeTags.WITCH_RESISTANT_TO);
   }

   public boolean isUnblockable() {
      return this.source.is(DamageTypeTags.BYPASSES_ARMOR);
   }

   public JSEntity getEntity() {
      return this.source.getDirectEntity() == null ? null : JSEntity.of(this.source.getDirectEntity());
   }

   public JSEntity getTrueSource() {
      return this.source.getEntity() == null ? null : JSEntity.of(this.source.getEntity());
   }

   @Override
   public String toString() {
      return this.name();
   }
}

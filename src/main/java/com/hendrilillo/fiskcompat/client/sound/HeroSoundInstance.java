package com.hendrilillo.fiskcompat.client.sound;

import com.hendrilillo.fiskcompat.data.DataStore;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class HeroSoundInstance extends AbstractTickableSoundInstance {
   final Entity entity;
   final SoundEventDef def;
   final float range;
   final boolean beam;
   final Object context;
   int ticks;
   int fade;
   float volumeF = 1.0F;
   float pitchF = 1.0F;
   private boolean pitchSet;
   private final HeroSoundInstance.JSSound js = new HeroSoundInstance.JSSound();

   public HeroSoundInstance(Entity entity, SoundEventDef def, Object context, float range, boolean beam) {
      super(
         SoundEvent.createVariableRangeEvent(ResourceLocation.parse(def.sound().toLowerCase(Locale.ROOT))),
         SoundSource.PLAYERS,
         SoundInstance.createUnseededRandom()
      );
      this.entity = entity;
      this.def = def;
      this.context = context;
      this.range = range;
      this.beam = beam;
      this.looping = def.loop();
      this.delay = 0;
      if (Float.isInfinite(range)) {
         this.attenuation = Attenuation.NONE;
      }

      if (def.override() == null) {
         this.volumeF = def.volume(entity, context);
         this.pitchF = def.pitch(entity, context);
         this.pitchSet = true;
      }

      this.volume = Math.max(0.0F, this.volumeF * this.fadeProgress());
      this.pitch = this.pitchF;
      this.updatePos();
   }

   public WeighedSoundEvents resolve(SoundManager manager) {
      WeighedSoundEvents w = super.resolve(manager);
      if (this.sound != null && this.sound != SoundManager.EMPTY_SOUND && this.sound != SoundManager.INTENTIONALLY_EMPTY_SOUND && !Float.isInfinite(this.range)
         )
       {
         int dist = Math.max(1, Math.round(this.range * this.scaleFactor()));
         this.sound = new Sound(
            this.sound.getLocation(),
            this.sound.getVolume(),
            this.sound.getPitch(),
            this.sound.getWeight(),
            this.sound.getType(),
            this.sound.shouldStream(),
            this.sound.shouldPreload(),
            dist
         );
      }

      return w;
   }

   private float scaleFactor() {
      if (this.def.scale() && this.entity != null && this.entity != Minecraft.getInstance().player) {
         float var10000;
         label21: {
            if (DataStore.get(this.entity, "fiskheroes:scale") instanceof Number n && n.floatValue() > 0.0F) {
               var10000 = n.floatValue();
               break label21;
            }

            var10000 = 1.0F;
         }

         float scale = var10000;
         return scale < 1.0F ? (float)Math.pow((double)scale, 0.6666666666666666) : scale;
      } else {
         return 1.0F;
      }
   }

   public boolean canStartSilent() {
      return true;
   }

   public boolean canPlaySound() {
      return this.entity == null || !this.entity.isSilent();
   }

   float fadeProgress() {
      if (this.fade > 0) {
         return this.def.fadeOut() <= 0 ? 0.0F : (float)this.fade / (float)this.def.fadeOut();
      } else {
         return this.ticks < this.def.fadeIn() ? Mth.clamp((float)this.ticks / (float)this.def.fadeIn(), 0.0F, 1.0F) : 1.0F;
      }
   }

   public void tick() {
      if (!this.isStopped()) {
         if (this.entity != null && this.entity.isRemoved()) {
            this.stop();
         } else {
            this.ticks++;
            boolean keep = (this.def.override() == null || this.entity == null || this.def.override().continuePlaying(this.entity, this.js))
               && this.fade == 0
               && (this.ticks <= 1 || this.entity == null || this.def.shouldContinue(this.entity, this.context));
            if (!keep) {
               if (this.def.fadeOut() == 0) {
                  this.stop();
                  return;
               }

               if (this.fade == 0) {
                  this.fade = this.def.fadeOut();
               }
            }

            if (this.fade > 0 && --this.fade == 0) {
               this.stop();
            } else {
               if (this.def.override() == null && this.entity != null) {
                  this.volumeF = this.def.volume(this.entity, this.context);
                  if (this.looping || !this.pitchSet) {
                     this.pitchF = this.def.pitch(this.entity, this.context);
                     this.pitchSet = true;
                  }
               }

               this.volume = Math.max(0.0F, this.volumeF * this.fadeProgress());
               this.pitch = this.pitchF;
               this.updatePos();
            }
         }
      }
   }

   private void updatePos() {
      if (this.entity != null) {
         Minecraft mc = Minecraft.getInstance();
         if (this.beam && this.entity != mc.player && mc.player != null) {
            Vec3 src = this.entity.getEyePosition();
            double l = DataStore.get(this.entity, "fiskheroes:heat_vision_length") instanceof Number n ? n.doubleValue() : 0.0;
            Vec3 dst = src.add(this.entity.getLookAngle().scale(l));
            Vec3 p = nearest(src, dst, mc.player.getEyePosition());
            this.x = p.x;
            this.y = p.y;
            this.z = p.z;
         } else {
            this.x = this.entity.getX();
            this.y = this.entity.getY();
            this.z = this.entity.getZ();
         }
      }
   }

   private static Vec3 nearest(Vec3 a, Vec3 b, Vec3 p) {
      Vec3 ab = b.subtract(a);
      double len = ab.lengthSqr();
      if (len < 1.0E-9) {
         return a;
      } else {
         double t = Mth.clamp(p.subtract(a).dot(ab) / len, 0.0, 1.0);
         return a.add(ab.scale(t));
      }
   }

   public final class JSSound {
      public JSSound() {
      }

      public String id() {
         return HeroSoundInstance.this.def.id;
      }

      public Object context() {
         return HeroSoundInstance.this.context;
      }

      public int ticksPlaying() {
         return HeroSoundInstance.this.ticks;
      }

      public double volume() {
         return (double)HeroSoundInstance.this.volumeF;
      }

      public double pitch() {
         return (double)HeroSoundInstance.this.pitchF;
      }

      public double range() {
         return (double)HeroSoundInstance.this.range;
      }

      public double fadeProgress() {
         return (double)HeroSoundInstance.this.fadeProgress();
      }

      public void setVolume(double v) {
         HeroSoundInstance.this.volumeF = (float)v;
      }

      public void setPitch(double p) {
         HeroSoundInstance.this.pitchF = (float)p;
      }

      public void setRange(double r) {
      }
   }
}

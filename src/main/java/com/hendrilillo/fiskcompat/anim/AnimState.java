package com.hendrilillo.fiskcompat.anim;

import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

public final class AnimState implements Iterable<AnimState.Entry> {
   private static final EntityMap<Entity, AnimState> STATES = new EntityMap<>();
   private final LinkedList<AnimState.Entry> entries = new LinkedList<>();
   private final LinkedList<AnimState.Entry> queue = new LinkedList<>();
   public static Predicate<Entity> isLocalPlayer = e -> false;

   public AnimState() {
   }

   public static AnimState of(Entity e) {
      return STATES.computeIfAbsent(e, k -> new AnimState());
   }

   public static AnimState peek(Entity e) {
      return STATES.get(e);
   }

   public static void add(Entity e, PlayerAnim anim, int maxTicks, PlayerAnim next, int nextTicks, boolean relay) {
      Net.Anim msg = new Net.Anim(e.getId(), anim.ordinal(), maxTicks, next == null ? -1 : next.ordinal(), nextTicks);
      if (e.level().isClientSide) {
         of(e).add(new AnimState.Entry(anim, maxTicks, next == null ? null : new AnimState.Entry(next, nextTicks, null)));
         if (relay && isLocalPlayer.test(e)) {
            PacketDistributor.sendToServer(msg, new CustomPacketPayload[0]);
         }
      } else if (relay) {
         PacketDistributor.sendToPlayersTrackingEntity(e, msg, new CustomPacketPayload[0]);
      } else {
         PacketDistributor.sendToPlayersTrackingEntityAndSelf(e, msg, new CustomPacketPayload[0]);
      }
   }

   public static void add(Entity e, PlayerAnim anim, int maxTicks) {
      add(e, anim, maxTicks, null, 0, false);
   }

   public static void tickAll(Level level) {
      STATES.snapshot(true).forEach((e, s) -> {
         if (e.level() == level) {
            s.update(e);
         }
      });
   }

   public void update(Entity entity) {
      this.entries.removeIf(t -> t.update(entity));
      this.entries.addAll(this.queue);
      this.queue.clear();
   }

   public boolean removeIf(Predicate<AnimState.Entry> p) {
      return this.entries.removeIf(p);
   }

   public boolean contains(PlayerAnim anim) {
      for (AnimState.Entry e : this.entries) {
         if (e.anim == anim) {
            return true;
         }
      }

      return false;
   }

   public void add(AnimState.Entry e) {
      if (!this.contains(e.anim)) {
         this.entries.forEach(t -> t.isTop = false);
         this.entries.add(e);
         e.isTop = true;
         e.state = this;
      }
   }

   void queue(AnimState.Entry e) {
      if (!this.contains(e.anim)) {
         this.entries.forEach(t -> t.isTop = false);
         this.queue.forEach(t -> t.isTop = false);
         this.queue.add(e);
         e.isTop = true;
         e.state = this;
      }
   }

   public List<AnimState.Entry> entries() {
      return new ArrayList<>(this.entries);
   }

   @Override
   public Iterator<AnimState.Entry> iterator() {
      return this.entries.iterator();
   }

   public static final class Entry {
      public final PlayerAnim anim;
      final AnimState.Entry next;
      public final int maxTicks;
      public float timer;
      public float prevTimer;
      public int ticks;
      private boolean stopped;
      boolean isTop;
      AnimState state;
      public Object chosen;
      public Object chosenFor;

      public Entry(PlayerAnim anim, int maxTicks, AnimState.Entry next) {
         this.anim = anim;
         this.next = next;
         this.maxTicks = maxTicks;
      }

      boolean update(Entity entity) {
         PlayerAnim.Behavior b = this.anim.behavior;
         this.prevTimer = this.timer;
         if (!this.stopped && b.predicate() != null && !b.predicate().test(entity)) {
            this.stopped = true;
         }

         if (this.stopped) {
            if (!b.persist() || this.timer <= 0.0F) {
               return this.finish();
            }

            if (this.timer > 0.0F) {
               this.timer = Math.max(this.timer - 1.0F / (float)this.maxTicks, 0.0F);
            }
         } else if (b.override() != null) {
            this.timer = b.override().apply(entity);
         } else {
            this.timer = Math.min((float)this.ticks / (float)this.maxTicks, 1.0F);
         }

         return this.ticks <= this.maxTicks && ++this.ticks > this.maxTicks && !b.persist() ? this.finish() : false;
      }

      private boolean finish() {
         if (this.isTop && this.next != null && this.state != null) {
            this.state.queue(this.next);
         }

         return true;
      }

      public float timer(Entity entity, float pt) {
         float f = this.prevTimer + (this.timer - this.prevTimer) * pt;
         return this.anim.behavior.modifier() != null ? this.anim.behavior.modifier().apply(entity, f) : f;
      }
   }
}

package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.anim.PlayerAnim;
import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.WebRopeEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.ArrayList;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WebSwinging {
   public static final String TYPE = "fiskheroes:web_swinging";
   public static final String ZIP = "fiskheroes:web_zip";
   public static final String VAR = "fiskheroes:web_swinging";
   public static final String ROPE_ID = "fiskheroes:web_rope_id";
   private static final EntityMap<Entity, long[]> COOLDOWN = new EntityMap<>();

   private WebSwinging() {
   }

   private static ModifierEntry enabled(Entity e, String type) {
      if (e instanceof LivingEntity le) {
         ActiveHero hero = ActiveHero.of(le);
         return hero == null ? null : hero.enabledModifier(JSEntity.of(le), type);
      } else {
         return null;
      }
   }

   public static boolean canSwing(Entity e) {
      return enabled(e, "fiskheroes:web_swinging") != null;
   }

   public static WebRopeEntity rope(Entity e) {
      int id = DataStore.get(e, "fiskheroes:web_rope_id") instanceof Number n ? n.intValue() : -1;
      return id > -1 && e.level().getEntity(id) instanceof WebRopeEntity r ? r : null;
   }

   public static boolean isSwinging(Entity e) {
      WebRopeEntity r = rope(e);
      return r != null && num(e, "fiskheroes:web_swinging_timer") > 0.0 && !r.isDetached();
   }

   private static double num(Entity e, String var) {
      return DataStore.get(e, var) instanceof Number n ? n.doubleValue() : 0.0;
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         boolean controls = c.local || !(e instanceof Player) && !e.level().isClientSide;
         if (controls) {
            WebRopeEntity rope = rope(e);
            boolean attached = false;
            boolean swinging = false;
            boolean rappelling = false;
            if (!e.onGround() && rope != null) {
               attached = !rope.isDisconnected() && rope.hooked() == null;
               swinging = attached && rope.inGround() && !rope.isPullWeb;
               if (swinging && e.isShiftKeyDown()) {
                  rappelling = num(e, "fiskheroes:web_rappel_timer") > 0.0 || rope.getShooterVelocity() < 0.05;
               }
            }

            int since = (int)num(e, "fiskheroes:ticks_since_swinging");
            if (attached || !e.onGround() && since == 0) {
               since = 0;
            } else {
               since = Math.min(since + 1, 32767);
            }

            set(c, "fiskheroes:ticks_since_swinging", (short)since);
            incr(c, "fiskheroes:web_swinging_timer", 6.0, swinging);
            incr(c, "fiskheroes:web_rappel_timer", 8.0, rappelling);
            if (c.local && !m.isToggle()) {
               c.setLocal("fiskheroes:web_swinging", c.keyPressed("WEB_SWINGING"));
            }
         }
      }
   }

   private static void set(ModifierContext c, String var, Object v) {
      c.set(var, v);
      c.setLocal(var, v);
   }

   private static void incr(ModifierContext c, String var, double ticks, boolean on) {
      DataManagerApi.incr(c.entity, var, ticks, ticks, on, !on);
      c.setLocal(var, c.get(var));
   }

   public static boolean tryShootClient(Player p) {
      if (p.getMainHandItem().isEmpty() && DataStore.get(p, "fiskheroes:web_swinging") instanceof Boolean b && b) {
         ModifierEntry m = enabled(p, "fiskheroes:web_swinging");
         return m == null ? false : cooldown(p, 0, (int)m.num("cooldownTime", 5.0));
      } else {
         return false;
      }
   }

   private static boolean cooldown(Entity e, int slot, int ticks) {
      long[] last = COOLDOWN.computeIfAbsent(e, k -> new long[]{-1000L, -1000L});
      long now = e.level().getGameTime();
      if (now - last[slot] < (long)ticks) {
         return false;
      } else {
         last[slot] = now;
         return true;
      }
   }

   public static void shoot(ServerPlayer p) {
      if (p.getMainHandItem().isEmpty() && DataStore.get(p, "fiskheroes:web_swinging") instanceof Boolean b && b) {
         ModifierEntry m = enabled(p, "fiskheroes:web_swinging");
         if (m != null) {
            PlayerAnim anim = PlayerAnim.SWING_DEFAULT;
            double diff = (double)Mth.wrapDegrees(p.yBodyRot - p.getYRot());
            if (Math.random() < 0.25 + Math.min(Math.abs(diff) / 40.0, 0.5)) {
               anim = diff > 0.0 ? PlayerAnim.SWING_LEFT : PlayerAnim.SWING_RIGHT;
            }

            WebRopeEntity rope = WebRopeEntity.shoot(p, anim, false, 0.0F);
            p.level().addFreshEntity(rope);
            DataStore.set(p, "fiskheroes:web_rope_id", rope.getId());
            Net.soundTrigger(p, "fiskheroes:web_swinging", "SHOOT");
         }
      }
   }

   public static void zip(ServerPlayer p) {
      if (p.getMainHandItem().isEmpty()) {
         ModifierEntry m = enabled(p, "fiskheroes:web_zip");
         if (m != null && cooldown(p, 1, (int)m.num("cooldownTime", 20.0))) {
            WebRopeEntity rope = WebRopeEntity.shoot(p, null, true, (float)m.num("range", 48.0));
            p.level().addFreshEntity(rope);
            DataStore.set(p, "fiskheroes:web_rope_id", rope.getId());
            Net.soundTrigger(p, "fiskheroes:web_zip", "SHOOT");
            p.swing(InteractionHand.MAIN_HAND, true);
         }
      }
   }

   public static boolean scroll(Player p, int dir) {
      if (num(p, "fiskheroes:web_rappel_timer") < 1.0) {
         return false;
      } else {
         WebRopeEntity r = rope(p);
         if (r != null && r.rappel(dir)) {
            PacketDistributor.sendToServer(new Net.Rappel(r.getId(), dir), new CustomPacketPayload[0]);
         }

         return true;
      }
   }

   public static void rappel(ServerPlayer p, int ropeId, int dir) {
      if (p.level().getEntity(ropeId) instanceof WebRopeEntity r && r.getShooter() == p) {
         r.rappel(dir);
      }
   }

   public static void playerTick(Player p) {
      for (WebRopeEntity r : new ArrayList<WebRopeEntity>(p.level().getEntitiesOfClass(WebRopeEntity.class, p.getBoundingBox().inflate(128.0)))) {
         r.updateAll(p);
      }
   }
}

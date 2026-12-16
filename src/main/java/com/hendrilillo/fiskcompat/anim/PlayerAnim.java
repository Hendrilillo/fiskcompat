package com.hendrilillo.fiskcompat.anim;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.power.WallCrawling;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;

public enum PlayerAnim {
   SWING_DEFAULT("WEBSWING_DEFAULT", PlayerAnim.Behavior.SWING),
   SWING_RIGHT("WEBSWING_RIGHT", PlayerAnim.Behavior.SWING),
   SWING_LEFT("WEBSWING_LEFT", PlayerAnim.Behavior.SWING),
   WEB_ZIP("WEBSWING_ZIP", new PlayerAnim.Behavior(false, t -> !t.onGround(), null, null)),
   SWING_LEAP("WEBSWING_LEAP"),
   SWING_DIVE(
      "WEBSWING_DIVE",
      new PlayerAnim.Behavior(
         true, t -> !t.onGround() && num(t, "fiskheroes:web_swinging_timer") == 0.0 && num(t, "fiskheroes:gliding_timer") < 0.5, null, null
      )
   ),
   SWING_TRICK("WEBSWING_TRICK_DEFAULT"),
   SWING_TRICK_RIGHT("WEBSWING_TRICK_RIGHT"),
   SWING_TRICK_LEFT("WEBSWING_TRICK_LEFT"),
   SWING_SHOOT_RIGHT("WEBSWING_SHOOT_RIGHT", PlayerAnim.Behavior.SWING_SHOOT),
   SWING_SHOOT_LEFT("WEBSWING_SHOOT_LEFT", PlayerAnim.Behavior.SWING_SHOOT),
   WEB_SHOOT_RIGHT("WEBSHOOTER_SHOOT_RIGHT"),
   WEB_SHOOT_LEFT("WEBSHOOTER_SHOOT_LEFT"),
   WALL_CRAWL("WALL_CRAWL", new PlayerAnim.Behavior(true, t -> WallCrawling.side(t) > 1, null, null)),
   CEILING_CRAWL("CEILING_CRAWL", new PlayerAnim.Behavior(true, t -> true, t -> WallCrawling.invertTimer(t, 1.0F), null)),
   FLIGHT_DIVE("FLIGHT_DIVE", new PlayerAnim.Behavior(true, t -> {
      if (DataStore.get(t, "fiskheroes:flight_diving") instanceof Boolean b && b) {
         return true;
      }

      return false;
   }, null, null)),
   FLIGHT_DIVE_ROLL("FLIGHT_DIVE_ROLL");

   public static final Predicate<AnimState.Entry> SWINGS = t -> t.anim == SWING_DEFAULT || t.anim == SWING_RIGHT || t.anim == SWING_LEFT;
   public final String key;
   public final PlayerAnim.Behavior behavior;

   private PlayerAnim(String key, PlayerAnim.Behavior behavior) {
      this.key = key;
      this.behavior = behavior;
   }

   private PlayerAnim(String key) {
      this(key, PlayerAnim.Behavior.DEFAULT);
   }

   static double num(Entity e, String var) {
      return DataStore.get(e, var) instanceof Number n ? n.doubleValue() : 0.0;
   }

   public static record Behavior(boolean persist, Predicate<Entity> predicate, Function<Entity, Float> override, BiFunction<Entity, Float, Float> modifier) {
      static final PlayerAnim.Behavior DEFAULT = new PlayerAnim.Behavior(false, null, null, null);
      static final PlayerAnim.Behavior SWING = new PlayerAnim.Behavior(true, null, t -> (float)PlayerAnim.num(t, "fiskheroes:web_swinging_timer"), null);
      static final PlayerAnim.Behavior SWING_SHOOT = new PlayerAnim.Behavior(
         false, null, null, (t, f) -> f * (1.0F - (float)interp(t, "fiskheroes:web_swinging_timer"))
      );

      private static double interp(Entity e, String var) {
         return DataStore.getInterpolated(e, var, JSEntity.partialTicks) instanceof Number n ? n.doubleValue() : 0.0;
      }
   }
}

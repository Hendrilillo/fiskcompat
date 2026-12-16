package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.PowerProjectile;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.BeamCast;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import com.hendrilillo.fiskcompat.power.Griefing;
import com.hendrilillo.fiskcompat.power.Weaknesses;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class BeamGunItem extends Item implements GunLike, ModeItem {
   public final boolean cold;
   public static final float RANGE = 32.0F;

   public BeamGunItem(boolean cold) {
      super(new Properties().stacksTo(1));
      this.cold = cold;
   }

   public int warmup() {
      return this.cold ? 10 : 0;
   }

   private String permission() {
      return this.cold ? "USE_COLD_GUN" : "USE_HEAT_GUN";
   }

   public boolean canFire(LivingEntity e) {
      return GunItem.num(e, "fiskheroes:aiming_timer") >= 1.0F && GunItem.num(e, "fiskheroes:recoil") == 0.0F && ActiveHero.hasPermission(e, this.permission());
   }

   @Override
   public int modes() {
      return this.cold ? 2 : 1;
   }

   @Override
   public String modeKey(int mode) {
      return "tooltip.fiskheroes.cold_gun.mode." + (mode == 0 ? "beam" : "grenade");
   }

   @Override
   public int modeColor() {
      return 4693503;
   }

   @Override
   public String modePermission() {
      return this.permission();
   }

   @Override
   public void onChangeMode(Player p, ItemStack s, int from, int to) {
      GunItem.play(p, "item.coldgun.aim", 1.0F, 0.9F + (float)to * 0.1F);
   }

   public boolean grenade(ItemStack s) {
      return this.cold && ModeItem.mode(s, 2) == 1;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
      ItemStack stack = p.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND || !this.canFire(p)) {
         return InteractionResultHolder.pass(stack);
      } else if (this.grenade(stack)) {
         if (!level.isClientSide) {
            PowerProjectile ball = PowerProjectile.shoot(
                  p,
                  PowerProjectile.Kind.COLD_BALL,
                  DamageProfile.of(JsonParser.parseString("{\"damage\":9,\"types\":{\"COLD\":0.6,\"EXPLOSION\":0.4}}").getAsJsonObject())
               )
               .radius(1.0F);
            level.addFreshEntity(ball);
            GunItem.play(p, "item.coldgun.grenade", 1.0F, 1.0F);
            DataStore.set(p, "fiskheroes:prev_weapon_cooldown", 20);
            DataStore.set(p, "fiskheroes:recoil", 1.0F);
         }

         return InteractionResultHolder.fail(stack);
      } else {
         p.startUsingItem(hand);
         if (this.cold && !level.isClientSide) {
            GunItem.play(p, "item.coldgun.beam.start", 1.0F, 1.0F);
         }

         return InteractionResultHolder.consume(stack);
      }
   }

   public int getUseDuration(ItemStack stack, LivingEntity e) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public static int firing(LivingEntity e) {
      if (e.isUsingItem() && e.getUseItem().getItem() instanceof BeamGunItem g) {
         int used = e.getTicksUsingItem() - g.warmup();
         return used > 0 && g.canFire(e) ? used : 0;
      } else {
         return 0;
      }
   }

   public BeamGunItem.Hit cast(LivingEntity e, float pt) {
      BeamCast.Hit h = BeamCast.fromEyes(e, 32.0, this.cold ? 0.3 : 0.2, pt);
      return new BeamGunItem.Hit(h, h.end());
   }

   public void onUseTick(Level level, LivingEntity e, ItemStack stack, int remaining) {
      int used = this.getUseDuration(stack, e) - remaining;
      if (used > this.warmup() && this.canFire(e) && level instanceof ServerLevel sl) {
         BeamCast.Hit h = BeamCast.fromEyes(e, 32.0, this.cold ? 0.3 : 0.2, 1.0F);
         DataStore.set(e, "fiskheroes:heat_vision_length", (float)h.end().distanceTo(e.getEyePosition()));
         boolean grief = sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
         if (h.entity() instanceof LivingEntity t) {
            if (this.cold) {
               t.hurt(sl.damageSources().source(DamageTypes.FREEZE, e), 7.0F);
               t.setTicksFrozen(Math.min(t.getTicksRequiredToFreeze() + 140, t.getTicksFrozen() + 6));
            } else {
               t.hurt(sl.damageSources().source(DamageTypes.IN_FIRE, e), 5.0F);
               t.igniteForSeconds(5.0F);
               Weaknesses.applyHeat(t, 170);
            }
         } else if (h.block() != null && grief) {
            BlockPos pos = h.block().getBlockPos();
            Direction side = h.block().getDirection();
            if (this.cold) {
               frost(sl, pos, side, used);
            } else {
               burn(sl, pos, side);
            }
         }

         if (this.cold && used % 20 == 1) {
            GunItem.play(e, "item.coldgun.beam.loop", 1.0F, 1.0F);
         }
      }
   }

   private static void frost(ServerLevel l, BlockPos pos, Direction side, int used) {
      BlockState st = l.getBlockState(pos);
      if (st.getFluidState().isSource() && st.getFluidState().is(FluidTags.WATER)) {
         l.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
      } else if (st.is(Blocks.FIRE) || st.is(Blocks.SOUL_FIRE)) {
         l.removeBlock(pos, false);
      } else if (used % 8 == 0) {
         BlockPos at = !st.is(Blocks.SNOW) && !st.canBeReplaced() ? pos.relative(side) : pos;
         BlockState here = l.getBlockState(at);
         if (here.is(Blocks.SNOW)) {
            int n = (Integer)here.getValue(SnowLayerBlock.LAYERS);
            if (n < 8) {
               l.setBlockAndUpdate(at, (BlockState)here.setValue(SnowLayerBlock.LAYERS, n + 1));
            }
         } else if ((here.isAir() || here.canBeReplaced() && !here.liquid()) && Blocks.SNOW.defaultBlockState().canSurvive(l, at)) {
            l.setBlockAndUpdate(at, Blocks.SNOW.defaultBlockState());
         }
      }
   }

   private static void burn(ServerLevel l, BlockPos pos, Direction side) {
      BlockPos at = pos.relative(side);
      if (l.getBlockState(at).isAir() && l.getBlockState(pos).isFlammable(l, pos, side)) {
         l.setBlockAndUpdate(at, Blocks.FIRE.defaultBlockState());
      }

      Griefing.melt(l, pos, 7);
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity e, int remaining) {
      if (this.cold && !level.isClientSide && this.getUseDuration(stack, e) - remaining > this.warmup()) {
         GunItem.play(e, "item.coldgun.beam.stop", 1.0F, 1.0F);
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
      if (this.cold) {
         tip.add(
            Component.translatable(
                  "tooltip.fiskheroes.mode", new Object[]{Component.translatable(this.modeKey(ModeItem.mode(stack, 2))).withStyle(ChatFormatting.AQUA)}
               )
               .withStyle(ChatFormatting.GRAY)
         );
      }
   }

   public static record Hit(BeamCast.Hit hit, Vec3 end) {
   }
}

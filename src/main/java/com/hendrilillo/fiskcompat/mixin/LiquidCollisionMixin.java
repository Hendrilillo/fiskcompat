package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.power.SuperSpeed;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LiquidBlock.class})
public abstract class LiquidCollisionMixin {
   public LiquidCollisionMixin() {
   }

   @Inject(
      method = {"getCollisionShape"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fiskcompat$waterRun(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx, CallbackInfoReturnable<VoxelShape> cir) {
      if (!(ctx instanceof EntityCollisionContext ec) || !(ec.getEntity() instanceof LivingEntity e)) {
         return;
      }

      if (SuperSpeed.canRunOnWater(e, state.getFluidState())) {
         if (level.getFluidState(pos.above()).isEmpty()) {
            double h = (double)state.getFluidState().getHeight(level, pos);
            if (!(h <= 0.0)) {
               VoxelShape shape = Shapes.box(0.0, 0.0, 0.0, 1.0, h, 1.0);
               if (ctx.isAbove(shape, pos, true)) {
                  cir.setReturnValue(shape);
               }
            }
         }
      }
   }
}

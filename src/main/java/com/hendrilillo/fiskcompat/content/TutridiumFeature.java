package com.hendrilillo.fiskcompat.content;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class TutridiumFeature extends Feature<NoneFeatureConfiguration> {
   public TutridiumFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
      WorldGenLevel level = ctx.level();
      RandomSource rand = ctx.random();
      BlockPos origin = ctx.origin();
      if (!replaceable(level.getBlockState(origin))) {
         return false;
      } else {
         this.spread(level, rand, origin, origin, 0);
         return true;
      }
   }

   private static boolean replaceable(BlockState s) {
      return s.is(BlockTags.STONE_ORE_REPLACEABLES) || s.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
   }

   private void spread(WorldGenLevel level, RandomSource rand, BlockPos origin, BlockPos pos, int depth) {
      if (Math.abs(pos.getX() - origin.getX()) <= 6 && Math.abs(pos.getZ() - origin.getZ()) <= 6) {
         if (replaceable(level.getBlockState(pos))) {
            if (depth == 0) {
               level.setBlock(pos, ((Block)FiskContent.TUTRIDIUM_ORE.get()).defaultBlockState(), 2);
            } else if (rand.nextInt(4) == 0) {
               level.setBlock(pos, ((Block)FiskContent.TUTRIDIUM_STONE.get()).defaultBlockState(), 2);
            }

            for (Direction d : Direction.values()) {
               if ((float)depth < rand.nextFloat() * 1.5F) {
                  this.spread(level, rand, origin, pos.relative(d), depth + 1);
               }
            }
         }
      }
   }
}

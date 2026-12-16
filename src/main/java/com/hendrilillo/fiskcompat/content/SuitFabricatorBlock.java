package com.hendrilillo.fiskcompat.content;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SuitFabricatorBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
   public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
   private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 14.0, 16.0);
   public final boolean cosmic;

   public SuitFabricatorBlock(boolean cosmic, Properties properties) {
      super(properties);
      this.cosmic = cosmic;
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PART, BedPart.FOOT)
      );
   }

   protected MapCodec<? extends BaseEntityBlock> codec() {
      return simpleCodec(p -> new SuitFabricatorBlock(this.cosmic, p));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PART});
   }

   private static Direction toOther(BlockState state) {
      return state.getValue(PART) == BedPart.FOOT ? (Direction)state.getValue(FACING) : ((Direction)state.getValue(FACING)).getOpposite();
   }

   public static BlockPos base(BlockState state, BlockPos pos) {
      return state.getValue(PART) == BedPart.FOOT ? pos : pos.relative(((Direction)state.getValue(FACING)).getOpposite());
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      Direction dir = ctx.getHorizontalDirection();
      BlockPos other = ctx.getClickedPos().relative(dir);
      Level level = ctx.getLevel();
      return level.getBlockState(other).canBeReplaced(ctx) && level.getWorldBorder().isWithinBounds(other)
         ? (BlockState)this.defaultBlockState().setValue(FACING, dir)
         : null;
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide) {
         level.setBlock(pos.relative((Direction)state.getValue(FACING)), (BlockState)state.setValue(PART, BedPart.HEAD), 3);
         level.blockUpdated(pos, Blocks.AIR);
         state.updateNeighbourShapes(level, pos, 3);
      }
   }

   protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (dir != toOther(state)) {
         return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
      } else {
         return neighbor.is(this) && neighbor.getValue(PART) != state.getValue(PART) ? state : Blocks.AIR.defaultBlockState();
      }
   }

   public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && player.isCreative() && state.getValue(PART) == BedPart.HEAD) {
         BlockPos other = pos.relative(toOther(state));
         BlockState os = level.getBlockState(other);
         if (os.is(this) && os.getValue(PART) == BedPart.FOOT) {
            level.setBlock(other, Blocks.AIR.defaultBlockState(), 35);
            level.levelEvent(player, 2001, other, Block.getId(os));
         }
      }

      return super.playerWillDestroy(level, pos, state, player);
   }

   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SuitFabricatorBlockEntity be && level instanceof ServerLevel) {
         Containers.dropContents(level, pos, be);
         level.updateNeighbourForOutputSignal(pos, this);
      }

      super.onRemove(state, level, pos, newState, moving);
   }

   protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return SHAPE;
   }

   protected RenderShape getRenderShape(BlockState state) {
      return RenderShape.ENTITYBLOCK_ANIMATED;
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      BlockPos base = base(state, pos);
      if (level.getBlockEntity(base) instanceof SuitFabricatorBlockEntity be) {
         if (level.isClientSide) {
            return InteractionResult.SUCCESS;
         } else if (be.takeOutput(player)) {
            return InteractionResult.CONSUME;
         } else {
            if (player instanceof ServerPlayer sp) {
               sp.openMenu(be, buf -> buf.writeBlockPos(base));
            }

            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
      super.neighborChanged(state, level, pos, block, from, moving);
      if (!level.isClientSide) {
         BlockPos base = base(state, pos);
         if (level.getBlockEntity(base) instanceof SuitFabricatorBlockEntity be) {
            int power = Math.max(level.getBestNeighborSignal(base), level.getBestNeighborSignal(base.relative((Direction)state.getValue(FACING))));
            be.onRedstone(power);
         }
      }
   }

   protected boolean hasAnalogOutputSignal(BlockState state) {
      return true;
   }

   protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
      return level.getBlockEntity(base(state, pos)) instanceof SuitFabricatorBlockEntity be ? be.redstoneProgress() : 0;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(PART) == BedPart.FOOT ? new SuitFabricatorBlockEntity(pos, state) : null;
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return state.getValue(PART) == BedPart.FOOT
         ? createTickerHelper(type, (BlockEntityType)FiskContent.SUIT_FABRICATOR_BE.get(), SuitFabricatorBlockEntity::tick)
         : null;
   }
}

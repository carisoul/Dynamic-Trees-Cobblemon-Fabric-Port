package com.dtteam.dtcobblemon.leaves;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.dtteam.dynamictrees.block.leaves.DynamicLeavesBlock;
import com.dtteam.dynamictrees.block.leaves.LeavesProperties;
import com.dtteam.dynamictrees.tree.ChunkTreeHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DynamicSaccharineLeavesBlock extends DynamicLeavesBlock {
   public static final IntegerProperty HONEY = BlockStateProperties.AGE_2;
   public static final int MAX_HONEY = 2;
   public static final int MIN_HONEY = 0;

   public DynamicSaccharineLeavesBlock(LeavesProperties leavesProperties, Properties properties) {
      super(leavesProperties, properties);
      this.registerDefaultState((BlockState)this.defaultBlockState().setValue(HONEY, 0));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{HONEY});
      super.createBlockStateDefinition(builder);
   }

   public int updateHydro(LevelAccessor accessor, BlockPos pos, BlockState state, boolean worldGen) {
      LeavesProperties leavesProperties = this.getLeavesProperties();
      int oldHydro = (Integer)state.getValue(DISTANCE);
      if (!ChunkTreeHelper.canCheckSurroundings(accessor, pos, 2)) {
         return oldHydro;
      } else {
         int newHydro = this.getHydrationLevelFromNeighbors(accessor, pos, leavesProperties);
         if (oldHydro != newHydro) {
            BlockState placeState = this.getLeavesBlockStateForPlacementWithHoney(
               accessor, pos, state, leavesProperties.getDynamicLeavesState(newHydro), worldGen, oldHydro
            );
            boolean decayed = newHydro == 0;
            int flag = decayed ? 3 : (this.appearanceChangesWithHydro(oldHydro, newHydro) ? 2 : 4);
            accessor.setBlock(pos, placeState, flag);
         }

         return newHydro;
      }
   }

   @NotNull
   private BlockState getLeavesBlockStateForPlacementWithHoney(
      LevelAccessor accessor, BlockPos pos, BlockState oldState, BlockState newHydroState, boolean worldGen, int oldHydro
   ) {
      if (oldState.hasProperty(HONEY)) {
         int honey = (Integer)oldState.getValue(HONEY);
         if (newHydroState.hasProperty(HONEY)) {
            newHydroState = (BlockState)newHydroState.setValue(HONEY, honey);
         }
      }

      return this.getLeavesBlockStateForPlacement(accessor, pos, newHydroState, oldHydro, worldGen);
   }

   public boolean isEntityPassable(@Nullable Entity entity) {
      if (entity instanceof PokemonEntity pokemon && pokemon.canPathThroughSaccLeaves()) {
         return true;
      }

      return super.isEntityPassable(entity);
   }

   protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
      return true;
   }

   @Override
   protected SoundType getSoundType(BlockState state) {
      // Fabric: vanilla one-argument hook (NeoForge used the positional IBlockExtension overload).
      SoundType defaultType = super.getSoundType(state);
      return state.hasProperty(HONEY) && state.getValue(HONEY) > 0
         ? new SoundType(
            defaultType.volume,
            defaultType.pitch,
            defaultType.getBreakSound(),
            SoundEvents.HONEY_BLOCK_STEP,
            defaultType.getPlaceSound(),
            SoundEvents.HONEY_BLOCK_HIT,
            SoundEvents.HONEY_BLOCK_FALL
         )
         : defaultType;
   }

   public boolean isRandomlyTicking(BlockState state) {
      return true;
   }

   public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
      int currentAge = (Integer)state.getValue(HONEY);
      if (currentAge > 0 && random.nextInt(2) == 0) {
         for (int i = 1; i <= 10; i++) {
            BlockPos belowPos = pos.below(i);
            BlockState belowState = world.getBlockState(belowPos);
            if (!belowState.isAir()) {
               if (belowState.getBlock() instanceof DynamicSaccharineLeavesBlock) {
                  int belowAge = (Integer)belowState.getValue(HONEY);
                  if (belowAge < 2) {
                     world.setBlock(pos, this.changeAge(state, -1), 2);
                     world.setBlock(belowPos, this.changeAge(belowState, 1), 2);
                  }
               }
               break;
            }
         }
      }

      super.randomTick(state, world, pos, random);
   }

   public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
      if (!(Boolean)state.getValue(WATERLOGGED) && fluidState.getType() == Fluids.WATER) {
         boolean hasHoney = (Integer)state.getValue(HONEY) > 0;
         if (!level.isClientSide()) {
            BlockState newState = (BlockState)state.setValue(WATERLOGGED, true);
            if (hasHoney) {
               newState = (BlockState)newState.setValue(HONEY, 0);
            }

            level.setBlock(pos, newState, 3);
            level.scheduleTick(pos, fluidState.getType(), fluidState.getType().getTickDelay(level));
         }

         if (hasHoney && level instanceof Level lvl) {
            this.spawnDestroyHoneyParticles(lvl, pos, state);
         }

         return true;
      } else {
         return false;
      }
   }

   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
      int particleCount = random.nextInt(3);
      if ((Integer)state.getValue(HONEY) == 1) {
         for (int i = 0; i < particleCount; i++) {
            this.spawnHoneyParticles(level, pos, state, 0.025F);
         }
      } else if ((Integer)state.getValue(HONEY) == 2) {
         for (int i = 0; i < particleCount; i++) {
            this.spawnHoneyParticles(level, pos, state, 0.05F);
         }
      }
   }

   private void spawnHoneyParticles(Level level, BlockPos pos, BlockState state, float rate) {
      if (state.getFluidState().isEmpty() && level.random.nextFloat() < rate) {
         VoxelShape shape = state.getShape(level, pos);
         double d = shape.max(Axis.Y);
         if (d >= 1.0 && !state.is(BlockTags.IMPERMEABLE)) {
            double e = shape.min(Axis.Y);
            if (e > 0.0) {
               this.addHoneyParticle(level, pos, shape, (double)pos.getY() + e - 0.05);
            } else {
               BlockPos below = pos.below();
               BlockState belowState = level.getBlockState(below);
               VoxelShape shape2 = belowState.getCollisionShape(level, below);
               double f = shape2.max(Axis.Y);
               if ((f < 1.0 || !belowState.isSolidRender(level, below)) && belowState.getFluidState().isEmpty()) {
                  this.addHoneyParticle(level, pos, shape, (double)pos.getY() - 0.05);
               }
            }
         }
      }
   }

   private void addHoneyParticle(Level level, BlockPos pos, VoxelShape shape, double height) {
      this.addHoneyParticle(
         level,
         (double)pos.getX() + shape.min(Axis.X),
         (double)pos.getX() + shape.max(Axis.X),
         (double)pos.getZ() + shape.min(Axis.Z),
         (double)pos.getZ() + shape.max(Axis.Z),
         height
      );
   }

   private void addHoneyParticle(Level level, double minX, double maxX, double minZ, double maxZ, double height) {
      level.addParticle(
         ParticleTypes.DRIPPING_HONEY, Mth.lerp(level.random.nextDouble(), minX, maxX), height, Mth.lerp(level.random.nextDouble(), minZ, maxZ), 0.0, 0.0, 0.0
      );
   }

   @NotNull
   public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!(Boolean)state.getValue(WATERLOGGED)) {
         ItemStack item = player.getItemInHand(hand);
         boolean isGlassBottle = item.is(Items.GLASS_BOTTLE);
         boolean isHoneyBottle = item.is(Items.HONEY_BOTTLE);
         if (isGlassBottle && !this.isAtMinAge(state)) {
            item.consume(1, player);
            player.addItem(new ItemStack(Items.HONEY_BOTTLE));
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS);
            level.setBlock(pos, (BlockState)state.setValue(HONEY, 0), 2);
            level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
            return ItemInteractionResult.SUCCESS;
         }

         if (isHoneyBottle && !this.isAtMaxAge(state)) {
            item.consume(1, player);
            level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS);
            level.setBlock(pos, (BlockState)state.setValue(HONEY, 2), 2);
            level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
            return ItemInteractionResult.SUCCESS;
         }
      }

      return super.useItemOn(stack, state, level, pos, player, hand, hit);
   }

   private boolean isAtMaxAge(BlockState state) {
      return (Integer)state.getValue(HONEY) == 2;
   }

   private boolean isAtMinAge(BlockState state) {
      return (Integer)state.getValue(HONEY) == 0;
   }

   private BlockState changeAge(BlockState state, int value) {
      int newAge = Mth.clamp((Integer)state.getValue(HONEY) + value, 0, 2);
      return (BlockState)state.setValue(HONEY, newAge);
   }

   private void spawnDestroyHoneyParticles(Level level, BlockPos pos, BlockState state) {
      if (!this.isAtMinAge(state)) {
         int amount = this.isAtMaxAge(state) ? 30 : 10;

         for (int i = 0; i < amount; i++) {
            double ox = level.random.nextDouble() * 1.2 - 0.6;
            double oy = level.random.nextDouble() * 1.2 - 0.6;
            double oz = level.random.nextDouble() * 1.2 - 0.6;
            level.addParticle(
               ParticleTypes.FALLING_HONEY, (double)pos.getX() + 0.5 + ox, (double)pos.getY() + 0.5 + oy, (double)pos.getZ() + 0.5 + oz, 0.0, 1.0, 0.0
            );
         }
      }
   }

   public void spawnDestroyParticles(Level level, Player player, BlockPos pos, BlockState state) {
      this.spawnDestroyHoneyParticles(level, pos, state);
      super.spawnDestroyParticles(level, player, pos, (BlockState)state.setValue(HONEY, (Integer)state.getValue(HONEY)));
   }
}

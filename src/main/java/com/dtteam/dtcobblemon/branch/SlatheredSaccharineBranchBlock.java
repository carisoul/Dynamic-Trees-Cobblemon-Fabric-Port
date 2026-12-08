package com.dtteam.dtcobblemon.branch;

import com.bedrockk.molang.runtime.value.DoubleValue;
import com.bedrockk.molang.runtime.value.MoValue;
import com.cobblemon.mod.common.entity.MoLangScriptingEntity;
import com.dtteam.dynamictrees.DynamicTrees.DestroyMode;
import com.dtteam.dynamictrees.block.branch.BasicBranchBlock;
import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.tree.TreeHelper;
import com.dtteam.dynamictrees.tree.family.Family;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SlatheredSaccharineBranchBlock extends BasicBranchBlock {
   public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

   public SlatheredSaccharineBranchBlock(ResourceLocation name, Properties blockProperties) {
      super(name, blockProperties);
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
      super.createBlockStateDefinition(builder);
   }

   public int setRadius(LevelAccessor level, BlockPos pos, int radius, @Nullable Direction originDir, int flags) {
      BlockState currentState = level.getBlockState(pos);
      Direction honeyDirection = currentState.is(this) ? (Direction)currentState.getValue(FACING) : Plane.HORIZONTAL.getRandomDirection(level.getRandom());
      return this.setRadius(level, pos, radius, flags, honeyDirection);
   }

   public int setRadius(LevelAccessor level, BlockPos pos, int radius, int flags, Direction honeyDirection) {
      destroyMode = DestroyMode.SET_RADIUS;
      boolean replacingWater = level.getBlockState(pos).getFluidState() == Fluids.WATER.getSource(false);
      boolean setWaterlogged = replacingWater && radius <= 7;
      BlockState newState = (BlockState)((BlockState)this.getStateForRadius(radius).setValue(WATERLOGGED, setWaterlogged)).setValue(FACING, honeyDirection);
      level.setBlock(pos, newState, flags);
      destroyMode = DestroyMode.SLOPPY;
      return radius;
   }

   protected ItemInteractionResult useItemOn(
      ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult
   ) {
      ItemStack itemStack = player.getItemInHand(hand);
      Item waterBottle = PotionContents.createItemStack(Items.POTION, Potions.WATER).getItem();
      Direction blockFace = hitResult.getDirection();
      if (itemStack.is(waterBottle) && state.getValue(FACING) == blockFace) {
         if (!level.isClientSide) {
            level.playSound(null, pos, SoundEvents.GENERIC_SWIM, SoundSource.BLOCKS);
            this.removeHoney(level, pos);
         }

         this.spawnParticlesAtBlockFace(ParticleTypes.SPLASH, level, pos, blockFace, 40);
         return ItemInteractionResult.SUCCESS;
      } else {
         return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
      }
   }

   public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
      boolean wasPlaced = super.placeLiquid(level, pos, state, fluidState);
      if (wasPlaced) {
         this.removeHoney(level, pos);
      }

      return wasPlaced;
   }

   protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
      Direction facingDirection = (Direction)state.getValue(FACING);
      BlockPos targetPos = pos.relative(facingDirection);
      if (neighborPos.equals(targetPos)) {
         FluidState fluidState = level.getFluidState(neighborPos);
         if (fluidState.getAmount() > 3) {
            level.playSound(null, pos, SoundEvents.GENERIC_SWIM, SoundSource.BLOCKS);
            this.removeHoney(level, pos);
         }
      }

      super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
   }

   private void removeHoney(LevelAccessor level, BlockPos pos) {
      Family family = this.getFamily();
      int rad = TreeHelper.getRadius(level, pos);
      if (rad > 0 && family.getBranch().isPresent()) {
         SaccharineBranchBlock.changeLogType(level, pos, (BranchBlock)family.getBranch().get(), rad, null);
      }
   }

   public void spawnParticlesAtBlockFace(ParticleOptions particle, Level level, BlockPos pos, Direction direction, int amount) {
      RandomSource random = level.random;

      for (int i = 0; i < amount; i++) {
         double posX;
         double posY;
         double posZ;
         switch (direction) {
            case UP:
               posX = (double)pos.getX() + random.nextDouble();
               posY = (double)pos.getY() + 1.0;
               posZ = (double)pos.getZ() + random.nextDouble();
               break;
            case DOWN:
               posX = (double)pos.getX() + random.nextDouble();
               posY = (double)pos.getY();
               posZ = (double)pos.getZ() + random.nextDouble();
               break;
            case NORTH:
               posX = (double)pos.getX() + random.nextDouble();
               posY = (double)pos.getY() + random.nextDouble();
               posZ = (double)pos.getZ();
               break;
            case SOUTH:
               posX = (double)pos.getX() + random.nextDouble();
               posY = (double)pos.getY() + random.nextDouble();
               posZ = (double)pos.getZ() + 1.0;
               break;
            case EAST:
               posX = (double)pos.getX() + 1.0;
               posY = (double)pos.getY() + random.nextDouble();
               posZ = (double)pos.getZ() + random.nextDouble();
               break;
            case WEST:
               posX = (double)pos.getX();
               posY = (double)pos.getY() + random.nextDouble();
               posZ = (double)pos.getZ() + random.nextDouble();
               break;
            default:
               continue;
         }

         level.addParticle(particle, posX, posY, posZ, 0.0, 0.0, 0.0);
      }
   }

   @NotNull
   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if (context instanceof EntityCollisionContext eContext
         && TreeHelper.getRadius(level, pos) < 8
         && eContext.getEntity() instanceof MoLangScriptingEntity moEntity
         && ((MoValue)moEntity.getConfig().getMap().getOrDefault("can_path_through_sacc_leaves", DoubleValue.ZERO)).asDouble() == 1.0) {
         return Shapes.empty();
      }

      return super.getCollisionShape(state, level, pos, context);
   }
}

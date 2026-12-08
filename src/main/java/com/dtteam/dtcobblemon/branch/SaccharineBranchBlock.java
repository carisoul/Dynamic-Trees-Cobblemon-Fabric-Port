package com.dtteam.dtcobblemon.branch;

import com.dtteam.dtcobblemon.tree.SaccharineFamily;
import com.dtteam.dynamictrees.block.branch.BasicBranchBlock;
import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.tree.TreeHelper;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class SaccharineBranchBlock extends BasicBranchBlock {
   public SaccharineBranchBlock(ResourceLocation name, Properties blockProperties) {
      super(name, blockProperties);
   }

   public static void changeLogType(LevelAccessor level, BlockPos pos, BranchBlock branch, int radius, Direction honeyDirection) {
      changeLogType(level, pos, branch, radius, honeyDirection, null, null);
   }

   public static void changeLogType(
      LevelAccessor level, BlockPos pos, BranchBlock branch, int radius, Direction honeyDirection, @Nullable Player player, @Nullable ItemStack itemStack
   ) {
      if (branch instanceof SlatheredSaccharineBranchBlock slatheredBranch) {
         slatheredBranch.setRadius(level, pos, radius, 3, honeyDirection);
      } else {
         branch.setRadius(level, pos, radius, null, 3);
      }

      if (player != null && !player.hasInfiniteMaterials() && itemStack != null) {
         itemStack.consume(1, player);
         ItemStack glassBottle = new ItemStack(Items.GLASS_BOTTLE);
         if (!player.addItem(glassBottle)) {
            player.drop(glassBottle, false);
         }
      }
   }

   public ItemInteractionResult useItemOn(
      ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult
   ) {
      ItemStack itemStack = player.getItemInHand(hand);
      Direction blockFace = hitResult.getDirection();
      if (!level.isClientSide()
         && blockFace != Direction.UP
         && blockFace != Direction.DOWN
         && itemStack.is(Items.HONEY_BOTTLE)
         && level.getFluidState(pos.relative(blockFace)).getAmount() <= 3
         && !(Boolean)state.getValue(WATERLOGGED)
         && !TreeHelper.isBranch(level.getBlockState(pos.relative(blockFace)))
         && this.getFamily() instanceof SaccharineFamily saccharineFamily) {
         int var15 = TreeHelper.getRadius(level, pos);
         Optional<BranchBlock> branchOpt = saccharineFamily.getSlatheredBranch();
         if (!branchOpt.isEmpty()
            && branchOpt.get() instanceof SlatheredSaccharineBranchBlock branch
            && var15 > 0
            && var15 >= saccharineFamily.getMinimumRadiusForSlathering()) {
            changeLogType(level, pos, branch, var15, blockFace, player, itemStack);
            level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS);
            return ItemInteractionResult.SUCCESS;
         } else {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
         }
      } else {
         return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
      }
   }
}

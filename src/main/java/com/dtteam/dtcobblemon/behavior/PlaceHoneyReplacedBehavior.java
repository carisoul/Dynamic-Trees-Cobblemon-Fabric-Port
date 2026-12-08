package com.dtteam.dtcobblemon.behavior;

import com.cobblemon.mod.common.CobblemonActivities;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonMemories;
import com.dtteam.dtcobblemon.leaves.DynamicSaccharineLeavesBlock;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public class PlaceHoneyReplacedBehavior extends Behavior<LivingEntity> {
   private int successfulPollinationTicks = 0;
   private int lastSoundPlayedTick = 0;
   private Vec3 hoverPos = null;

   public PlaceHoneyReplacedBehavior(Behavior<LivingEntity> original) {
      super(original.entryCondition, original.minDuration, original.maxDuration);
   }

   protected boolean checkExtraStartConditions(ServerLevel level, LivingEntity owner) {
      if (!level.isNight() && !level.isRaining()) {
         boolean hasNectar = owner.getBrain().getMemory(CobblemonMemories.HAS_NECTAR).orElse(false);
         if (!hasNectar) {
            return false;
         } else {
            Optional<BlockPos> opt = owner.getBrain().getMemory(CobblemonMemories.NEARBY_SACC_LEAVES);
            if (opt.isEmpty()) {
               return false;
            } else {
               BlockPos pos = opt.get();
               return !isValidLeaves(level, pos) ? false : Vec3.atCenterOf(pos).distanceTo(owner.position()) <= 1.2;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean isValidLeaves(ServerLevel level, BlockPos pos) {
      Block block = level.getBlockState(pos).getBlock();
      return block == CobblemonBlocks.SACCHARINE_LEAVES || block instanceof DynamicSaccharineLeavesBlock;
   }

   protected boolean canStillUse(ServerLevel level, LivingEntity owner, long gameTime) {
      return this.checkExtraStartConditions(level, owner) && owner.getBrain().activeActivities.contains(CobblemonActivities.POKEMON_POLLINATION);
   }

   protected void start(ServerLevel level, LivingEntity owner, long gameTime) {
      super.start(level, owner, gameTime);
      this.hoverPos = null;
   }

   protected void tick(ServerLevel level, LivingEntity entity, long gameTime) {
      this.successfulPollinationTicks++;
      if (entity instanceof Mob owner) {
         if (owner.getRandom().nextFloat() < 0.05F && this.successfulPollinationTicks > this.lastSoundPlayedTick + 60) {
            this.lastSoundPlayedTick = this.successfulPollinationTicks;
            owner.playSound(SoundEvents.BEEHIVE_DRIP, 1.0F, 1.0F);
         }

         BlockPos leavesPos = (BlockPos)owner.getBrain().getMemory(CobblemonMemories.NEARBY_SACC_LEAVES).orElse(null);
         boolean reachedHover = this.hoverPos == null || owner.position().distanceTo(this.hoverPos) <= 0.1;
         boolean randomMove = owner.getRandom().nextInt(40) == 0;
         if (reachedHover && randomMove) {
            if (this.hoverPos == null) {
               this.hoverPos = leavesPos != null ? Vec3.atBottomCenterOf(leavesPos).add(0.0, 0.4, 0.0) : null;
            }

            if (leavesPos != null) {
               RandomSource rnd = owner.getRandom();
               this.hoverPos = Vec3.atBottomCenterOf(leavesPos)
                  .add((rnd.nextDouble() * 2.0 - 1.0) * 0.2, 0.3 + (rnd.nextDouble() * 2.0 - 1.0) * 0.14285714285714285, (rnd.nextDouble() * 2.0 - 1.0) * 0.2);
               owner.getMoveControl().setWantedPosition(this.hoverPos.x(), this.hoverPos.y(), this.hoverPos.z(), 0.35);
               owner.getLookControl().setLookAt(Vec3.atBottomCenterOf(leavesPos).add(0.0, 0.5, 0.0));
            }
         } else if (!reachedHover && this.hoverPos != null) {
            owner.getMoveControl().setWantedPosition(this.hoverPos.x(), this.hoverPos.y(), this.hoverPos.z(), 0.35);
         }
      }
   }

   protected void stop(ServerLevel level, LivingEntity owner, long gameTime) {
      if (this.successfulPollinationTicks > 250) {
         BlockPos blockPos = (BlockPos)owner.getBrain().getMemory(CobblemonMemories.NEARBY_SACC_LEAVES).orElse(null);
         if (blockPos != null) {
            BlockState state = level.getBlockState(blockPos);
            if (state.hasProperty(BlockStateProperties.AGE_2)) {
               int age = (Integer)state.getValue(BlockStateProperties.AGE_2);
               if (age < 2) {
                  owner.getBrain().eraseMemory(CobblemonMemories.HAS_NECTAR);
                  BlockState newState = (BlockState)state.setValue(BlockStateProperties.AGE_2, age + 1);
                  level.setBlock(blockPos, newState, 3);
               }
            }
         }
      }

      this.successfulPollinationTicks = 0;
      owner.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
   }
}

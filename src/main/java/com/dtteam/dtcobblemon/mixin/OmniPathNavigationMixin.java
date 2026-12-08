package com.dtteam.dtcobblemon.mixin;

import com.cobblemon.mod.common.entity.ai.OmniPathNavigation;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.dtteam.dtcobblemon.leaves.DynamicSaccharineLeavesBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fabric note: createPath and getGroundY override vanilla PathNavigation methods, so unlike on NeoForge they have to be
 * remapped (intermediary names in production). The shadowed members are Cobblemon's own and are not remapped.
 */
@Mixin(OmniPathNavigation.class)
public abstract class OmniPathNavigationMixin {
   @Final
   @Shadow(remap = false)
   private Level world;
   @Final
   @Shadow(remap = false)
   private Mob entity;

   @Shadow(remap = false)
   public abstract Path findPath(BlockPos target, int distance);

   @Inject(method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;", at = @At("RETURN"), cancellable = true)
   private void createPath(BlockPos target, int distance, CallbackInfoReturnable<Path> cir) {
      BlockState blockState = this.world.getBlockState(target);
      if (blockState.getBlock() instanceof DynamicSaccharineLeavesBlock
         && this.entity instanceof PokemonEntity pokemonEntity
         && pokemonEntity.canPathThroughSaccLeaves()) {
         cir.setReturnValue(this.findPath(target, distance));
      }
   }

   @Inject(method = "getGroundY(Lnet/minecraft/world/phys/Vec3;)D", at = @At("RETURN"), cancellable = true)
   private void getGroundY(Vec3 vec, CallbackInfoReturnable<Double> cir) {
      BlockPos blockPos = BlockPos.containing(vec);
      if (this.world.getBlockState(blockPos).getBlock() instanceof DynamicSaccharineLeavesBlock
         && this.entity instanceof PokemonEntity pokemonEntity
         && pokemonEntity.canPathThroughSaccLeaves()) {
         cir.setReturnValue(vec.y + 0.5);
      }
   }
}

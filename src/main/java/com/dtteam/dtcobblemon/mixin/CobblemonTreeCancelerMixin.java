package com.dtteam.dtcobblemon.mixin;

import com.cobblemon.mod.fabric.CobblemonFabric;
import com.dtteam.dtcobblemon.DynamicTreesCobblemon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops Cobblemon adding its own (static) apricorn and saccharine tree features: Dynamic Trees grows them instead. */
@Mixin(value = CobblemonFabric.class, remap = false)
public class CobblemonTreeCancelerMixin {
   @Inject(method = "addFeatureToWorldGen", at = @At("HEAD"), cancellable = true)
   private void cancelTreeGen(@NotNull ResourceKey<PlacedFeature> feature, @NotNull Decoration step, @Nullable TagKey<Biome> validTag, CallbackInfo ci) {
      if (DynamicTreesCobblemon.DisableCobblemonTrees
         && feature.isFor(Registries.PLACED_FEATURE)
         && Decoration.VEGETAL_DECORATION.equals(step)
         && feature.location().getPath().contains("tree")) {
         ci.cancel();
      }
   }
}

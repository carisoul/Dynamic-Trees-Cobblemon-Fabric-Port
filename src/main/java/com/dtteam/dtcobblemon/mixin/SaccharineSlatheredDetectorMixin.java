package com.dtteam.dtcobblemon.mixin;

import com.cobblemon.mod.common.api.spawning.influence.SaccharineLogSlatheredInfluence;
import com.cobblemon.mod.common.api.spawning.influence.SpatialSpawningZoneInfluence;
import com.cobblemon.mod.common.api.spawning.influence.SpawningZoneInfluence;
import com.cobblemon.mod.common.api.spawning.prospecting.SaccharineLogSlatheredDetector;
import com.cobblemon.mod.common.api.spawning.spawner.Spawner;
import com.cobblemon.mod.common.api.spawning.spawner.SpawningZoneInput;
import com.dtteam.dtcobblemon.init.DTCobblemonPoiTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({SaccharineLogSlatheredDetector.class})
public class SaccharineSlatheredDetectorMixin {
   @Final
   @Shadow(remap = false)
   public static int RANGE;

   @Inject(
      method = {"detectFromInput"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void detectFromInput(Spawner spawner, SpawningZoneInput input, CallbackInfoReturnable<List<SpawningZoneInfluence>> cir) {
      List<SpawningZoneInfluence> listOfInfluences = (List<SpawningZoneInfluence>)cir.getReturnValue();
      ServerLevel world = input.getWorld();
      int searchRange = RANGE + (int)Math.ceil(Math.sqrt(Math.pow((double)input.getLength(), 2.0) + Math.pow((double)input.getWidth(), 2.0)));
      BlockPos centerPos = BlockPos.containing(input.getCenter());

      for (BlockPos pos : world.getPoiManager()
         .findAll(holder -> holder.is(DTCobblemonPoiTypes.SACCHARINE_BRANCH_SLATHERED_KEY), posx -> true, centerPos, searchRange, Occupancy.ANY)
         .toList()) {
         listOfInfluences.add(new SpatialSpawningZoneInfluence(pos, (float)RANGE, new SaccharineLogSlatheredInfluence(pos)));
      }

      cir.setReturnValue(listOfInfluences);
   }
}

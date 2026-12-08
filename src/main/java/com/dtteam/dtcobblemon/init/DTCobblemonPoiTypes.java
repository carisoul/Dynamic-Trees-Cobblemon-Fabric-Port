package com.dtteam.dtcobblemon.init;

import com.dtteam.dtcobblemon.DynamicTreesCobblemon;
import com.dtteam.dtcobblemon.tree.SaccharineFamily;
import com.dtteam.dynamictrees.tree.family.Family;
import com.google.common.collect.ImmutableSet;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.apache.logging.log4j.LogManager;

public class DTCobblemonPoiTypes {
   public static final ResourceKey<PoiType> SACCHARINE_BRANCH_SLATHERED_KEY =
      ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, DynamicTreesCobblemon.location("saccharine_branch_slathered"));
   public static PoiType SACCHARINE_BRANCH_SLATHERED;

   public static void register() {
      Family.REGISTRY.runOnNextLock(Family.REGISTRY.generateIfValidRunnable(
         DynamicTreesCobblemon.location("saccharine"),
         family -> {
            if (family.isValid() && family instanceof SaccharineFamily saccharine) {
               saccharine.getSlatheredBranch().ifPresent(branch -> SACCHARINE_BRANCH_SLATHERED = PointOfInterestHelper.register(
                  SACCHARINE_BRANCH_SLATHERED_KEY.location(), 0, 1, ImmutableSet.copyOf(branch.getStateDefinition().getPossibleStates())));
            }
         },
         () -> LogManager.getLogger().warn("Could not register saccharine branch block POI.")));
   }
}

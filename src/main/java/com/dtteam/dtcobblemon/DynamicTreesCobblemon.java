package com.dtteam.dtcobblemon;

import com.dtteam.dtcobblemon.init.DTCobblemonJsonAppliers;
import com.dtteam.dtcobblemon.init.DTCobblemonPoiTypes;
import com.dtteam.dtcobblemon.init.DTCobblemonRegistries;
import com.dtteam.dynamictrees.api.DynamicTreesAddonEntrypoint;
import com.dtteam.dynamictrees.api.resource.loading.StagedApplierResourceLoader;
import com.dtteam.dynamictrees.api.resource.loading.preparation.JsonRegistryResourceLoader;
import com.dtteam.dynamictrees.deserialization.PropertyAppliers;
import com.dtteam.dynamictrees.registry.FabricRegistryHandler;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;

/**
 * Fabric entry points. Dynamic Trees on Fabric does not fire its registry events: addons register their types,
 * gen features and cell kits directly from {@link #onDynamicTreesPreSetup()}, which Dynamic Trees calls from its own
 * initializer just before it loads tree packs and locks its registries.
 */
public class DynamicTreesCobblemon implements ModInitializer, DynamicTreesAddonEntrypoint {
   public static final String MOD_ID = "dtcobblemon";
   public static boolean DisableCobblemonTrees = true;
   public static final ResourceLocation SLATHERED_BRANCH = location("slathered_branch");

   @Override
   public void onInitialize() {
      // Everything happens in onDynamicTreesPreSetup, which runs inside Dynamic Trees' own initializer.
   }

   @Override
   public void onDynamicTreesPreSetup() {
      FabricRegistryHandler.setup(MOD_ID);
      DTCobblemonRegistries.register();
      DTCobblemonPoiTypes.register();
   }

   @Override
   @SuppressWarnings("unchecked")
   public <O, I> void onRegisterStagedApplier(StagedApplierResourceLoader.ApplierStage stage, PropertyAppliers<O, I> appliers, String identifier) {
      if (JsonRegistryResourceLoader.FAMILY.equals(identifier)
         && (stage == StagedApplierResourceLoader.ApplierStage.RELOAD || stage == StagedApplierResourceLoader.ApplierStage.GATHER_DATA)) {
         DTCobblemonJsonAppliers.registerFamilyAppliers((PropertyAppliers) appliers);
      }
      if (JsonRegistryResourceLoader.FAMILY.equals(identifier) && stage == StagedApplierResourceLoader.ApplierStage.LOAD) {
         DTCobblemonJsonAppliers.registerRuntimeTextureOverrides((PropertyAppliers) appliers);
      }
   }

   public static ResourceLocation location(String path) {
      return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
   }
}

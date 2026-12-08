package com.dtteam.dtcobblemon.init;

import com.dtteam.dtcobblemon.DynamicTreesCobblemon;
import com.dtteam.dtcobblemon.tree.SaccharineFamily;
import com.dtteam.dynamictrees.deserialization.PropertyAppliers;
import com.dtteam.dynamictrees.tree.family.Family;
import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public class DTCobblemonJsonAppliers {
   public static void registerFamilyAppliers(PropertyAppliers<Family, JsonElement> appliers) {
      appliers.register("primitive_slathered_log", SaccharineFamily.class, Block.class, SaccharineFamily::setPrimitiveSlatheredLog)
         .register("minimum_radius_for_slathering", SaccharineFamily.class, Integer.class, SaccharineFamily::setMinimumRadiusForSlathering);
   }

   /**
    * Fabric fix. Dynamic Trees Fabric builds branch models from each family's "texture_overrides", but only applies
    * that property during datagen, so at runtime it falls back to "&lt;log namespace&gt;:block/&lt;log name&gt;". Cobblemon
    * keeps its log textures under block/wood/, so apricorn and saccharine branches rendered as missing textures. (On
    * NeoForge the addon's pre-generated branch model JSONs carried the right textures.) Apply the overrides at load
    * time too, for this addon's families only, so Dynamic Trees' own families are unaffected.
    */
   public static void registerRuntimeTextureOverrides(PropertyAppliers<Family, JsonElement> appliers) {
      appliers.registerMapApplier("texture_overrides", ResourceLocation.class, (Family family, Map<String, ResourceLocation> overrides) -> {
         if (DynamicTreesCobblemon.MOD_ID.equals(family.getRegistryName().getNamespace())) {
            family.setTextureOverrides(overrides);
         }
      });
   }
}

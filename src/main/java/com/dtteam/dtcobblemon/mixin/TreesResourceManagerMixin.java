package com.dtteam.dtcobblemon.mixin;

import com.dtteam.dynamictrees.api.resource.TreeResourcePack;
import com.dtteam.dynamictrees.treepack.TreesResourceManager;
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric fix: Dynamic Trees adds tree packs in Fabric Loader's mod order, which ignores dependencies, so this addon's
 * pack could load before Dynamic Trees' own. Dynamic Trees' world_gen entries then replaced the species lists this
 * addon splices apricorn and saccharine trees into, and they never generated. On NeoForge the "AFTER" dependency
 * ordering kept Dynamic Trees first. Keep Dynamic Trees' own pack at the front so addon packs apply after it.
 */
@Mixin(value = TreesResourceManager.class, remap = false)
public class TreesResourceManagerMixin {
   @Shadow
   @Final
   private List<TreeResourcePack> resourcePacks;

   @Inject(method = "addPack", at = @At("TAIL"))
   private void dtcobblemon$keepDynamicTreesFirst(TreeResourcePack pack, CallbackInfo ci) {
      for (int i = 1; i < this.resourcePacks.size(); i++) {
         if ("dynamictrees".equals(this.resourcePacks.get(i).packId())) {
            this.resourcePacks.add(0, this.resourcePacks.remove(i));
            return;
         }
      }
   }
}

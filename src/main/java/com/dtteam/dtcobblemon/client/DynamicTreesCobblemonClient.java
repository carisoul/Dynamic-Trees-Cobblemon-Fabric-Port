package com.dtteam.dtcobblemon.client;

import com.dtteam.dtcobblemon.model.SlatheredBranchBlockModelLoader;
import net.fabricmc.api.ClientModInitializer;

public class DynamicTreesCobblemonClient implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      SlatheredBranchBlockModelLoader.register();
   }
}

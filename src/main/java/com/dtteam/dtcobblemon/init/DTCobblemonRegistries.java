package com.dtteam.dtcobblemon.init;

import com.dtteam.dtcobblemon.DynamicTreesCobblemon;
import com.dtteam.dtcobblemon.fruit.ApricornFruit;
import com.dtteam.dtcobblemon.genfeature.SaccharineBeeNestGenFeature;
import com.dtteam.dtcobblemon.leaves.DTCobblemonCellKits;
import com.dtteam.dtcobblemon.leaves.SaccharineLeavesProperties;
import com.dtteam.dtcobblemon.tree.SaccharineFamily;
import com.dtteam.dynamictrees.api.cell.CellKit;
import com.dtteam.dynamictrees.block.fruit.Fruit;
import com.dtteam.dynamictrees.block.leaves.LeavesProperties;
import com.dtteam.dynamictrees.systems.genfeature.GenFeature;
import com.dtteam.dynamictrees.tree.family.Family;

/** Direct registration, called from the Dynamic Trees pre-setup entry point (NeoForge used registry events). */
public class DTCobblemonRegistries {
   public static void register() {
      Fruit.REGISTRY.registerType(DynamicTreesCobblemon.location("apricorn"), ApricornFruit.TYPE);
      Family.REGISTRY.registerType(DynamicTreesCobblemon.location("saccharine"), SaccharineFamily.TYPE);
      LeavesProperties.REGISTRY.registerType(DynamicTreesCobblemon.location("saccharine"), SaccharineLeavesProperties.TYPE);
      GenFeature.REGISTRY.register(new SaccharineBeeNestGenFeature(DynamicTreesCobblemon.location("saccharine_bee_nest")));
      DTCobblemonCellKits.register(CellKit.REGISTRY);
   }
}

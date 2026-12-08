package com.dtteam.dtcobblemon.fruit;

import com.dtteam.dynamictrees.api.registry.TypedRegistry;
import com.dtteam.dynamictrees.block.fruit.Fruit;
import net.minecraft.resources.ResourceLocation;

/** Apricorn fruit type. The NeoForge build also generated block states here; those ship pre-generated in assets. */
public class ApricornFruit extends Fruit {
   public static final TypedRegistry.EntryType<Fruit> TYPE = TypedRegistry.newType(ApricornFruit::new);

   public ApricornFruit(ResourceLocation registryName) {
      super(registryName);
   }
}

package com.dtteam.dtcobblemon.model;

import com.dtteam.dtcobblemon.branch.SlatheredSaccharineBranchBlock;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Fabric replacement for the NeoForge "dtcobblemon:slathered_branch" geometry loader.
 *
 * <p>Fabric's vanilla model loader ignores custom "loader" keys, so instead: before models load, read the model JSON
 * of every slathered branch block (models/block/&lt;block&gt;.json, still in the NeoForge format with "textures.bark",
 * "textures.rings" and "slathered_textures"); after baking, swap that block's baked model for a
 * {@link SlatheredBranchBlockBakedModel}. This is the same after-bake swap Dynamic Trees Fabric uses for its branches.
 */
public class SlatheredBranchBlockModelLoader implements PreparableModelLoadingPlugin<Map<ResourceLocation, SlatheredBranchBlockModelLoader.Textures>> {
   public static final Logger LOGGER = LogManager.getLogger();

   public record Textures(ResourceLocation bark, ResourceLocation rings, List<ResourceLocation> slathered) {}

   public static void register() {
      PreparableModelLoadingPlugin.register(SlatheredBranchBlockModelLoader::load, new SlatheredBranchBlockModelLoader());
   }

   private static CompletableFuture<Map<ResourceLocation, Textures>> load(ResourceManager manager, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         Map<ResourceLocation, Textures> result = new HashMap<>();
         for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof SlatheredSaccharineBranchBlock) {
               ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
               ResourceLocation modelFile = blockId.withPath(p -> "models/block/" + p + ".json");
               Optional<Resource> resource = manager.getResource(modelFile);
               if (resource.isEmpty()) {
                  LOGGER.error("Slathered Branch model {} not found.", modelFile);
                  continue;
               }
               try (Reader reader = resource.get().openAsReader()) {
                  result.put(blockId, read(JsonParser.parseReader(reader).getAsJsonObject()));
               } catch (Exception e) {
                  LOGGER.error("Could not read Slathered Branch model {}", modelFile, e);
               }
            }
         }
         return result;
      }, executor);
   }

   static Textures read(JsonObject model) {
      JsonObject textures = model.has("textures") && model.get("textures").isJsonObject() ? model.getAsJsonObject("textures") : new JsonObject();
      return new Textures(location(textures, "bark"), location(textures, "rings"), locations(model, "slathered_textures"));
   }

   private static ResourceLocation location(JsonObject textures, String key) {
      JsonElement element = textures.get(key);
      if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
         ResourceLocation location = ResourceLocation.tryParse(element.getAsString());
         if (location != null) {
            return location;
         }
      }
      LOGGER.error("Slathered Branch missing or did not have valid \"{}\" texture location element, using missing texture.", key);
      return MissingTextureAtlasSprite.getLocation();
   }

   private static List<ResourceLocation> locations(JsonObject model, String key) {
      JsonElement element = model.get(key);
      JsonArray array = new JsonArray();
      if (element != null && element.isJsonArray()) {
         array = element.getAsJsonArray();
      } else if (element != null && element.isJsonPrimitive()) {
         array.add(element);
      }
      List<ResourceLocation> list = new ArrayList<>();
      for (JsonElement entry : array) {
         ResourceLocation location = entry.isJsonPrimitive() ? ResourceLocation.tryParse(entry.getAsString()) : null;
         if (location != null) {
            list.add(location);
         }
      }
      if (list.isEmpty()) {
         LOGGER.error("Slathered Branch missing or did not have valid \"{}\" texture location list element, using missing texture.", key);
         list.add(MissingTextureAtlasSprite.getLocation());
      }
      return list;
   }

   @Override
   public void onInitializeModelLoader(Map<ResourceLocation, Textures> data, ModelLoadingPlugin.Context context) {
      context.modifyModelAfterBake().register(ModelModifier.WRAP_PHASE, (model, ctx) -> {
         ModelResourceLocation topLevel = ctx.topLevelId();
         if (topLevel == null) {
            return model;
         }
         Textures textures = data.get(topLevel.id());
         if (textures == null) {
            return model;
         }
         var sprites = ctx.textureGetter();
         List<net.minecraft.client.renderer.texture.TextureAtlasSprite> slathered = new ArrayList<>();
         textures.slathered().forEach(t -> slathered.add(sprites.apply(new Material(InventoryMenu.BLOCK_ATLAS, t))));
         BakedModel baked = new SlatheredBranchBlockBakedModel(
            sprites.apply(new Material(InventoryMenu.BLOCK_ATLAS, textures.bark())),
            sprites.apply(new Material(InventoryMenu.BLOCK_ATLAS, textures.rings())),
            slathered);
         return baked;
      });
   }
}

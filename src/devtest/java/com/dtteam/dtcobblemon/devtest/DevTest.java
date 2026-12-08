package com.dtteam.dtcobblemon.devtest;

import com.dtteam.dtcobblemon.DynamicTreesCobblemon;
import com.dtteam.dtcobblemon.branch.SaccharineBranchBlock;
import com.dtteam.dtcobblemon.init.DTCobblemonPoiTypes;
import com.dtteam.dtcobblemon.tree.SaccharineFamily;
import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.tree.TreeHelper;
import com.dtteam.dynamictrees.tree.family.Family;
import com.dtteam.dynamictrees.tree.species.Species;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dev-only smoke test (never packed into the mod jar): new world, build a grass platform, grow Dynamic Trees
 * saccharine and apricorn trees with /dt settree, slather one saccharine branch with honey, check the models,
 * POI and registries, take screenshots, quit.
 */
public class DevTest implements ClientModInitializer {
   private static final Logger LOG = LoggerFactory.getLogger("dtcobblemon-devtest");
   private boolean created;
   private int ticks;
   private BlockPos origin;
   private BlockPos slatheredPos;
   private BlockPos platform;
   private final long startedAt = System.currentTimeMillis();

   @Override
   public void onInitializeClient() {
      ClientTickEvents.END_CLIENT_TICK.register(this::tick);
   }

   private void tick(Minecraft mc) {
      mc.options.pauseOnLostFocus = false;
      if (System.currentTimeMillis() - startedAt > 480_000L) {
         LOG.error("DEVTEST timed out (screen: {}), stopping", mc.screen);
         mc.stop();
         return;
      }
      if (!created && mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
         mc.options.onboardAccessibility = false;
         mc.setScreen(new TitleScreen());
         return;
      }
      if (!created && mc.screen instanceof TitleScreen) {
         created = true;
         String name = "dtc_test_" + System.currentTimeMillis();
         LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
         mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(20261207L, true, false), WorldPresets::createNormalWorldDimensions, mc.screen);
         LOG.info("DEVTEST creating world {}", name);
         return;
      }
      if (mc.level == null || mc.player == null) {
         return;
      }
      MinecraftServer server = mc.getSingleplayerServer();
      ticks++;
      switch (ticks) {
         case 40 -> server.execute(() -> setup(server));
         case 60 -> { if (Boolean.getBoolean("devtest.dbOnly")) { LOG.info("DEVTEST done, stopping"); mc.stop(); } }
         case 80 -> server.execute(() -> plant(server));
         case 140 -> server.execute(() -> slather(server));
         case 200 -> { checkModels(mc); shot(mc, "1_trees"); }
         case 220 -> cmd(server, "gamerule randomTickSpeed 400");
         case 640 -> { cmd(server, "gamerule randomTickSpeed 3"); server.execute(() -> countNaturalTrees(server)); }
         case 700 -> shot(mc, "2_after_growth");
         case 720 -> server.execute(() -> gotoApricornBiome(server));
         case 1200 -> server.execute(() -> countNaturalTrees(server));
         case 1220 -> shot(mc, "3_apricorn_biome");
         case 1240 -> { LOG.info("DEVTEST done, stopping"); mc.stop(); }
         default -> { }
      }
   }

   private void setup(MinecraftServer server) {
      ServerLevel level = server.overworld();
      BlockPos p = server.getPlayerList().getPlayers().get(0).blockPosition();
      origin = new BlockPos(p.getX(), Math.max(p.getY(), level.getSeaLevel() + 2), p.getZ());
      platform = origin;
      int x = origin.getX(), y = origin.getY(), z = origin.getZ();
      cmd(server, "gamerule doDaylightCycle false");
      cmd(server, "time set 6000");
      cmd(server, "weather clear");
      cmd(server, "gamerule doPokemonSpawning false");
      cmd(server, String.format("fill %d %d %d %d %d %d minecraft:grass_block", x - 12, y - 1, z - 14, x + 12, y - 1, z + 12));
      cmd(server, String.format("fill %d %d %d %d %d %d minecraft:dirt", x - 12, y - 3, z - 14, x + 12, y - 2, z + 12));
      cmd(server, String.format("fill %d %d %d %d %d %d minecraft:air", x - 12, y, z - 14, x + 12, y + 24, z + 12));
      cmd(server, String.format("tp @p %d %d %d 0 15", x, y + 3, z - 13));

      LOG.info("DEVTEST families: {}", Family.REGISTRY.getAll().stream().filter(f -> f.getRegistryName().getNamespace().equals("dtcobblemon")).map(f -> f.getRegistryName() + "(" + f.getClass().getSimpleName() + ")").toList());
      LOG.info("DEVTEST species: {}", Species.REGISTRY.getAll().stream().filter(s -> s.getRegistryName().getNamespace().equals("dtcobblemon")).map(s -> s.getRegistryName().toString()).toList());
      LOG.info("DEVTEST tree pack order: {}", com.dtteam.dynamictrees.treepack.Resources.MANAGER.listPacks().map(pk -> pk.packId()).toList());
      sampleBiomeDatabase(level);
      LOG.info("DEVTEST slathered POI registered: {}", BuiltInRegistries.POINT_OF_INTEREST_TYPE.containsKey(DTCobblemonPoiTypes.SACCHARINE_BRANCH_SLATHERED_KEY.location()));
   }

   private void plant(MinecraftServer server) {
      int x = origin.getX(), y = origin.getY(), z = origin.getZ();
      // Trees stand on the grass, so the "root" is at y-1.
      cmd(server, String.format("dt settree %d %d %d dtcobblemon:saccharine JJOJxOJxPnz+X18+fy+vnz+X18", x + 5, y - 1, z));
      cmd(server, String.format("dt settree %d %d %d dtcobblemon:red_apricorn JJxxx+X187fyWX18+tx+fvmfmPX", x - 5, y - 1, z));
      cmd(server, String.format("dt settree %d %d %d dtcobblemon:blue_apricorn JJxxx+X187fyWX18+tx+fvmfmPX", x, y - 1, z + 6));
   }

   private void slather(MinecraftServer server) {
      ServerLevel level = server.overworld();
      BlockPos trunk = new BlockPos(origin.getX() + 5, origin.getY(), origin.getZ());
      for (int dy = 0; dy < 6; dy++) {
         BlockPos pos = trunk.above(dy);
         BlockState state = level.getBlockState(pos);
         LOG.info("DEVTEST trunk {} -> {}", pos, state);
         if (state.getBlock() instanceof SaccharineBranchBlock branch && branch.getFamily() instanceof SaccharineFamily family) {
            int radius = TreeHelper.getRadius(level, pos);
            BranchBlock slathered = family.getSlatheredBranch().orElseThrow();
            SaccharineBranchBlock.changeLogType(level, pos, slathered, radius, Direction.NORTH);
            slatheredPos = pos;
            LOG.info("DEVTEST slathered {} radius {} -> {}", pos, radius, level.getBlockState(pos));
            int pois = (int) level.getPoiManager().getInRange(h -> h.is(DTCobblemonPoiTypes.SACCHARINE_BRANCH_SLATHERED_KEY), pos, 4,
               net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).count();
            LOG.info("DEVTEST slathered POIs near branch: {}", pois);
            return;
         }
      }
      LOG.error("DEVTEST no saccharine branch found to slather");
   }

   private void checkModels(Minecraft mc) {
      if (slatheredPos != null) {
         BlockState state = mc.level.getBlockState(slatheredPos);
         LOG.info("DEVTEST client slathered state {} model {}", state, mc.getBlockRenderer().getBlockModel(state).getClass().getName());
      }
      BlockState apricornBranch = mc.level.getBlockState(new BlockPos(origin.getX() - 5, origin.getY() + 1, origin.getZ()));
      LOG.info("DEVTEST client apricorn branch {} model {}", apricornBranch, mc.getBlockRenderer().getBlockModel(apricornBranch).getClass().getName());
      LOG.info("DEVTEST DisableCobblemonTrees={}", DynamicTreesCobblemon.DisableCobblemonTrees);
      if (slatheredPos != null) { var srv = mc.getSingleplayerServer(); srv.execute(() -> LOG.info("DEVTEST server slathered state now {}", srv.overworld().getBlockState(slatheredPos))); }
   }

   /** Asks Dynamic Trees' biome database which species it would place in each biome, 4000 times per biome. */
   private static void sampleBiomeDatabase(ServerLevel level) {
      var db = com.dtteam.dynamictrees.worldgen.BiomeDatabases.getDefault();
      var biomes = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
      var rand = net.minecraft.util.RandomSource.create(1L);
      BlockState dirt = net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState();
      for (String id : new String[]{"minecraft:forest", "minecraft:cherry_grove", "minecraft:taiga", "minecraft:plains", "minecraft:flower_forest", "minecraft:jungle"}) {
         var holder = biomes.getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(id)));
         if (holder.isEmpty()) continue;
         java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
         for (int i = 0; i < 4000; i++) {
            var sel = db.getSpecies(holder.get()).getSpecies(BlockPos.ZERO, dirt, rand);
            String name = sel == null || sel.getSpecies() == null ? "none" : sel.getSpecies().getRegistryName().toString();
            if (name.startsWith("dtcobblemon")) counts.merge(name, 1, Integer::sum); else counts.merge("other", 1, Integer::sum);
         }
         LOG.info("DEVTEST biome db {} -> {}", id, counts);
      }
   }

   private void gotoApricornBiome(MinecraftServer server) {
      ServerLevel level = server.overworld();
      var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse("cobblemon:has_feature/apricorns_dense"));
      var found = level.findClosestBiome3d(h -> h.is(tag), origin, 6400, 32, 64);
      if (found == null) { LOG.error("DEVTEST no apricorns_dense biome found"); return; }
      BlockPos p = found.getFirst();
      origin = new BlockPos(p.getX(), 0, p.getZ());
      LOG.info("DEVTEST apricorns_dense biome {} at {}", found.getSecond().unwrapKey().map(k -> k.location().toString()).orElse("?"), p);
      cmd(server, String.format("tp @p %d 200 %d", p.getX(), p.getZ()));
      cmd(server, String.format("spreadplayers %d %d 0 1 false @p", p.getX(), p.getZ()));
      cmd(server, "gamerule doPokemonSpawning true");
   }

   /** Counts naturally generated dtcobblemon branch blocks in loaded chunks around spawn, outside the test platform. */
   private void countNaturalTrees(MinecraftServer server) {
      ServerLevel level = server.overworld();
      java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
      int vanillaApricornLogs = 0;
      for (int x = origin.getX() - 160; x <= origin.getX() + 160; x++) {
         for (int z = origin.getZ() - 160; z <= origin.getZ() + 160; z++) {
            if (Math.abs(x - platform.getX()) <= 14 && Math.abs(z - platform.getZ()) <= 16) continue;
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            for (int y = top; y > top - 24; y--) {
               BlockState s = level.getBlockState(new BlockPos(x, y, z));
               var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
               if (id.getNamespace().equals("dtcobblemon") && s.getBlock() instanceof BranchBlock) counts.merge(id.getPath(), 1, Integer::sum);
               if (id.getNamespace().equals("cobblemon") && (id.getPath().equals("apricorn_log") || id.getPath().equals("saccharine_log"))) vanillaApricornLogs++;
            }
         }
      }
      LOG.info("DEVTEST natural dtcobblemon branch blocks near spawn: {}; static Cobblemon apricorn/saccharine logs: {}", counts, vanillaApricornLogs);
   }

   private static void cmd(MinecraftServer server, String command) {
      server.execute(() -> {
         LOG.info("DEVTEST /{}", command);
         server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
      });
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, "devtest_" + name + ".png", mc.getMainRenderTarget(), msg -> LOG.info("DEVTEST screenshot {}: {}", name, msg.getString()));
   }
}

package com.dtteam.dtcobblemon.model;

import com.dtteam.dtcobblemon.branch.SlatheredSaccharineBranchBlock;
import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.api.network.Connections;
import com.google.common.collect.Maps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Branch model for slathered saccharine logs: a normal Dynamic Trees branch whose FACING side shows one of several
 * honey-slathered bark textures. Fabric port: the NeoForge IDynamicBakedModel + ModelData pair becomes a
 * FabricBakedModel that reads the branch connections straight from the level, like Dynamic Trees' own Fabric models.
 */
public class SlatheredBranchBlockBakedModel implements BakedModel, FabricBakedModel {
   protected final TextureAtlasSprite barkTexture;
   protected final List<TextureAtlasSprite> slatheredBarkTextures = new ArrayList<>();
   protected final TextureAtlasSprite ringsTexture;
   protected final List<BakedQuad>[][] sleeves = newArray(6, 7);
   protected final List<BakedQuad>[][] cores = newArray(3, 8);
   protected final List<BakedQuad>[] rings = newArray(1, 8)[0];
   protected final List<List<BakedQuad>[][]> sleevesSlathered = new ArrayList<>();
   protected final List<List<BakedQuad>[][]> coresSlathered = new ArrayList<>();

   public SlatheredBranchBlockBakedModel(TextureAtlasSprite bark, TextureAtlasSprite rings, List<TextureAtlasSprite> slathered) {
      this.barkTexture = bark;
      this.ringsTexture = rings;
      slathered.forEach(sprite -> {
         this.slatheredBarkTextures.add(sprite);
         this.sleevesSlathered.add(newArray(6, 7));
         this.coresSlathered.add(newArray(3, 8));
      });
      this.initModels();
   }

   @SuppressWarnings("unchecked")
   private static List<BakedQuad>[][] newArray(int a, int b) {
      return new List[a][b];
   }

   private void initModels() {
      for (int i = 0; i < 8; i++) {
         int radius = i + 1;
         if (radius < 8) {
            for (Direction dir : Direction.values()) {
               this.sleeves[dir.get3DDataValue()][i] = this.bakeSleeve(radius, dir, this.barkTexture);
               for (int s = 0; s < this.slatheredBarkTextures.size(); s++) {
                  this.sleevesSlathered.get(s)[dir.get3DDataValue()][i] = this.bakeSleeve(radius, dir, this.slatheredBarkTextures.get(s));
               }
            }
         }

         this.cores[0][i] = this.bakeCore(radius, Axis.Y, this.barkTexture);
         this.cores[1][i] = this.bakeCore(radius, Axis.Z, this.barkTexture);
         this.cores[2][i] = this.bakeCore(radius, Axis.X, this.barkTexture);
         for (int s = 0; s < this.slatheredBarkTextures.size(); s++) {
            TextureAtlasSprite sprite = this.slatheredBarkTextures.get(s);
            this.coresSlathered.get(s)[0][i] = this.bakeCore(radius, Axis.Y, sprite);
            this.coresSlathered.get(s)[1][i] = this.bakeCore(radius, Axis.Z, sprite);
            this.coresSlathered.get(s)[2][i] = this.bakeCore(radius, Axis.X, sprite);
         }

         this.rings[i] = this.bakeCore(radius, Axis.Y, this.ringsTexture);
      }
   }

   public BlockElement generateSleevePart(int radius, Direction dir) {
      int dradius = radius * 2;
      int halfSize = (16 - dradius) / 2;
      int halfSizeX = dir.getStepX() != 0 ? halfSize : dradius;
      int halfSizeY = dir.getStepY() != 0 ? halfSize : dradius;
      int halfSizeZ = dir.getStepZ() != 0 ? halfSize : dradius;
      int move = 16 - halfSize;
      int centerX = 16 + dir.getStepX() * move;
      int centerY = 16 + dir.getStepY() * move;
      int centerZ = 16 + dir.getStepZ() * move;
      Vector3f posFrom = new Vector3f((centerX - halfSizeX) / 2.0F, (centerY - halfSizeY) / 2.0F, (centerZ - halfSizeZ) / 2.0F);
      Vector3f posTo = new Vector3f((centerX + halfSizeX) / 2.0F, (centerY + halfSizeY) / 2.0F, (centerZ + halfSizeZ) / 2.0F);
      boolean negative = dir.getAxisDirection() == AxisDirection.NEGATIVE;
      if (dir.getAxis() == Axis.Z) {
         negative = !negative;
      }

      Map<Direction, BlockElementFace> faces = Maps.newEnumMap(Direction.class);
      for (Direction face : Direction.values()) {
         if (dir.getOpposite() != face) {
            BlockFaceUV uvface = null;
            if (dir == face) {
               if (radius == 1) {
                  uvface = new BlockFaceUV(new float[]{8 - radius, 8 - radius, 8 + radius, 8 + radius}, 0);
               }
            } else {
               uvface = new BlockFaceUV(
                  new float[]{8 - radius, negative ? 16 - halfSize : 0.0F, 8 + radius, negative ? 16.0F : halfSize},
                  this.getFaceAngle(dir.getAxis(), face));
            }
            if (uvface != null) {
               faces.put(face, new BlockElementFace(null, -1, null, uvface));
            }
         }
      }
      return new BlockElement(posFrom, posTo, faces, null, true);
   }

   protected BlockElement generateCorePart(int radius, Axis axis) {
      Vector3f posFrom = new Vector3f(8 - radius, 8 - radius, 8 - radius);
      Vector3f posTo = new Vector3f(8 + radius, 8 + radius, 8 + radius);
      Map<Direction, BlockElementFace> faces = Maps.newEnumMap(Direction.class);
      for (Direction face : Direction.values()) {
         BlockFaceUV uvface = new BlockFaceUV(new float[]{8 - radius, 8 - radius, 8 + radius, 8 + radius}, this.getFaceAngle(axis, face));
         faces.put(face, new BlockElementFace(null, -1, null, uvface));
      }
      return new BlockElement(posFrom, posTo, faces, null, true);
   }

   public List<BakedQuad> bakeSleeve(int radius, Direction dir, TextureAtlasSprite bark) {
      return bake(this.generateSleevePart(radius, dir), bark);
   }

   public List<BakedQuad> bakeCore(int radius, Axis axis, TextureAtlasSprite icon) {
      return bake(this.generateCorePart(radius, axis), icon);
   }

   private static List<BakedQuad> bake(BlockElement part, TextureAtlasSprite sprite) {
      FaceBakery faceBakery = new FaceBakery();
      List<BakedQuad> quads = new ArrayList<>();
      for (Entry<Direction, BlockElementFace> e : part.faces.entrySet()) {
         quads.add(faceBakery.bakeQuad(part.from, part.to, e.getValue(), sprite, e.getKey(), BlockModelRotation.X0_Y0, part.rotation, true));
      }
      return quads;
   }

   public int getFaceAngle(Axis axis, Direction face) {
      if (axis == Axis.Y) {
         return 0;
      } else if (axis == Axis.Z) {
         return switch (face) {
            case UP -> 0;
            case WEST -> 270;
            case DOWN -> 180;
            default -> 90;
         };
      } else {
         return face == Direction.NORTH ? 270 : 90;
      }
   }

   /** Quads of {@code piece} that face {@code face} (the NeoForge version kept these as per-face culled quads). */
   private static void addFacing(List<BakedQuad> out, List<BakedQuad> piece, Direction face) {
      for (BakedQuad quad : piece) {
         if (quad.getDirection() == face) {
            out.add(quad);
         }
      }
   }

   protected List<BakedQuad> collectQuads(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource rand) {
      if (state == null || !state.hasProperty(SlatheredSaccharineBranchBlock.FACING) || !(state.getBlock() instanceof BranchBlock branchBlock)) {
         return Collections.emptyList();
      }
      int coreRadius = branchBlock.getRadius(state);
      if (coreRadius <= 0 || coreRadius > 8) {
         return Collections.emptyList();
      }

      Direction facingDir = state.getValue(SlatheredSaccharineBranchBlock.FACING);
      int randomTexture = this.slatheredBarkTextures.isEmpty() ? -1 : rand.nextInt(this.slatheredBarkTextures.size());
      Connections connectionsData = branchBlock.getConnectionData(level, pos, state);
      int[] connections = connectionsData.getAllRadii();
      Direction forceRingDir = null; // Dynamic Trees Fabric has no ring-only connection data
      int twigRadius = branchBlock.getFamily().getPrimaryThickness();

      List<BakedQuad> quads = new ArrayList<>(24);
      int numConnections = 0;
      for (int i : connections) {
         numConnections += i != 0 ? 1 : 0;
      }

      if (numConnections == 0 && forceRingDir != null) {
         addFacing(quads, this.rings[coreRadius - 1], forceRingDir);
         return quads;
      }

      Direction sourceDir = this.getSourceDir(coreRadius, connections);
      int coreDir = this.resolveCoreDir(sourceDir);
      Direction coreRingDir = numConnections == 1 && sourceDir != null ? sourceDir.getOpposite() : null;

      for (Direction face : Direction.values()) {
         boolean slatheredFace = facingDir == face && randomTexture >= 0;
         if (coreRadius != connections[face.get3DDataValue()]) {
            if (coreRingDir != null && coreRingDir == face) {
               addFacing(quads, this.rings[coreRadius - 1], face);
            } else if (slatheredFace) {
               addFacing(quads, this.coresSlathered.get(randomTexture)[coreDir][coreRadius - 1], face);
            } else {
               addFacing(quads, this.cores[coreDir][coreRadius - 1], face);
            }
         }

         if (coreRadius != 8) {
            for (Direction connDir : Direction.values()) {
               int idx = connDir.get3DDataValue();
               int connRadius = connections[idx];
               if (connRadius > 0 && connRadius < 8 && (connRadius == twigRadius || face != connDir)) {
                  List<BakedQuad> sleeve = slatheredFace ? this.sleevesSlathered.get(randomTexture)[idx][connRadius - 1] : this.sleeves[idx][connRadius - 1];
                  addFacing(quads, sleeve, face);
               }
            }
         }
      }
      return quads;
   }

   @Nullable
   protected Direction getSourceDir(int coreRadius, int[] connections) {
      int largestConnection = 0;
      Direction sourceDir = null;
      for (Direction dir : Direction.values()) {
         int connRadius = connections[dir.get3DDataValue()];
         if (connRadius > largestConnection) {
            largestConnection = connRadius;
            sourceDir = dir;
         }
      }
      return largestConnection < coreRadius ? null : sourceDir;
   }

   protected int resolveCoreDir(@Nullable Direction dir) {
      return dir == null ? 0 : dir.get3DDataValue() >> 1;
   }

   // ---- Fabric rendering -------------------------------------------------------------------------------------

   @Override
   public boolean isVanillaAdapter() {
      return false;
   }

   @Override
   public void emitBlockQuads(BlockAndTintGetter level, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {
      Renderer renderer = RendererAccess.INSTANCE.getRenderer();
      if (renderer == null) {
         return;
      }
      RenderMaterial material = renderer.materialFinder().find();
      QuadEmitter emitter = context.getEmitter();
      for (BakedQuad quad : this.collectQuads(level, pos, state, randomSupplier.get())) {
         emitter.fromVanilla(quad, material, null);
         emitter.emit();
      }
   }

   @Override
   public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
   }

   // ---- Vanilla BakedModel (branches are only drawn through emitBlockQuads) -----------------------------------

   @Override
   public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction direction, RandomSource random) {
      return Collections.emptyList();
   }

   @Override
   public boolean useAmbientOcclusion() {
      return true;
   }

   @Override
   public boolean isGui3d() {
      return false;
   }

   @Override
   public boolean usesBlockLight() {
      return false;
   }

   @Override
   public boolean isCustomRenderer() {
      return false;
   }

   @Override
   public TextureAtlasSprite getParticleIcon() {
      return this.barkTexture;
   }

   @Override
   public ItemTransforms getTransforms() {
      return ItemTransforms.NO_TRANSFORMS;
   }

   @Override
   public ItemOverrides getOverrides() {
      return ItemOverrides.EMPTY;
   }
}

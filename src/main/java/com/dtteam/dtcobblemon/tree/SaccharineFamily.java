package com.dtteam.dtcobblemon.tree;

import com.dtteam.dtcobblemon.branch.SaccharineBranchBlock;
import com.dtteam.dtcobblemon.branch.SlatheredSaccharineBranchBlock;
import com.dtteam.dynamictrees.api.registry.RegistryHandler;
import com.dtteam.dynamictrees.api.registry.TypedRegistry;
import com.dtteam.dynamictrees.api.registry.TypedRegistry.EntryType;
import com.dtteam.dynamictrees.block.branch.BasicBranchBlock;
import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.tree.family.Family;
import com.dtteam.dynamictrees.utility.Optionals;
import com.dtteam.dynamictrees.utility.ResourceLocationUtils;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class SaccharineFamily extends Family {
   public static final EntryType<Family> TYPE = TypedRegistry.newType(SaccharineFamily::new);
   protected int minimumRadiusForSlathering = 5;
   protected Supplier<BranchBlock> slatheredBranch;
   protected Block primitiveSlatheredLog;

   public SaccharineFamily(ResourceLocation name) {
      super(name);
   }

   public void setupBlocks() {
      super.setupBlocks();
      this.slatheredBranch = this.setupBranch(this.createSlatheredBranch(this.getBranchName("slathered_")), true);
   }

   protected BranchBlock createBranchBlock(ResourceLocation name) {
      BasicBranchBlock branch = new SaccharineBranchBlock(name, this.getProperties());
      if (this.isFireProof()) {
         branch.setFireSpreadSpeed(0).setFlammability(0);
      }

      return branch;
   }

   protected Supplier<BranchBlock> createSlatheredBranch(ResourceLocation name) {
      return RegistryHandler.addBlock(ResourceLocationUtils.suffix(name, this.getBranchNameSuffix()), () -> this.createSlatheredBranchBlock(name));
   }

   protected BranchBlock createSlatheredBranchBlock(ResourceLocation name) {
      BasicBranchBlock branch = new SlatheredSaccharineBranchBlock(name, this.getProperties());
      if (this.isFireProof()) {
         branch.setFireSpreadSpeed(0).setFlammability(0);
      }

      return branch;
   }

   public Family setPrimitiveLog(Block primitiveLog) {
      this.slatheredBranch.get().setPrimitiveLogDrops(new ItemStack[]{new ItemStack(primitiveLog)});
      return super.setPrimitiveLog(primitiveLog);
   }

   public void setPrimitiveSlatheredLog(Block primitiveLog) {
      this.primitiveSlatheredLog = primitiveLog;
   }

   public Optional<BranchBlock> getSlatheredBranch() {
      return Optionals.ofBlock(this.slatheredBranch.get());
   }

   public Optional<Block> getPrimitiveSlatheredLog() {
      return Optionals.ofBlock(this.primitiveSlatheredLog);
   }

   public int getMinimumRadiusForSlathering() {
      return this.minimumRadiusForSlathering;
   }

   public void setMinimumRadiusForSlathering(int minimumRadiusForSlathering) {
      this.minimumRadiusForSlathering = minimumRadiusForSlathering;
   }

   public void addBranchTextures(BiConsumer<String, ResourceLocation> textureConsumer, ResourceLocation primitiveLogLocation, Block sourceBlock) {
      Optional<Block> primSlathered = this.getPrimitiveSlatheredLog();
      if (primSlathered.isPresent() && primSlathered.get() == sourceBlock) {
         ResourceLocation bark = primitiveLogLocation;
         ResourceLocation rings = ResourceLocationUtils.suffix(primitiveLogLocation, "_top");
         ResourceLocation slathered = ResourceLocationUtils.suffix(primitiveLogLocation, "_slathered");
         if (this.textureOverrides.containsKey("branch")) {
            bark = (ResourceLocation)this.textureOverrides.get("branch");
         }

         if (this.textureOverrides.containsKey("branch_top")) {
            rings = (ResourceLocation)this.textureOverrides.get("branch_top");
         }

         if (this.textureOverrides.containsKey("slathered_branch")) {
            slathered = (ResourceLocation)this.textureOverrides.get("slathered_branch");
         }

         textureConsumer.accept("bark", bark);
         textureConsumer.accept("rings", rings);
         textureConsumer.accept("slathered", slathered);
      } else {
         super.addBranchTextures(textureConsumer, primitiveLogLocation, sourceBlock);
      }
   }

}

package net.yxiao233.appliedsoul.data;

import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.recipes.game.StorageCellDisassemblyRecipe;
import appeng.recipes.handlers.InscriberProcessType;
import appeng.recipes.handlers.InscriberRecipeBuilder;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.utils.IndustrialTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;
import net.yxiao233.appliedsoul.common.registry.SoulBlocks;
import net.yxiao233.appliedsoul.common.registry.SoulItems;
import net.yxiao233.appliedsoul.common.registry.SoulTags;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider {
    public static class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
            super(output, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new ModRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Applied Soul recipes";
        }
    }

    private ModRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    @Override
    protected void buildRecipes() {
        for (var cell : SoulItems.getCells()) {
            var tier = cell.asItem().getTier();
            var prefix = tier.namePrefix();
            var component = tier.componentSupplier().get();

            shapeless(RecipeCategory.MISC, cell)
                    .requires(SoulItems.SOUL_CELL_HOUSING)
                    .requires(component)
                    .unlockedBy("has_soul_cell_housing", has(SoulItems.SOUL_CELL_HOUSING))
                    .unlockedBy("has_cell_component_" + prefix, has(component))
                    .save(output, cell.id() + "_storage");
            output.accept(
                    ResourceKey.create(Registries.RECIPE, cell.id().withSuffix("_disassembly")),
                    new StorageCellDisassemblyRecipe(
                            cell.asItem(),
                            List.of(new ItemStackTemplate(component), SoulItems.SOUL_CELL_HOUSING.template())),
                    null);
        }

        for (var cell : SoulItems.getCells()){
            var tier = cell.asItem().getTier();
            var component = tier.componentSupplier().get();
            shaped(RecipeCategory.MISC, cell)
                    .pattern("ABA")
                    .pattern("BEB")
                    .pattern("CDC")
                    .define('A', AEBlocks.QUARTZ_GLASS.asItem())
                    .define('B', Items.ECHO_SHARD)
                    .define('C', IndustrialTags.Items.PLASTIC)
                    .define('D', ModuleCore.PINK_SLIME_INGOT.get())
                    .define('E', component)
                    .unlockedBy("has_cell_component", has(component))
                    .save(output);
        }

        shaped(RecipeCategory.MISC, SoulItems.SOUL_CELL_HOUSING)
                .pattern("ABA")
                .pattern("B B")
                .pattern("CDC")
                .define('A', AEBlocks.QUARTZ_GLASS.asItem())
                .define('B', Items.ECHO_SHARD)
                .define('C', IndustrialTags.Items.PLASTIC)
                .define('D', ModuleCore.PINK_SLIME_INGOT.get())
                .unlockedBy("has_echo_shard", has(Items.ECHO_SHARD))
                .save(output);


        shapeless(RecipeCategory.MISC, SoulItems.RANGE_CARD)
                .requires(AEItems.ADVANCED_CARD)
                .requires(SoulTags.Items.ENDER_PEARL_DUSTS)
                .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                .save(output);


        InscriberRecipeBuilder.inscribe(Items.NETHER_STAR,SoulItems.ENDER_STAR,1)
                .setBottom(Ingredient.of(items.getOrThrow(Tags.Items.ENDER_PEARLS)))
                .setTop(Ingredient.of(AEItems.SINGULARITY))
                .setMode(InscriberProcessType.PRESS)
                .save(output,SoulItems.ENDER_STAR.id());

        shaped(RecipeCategory.MISC, SoulBlocks.SOUL_COLLECTOR)
                .pattern("ABA")
                .pattern("BCB")
                .pattern("ABA")
                .define('A', SoulItems.ENDER_STAR)
                .define('B', Items.ECHO_SHARD)
                .define('C', AEBlocks.INTERFACE)
                .unlockedBy("has_ender_star", has(SoulItems.ENDER_STAR))
                .save(output);

        shaped(RecipeCategory.MISC, SoulBlocks.SOUL_BROADCAST)
                .pattern("ABA")
                .pattern("BCB")
                .pattern("ABA")
                .define('A', Items.ECHO_SHARD)
                .define('B', SoulItems.ENDER_STAR)
                .define('C', AEBlocks.INTERFACE)
                .unlockedBy("has_ender_star", has(SoulItems.ENDER_STAR))
                .save(output);

        shaped(RecipeCategory.MISC, SoulItems.BROADCAST_CONNECT_TOOL)
                .pattern(" A ")
                .pattern(" B ")
                .pattern(" C ")
                .define('A', AEItems.WIRELESS_RECEIVER)
                .define('B', SoulItems.ENDER_STAR)
                .define('C', Items.ECHO_SHARD)
                .unlockedBy("has_ender_star", has(SoulItems.ENDER_STAR))
                .save(output);
    }
}

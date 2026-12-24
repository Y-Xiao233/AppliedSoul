package net.yxiao233.appliedsoul.data;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.data.PackOutput;
import net.yxiao233.appliedsoul.AppliedSoul;
import net.yxiao233.appliedsoul.common.item.SoulCellItem;
import net.yxiao233.appliedsoul.common.registry.SoulBlocks;
import net.yxiao233.appliedsoul.common.registry.SoulItems;

public class ModItemModelProvider extends ModelProvider {
    public ModItemModelProvider(PackOutput output) {
        super(output, AppliedSoul.MODID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blocks, ItemModelGenerators items) {
        SoulBlocks.getBlocks().forEach(block -> blocks.createTrivialCube(block.block()));
        var led = new Material(AppliedSoul.makeId("item/storage_cell_led"));
        for (var definition : SoulItems.getItems()) {
            var item = definition.asItem();
            if (item instanceof SoulCellItem) {
                var model = items.generateLayeredItem(item, TextureMapping.getItemTexture(item), led);
                items.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
            } else {
                items.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
            }
        }
    }
}

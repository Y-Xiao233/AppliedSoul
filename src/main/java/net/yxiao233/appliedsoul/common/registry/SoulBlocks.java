package net.yxiao233.appliedsoul.common.registry;

import appeng.block.AEBaseBlockItem;
import appeng.core.definitions.BlockDefinition;
import appeng.core.definitions.ItemDefinition;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.yxiao233.appliedsoul.AppliedSoul;
import net.yxiao233.appliedsoul.common.block.SoulBroadcastBlock;
import net.yxiao233.appliedsoul.common.block.SoulCollectorBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class SoulBlocks {
    public static final DeferredRegister.Blocks DR = DeferredRegister.createBlocks(AppliedSoul.MODID);
    private static final List<BlockDefinition<?>> BLOCKS = new ArrayList<>();
    public static final BlockDefinition<SoulCollectorBlock> SOUL_COLLECTOR = block(SoulIds.SOUL_COLLECTOR, SoulCollectorBlock::new);
    public static final BlockDefinition<SoulBroadcastBlock> SOUL_BROADCAST = block(SoulIds.SOUL_BROADCAST, SoulBroadcastBlock::new);

    private static <T extends Block> BlockDefinition<T> block(EntryIds entry, Function<BlockBehaviour.Properties, T> factory) {
        String name = entry.getShortId();
        DeferredBlock<T> block = DR.registerBlock(name, factory);
        DeferredItem<BlockItem> item = SoulItems.ITEMS.registerItem(name,
                properties -> new AEBaseBlockItem(block.get(), properties.useBlockDescriptionPrefix()));
        var definition = new BlockDefinition<>(entry.getEnglishName(), block, new ItemDefinition<>(entry.getEnglishName(), item));
        BLOCKS.add(definition);
        return definition;
    }

    public static List<BlockDefinition<?>> getBlocks(){
        return BLOCKS;
    }
}

package net.yxiao233.appliedsoul.common.registry;

import appeng.block.AEBaseEntityBlock;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.core.definitions.BlockDefinition;
import appeng.core.definitions.DeferredBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.yxiao233.appliedsoul.AppliedSoul;
import net.yxiao233.appliedsoul.common.block.entity.SoulBroadcastBlockEntity;
import net.yxiao233.appliedsoul.common.block.entity.SoulCollectorBlockEntity;

import java.util.ArrayList;
import java.util.List;

public class SoulBlockEntities {
    private static final List<DeferredBlockEntityType<?>> BLOCK_ENTITY_TYPES = new ArrayList<>();
    public static final DeferredRegister<BlockEntityType<?>> DR = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AppliedSoul.MODID);
    public static final DeferredBlockEntityType<SoulCollectorBlockEntity> SOUL_COLLECTOR = create(SoulIds.SOUL_COLLECTOR, SoulCollectorBlockEntity.class, SoulCollectorBlockEntity::new, SoulBlocks.SOUL_COLLECTOR);
    public static final DeferredBlockEntityType<SoulBroadcastBlockEntity> SOUL_BROADCAST = create(SoulIds.SOUL_BROADCAST, SoulBroadcastBlockEntity.class, SoulBroadcastBlockEntity::new, SoulBlocks.SOUL_BROADCAST);

    private static <T extends AEBaseBlockEntity> DeferredBlockEntityType<T> create(
            EntryIds entry, Class<T> entityClass, BlockEntityFactory<T> factory,
            BlockDefinition<? extends AEBaseEntityBlock<T>> definition) {
        DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> deferred = DR.register(entry.getShortId(), () -> {
            var block = definition.block();
            BlockEntityType<T> type = new BlockEntityType<>(
                    (pos, state) -> factory.create(block.getBlockEntityType(), pos, state), block);
            block.setBlockEntity(entityClass, type, null, null);
            return type;
        });
        var result = new DeferredBlockEntityType<>(entityClass, deferred);
        BLOCK_ENTITY_TYPES.add(result);
        return result;
    }

    public static List<DeferredBlockEntityType<?>> getBlockEntityTypes(){
        return BLOCK_ENTITY_TYPES;
    }

    @FunctionalInterface
    interface BlockEntityFactory<T extends AEBaseBlockEntity> {
        T create(BlockEntityType<T> type, BlockPos pos, BlockState state);
    }
}

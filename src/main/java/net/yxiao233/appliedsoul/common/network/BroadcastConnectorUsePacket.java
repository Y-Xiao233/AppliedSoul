package net.yxiao233.appliedsoul.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.yxiao233.appliedsoul.AppliedSoul;
import net.yxiao233.appliedsoul.common.block.entity.SoulBroadcastBlockEntity;
import net.yxiao233.appliedsoul.common.item.BroadcastConnectToolItem;
import org.jetbrains.annotations.NotNull;

public record BroadcastConnectorUsePacket(BlockPos pos) implements CustomPacketPayload {
    public static final Type<BroadcastConnectorUsePacket> TYPE = new Type<>(AppliedSoul.makeId("broadcast_connector_use"));
    public static final StreamCodec<ByteBuf, BroadcastConnectorUsePacket> STREAM_CODEC =
            BlockPos.STREAM_CODEC.map(BroadcastConnectorUsePacket::new, BroadcastConnectorUsePacket::pos);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }


    public static void handle(BroadcastConnectorUsePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                payload.handleOnServer(player);
            }
        });
    }

    private void handleOnServer(ServerPlayer player) {
        var level = player.level();
        if (!level.isLoaded(pos)) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof BroadcastConnectToolItem)) return;
        if (!player.isWithinBlockInteractionRange(pos, 1.0D)) return;

        var target = level.getBlockEntity(pos);
        if (target == null) return;
        BlockPos selected = BroadcastConnectToolItem.getSoulBroadcastPos(stack);
        boolean sameDimension = BroadcastConnectToolItem.checkDimension(stack, level.dimension());
        if (target instanceof SoulBroadcastBlockEntity) {
            if (pos.equals(selected) && sameDimension) {
                BroadcastConnectToolItem.clearSelectedBroadcast(stack);
                message(player, "clear_selected", ChatFormatting.GREEN);
            } else {
                BroadcastConnectToolItem.setSoulBroadcastPos(stack, pos, level);
                message(player, "selected", ChatFormatting.GREEN, pos.getX(), pos.getY(), pos.getZ());
            }
            return;
        }

        if (selected == null) {
            message(player, "need_broadcast", ChatFormatting.RED);
        } else if (!sameDimension) {
            message(player, "different_dimension", ChatFormatting.RED);
        } else if (level.isLoaded(selected) && level.getBlockEntity(selected) instanceof SoulBroadcastBlockEntity controller) {
            switch (controller.tryConnect(pos)) {
                case -1 -> message(player, "has_connected", ChatFormatting.RED);
                case 0 -> {
                    controller.tryRemove(pos);
                    message(player, "removed", ChatFormatting.GREEN);
                }
                case 1 -> message(player, "connected", ChatFormatting.GREEN);
                case 2 -> message(player, "out_of_range", ChatFormatting.RED, controller.range());
            }
        } else {
            message(player, "need_broadcast", ChatFormatting.RED);
        }
    }

    private static void message(ServerPlayer player, String key, ChatFormatting color, Object... args) {
        player.sendOverlayMessage(Component.translatable("tip.appliedsoul.broadcast_connect_tool." + key, args)
                .withStyle(color));
    }
}

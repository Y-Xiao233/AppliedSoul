package net.yxiao233.appliedsoul.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.yxiao233.appliedsoul.common.network.BroadcastConnectorUsePacket;
import net.yxiao233.appliedsoul.common.registry.SoulComponents;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class BroadcastConnectToolItem extends Item {
    public BroadcastConnectToolItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand usedHand) {
        var stack = player.getItemInHand(usedHand);
        if (level.isClientSide()) {
            return InteractionResult.PASS;
        }

        if (getSoulBroadcastPos(stack) != null) {
            clearSelectedBroadcast(stack);
            player.sendOverlayMessage(
                    Component.translatable("tip.appliedsoul.broadcast_connect_tool.clear_selected").withStyle(ChatFormatting.GREEN));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        var pos = context.getClickedPos();
        if (context.getPlayer() == null || context.getHand() != InteractionHand.MAIN_HAND
                || context.getLevel().getBlockEntity(pos) == null) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide()) {
            ClientPacketDistributor.sendToServer(new BroadcastConnectorUsePacket(pos));
        }
        return InteractionResult.SUCCESS;
    }

    public static BlockPos getSoulBroadcastPos(ItemStack stack){
        if(stack.getItem() instanceof BroadcastConnectToolItem){
            return stack.get(SoulComponents.BLOCK_POS);
        }
        return null;
    }

    public static String getSoulBroadcastDimension(ItemStack stack){
        if(stack.getItem() instanceof BroadcastConnectToolItem){
            return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("dimension", "");
        }
        return null;
    }

    public static boolean checkDimension(ItemStack stack, String other){
        String soulBroadcastDimension = BroadcastConnectToolItem.getSoulBroadcastDimension(stack);
        return soulBroadcastDimension != null && soulBroadcastDimension.equals(other);
    }

    public static boolean checkDimension(ItemStack stack, ResourceKey<Level> other){
        String soulBroadcastDimension = BroadcastConnectToolItem.getSoulBroadcastDimension(stack);
        return soulBroadcastDimension != null && soulBroadcastDimension.equals(other.identifier().toString());
    }

    public static void setSoulBroadcastPos(ItemStack stack, BlockPos pos, Level level){
        if(stack.getItem() instanceof BroadcastConnectToolItem){
            stack.set(SoulComponents.BLOCK_POS, pos);
            CustomData.update(DataComponents.CUSTOM_DATA, stack,
                    tag -> tag.putString("dimension", level.dimension().identifier().toString()));
        }
    }

    public static void clearSelectedBroadcast(ItemStack stack){
        stack.remove(SoulComponents.BLOCK_POS);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove("dimension"));
    }

    public static void appendConnectionTooltip(ItemStack stack, Consumer<Component> tooltips) {
        BlockPos pos = getSoulBroadcastPos(stack);
        if (pos == null) return;
        tooltips.accept(Component.translatable("tooltip.appliedsoul.connection_pos", pos.getX(), pos.getY(), pos.getZ())
                .withStyle(ChatFormatting.GOLD));
        String dimension = getSoulBroadcastDimension(stack);
        if (dimension != null && !dimension.isEmpty()) {
            tooltips.accept(Component.translatable("tooltip.appliedsoul.connection_dimension", dimension)
                    .withStyle(ChatFormatting.GREEN));
        }
    }
}

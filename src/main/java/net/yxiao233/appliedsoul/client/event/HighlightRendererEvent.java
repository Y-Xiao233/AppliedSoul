package net.yxiao233.appliedsoul.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.yxiao233.appliedsoul.AppliedSoul;
import net.yxiao233.appliedsoul.client.renderer.SoulRenderTypes;
import net.yxiao233.appliedsoul.common.block.entity.SoulBroadcastBlockEntity;
import net.yxiao233.appliedsoul.common.item.BroadcastConnectToolItem;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = AppliedSoul.MODID, value = Dist.CLIENT)
public class HighlightRendererEvent {
    private record Highlight(AABB box, int color) {}
    private static final ContextKey<List<Highlight>> HIGHLIGHTS = new ContextKey<>(AppliedSoul.makeId("highlights"));
    private static final double MARGIN = 0.012;
    private static final VoxelShape OUTLINE = Shapes.box(0, 0, 0, 1 + 2 * MARGIN, 1 + 2 * MARGIN, 1 + 2 * MARGIN);

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        ClientLevel level = event.getLevel();
        if (player == null || player.level() != level) return;
        ItemStack tool = player.getMainHandItem();
        BlockPos selected = BroadcastConnectToolItem.getSoulBroadcastPos(tool);
        if (selected == null || !BroadcastConnectToolItem.checkDimension(tool, level.dimension())
                || !(level.getBlockEntity(selected) instanceof SoulBroadcastBlockEntity controller)) return;

        Vec3 camera = event.getCamera().position().reverse();
        var boxes = new ArrayList<Highlight>();
        boxes.add(new Highlight(new AABB(selected).inflate(MARGIN).move(camera), 0xFF1AFF33));
        for (var owner : SoulBroadcastBlockEntity.clientControllers()) {
            if (owner.getLevel() != level || owner.isRemoved()) continue;
            for (BlockPos pos : owner.clientConnections()) {
                AABB bounds = new AABB(pos).inflate(MARGIN);
                if (event.getFrustum().isVisible(bounds) && level.getBlockEntity(pos) != null) {
                    boxes.add(new Highlight(bounds.move(camera), owner == controller ? 0xFFFFE60A : 0xFFFF140A));
                }
            }
        }
        event.getRenderState().setRenderData(HIGHLIGHTS, List.copyOf(boxes));
    }

    @SubscribeEvent
    public static void submit(SubmitCustomGeometryEvent event) {
        var boxes = event.getLevelRenderState().getRenderData(HIGHLIGHTS);
        if (boxes == null) return;
        var collector = event.getSubmitNodeCollector();
        collector.submitCustomGeometry(event.getPoseStack(), SoulRenderTypes.WORK_AREA, (pose, buffer) -> {
            for (var highlight : boxes) {
                fill(pose, buffer, highlight.box, highlight.color & 0x54FFFFFF);
            }
        });
        collector.order(1).submitCustomGeometry(event.getPoseStack(), SoulRenderTypes.OUTLINE, (pose, buffer) -> {
            PoseStack stack = new PoseStack();
            stack.last().set(pose);
            for (var highlight : boxes) {
                AABB box = highlight.box;
                ShapeRenderer.renderShape(stack, buffer, OUTLINE, box.minX, box.minY, box.minZ, highlight.color, 3);
            }
        });
    }

    // Each corner uses bits 0, 1 and 2 to select the upper X, Y and Z bounds.
    private static final int[] FACES = {
            0, 1, 5, 4,  2, 6, 7, 3,
            0, 2, 3, 1,  4, 5, 7, 6,
            0, 4, 6, 2,  1, 3, 7, 5
    };

    private static void fill(PoseStack.Pose pose, VertexConsumer buffer, AABB box, int color) {
        for (int corner : FACES) {
            float x = (float) ((corner & 1) == 0 ? box.minX : box.maxX);
            float y = (float) ((corner & 2) == 0 ? box.minY : box.maxY);
            float z = (float) ((corner & 4) == 0 ? box.minZ : box.maxZ);
            buffer.addVertex(pose, x, y, z).setColor(color);
        }
    }
}

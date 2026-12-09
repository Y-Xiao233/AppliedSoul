package net.yxiao233.appliedsoul.client.event;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.yxiao233.appliedsoul.AppliedSoul;
import net.yxiao233.appliedsoul.client.renderer.SoulRenderTypes;
import net.yxiao233.appliedsoul.common.block.entity.SoulBroadcastBlockEntity;
import net.yxiao233.appliedsoul.common.item.BroadcastConnectToolItem;

import java.util.ArrayList;

@EventBusSubscriber(modid = AppliedSoul.MODID, value = Dist.CLIENT)
public class HighlightRendererEvent {
    private record Highlight(AABB box, float red, float green, float blue) {}
    private static final Direction[] FACES = Direction.values();

    @SubscribeEvent
    public static void onRenderer(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) return;
        ItemStack tool = player.getMainHandItem();
        BlockPos selected = BroadcastConnectToolItem.getSoulBroadcastPos(tool);
        if (selected == null || !BroadcastConnectToolItem.checkDimension(tool, level.dimension()) || !(level.getBlockEntity(selected) instanceof SoulBroadcastBlockEntity controller)) return;

        Vec3 camera = event.getCamera().getPosition().reverse();
        var boxes = new ArrayList<Highlight>();
        boxes.add(new Highlight(new AABB(selected).inflate(0.012).move(camera), 0.1f, 1, 0.2f));
        for (var owner : SoulBroadcastBlockEntity.clientControllers()) {
            if (owner.getLevel() != level || owner.isRemoved()) continue;
            for (BlockPos pos : owner.clientConnections()) {
                AABB bounds = new AABB(pos).inflate(0.012);
                if (event.getFrustum().isVisible(bounds) && level.getBlockEntity(pos) != null) {
                    boxes.add(new Highlight(bounds.move(camera), 1, owner == controller ? 0.9f : 0.08f, 0.04f));
                }
            }
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        // AFTER_LEVEL runs after the world model-view stack has been restored.
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        VertexConsumer faces = buffers.getBuffer(SoulRenderTypes.WORK_AREA);
        for (Highlight highlight : boxes) {
            AABB b = highlight.box;
            for (Direction face : FACES) {
                LevelRenderer.renderFace(pose, faces, face, (float) b.minX, (float) b.minY, (float) b.minZ,
                        (float) b.maxX, (float) b.maxY, (float) b.maxZ, highlight.red, highlight.green, highlight.blue, 0.33f);
            }
        }
        buffers.endBatch(SoulRenderTypes.WORK_AREA);
        VertexConsumer lines = buffers.getBuffer(SoulRenderTypes.OUTLINE);
        for (Highlight highlight : boxes) {
            LevelRenderer.renderLineBox(pose, lines, highlight.box, highlight.red, highlight.green, highlight.blue, 1);
        }
        buffers.endBatch(SoulRenderTypes.OUTLINE);
    }
}

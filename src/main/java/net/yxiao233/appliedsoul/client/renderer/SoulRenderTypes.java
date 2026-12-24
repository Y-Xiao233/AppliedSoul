package net.yxiao233.appliedsoul.client.renderer;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.yxiao233.appliedsoul.AppliedSoul;

import java.util.Optional;

@EventBusSubscriber(modid = AppliedSoul.MODID, value = Dist.CLIENT)
public final class SoulRenderTypes {
    private static final RenderPipeline FILL = pipeline("connection_fill", RenderPipelines.DEBUG_FILLED_SNIPPET);
    private static final RenderPipeline LINES = pipeline("connection_outline", RenderPipelines.LINES_SNIPPET);
    public static final RenderType WORK_AREA = RenderType.create("appliedsoul_connection_fill",
            RenderSetup.builder(FILL).sortOnUpload().createRenderSetup());
    public static final RenderType OUTLINE = RenderType.create("appliedsoul_connection_outline",
            RenderSetup.builder(LINES).createRenderSetup());

    private static RenderPipeline pipeline(String name, RenderPipeline.Snippet snippet) {
        return RenderPipeline.builder(snippet)
                .withLocation(AppliedSoul.makeId("pipeline/" + name))
                .withDepthStencilState(Optional.empty())
                .build();
    }

    @SubscribeEvent
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(FILL);
        event.registerPipeline(LINES);
    }
}

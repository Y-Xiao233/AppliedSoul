package net.yxiao233.appliedsoul.common.event;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.yxiao233.appliedsoul.AppliedSoul;
import net.yxiao233.appliedsoul.common.network.BroadcastConnectorUsePacket;

@EventBusSubscriber(modid = AppliedSoul.MODID)
public class NetWorkRegistryEvent {
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");

        registrar.playToServer(BroadcastConnectorUsePacket.TYPE, BroadcastConnectorUsePacket.STREAM_CODEC,
                BroadcastConnectorUsePacket::handle);
    }
}

package com.orimind.arcadebox.net;

import com.orimind.arcadebox.ArcadeBox;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = ArcadeBox.MODID)
public final class NetRegistry {

    private NetRegistry() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(UpgradePayload.TYPE, UpgradePayload.STREAM_CODEC, UpgradePayload::handle);
    }
}

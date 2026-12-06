package com.orimind.arcadebox.net;

import com.orimind.arcadebox.ArcadeBox;
import com.orimind.arcadebox.game.upgrader.UpgraderLogic;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клиент сообщает серверу результат попытки апгрейда предмета в главной руке. */
public record UpgradePayload(boolean success, int newLevel) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<UpgradePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ArcadeBox.MODID, "upgrade"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpgradePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, UpgradePayload::success,
                    ByteBufCodecs.VAR_INT, UpgradePayload::newLevel,
                    UpgradePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UpgradePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                UpgraderLogic.apply(player, payload.success(), payload.newLevel());
            }
        });
    }
}

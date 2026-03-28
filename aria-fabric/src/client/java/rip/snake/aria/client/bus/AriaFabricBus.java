package rip.snake.aria.client.bus;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.network.ClientPlayerEntity;
import rip.snake.aria.client.payloads.AriaEnvelopePayload;
import rip.snake.games.bus.AriaPacketBus;
import rip.snake.games.codec.AriaPacketCodec;
import rip.snake.games.packets.AriaPacket;

public class AriaFabricBus {

    public static final AriaPacketBus<ClientPlayerEntity> BUS = new AriaPacketBus<>();

    public static void sendPacket(AriaPacket packet) {
        byte[] data = AriaPacketCodec.encode(packet);
        ClientPlayNetworking.send(new AriaEnvelopePayload(data));
    }

}
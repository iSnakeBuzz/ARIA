package rip.snake.aria.client.payloads;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import rip.snake.games.codec.AriaPacketCodec;
import rip.snake.games.packets.AriaPacket;

public record AriaEnvelopePayload(byte[] raw) implements CustomPayload {

    public static final Identifier ID = Identifier.of(
            AriaPacketCodec.NAMESPACE,
            AriaPacketCodec.PATH
    );

    public static final CustomPayload.Id<AriaEnvelopePayload> TYPE = new CustomPayload.Id<>(ID);

    public static final PacketCodec<PacketByteBuf, AriaEnvelopePayload> CODEC =
            PacketCodec.of(
                    (p, buf) -> buf.writeBytes(p.raw()),
                    buf -> {
                        byte[] bytes = new byte[buf.readableBytes()];
                        buf.readBytes(bytes);
                        return new AriaEnvelopePayload(bytes);
                    }
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    public AriaPacket decode() {
        return AriaPacketCodec.decode(raw);
    }

}
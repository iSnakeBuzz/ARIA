package rip.snake.games.bus;

import rip.snake.games.packets.AriaPacket;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

public class AriaPacketBus<S> {

    private final Map<Class<?>, BiConsumer<S, AriaPacket>> handlers = new HashMap<>();

    public <T extends AriaPacket> void on(Class<T> type, BiConsumer<S, T> handler) {
        handlers.put(type, (sender, pkt) -> handler.accept(sender, type.cast(pkt)));
    }

    public void dispatch(S sender, AriaPacket packet) {
        var handler = handlers.get(packet.getClass());
        if (handler != null) handler.accept(sender, packet);
    }

}
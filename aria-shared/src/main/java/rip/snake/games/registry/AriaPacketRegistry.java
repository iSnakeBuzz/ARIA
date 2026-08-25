package rip.snake.games.registry;

import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;
import rip.snake.games.packets.both.PingPacket;
import rip.snake.games.packets.both.PongPacket;
import rip.snake.games.packets.client.CinematicCancelPacket;
import rip.snake.games.packets.client.CinematicEnterEditPacket;
import rip.snake.games.packets.client.CinematicExitEditPacket;
import rip.snake.games.packets.client.CinematicStartPacket;
import rip.snake.games.packets.client.OrbitalCameraCancelPacket;
import rip.snake.games.packets.client.OrbitalCameraStartPacket;
import rip.snake.games.packets.server.CinematicAddKeyframePacket;

import java.util.HashMap;
import java.util.Map;

public class AriaPacketRegistry {

    private static final Map<String, Class<? extends AriaPacket>> BY_TYPE = new HashMap<>();
    private static final Map<Class<? extends AriaPacket>, String> BY_CLASS = new HashMap<>();

    @SafeVarargs
    public static void registerAll(Class<? extends AriaPacket>... classes) {
        for (Class<? extends AriaPacket> clazz : classes) {
            AriaPacketType annotation = clazz.getAnnotation(AriaPacketType.class);
            if (annotation == null)
                throw new IllegalArgumentException("Packet sin @AriaPacketType: " + clazz.getName());

            String type = annotation.value();
            BY_TYPE.put(type, clazz);
            BY_CLASS.put(clazz, type);
        }
    }

    public static void init() {
        registerAll(
                PingPacket.class,
                PongPacket.class,
                CinematicStartPacket.class,
                CinematicCancelPacket.class,
                CinematicEnterEditPacket.class,
                CinematicExitEditPacket.class,
                CinematicAddKeyframePacket.class,
                OrbitalCameraStartPacket.class,
                OrbitalCameraCancelPacket.class
        );
    }

    public static Class<? extends AriaPacket> getClass(String type) {
        return BY_TYPE.get(type);
    }

    public static String getType(Class<? extends AriaPacket> clazz) {
        return BY_CLASS.get(clazz);
    }
}
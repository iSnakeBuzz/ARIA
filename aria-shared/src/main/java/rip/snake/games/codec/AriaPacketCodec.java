package rip.snake.games.codec;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.registry.AriaPacketRegistry;

import java.nio.charset.StandardCharsets;

public class AriaPacketCodec {

    private static final Gson GSON = new GsonBuilder().create();

    public static final String NAMESPACE = "aria";
    public static final String PATH = "packets";
    public static final String CHANNEL = NAMESPACE + ":" + PATH;

    public static byte[] encode(AriaPacket packet) {
        String type = AriaPacketRegistry.getType(packet.getClass());
        if (type == null) throw new IllegalArgumentException("Unregistered packet class: " + packet.getClass());

        JsonObject envelope = new JsonObject();
        envelope.addProperty("type", type);
        envelope.add("data", GSON.toJsonTree(packet));

        return envelope.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static AriaPacket decode(byte[] bytes) {
        JsonObject envelope = GSON.fromJson(
                new String(bytes, StandardCharsets.UTF_8), JsonObject.class
        );
        String type = envelope.get("type").getAsString();
        Class<? extends AriaPacket> clazz = AriaPacketRegistry.getClass(type);
        if (clazz == null) throw new IllegalArgumentException("Unregistered packet type: " + type);

        return GSON.fromJson(envelope.get("data"), clazz);
    }
}
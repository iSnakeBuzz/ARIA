package rip.snake.aria.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import rip.snake.aria.client.bus.AriaFabricBus;
import rip.snake.aria.client.payloads.AriaEnvelopePayload;
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.both.PingPacket;
import rip.snake.games.packets.both.PongPacket;
import rip.snake.games.registry.AriaPacketRegistry;

import java.awt.*;

public class AriaClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        AriaPacketRegistry.init();

        PayloadTypeRegistry.playC2S().register(AriaEnvelopePayload.TYPE, AriaEnvelopePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AriaEnvelopePayload.TYPE, AriaEnvelopePayload.CODEC);

        KeyBinding testKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aria.test",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_MINUS,
                KeyBinding.Category.create(Identifier.ofVanilla("aria"))
        ));

        // Registrar handlers
        AriaFabricBus.BUS.on(PongPacket.class, (player, pkt) -> {
            player.sendMessage(Text.of(pkt.message()), true);
        });

        // Registrar receiver de Fabric API — sin Mixin
        ClientPlayNetworking.registerGlobalReceiver(AriaEnvelopePayload.TYPE, (payload, ctx) -> {
            AriaPacket packet = payload.decode();
            AriaFabricBus.BUS.dispatch(ctx.player(), packet);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (testKey.wasPressed()) {
                AriaFabricBus.sendPacket(new PingPacket());
            }
        });
    }
}

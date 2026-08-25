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
import rip.snake.games.packets.client.CinematicCancelPacket;
import rip.snake.games.packets.client.CinematicEnterEditPacket;
import rip.snake.games.packets.client.CinematicExitEditPacket;
import rip.snake.games.packets.client.CinematicStartPacket;
import rip.snake.games.packets.client.OrbitalCameraCancelPacket;
import rip.snake.games.packets.client.OrbitalCameraStartPacket;
import rip.snake.games.packets.server.CinematicAddKeyframePacket;
import rip.snake.games.registry.AriaPacketRegistry;
import rip.snake.aria.client.cinematic.CinematicController;
import rip.snake.aria.client.cinematic.CinematicEditController;
import rip.snake.aria.client.orbital.OrbitalCameraController;

public class AriaClient implements ClientModInitializer {

    private final static KeyBinding.Category keyCategory = KeyBinding.Category.create(Identifier.ofVanilla("aria"));

    @Override
    public void onInitializeClient() {
        AriaPacketRegistry.init();

        PayloadTypeRegistry.playC2S().register(AriaEnvelopePayload.TYPE, AriaEnvelopePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AriaEnvelopePayload.TYPE, AriaEnvelopePayload.CODEC);

        // Registrar handlers
        AriaFabricBus.BUS.on(PongPacket.class, (player, pkt) -> {
            player.sendMessage(Text.of(pkt.message()), true);
        });

        // Cinematic handlers
        AriaFabricBus.BUS.on(CinematicStartPacket.class, (player, pkt) -> {
            CinematicController.getInstance().start(pkt.cinematicId, pkt.keyframes);
        });

        AriaFabricBus.BUS.on(CinematicCancelPacket.class, (player, pkt) -> {
            CinematicController.getInstance().cancel(pkt.cinematicId);
        });

        // Cinematic edit handlers
        AriaFabricBus.BUS.on(CinematicEnterEditPacket.class, (player, pkt) -> {
            CinematicEditController.getInstance().enterEditMode(pkt.getCinematicId());
        });

        AriaFabricBus.BUS.on(CinematicExitEditPacket.class, (player, pkt) -> {
            CinematicEditController.getInstance().exitEditMode();
        });

        // Orbital camera handlers
        AriaFabricBus.BUS.on(OrbitalCameraStartPacket.class, (player, pkt) -> {
            OrbitalCameraController.getInstance().start(pkt);
        });

        AriaFabricBus.BUS.on(OrbitalCameraCancelPacket.class, (player, pkt) -> {
            OrbitalCameraController.getInstance().cancel(pkt.cameraId);
        });

        // Registrar receiver de Fabric API — sin Mixin
        ClientPlayNetworking.registerGlobalReceiver(AriaEnvelopePayload.TYPE, (payload, ctx) -> {
            AriaPacket packet = payload.decode();
            AriaFabricBus.BUS.dispatch(ctx.player(), packet);
        });

        // K key via registered KeyBinding for proper single-press behavior
        KeyBinding addKeyframeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aria.add_keyframe",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                keyCategory
        ));

        // J/L keys for tilt (roll) control
        KeyBinding tiltLeftKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aria.tilt_left",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                keyCategory
        ));

        KeyBinding tiltRightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aria.tilt_right",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_L,
                keyCategory
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CinematicEditController editCtrl = CinematicEditController.getInstance();

            // J — tilt left (decrease roll)
            while (tiltLeftKey.wasPressed()) {
                if (editCtrl.isEditing()) editCtrl.decreaseRoll();
            }

            // L — tilt right (increase roll)
            while (tiltRightKey.wasPressed()) {
                if (editCtrl.isEditing()) editCtrl.increaseRoll();
            }

            // K — add keyframe (single press via KeyBinding)
            while (addKeyframeKey.wasPressed()) {
                if (!editCtrl.isEditing() || client.player == null) continue;

                double x = client.player.getX();
                double y = client.player.getY() + 1.62;
                double z = client.player.getZ();
                float yaw = client.player.getYaw();
                float pitch = client.player.getPitch();
                float fov = editCtrl.getCurrentFov();
                float roll = editCtrl.getCurrentRoll();

                AriaFabricBus.sendPacket(new CinematicAddKeyframePacket(x, y, z, yaw, pitch, fov, roll));
            }
        });
    }
}

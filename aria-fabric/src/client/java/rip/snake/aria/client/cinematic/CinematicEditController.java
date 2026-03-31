package rip.snake.aria.client.cinematic;

import lombok.Getter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Singleton controller for the cinematic creation mode on the client side.
 * Manages FOV adjustments and editing state.
 */
@Getter
public final class CinematicEditController {

    private static final CinematicEditController INSTANCE = new CinematicEditController();

    private volatile boolean editing = false;
    private float currentFov;
    private float originalFov;
    private float currentRoll;

    private CinematicEditController() {
    }

    public static CinematicEditController getInstance() {
        return INSTANCE;
    }

    public void enterEditMode(String cinematicId) {
        MinecraftClient client = MinecraftClient.getInstance();
        this.originalFov = client.options.getFov().getValue();
        this.currentFov = this.originalFov;
        this.currentRoll = 0.0f;
        this.editing = true;

        if (client.player != null) {
            client.player.sendMessage(
                    Text.literal("[ARIA] ").formatted(Formatting.GOLD)
                            .append(Text.literal("Modo creación activado para ").formatted(Formatting.GREEN))
                            .append(Text.literal(cinematicId).formatted(Formatting.AQUA)),
                    false
            );
            client.player.sendMessage(
                    Text.literal("[ARIA] ").formatted(Formatting.GOLD)
                            .append(Text.literal("K = keyframe | Scroll = FOV | J/L = tilt").formatted(Formatting.YELLOW)),
                    false
            );
        }
    }

    public void exitEditMode() {
        this.editing = false;
        this.currentRoll = 0.0f;
        MinecraftClient client = MinecraftClient.getInstance();
        client.options.getFov().setValue((int) this.originalFov);

        if (client.player != null) {
            client.player.sendMessage(
                    Text.literal("[ARIA] ").formatted(Formatting.GOLD)
                            .append(Text.literal("Modo creación desactivado.").formatted(Formatting.GREEN)),
                    false
            );
        }
    }

    public void increaseFov() {
        if (!editing) return;
        currentFov = currentFov + 1;
        MinecraftClient.getInstance().options.getFov().setValue((int) currentFov);
    }

    public void decreaseFov() {
        if (!editing) return;
        currentFov = currentFov - 1;
        MinecraftClient.getInstance().options.getFov().setValue((int) currentFov);
    }

    public void increaseRoll() {
        if (!editing) return;
        currentRoll -= 1f;
    }

    public void decreaseRoll() {
        if (!editing) return;
        currentRoll += 1f;
    }

}

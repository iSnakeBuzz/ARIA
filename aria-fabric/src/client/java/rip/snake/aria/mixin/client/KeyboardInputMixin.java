package rip.snake.aria.mixin.client;

import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rip.snake.aria.client.cinematic.CinematicController;

/**
 * Mixin into KeyboardInput to freeze all player movement input during cinematics.
 * Zeroes out playerInput and movementVector at the tail of tick() so the player stays still.
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {

    @Inject(method = "tick", at = @At("TAIL"))
    private void aria$freezeInputDuringCinematic(CallbackInfo ci) {
        if (CinematicController.getInstance().isActive()) {
            this.playerInput = PlayerInput.DEFAULT;
            this.movementVector = Vec2f.ZERO;
        }
    }

}

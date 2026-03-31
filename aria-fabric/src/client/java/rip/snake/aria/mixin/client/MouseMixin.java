package rip.snake.aria.mixin.client;

import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rip.snake.aria.client.cinematic.CinematicController;

/**
 * Mixin into Mouse to block camera rotation input during cinematics.
 * Cancels the updateMouse() method which applies mouse movement to the player's look direction.
 */
@Mixin(Mouse.class)
public class MouseMixin {

    @Inject(method = "updateMouse", at = @At("HEAD"), cancellable = true)
    private void aria$blockMouseDuringCinematic(CallbackInfo ci) {
        if (CinematicController.getInstance().isActive()) {
            ci.cancel();
        }
    }

}

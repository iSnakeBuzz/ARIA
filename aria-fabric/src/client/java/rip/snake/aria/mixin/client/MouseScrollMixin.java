package rip.snake.aria.mixin.client;

import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rip.snake.aria.client.cinematic.CinematicEditController;

/**
 * Mixin into Mouse to intercept scroll events during cinematic edit mode.
 * Uses scroll delta to adjust FOV and cancels vanilla scroll behavior.
 */
@Mixin(Mouse.class)
public class MouseScrollMixin {

    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void aria$scrollFovDuringEdit(long window, double horizontal, double vertical, CallbackInfo ci) {
        CinematicEditController editCtrl = CinematicEditController.getInstance();
        if (!editCtrl.isEditing()) return;

        if (vertical > 0) {
            editCtrl.increaseFov();
        } else if (vertical < 0) {
            editCtrl.decreaseFov();
        }

        ci.cancel();
    }

}
